package cn.vintage.alipay.dao;

import cn.vintage.alipay.AlipayTestApplication;
import cn.vintage.alipay.model.bo.Payment;
import cn.vintage.alipay.model.bo.Refund;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(classes = AlipayTestApplication.class)
@ActiveProfiles("test")
@Transactional
class AlipayDaoIntegrationTest {

    @Autowired
    private PaymentDao payments;

    @Autowired
    private RefundDao refunds;

    @MockBean
    private RocketMQTemplate mq;

    @Test
    void paymentInsertAndSelectByOutTradeNoRoundTrips() {
        var payment = new Payment();
        payment.setOutTradeNo("OT-IT-1");
        payment.setTotalAmount(new BigDecimal("10000"));
        payment.setBuyerPayAmount(new BigDecimal("9999"));
        payment.setTradeStatus(Payment.TradeStatus.TRADE_SUCCESS);
        payment.setSendPayDate(LocalDateTime.now());

        assertTrue(payments.insertPayment(payment));

        var loaded = payments.selectPaymentByOutTradeNo("OT-IT-1");
        assertNotNull(loaded);
        assertEquals(Payment.TradeStatus.TRADE_SUCCESS, loaded.getTradeStatus());
        assertEquals(new BigDecimal("10000"), loaded.getTotalAmount());
        assertNull(payments.selectPaymentByOutTradeNo("missing"));
    }

    @Test
    void paymentUpdateChangesStatus() {
        var payment = new Payment();
        payment.setOutTradeNo("OT-IT-2");
        payment.setTotalAmount(new BigDecimal("500"));
        payment.setTradeStatus(Payment.TradeStatus.WAIT_BUYER_PAY);
        payments.insertPayment(payment);

        var loaded = payments.selectPaymentByOutTradeNo("OT-IT-2");
        loaded.setTradeStatus(Payment.TradeStatus.TRADE_CLOSED);
        payments.updatePayment(loaded);
        assertEquals(Payment.TradeStatus.TRADE_CLOSED,
                payments.selectPaymentByOutTradeNo("OT-IT-2").getTradeStatus());
    }

    @Test
    void refundInsertAndSelectByOutRequestNoRoundTrips() {
        var refund = new Refund();
        refund.setOutTradeNo("OT-IT-1");
        refund.setOutRequestNo("RF-IT-1");
        refund.setTotalAmount(new BigDecimal("10000"));
        refund.setRefundAmount(new BigDecimal("5000"));
        refund.setGmtRefundPay(LocalDateTime.now());
        refund.setRefundStatus(Refund.RefundStatus.REFUND_SUCCESS);
        refunds.insertRefund(refund);

        var loaded = refunds.selectRefundByOutRequestNo("RF-IT-1");
        assertNotNull(loaded);
        assertEquals(Refund.RefundStatus.REFUND_SUCCESS, loaded.getRefundStatus());
        assertEquals(new BigDecimal("5000"), loaded.getRefundAmount());
        assertEquals(1, refunds.selectRefundByOutTradeNo("OT-IT-1").size());
        assertNull(refunds.selectRefundByOutRequestNo("missing"));
    }
}
