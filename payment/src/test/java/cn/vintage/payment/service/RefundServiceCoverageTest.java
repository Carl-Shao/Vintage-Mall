package cn.vintage.payment.service;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.model.dto.UserDto;
import cn.vintage.payment.dao.PayTransDao;
import cn.vintage.payment.dao.RefundTransDao;
import cn.vintage.payment.dao.bo.Channel;
import cn.vintage.payment.dao.bo.PayTrans;
import cn.vintage.payment.dao.bo.RefundTrans;
import cn.vintage.payment.service.channel.PayAdaptor;
import cn.vintage.payment.service.channel.PayAdaptorFactory;
import cn.vintage.payment.service.channel.dto.PostRefundAdaptorDto;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RefundServiceCoverageTest {
    private final PayTransDao payTransDao = mock(PayTransDao.class);
    private final RefundTransDao refundTransDao = mock(RefundTransDao.class);
    private final PayAdaptor adaptor = mock(PayAdaptor.class);
    private final PayAdaptorFactory factory = mock(PayAdaptorFactory.class);
    private final RefundService service;
    private final UserDto buyer = new UserDto(7L, "buyer", 0);

    {
        when(factory.createPayAdaptor(any())).thenReturn(adaptor);
        service = new RefundService(payTransDao, refundTransDao, factory);
    }

    private PayTrans paid() {
        var channel = new Channel();
        channel.setId(1L);
        channel.setName("模拟支付宝");
        var p = new PayTrans(LocalDateTime.now(), LocalDateTime.now().plusMinutes(30), 7L, 100L, channel);
        p.setId(5L);
        p.setStatus(PayTrans.SUCCESS);
        p.setRefundTransList(new ArrayList<>());
        return p;
    }

    @Test
    void createRefundRethrowsNonNotFoundLookupError() {
        when(payTransDao.findById(5L)).thenReturn(paid());
        doThrow(new BusinessException(ReturnNo.INTERNAL_SERVER_ERR))
                .when(refundTransDao).findById(any());

        var ex = assertThrows(BusinessException.class, () -> service.createRefund(5L, 10L, buyer));
        assertEquals(ReturnNo.INTERNAL_SERVER_ERR, ex.getErrno());
    }

    @Test
    void createRefundRethrowsNonNotFoundSaveError() {
        when(payTransDao.findById(5L)).thenReturn(paid());
        doAnswer(inv -> {
            ((RefundTrans) inv.getArgument(0)).setId(9L);
            return null;
        }).when(refundTransDao).save(any(), any());
        var stored = new RefundTrans();
        stored.setId(9L);
        stored.setPayTransId(5L);
        when(refundTransDao.findById(9L)).thenReturn(stored);
        when(adaptor.createRefund(any())).thenReturn(new PostRefundAdaptorDto());
        doThrow(new BusinessException(ReturnNo.INTERNAL_SERVER_ERR))
                .when(refundTransDao).saveById(any(), any());

        var ex = assertThrows(BusinessException.class, () -> service.createRefund(5L, 10L, buyer));
        assertEquals(ReturnNo.INTERNAL_SERVER_ERR, ex.getErrno());
    }

    @Test
    void findRefundByIdMapsDtoWithoutChannel() {
        var refund = new RefundTrans();
        refund.setId(3L);
        refund.setPayTransId(5L);
        refund.setStatus(RefundTrans.NEW);
        when(refundTransDao.findById(3L)).thenReturn(refund);

        var dto = service.findRefundById(3L);
        assertEquals(3L, dto.getId());
        assertNull(dto.getChannel());
        assertEquals(RefundTrans.NEW, dto.getStatus());
    }

    @Test
    void findRefundByIdMapsDtoWithChannel() {
        var paid = paid();
        var refund = new RefundTrans(paid, 50L);
        refund.setId(4L);
        refund.setPayTransId(5L);
        var dao = mock(PayTransDao.class);
        when(dao.findById(5L)).thenReturn(paid);
        refund.setPayTransDao(dao);
        when(refundTransDao.findById(4L)).thenReturn(refund);

        var dto = service.findRefundById(4L);
        assertNotNull(dto.getChannel());
        assertEquals("模拟支付宝", dto.getChannel().getName());
    }
}
