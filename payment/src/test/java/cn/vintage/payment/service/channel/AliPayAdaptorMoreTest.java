package cn.vintage.payment.service.channel;

import cn.vintage.core.model.InternalReturnObject;
import cn.vintage.payment.dao.bo.Channel;
import cn.vintage.payment.dao.bo.PayTrans;
import cn.vintage.payment.dao.bo.RefundTrans;
import cn.vintage.payment.service.openfeign.AliPayService;
import cn.vintage.payment.service.openfeign.AliParam.*;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AliPayAdaptorMoreTest {
    private final AliPayService feign = mock(AliPayService.class);
    private final AliPayAdaptor adaptor = new AliPayAdaptor();

    {
        ReflectionTestUtils.setField(adaptor, "aliPayService", feign);
    }

    private Channel channel() {
        var c = new Channel();
        c.setId(1L);
        c.setAppid("app-1");
        c.setSpMchid("mch-1");
        c.setNotifyUrl("https://example.test/notify");
        return c;
    }

    private PayTrans payTrans() {
        var p = new PayTrans(LocalDateTime.now(), LocalDateTime.now().plusMinutes(30), 7L, 10000L, channel());
        p.setId(5L);
        p.setOutNo("OT5");
        p.setTransNo("ALI-TRADE-1");
        p.setStatus(PayTrans.SUCCESS);
        p.setRefundTransList(new ArrayList<>());
        return p;
    }

    private RefundTrans refund(PayTrans paid) {
        var r = new RefundTrans(paid, 5000L);
        r.setId(9L);
        r.setOutNo("RF9");
        r.setPayTransId(5L);
        var dao = mock(cn.vintage.payment.dao.PayTransDao.class);
        when(dao.findById(5L)).thenReturn(paid);
        r.setPayTransDao(dao);
        return r;
    }

    @Test
    void returnOrderByOutNoSendsQueryAndReturnsEmptyDto() {
        var trans = payTrans();
        when(feign.getOrderByOutNo(any())).thenReturn(new InternalReturnObject<>(new AliGetTransRetObj()));
        var dto = adaptor.returnOrderByOutNo(trans);
        assertNotNull(dto);
        var captor = ArgumentCaptor.forClass(PublicRequestParam.class);
        verify(feign).getOrderByOutNo(captor.capture());
        assertEquals("alipay.trade.query", captor.getValue().getMethod());
        assertTrue(captor.getValue().getBiz_content().contains("OT5"));
    }

    @Test
    void cancelOrderSendsCloseRequest() {
        var trans = payTrans();
        when(feign.cancelOrder(any())).thenReturn(new InternalReturnObject<>(new AliCancelOrderRetObj()));
        var dto = adaptor.cancelOrder(trans);
        assertNotNull(dto);
        var captor = ArgumentCaptor.forClass(PublicRequestParam.class);
        verify(feign).cancelOrder(captor.capture());
        assertEquals("alipay.trade.close", captor.getValue().getMethod());
        assertTrue(captor.getValue().getBiz_content().contains("OT5"));
        assertTrue(captor.getValue().getBiz_content().contains("ALI-TRADE-1"));
    }

    @Test
    void cancelOrderRejectsBothIdsMissing() {
        var trans = payTrans();
        trans.setOutNo(null);
        trans.setTransNo(null);
        assertThrows(AssertionError.class, () -> adaptor.cancelOrder(trans));
        verifyNoInteractions(feign);
    }

    @Test
    void returnRefundUsesTransNoWhenPresentAndOutTradeNoWhenMissing() {
        var paid = payTrans();
        var refund = refund(paid);
        var ret = new AliGetRefundRetObj();
        ret.setRefund_amount(12.5);
        when(feign.getRefund(any())).thenReturn(new InternalReturnObject<>(ret));

        var dto = adaptor.returnRefund(refund);
        assertEquals(Long.valueOf(1250L), dto.getAmount());
        var captor = ArgumentCaptor.forClass(PublicRequestParam.class);
        verify(feign).getRefund(captor.capture());
        assertEquals("alipay.trade.fastpay.refund.query", captor.getValue().getMethod());
        assertTrue(captor.getValue().getBiz_content().contains("ALI-TRADE-1"));

        refund.setTransNo(null);
        adaptor.returnRefund(refund);
        verify(feign, times(2)).getRefund(captor.capture());
        assertTrue(captor.getValue().getBiz_content().contains("ALI-TRADE-1"));
    }

    @Test
    void returnRefundRejectsMissingPayTrans() {
        var refund = new RefundTrans();
        assertThrows(AssertionError.class, () -> adaptor.returnRefund(refund));
        verifyNoInteractions(feign);
    }

    @Test
    void createRefundRejectsMissingOutTradeAndTradeNo() {
        var paid = payTrans();
        paid.setOutNo(null);
        paid.setTransNo(null);
        var refund = refund(paid);
        assertThrows(AssertionError.class, () -> adaptor.createRefund(refund));
        verifyNoInteractions(feign);
    }

    @Test
    void createPaymentRejectsNullChannel() {
        var trans = new PayTrans();
        trans.setOutNo("OT");
        assertThrows(AssertionError.class, () -> adaptor.createPayment(trans));
    }

    private PayTrans barePayTrans() {
        var trans = new PayTrans();
        trans.setId(5L);
        trans.setOutNo("OT5");
        trans.setTransNo("ALI-TRADE-1");
        trans.setStatus(PayTrans.SUCCESS);
        return trans;
    }

    private RefundTrans detachedRefund(PayTrans payTrans) {
        var r = new RefundTrans();
        r.setId(9L);
        r.setPayTransId(5L);
        var dao = mock(cn.vintage.payment.dao.PayTransDao.class);
        when(dao.findById(5L)).thenReturn(payTrans);
        r.setPayTransDao(dao);
        return r;
    }

    @Test
    void queryOperationsRejectMissingChannelOrTradeIdentifiers() {
        var noChannel = barePayTrans();
        assertThrows(AssertionError.class, () -> adaptor.returnOrderByOutNo(noChannel));
        assertThrows(AssertionError.class, () -> adaptor.returnOrderByTransId(noChannel));
        assertThrows(AssertionError.class, () -> adaptor.cancelOrder(noChannel));

        var missingOutNo = payTrans();
        missingOutNo.setOutNo(null);
        assertThrows(AssertionError.class, () -> adaptor.returnOrderByOutNo(missingOutNo));

        var missingTransNo = payTrans();
        missingTransNo.setTransNo(null);
        assertThrows(AssertionError.class, () -> adaptor.returnOrderByTransId(missingTransNo));
        verifyNoInteractions(feign);
    }

    @Test
    void refundOperationsRejectMissingChannelAndTradeIds() {
        var noChannelRefund = detachedRefund(barePayTrans());
        assertThrows(AssertionError.class, () -> adaptor.createRefund(noChannelRefund));
        assertThrows(AssertionError.class, () -> adaptor.returnRefund(noChannelRefund));

        var paid = payTrans();
        paid.setOutNo(null);
        paid.setTransNo(null);
        var noIdsRefund = refund(paid);
        noIdsRefund.setTransNo("REFUND-TRANS-9");
        assertThrows(AssertionError.class, () -> adaptor.returnRefund(noIdsRefund));
        verifyNoInteractions(feign);
    }

    @Test
    void returnRefundUsesRefundTransNoWhenPresent() {
        var paid = payTrans();
        var refund = refund(paid);
        refund.setTransNo("REFUND-TRANS-9");
        var ret = new AliGetRefundRetObj();
        ret.setRefund_amount(1.0);
        when(feign.getRefund(any())).thenReturn(new InternalReturnObject<>(ret));

        adaptor.returnRefund(refund);

        var captor = ArgumentCaptor.forClass(PublicRequestParam.class);
        verify(feign).getRefund(captor.capture());
        assertTrue(captor.getValue().getBiz_content().contains("REFUND-TRANS-9"));
    }
}
