package cn.vintage.payment.service;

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
import org.mockito.ArgumentCaptor;

import java.time.LocalDateTime;
import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RefundServiceTest {
    private final PayTransDao payTransDao = mock(PayTransDao.class);
    private final RefundTransDao refundTransDao = mock(RefundTransDao.class);
    private final PayAdaptor adaptor = mock(PayAdaptor.class);
    private final RefundService service;

    {
        var factory = mock(PayAdaptorFactory.class);
        when(factory.createPayAdaptor(any())).thenReturn(adaptor);
        service = new RefundService(payTransDao, refundTransDao, factory);
    }

    private final UserDto buyer = new UserDto(7L, "buyer", 0);

    private PayTrans paidTrans() {
        var channel = new Channel();
        channel.setId(1L);
        var p = new PayTrans(LocalDateTime.now().minusMinutes(10), LocalDateTime.now().plusMinutes(30), 7L, 100L, channel);
        p.setId(5L);
        p.setStatus(PayTrans.SUCCESS);
        p.setRefundTransList(new ArrayList<>());
        return p;
    }

    @Test
    void createRefundSendsGeneratedOutNoToAdaptor() {
        var paid = paidTrans();
        when(payTransDao.findById(5L)).thenReturn(paid);
        doAnswer(inv -> {
            var r = (RefundTrans) inv.getArgument(0);
            r.setId(99L);
            return null;
        }).when(refundTransDao).save(any(), any());
        var storedRefund = new RefundTrans();
        storedRefund.setId(99L);
        storedRefund.setStatus(RefundTrans.NEW);
        storedRefund.setAmount(50L);
        storedRefund.setPayTransId(5L);
        when(refundTransDao.findById(99L)).thenReturn(storedRefund);

        var dto = new PostRefundAdaptorDto();
        dto.setTransNo("ALI-REFUND-1");
        dto.setAmount(50L);
        dto.setStatus(RefundTrans.SUCCESS);
        dto.setSuccessTime(LocalDateTime.now());
        when(adaptor.createRefund(any())).thenReturn(dto);

        var result = service.createRefund(5L, 50L, buyer);

        var captor = ArgumentCaptor.forClass(RefundTrans.class);
        verify(adaptor).createRefund(captor.capture());
        assertNotNull(captor.getValue().getOutNo());
        assertEquals("ALI-REFUND-1", result.getTransNo());
        verify(refundTransDao).saveById(any(), isNull());
    }

    @Test
    void refundNotifyUpdatesByOutNo() {
        var refund = new RefundTrans(paidTrans(), 50L);
        refund.setId(99L);
        when(refundTransDao.findByOutNo(refund.getOutNo())).thenReturn(refund);
        var when = LocalDateTime.now();

        service.updateRefundByNotify(refund.getOutNo(), RefundTrans.SUCCESS, "ALI-9", 50L, when);

        var captor = ArgumentCaptor.forClass(RefundTrans.class);
        verify(refundTransDao).saveById(captor.capture(), isNull());
        assertEquals(RefundTrans.SUCCESS, captor.getValue().getStatus());
        assertEquals("ALI-9", captor.getValue().getTransNo());
        assertEquals(Long.valueOf(99L), captor.getValue().getId());
    }
}
