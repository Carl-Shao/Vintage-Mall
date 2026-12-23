package cn.vintage.alipay.dao;

import cn.vintage.alipay.mapper.AlipayPaymentPoMapper;
import cn.vintage.alipay.mapper.AlipayRefundPoMapper;
import cn.vintage.alipay.model.bo.Payment;
import cn.vintage.alipay.model.po.AlipayPaymentPo;
import cn.vintage.alipay.model.po.AlipayRefundPo;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AlipayDaoCoverageTest {
    private final AlipayPaymentPoMapper paymentMapper = mock(AlipayPaymentPoMapper.class);
    private final AlipayRefundPoMapper refundMapper = mock(AlipayRefundPoMapper.class);
    private final PaymentDao payments = new PaymentDao();
    private final RefundDao refunds = new RefundDao();

    {
        ReflectionTestUtils.setField(payments, "alipayPaymentPoMapper", paymentMapper);
        ReflectionTestUtils.setField(refunds, "alipayRefundPoMapper", refundMapper);
    }

    @Test
    void insertPaymentToleratesNullAmountsAndReturnsFalseOnMapperError() {
        var payment = new Payment();
        payment.setOutTradeNo("OT-NULL-AMOUNT");
        payment.setTradeStatus(Payment.TradeStatus.WAIT_BUYER_PAY);
        payment.setTotalAmount(null);
        payment.setBuyerPayAmount(null);

        assertTrue(payments.insertPayment(payment));
        verify(paymentMapper).insertSelective(any(AlipayPaymentPo.class));

        doThrow(new RuntimeException("db down")).when(paymentMapper).insertSelective(any());
        assertFalse(payments.insertPayment(payment));
    }

    @Test
    void selectPaymentFallsBackToWaitStatusWhenStatusAndPayDateNull() {
        var po = new AlipayPaymentPo();
        po.setOutTradeNo("OT-WAIT");
        po.setTotalAmount(null);
        po.setBuyerPayAmount(null);
        po.setTradeStatus(null);
        po.setSendPayDate(null);
        when(paymentMapper.selectByExample(any())).thenReturn(List.of(po));

        var loaded = payments.selectPaymentByOutTradeNo("OT-WAIT");

        assertNotNull(loaded);
        assertNull(loaded.getTotalAmount());
        assertNull(loaded.getBuyerPayAmount());
        assertEquals(Payment.TradeStatus.WAIT_BUYER_PAY, loaded.getTradeStatus());
    }

    @Test
    void selectPaymentFallsBackToSuccessStatusWhenOnlyPayDatePresent() {
        var po = new AlipayPaymentPo();
        po.setOutTradeNo("OT-PAID");
        po.setTotalAmount(100L);
        po.setBuyerPayAmount(90L);
        po.setTradeStatus(null);
        po.setSendPayDate(LocalDateTime.now());
        when(paymentMapper.selectByExample(any())).thenReturn(List.of(po));

        var loaded = payments.selectPaymentByOutTradeNo("OT-PAID");

        assertEquals(Payment.TradeStatus.TRADE_SUCCESS, loaded.getTradeStatus());
        assertEquals(new BigDecimal("100"), loaded.getTotalAmount());
        assertEquals(new BigDecimal("90"), loaded.getBuyerPayAmount());
    }

    @Test
    void selectPaymentReturnsNullOnMapperException() {
        when(paymentMapper.selectByExample(any())).thenThrow(new RuntimeException("db down"));
        assertNull(payments.selectPaymentByOutTradeNo("OT-ERR"));
    }

    @Test
    void updatePaymentToleratesNullAmountsAndSwallowsMapperError() {
        var payment = new Payment();
        payment.setOutTradeNo("OT-UPD");
        payment.setTradeStatus(Payment.TradeStatus.TRADE_CLOSED);
        payment.setTotalAmount(null);
        payment.setBuyerPayAmount(null);

        payments.updatePayment(payment);
        verify(paymentMapper).updateByPrimaryKeySelective(any(AlipayPaymentPo.class));

        payment.setTotalAmount(new BigDecimal("100"));
        payment.setBuyerPayAmount(new BigDecimal("90"));
        payments.updatePayment(payment);
        verify(paymentMapper, times(2)).updateByPrimaryKeySelective(any(AlipayPaymentPo.class));

        doThrow(new RuntimeException("db down")).when(paymentMapper).updateByPrimaryKeySelective(any());
        assertDoesNotThrow(() -> payments.updatePayment(payment));
    }

    @Test
    void refundQueriesReturnNullOnMapperException() {
        when(refundMapper.selectByExample(any())).thenThrow(new RuntimeException("db down"));

        assertNull(refunds.selectRefundByOutTradeNo("OT-ERR"));
        assertNull(refunds.selectRefundByOutRequestNo("RF-ERR"));
    }

    @Test
    void insertRefundSwallowsMapperException() {
        var refund = new cn.vintage.alipay.model.bo.Refund();
        refund.setOutTradeNo("OT-1");
        refund.setOutRequestNo("RF-1");
        refund.setGmtRefundPay(LocalDateTime.now());
        doThrow(new RuntimeException("db down")).when(refundMapper).insertSelective(any(AlipayRefundPo.class));

        assertDoesNotThrow(() -> refunds.insertRefund(refund));
        verify(refundMapper).insertSelective(any(AlipayRefundPo.class));
    }
}
