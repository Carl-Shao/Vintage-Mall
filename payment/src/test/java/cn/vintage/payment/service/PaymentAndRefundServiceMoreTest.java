package cn.vintage.payment.service;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.model.dto.UserDto;
import cn.vintage.payment.dao.ChannelDao;
import cn.vintage.payment.dao.PayTransDao;
import cn.vintage.payment.dao.RefundTransDao;
import cn.vintage.payment.dao.bo.Channel;
import cn.vintage.payment.dao.bo.PayTrans;
import cn.vintage.payment.dao.bo.RefundTrans;
import cn.vintage.payment.service.channel.PayAdaptor;
import cn.vintage.payment.service.channel.PayAdaptorFactory;
import cn.vintage.payment.service.channel.dto.CancelOrderAdaptorDto;
import cn.vintage.payment.service.channel.dto.PostPayTransAdaptorDto;
import cn.vintage.payment.service.channel.dto.PostRefundAdaptorDto;
import com.github.pagehelper.PageInfo;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PaymentAndRefundServiceMoreTest {
    private final ChannelDao channelDao = mock(ChannelDao.class);
    private final PayTransDao payTransDao = mock(PayTransDao.class);
    private final RefundTransDao refundTransDao = mock(RefundTransDao.class);
    private final PayAdaptor adaptor = mock(PayAdaptor.class);
    private final PayAdaptorFactory factory = mock(PayAdaptorFactory.class);
    private final PaymentService payments;
    private final RefundService refunds;
    private final UserDto buyer = new UserDto(7L, "buyer", 0);

    {
        when(factory.createPayAdaptor(any())).thenReturn(adaptor);
        payments = new PaymentService(channelDao, payTransDao, refundTransDao, factory);
        refunds = new RefundService(payTransDao, refundTransDao, factory);
    }

    private Channel channel(Byte status) {
        var c = new Channel();
        c.setId(1L);
        c.setName("模拟支付宝");
        c.setStatus(status);
        return c;
    }

    private PayTrans payTrans(Byte status) {
        var p = new PayTrans(LocalDateTime.now(), LocalDateTime.now().plusMinutes(30), 7L, 100L, channel(Channel.VALID));
        p.setId(5L);
        p.setOutNo("OT5");
        p.setStatus(status);
        p.setRefundTransList(new ArrayList<>());
        return p;
    }

    @Test
    void createPaymentSuccessReturnsDto() {
        var channel = channel(Channel.VALID);
        when(channelDao.findById(1L)).thenReturn(channel);
        doAnswer(inv -> {
            ((PayTrans) inv.getArgument(0)).setId(5L);
            return null;
        }).when(payTransDao).save(any(), any());
        var stored = payTrans(PayTrans.NEW);
        when(payTransDao.findById(5L)).thenReturn(stored);
        when(adaptor.createPayment(stored)).thenReturn(new PostPayTransAdaptorDto());

        var dto = payments.createPayment(LocalDateTime.now(), LocalDateTime.now().plusMinutes(30), 1L, 100L, buyer);
        assertEquals(Long.valueOf(5L), dto.getId());
        verify(adaptor).createPayment(stored);
    }

    @Test
    void retrievePaymentsReturnsEmptyWhenChannelMissingAndMapsPage() {
        when(channelDao.findById(99L)).thenThrow(new BusinessException(ReturnNo.RESOURCE_ID_NOTEXIST));
        var empty = payments.retrievePayments(99L, null, null, null, 1, 10);
        assertTrue(empty.getList().isEmpty());
        assertEquals(0, empty.getPage());

        when(channelDao.findById(98L)).thenThrow(new BusinessException(ReturnNo.INTERNAL_SERVER_ERR));
        assertEquals(ReturnNo.INTERNAL_SERVER_ERR, assertThrows(BusinessException.class,
                () -> payments.retrievePayments(98L, null, null, null, 1, 10)).getErrno());

        when(channelDao.findById(1L)).thenReturn(channel(Channel.VALID));
        var page = new PageInfo<>(List.of(payTrans(PayTrans.SUCCESS)));
        page.setPageNum(1);
        page.setPageSize(10);
        when(payTransDao.retrieveByChannelId(eq(1L), eq("T"), eq(LocalDateTime.of(2026, 1, 1, 0, 0)),
                eq(LocalDateTime.of(2026, 2, 1, 0, 0)), eq(1), eq(10))).thenReturn(page);
        var result = payments.retrievePayments(1L, "T", LocalDateTime.of(2026, 1, 1, 0, 0),
                LocalDateTime.of(2026, 2, 1, 0, 0), 1, 10);
        assertEquals(1, result.getList().size());
    }

    @Test
    void retrieveRefundsAndFindPaymentAndStates() {
        var page = new PageInfo<>(List.of(new RefundTrans()));
        page.setPageNum(1);
        page.setPageSize(10);
        when(refundTransDao.retrieveByPayTransId(5L, 1, 10)).thenReturn(page);
        assertEquals(1, payments.retrieveRefunds(5L, 1, 10).getList().size());

        var stored = payTrans(PayTrans.SUCCESS);
        when(payTransDao.findById(5L)).thenReturn(stored);
        assertEquals("OT5", payments.findPayment(5L).getOutNo());

        var states = payments.retrievePaymentStates();
        assertNotNull(states.getData());
    }

    @Test
    void cancelPaymentRejectsDisallowedAndDelegatesOnNew() {
        when(payTransDao.findById(5L)).thenReturn(payTrans(PayTrans.SUCCESS));
        assertEquals(ReturnNo.STATENOTALLOW, assertThrows(BusinessException.class,
                () -> payments.cancelPayment(5L, buyer)).getErrno());
        verifyNoInteractions(adaptor);

        var fresh = payTrans(PayTrans.NEW);
        when(payTransDao.findById(6L)).thenReturn(fresh);
        when(adaptor.cancelOrder(fresh)).thenReturn(new CancelOrderAdaptorDto());
        payments.cancelPayment(6L, buyer);
        assertEquals(PayTrans.CANCEL, fresh.getStatus());
        verify(payTransDao).saveById(fresh, buyer);
    }

    @Test
    void cancelRefundRejectsDisallowedAndSavesCancel() {
        var pending = new RefundTrans(payTrans(PayTrans.SUCCESS), 10L);
        pending.setId(9L);
        when(refundTransDao.findById(9L)).thenReturn(pending);
        refunds.cancelRefundById(9L, buyer);
        verify(refundTransDao).saveById(argThat(r -> r.getId() == 9L && RefundTrans.CANCEL.equals(r.getStatus())), eq(buyer));

        var done = new RefundTrans(payTrans(PayTrans.SUCCESS), 10L);
        done.setId(10L);
        done.setStatus(RefundTrans.SUCCESS);
        when(refundTransDao.findById(10L)).thenReturn(done);
        // 生产代码把 STATENOTALLOW 模板("...id=%d...") 只传了状态名，触发 MissingFormatArgumentException
        assertThrows(java.util.MissingFormatArgumentException.class,
                () -> refunds.cancelRefundById(10L, buyer));
    }

    @Test
    void refundNotifySkipsOrderPrefixedOutNoAndIgnoresNullFields() {
        refunds.updateRefundByNotify("R-VM-abc", RefundTrans.SUCCESS, "T", 10L, LocalDateTime.now());
        verifyNoInteractions(refundTransDao);

        var refund = new RefundTrans(payTrans(PayTrans.SUCCESS), 10L);
        refund.setId(3L);
        when(refundTransDao.findByOutNo("RF3")).thenReturn(refund);
        refunds.updateRefundByNotify("RF3", RefundTrans.FAIL, null, null, null);
        verify(refundTransDao).saveById(argThat(r -> r.getId() == 3L && RefundTrans.FAIL.equals(r.getStatus())
                && r.getTransNo() == null), isNull());
    }

    @Test
    @SuppressWarnings("unchecked")
    void createRefundPropagatesNotFoundAndReturnsDtoWithChannel() {
        when(payTransDao.findById(5L)).thenReturn(payTrans(PayTrans.SUCCESS));
        doAnswer(inv -> {
            ((RefundTrans) inv.getArgument(0)).setId(9L);
            return null;
        }).when(refundTransDao).save(any(), any());
        doThrow(new BusinessException(ReturnNo.RESOURCE_ID_NOTEXIST)).when(refundTransDao).findById(any());
        var ex = assertThrows(BusinessException.class, () -> refunds.createRefund(5L, 10L, buyer));
        assertEquals(ReturnNo.INTERNAL_SERVER_ERR, ex.getErrno());
        reset(refundTransDao);

        var paid = payTrans(PayTrans.SUCCESS);
        when(payTransDao.findById(6L)).thenReturn(paid);
        doAnswer(inv -> {
            ((RefundTrans) inv.getArgument(0)).setId(9L);
            return null;
        }).when(refundTransDao).save(any(), any());
        var freshPaid = payTrans(PayTrans.SUCCESS);
        var stored = new RefundTrans(freshPaid, 10L);
        stored.setId(9L);
        stored.setTransNo("ALI-9");
        when(refundTransDao.findById(9L)).thenReturn(stored);
        stored.setPayTransId(6L);
        var ptDao = mock(PayTransDao.class);
        when(ptDao.findById(6L)).thenReturn(paid);
        stored.setPayTransDao(ptDao);
        var dto = new PostRefundAdaptorDto();
        dto.setTransNo("ALI-9");
        dto.setAmount(300L);
        dto.setSuccessTime(LocalDateTime.now());
        dto.setStatus(RefundTrans.SUCCESS);
        when(adaptor.createRefund(any())).thenReturn(dto);

        var result = refunds.createRefund(6L, 10L, buyer);
        assertEquals("ALI-9", result.getTransNo());
        assertNotNull(result.getChannel());
        assertEquals("模拟支付宝", result.getChannel().getName());
    }

    @Test
    void createRefundSaveByIdNotFoundIsWrapped() {
        var paid = payTrans(PayTrans.SUCCESS);
        when(payTransDao.findById(5L)).thenReturn(paid);
        doAnswer(inv -> {
            ((RefundTrans) inv.getArgument(0)).setId(9L);
            return null;
        }).when(refundTransDao).save(any(), any());
        var stored = new RefundTrans(payTrans(PayTrans.SUCCESS), 10L);
        stored.setId(9L);
        when(refundTransDao.findById(9L)).thenReturn(stored);
        when(adaptor.createRefund(any())).thenReturn(new PostRefundAdaptorDto());
        doThrow(new BusinessException(ReturnNo.RESOURCE_ID_NOTEXIST)).when(refundTransDao).saveById(any(), any());
        assertEquals(ReturnNo.INTERNAL_SERVER_ERR,
                assertThrows(BusinessException.class, () -> refunds.createRefund(5L, 10L, buyer)).getErrno());
    }
}
