package cn.vintage.payment.service;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.model.dto.UserDto;
import cn.vintage.payment.dao.ChannelDao;
import cn.vintage.payment.dao.PayTransDao;
import cn.vintage.payment.dao.RefundTransDao;
import cn.vintage.payment.dao.bo.Channel;
import cn.vintage.payment.dao.bo.PayTrans;
import cn.vintage.payment.service.channel.PayAdaptor;
import cn.vintage.payment.service.channel.PayAdaptorFactory;
import cn.vintage.payment.service.channel.dto.PostPayTransAdaptorDto;
import cn.vintage.payment.service.dto.PayNotifyDto;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDateTime;
import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PaymentServiceTest {
    private final ChannelDao channels = mock(ChannelDao.class);
    private final PayTransDao payTransDao = mock(PayTransDao.class);
    private final PayAdaptor adaptor = mock(PayAdaptor.class);
    private final PaymentService service;

    {
        var factory = mock(PayAdaptorFactory.class);
        when(factory.createPayAdaptor(any())).thenReturn(adaptor);
        service = new PaymentService(channels, payTransDao, mock(RefundTransDao.class), factory);
    }

    private final UserDto buyer = new UserDto(7L, "buyer", 0);

    private Channel channel(Byte status) {
        var c = new Channel();
        c.setId(1L);
        c.setStatus(status);
        return c;
    }

    @Test
    void invalidChannelIsRejectedBeforePersistence() {
        when(channels.findById(1L)).thenReturn(channel(Channel.INVALID));
        var ex = assertThrows(BusinessException.class, () -> service.createPayment(
                LocalDateTime.now(), LocalDateTime.now().plusMinutes(30), 1L, 100L, buyer));
        assertEquals(ReturnNo.PAY_CHANNEL_INVALID, ex.getErrno());
        verify(payTransDao, never()).save(any(), any());
        verifyNoInteractions(adaptor);
    }

    @Test
    void createPaymentPassesGeneratedOutNoToAdaptor() {
        var channel = channel(Channel.VALID);
        when(channels.findById(1L)).thenReturn(channel);
        doAnswer(inv -> {
            var p = (PayTrans) inv.getArgument(0);
            p.setId(42L);
            return null;
        }).when(payTransDao).save(any(), any());
        var stored = new PayTrans(LocalDateTime.now(), LocalDateTime.now().plusMinutes(30), 7L, 100L, channel);
        stored.setId(42L);
        when(payTransDao.findById(42L)).thenReturn(stored);
        when(adaptor.createPayment(any())).thenReturn(new PostPayTransAdaptorDto());

        var dto = service.createPayment(LocalDateTime.now(), LocalDateTime.now().plusMinutes(30), 1L, 100L, buyer);

        var captor = ArgumentCaptor.forClass(PayTrans.class);
        verify(adaptor).createPayment(captor.capture());
        assertNotNull(captor.getValue().getOutNo());
        assertNotNull(dto);
    }

    @Test
    void notifyForVmOrderOutNoIsAcknowledgedWithoutLookup() {
        var notify = new cn.vintage.payment.service.dto.PayNotifyDto();
        notify.setOutTradeNo("VM-ORDER-1");
        notify.setStatus(PayTrans.SUCCESS);

        var result = service.updatePaymentByNotify(notify, null);

        assertEquals(ReturnNo.OK, result.getCode());
        verify(payTransDao, never()).findByOutNo(any());
        verify(payTransDao, never()).saveById(any(), any());
    }

    @Test
    void notifyUpdatesPaidStatusByOutNoAndNewStatusIsIgnored() {
        var stored = new PayTrans(LocalDateTime.now(), LocalDateTime.now().plusMinutes(30), 7L, 100L, channel(Channel.VALID));
        stored.setId(42L);
        stored.setStatus(PayTrans.NEW);
        stored.setRefundTransList(new ArrayList<>());
        when(payTransDao.findByOutNo("OT1")).thenReturn(stored);

        var notify = new PayNotifyDto();
        notify.setStatus(PayTrans.NEW);
        notify.setOutTradeNo("OT1");
        service.updatePaymentByNotify(notify, null);
        verify(payTransDao, never()).findByOutNo(any());
        verify(payTransDao, never()).saveById(any(), any());

        notify.setStatus(PayTrans.SUCCESS);
        notify.setTransNo("ALI1");
        notify.setSuccessTime(LocalDateTime.now());
        service.updatePaymentByNotify(notify, null);
        var captor = ArgumentCaptor.forClass(PayTrans.class);
        verify(payTransDao).saveById(captor.capture(), isNull());
        assertEquals(PayTrans.SUCCESS, captor.getValue().getStatus());
        assertEquals(Long.valueOf(42L), captor.getValue().getId());
    }
}
