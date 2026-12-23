package cn.vintage.alipay.service;

import cn.vintage.alipay.dao.PaymentDao;
import cn.vintage.alipay.model.bo.Payment;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class AlipayServiceTest {
    private PaymentDao paymentDao;
    private AlipayService service;

    @BeforeEach
    void setup() {
        paymentDao = mock(PaymentDao.class);
        service = new AlipayService();
        ReflectionTestUtils.setField(service, "paymentDao", paymentDao);
        ReflectionTestUtils.setField(service, "refundDao", mock(cn.vintage.alipay.dao.RefundDao.class));
    }

    private Payment existing(Payment.TradeStatus status) {
        var p = new Payment();
        p.setOutTradeNo("OT1");
        p.setTradeStatus(status);
        return p;
    }

    @Test
    void payRejectsClosedOrderWithoutInserting() {
        when(paymentDao.selectPaymentByOutTradeNo("OT1")).thenReturn(existing(Payment.TradeStatus.TRADE_CLOSED));
        var ret = service.pay("{\"out_trade_no\":\"OT1\",\"total_amount\":100}");
        assertEquals("40004", ret.getCode());
        assertEquals("ACQ.TRADE_HAS_CLOSE", ret.getSubCode());
        verify(paymentDao, never()).insertPayment(any());
    }

    @Test
    void payNewOrderInsertsPaymentAndReturnsSuccess() {
        when(paymentDao.selectPaymentByOutTradeNo("OT1")).thenReturn(null);
        ReflectionTestUtils.setField(service, "rocketMQTemplate",
                mock(org.apache.rocketmq.spring.core.RocketMQTemplate.class));

        var ret = service.pay("{\"out_trade_no\":\"OT1\",\"total_amount\":10000}");

        assertEquals("10000", ret.getCode());
        assertEquals("OT1", ret.getOutTradeNo());
        verify(paymentDao, times(1)).insertPayment(any());
    }

    @Test
    void payQueryReturnsStoredPaymentStatus() {
        var stored = existing(Payment.TradeStatus.TRADE_SUCCESS);
        stored.setTotalAmount(new java.math.BigDecimal("10000"));
        when(paymentDao.selectPaymentByOutTradeNo("OT1")).thenReturn(stored);

        var ret = service.payQuery("{\"out_trade_no\":\"OT1\"}");

        assertEquals("TRADE_SUCCESS", ret.getTradeStatus());
        assertEquals(10000L, ret.getTotalAmount().longValue());
    }

    @Test
    void closeWaitBuyerPayPaymentMarksClosed() {
        when(paymentDao.selectPaymentByOutTradeNo("OT1")).thenReturn(existing(Payment.TradeStatus.WAIT_BUYER_PAY));

        var ret = service.close("{\"out_trade_no\":\"OT1\"}");

        assertEquals("10000", ret.getCode());
        var captor = org.mockito.ArgumentCaptor.forClass(Payment.class);
        verify(paymentDao).updatePayment(captor.capture());
        assertEquals(Payment.TradeStatus.TRADE_CLOSED, captor.getValue().getTradeStatus());
    }

    @Test
    void payRejectsAlreadyPaidOrderWithoutInserting() {
        when(paymentDao.selectPaymentByOutTradeNo("OT1")).thenReturn(existing(Payment.TradeStatus.TRADE_SUCCESS));
        var ret = service.pay("{\"out_trade_no\":\"OT1\",\"total_amount\":100}");
        assertEquals("40004", ret.getCode());
        assertEquals("ACQ.TRADE_HAS_SUCCESS", ret.getSubCode());
        verify(paymentDao, never()).insertPayment(any());
    }

    @Test
    void payRejectsPendingOrderAsAlreadyCreated() {
        when(paymentDao.selectPaymentByOutTradeNo("OT1")).thenReturn(existing(Payment.TradeStatus.WAIT_BUYER_PAY));
        var ret = service.pay("{\"out_trade_no\":\"OT1\",\"total_amount\":100}");
        assertEquals("40004", ret.getCode());
        assertEquals("ACQ.TRADE_HAS_SUCCESS", ret.getSubCode());
        verify(paymentDao, never()).insertPayment(any());
    }
}
