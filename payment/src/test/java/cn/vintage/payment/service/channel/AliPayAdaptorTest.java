package cn.vintage.payment.service.channel;

import cn.vintage.core.model.InternalReturnObject;
import cn.vintage.payment.dao.bo.Channel;
import cn.vintage.payment.dao.bo.PayTrans;
import cn.vintage.payment.dao.bo.RefundTrans;
import cn.vintage.payment.service.openfeign.AliPayService;
import cn.vintage.payment.service.openfeign.AliParam.AliGetTransRetObj;
import cn.vintage.payment.service.openfeign.AliParam.AliPostRefundRetObj;
import cn.vintage.payment.service.openfeign.AliParam.AliPostTransRetObj;
import cn.vintage.payment.service.openfeign.AliParam.PublicRequestParam;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AliPayAdaptorTest {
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
        p.setTransNo("ALI-TRADE-1");
        return p;
    }

    @Test
    void createPaymentSendsOutNoAndChannelNotifyUrl() {
        var trans = payTrans();
        when(feign.postTransaction(any())).thenReturn(new InternalReturnObject<>(new AliPostTransRetObj()));

        adaptor.createPayment(trans);

        var captor = ArgumentCaptor.forClass(PublicRequestParam.class);
        verify(feign).postTransaction(captor.capture());
        var param = captor.getValue();
        assertEquals("app-1", param.getApp_id());
        assertEquals("alipay.trade.app.pay", param.getMethod());
        assertEquals("mch-1", param.getSign());
        assertEquals("https://example.test/notify", param.getNotify_url());
        assertTrue(param.getBiz_content().contains(trans.getOutNo()),
                "biz_content must carry out_trade_no: " + param.getBiz_content());
    }

    @Test
    void createRefundSendsRefundOutNoAndReturnsChannelResult() {
        var paid = payTrans();
        paid.setId(5L);
        paid.setStatus(PayTrans.SUCCESS);
        paid.setRefundTransList(new ArrayList<>());
        var refund = new RefundTrans(paid, 5000L);
        var payTransDao = mock(cn.vintage.payment.dao.PayTransDao.class);
        when(payTransDao.findById(5L)).thenReturn(paid);
        refund.setPayTransDao(payTransDao);
        var ret = new AliPostRefundRetObj();
        ret.setRefund_fee(50.0);
        ret.setTrade_no("ALI-REFUND-9");
        when(feign.postRefundTransaction(any())).thenReturn(new InternalReturnObject<>(ret));

        var dto = adaptor.createRefund(refund);

        var captor = ArgumentCaptor.forClass(PublicRequestParam.class);
        verify(feign).postRefundTransaction(captor.capture());
        assertEquals("alipay.trade.refund", captor.getValue().getMethod());
        assertTrue(captor.getValue().getBiz_content().contains(refund.getOutNo()));
        assertEquals("ALI-REFUND-9", dto.getTransNo());
        assertEquals(Long.valueOf(5000L), dto.getAmount());
    }

    @Test
    void returnOrderByTransIdConvertsYuanToFen() {
        var ret = new AliGetTransRetObj();
        ret.setTotal_amount(12.34);
        when(feign.getOrderByTransId(any())).thenReturn(new InternalReturnObject<>(ret));

        var dto = adaptor.returnOrderByTransId(payTrans());

        assertEquals(Long.valueOf(1234L), dto.getAmount());
        verify(feign).getOrderByTransId(any());
    }
}
