package cn.vintage.alipay.service;

import cn.vintage.alipay.dao.PaymentDao;
import cn.vintage.alipay.dao.RefundDao;
import cn.vintage.alipay.mapper.AlipayPaymentPoMapper;
import cn.vintage.alipay.mapper.RoyaltyRelationMapper;
import cn.vintage.alipay.mapper.RoyaltySettleMapper;
import cn.vintage.alipay.model.bo.Payment;
import cn.vintage.alipay.model.bo.Refund;
import cn.vintage.alipay.model.po.AlipayPaymentPo;
import cn.vintage.alipay.model.po.AlipayRefundPo;
import cn.vintage.alipay.model.vo.RoyaltyRelationVo;
import cn.vintage.alipay.model.vo.RoyaltySettleVo;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AlipayServiceMoreTest {
    private PaymentDao paymentDao;
    private RefundDao refundDao;
    private RoyaltyRelationMapper relations;
    private AlipayPaymentPoMapper paymentMapper;
    private RoyaltySettleMapper settles;
    private RocketMQTemplate mq;
    private AlipayService service;

    @BeforeEach
    void setup() {
        paymentDao = mock(PaymentDao.class);
        refundDao = mock(RefundDao.class);
        relations = mock(RoyaltyRelationMapper.class);
        paymentMapper = mock(AlipayPaymentPoMapper.class);
        settles = mock(RoyaltySettleMapper.class);
        mq = mock(RocketMQTemplate.class);
        service = new AlipayService();
        ReflectionTestUtils.setField(service, "paymentDao", paymentDao);
        ReflectionTestUtils.setField(service, "refundDao", refundDao);
        ReflectionTestUtils.setField(service, "relationMapper", relations);
        ReflectionTestUtils.setField(service, "paymentMapper", paymentMapper);
        ReflectionTestUtils.setField(service, "settleMapper", settles);
        ReflectionTestUtils.setField(service, "rocketMQTemplate", mq);
        ReflectionTestUtils.setField(service, "bill_download_url", "https://bill.example");
    }

    private Payment payment(Payment.TradeStatus status, String amount, String paid) {
        var p = new Payment();
        p.setId(1L);
        p.setOutTradeNo("OT1");
        p.setTradeStatus(status);
        p.setTotalAmount(new BigDecimal(amount));
        p.setBuyerPayAmount(new BigDecimal(paid));
        p.setSendPayDate(LocalDateTime.now());
        return p;
    }

    private AlipayRefundPo refundPo(String amount) {
        var po = new AlipayRefundPo();
        po.setRefundAmount(new BigDecimal(amount));
        return po;
    }

    @Test
    void payQueryMissingTradeReturnsNotExist() {
        when(paymentDao.selectPaymentByOutTradeNo("OT1")).thenReturn(null);
        var ret = service.payQuery("{\"out_trade_no\":\"OT1\"}");
        assertEquals("40004", ret.getCode());
        assertEquals("ACQ.TRADE_NOT_EXIST", ret.getSubCode());
    }

    @Test
    void closeMissingAndInvalidStateAreRejected() {
        when(paymentDao.selectPaymentByOutTradeNo("OT1")).thenReturn(null);
        assertEquals("ACQ.TRADE_NOT_EXIST", service.close("{\"out_trade_no\":\"OT1\"}").getSubCode());

        when(paymentDao.selectPaymentByOutTradeNo("OT1")).thenReturn(payment(Payment.TradeStatus.TRADE_SUCCESS, "100", "100"));
        var ret = service.close("{\"out_trade_no\":\"OT1\"}");
        assertEquals("40004", ret.getCode());
        assertEquals("ACQ.REASON_TRADE_STATUS_INVALID", ret.getSubCode());
        verify(paymentDao, never()).updatePayment(any());
    }

    @Test
    void refundRejectsMissingPaymentOverLimitAndNonSuccessTrade() {
        when(paymentDao.selectPaymentByOutTradeNo("OT1")).thenReturn(null);
        assertEquals("ACQ.TRADE_NOT_EXIST", service.refund(
                "{\"out_trade_no\":\"OT1\",\"out_request_no\":\"RF1\",\"refund_amount\":10}").getSubCode());

        // refundAmount on RefundVo is Long; service sets BigDecimal.valueOf(...)
        when(paymentDao.selectPaymentByOutTradeNo("OT1")).thenReturn(payment(Payment.TradeStatus.TRADE_SUCCESS, "100", "50"));
        when(refundDao.selectRefundByOutTradeNo("OT1")).thenReturn(List.of(refundPo("40")));
        var over = service.refund("{\"out_trade_no\":\"OT1\",\"out_request_no\":\"RF1\",\"refund_amount\":20}");
        assertEquals("ACQ.REFUND_AMT_NOT_EQUAL_TOTAL", over.getSubCode());
        verify(refundDao, never()).insertRefund(any());

        when(paymentDao.selectPaymentByOutTradeNo("OT1")).thenReturn(payment(Payment.TradeStatus.WAIT_BUYER_PAY, "100", "100"));
        when(refundDao.selectRefundByOutTradeNo("OT1")).thenReturn(List.of());
        var notAllowed = service.refund("{\"out_trade_no\":\"OT1\",\"out_request_no\":\"RF1\",\"refund_amount\":20}");
        assertEquals("ACQ.TRADE_NOT_ALLOW_REFUND", notAllowed.getSubCode());
    }

    @Test
    void refundSuccessCoversRandomCallbackBranches() {
        var stored = payment(Payment.TradeStatus.TRADE_SUCCESS, "100", "100");
        when(paymentDao.selectPaymentByOutTradeNo("OT1")).thenReturn(stored);
        when(refundDao.selectRefundByOutTradeNo("OT1")).thenReturn(List.of(refundPo("10")));

        for (int i = 0; i < 80; i++) {
            var ret = service.refund("{\"out_trade_no\":\"OT1\",\"out_request_no\":\"RF" + i + "\",\"refund_amount\":20}");
            assertEquals("10000", ret.getCode());
            assertEquals(new BigDecimal("30"), ret.getRefundFee());
        }
        verify(refundDao, atLeastOnce()).insertRefund(any());
        verify(mq, atLeastOnce()).sendOneWay(eq("alipay-notify-topic"), any());
    }

    @Test
    void payRandomBranchesCoverNotifyAndFailPaths() {
        when(paymentDao.selectPaymentByOutTradeNo(anyString())).thenReturn(null);
        boolean sent = false;
        for (int i = 0; i < 80; i++) {
            var ret = service.pay("{\"out_trade_no\":\"VM-" + i + "\",\"total_amount\":100}");
            assertEquals("10000", ret.getCode());
        }
        verify(paymentDao, atLeastOnce()).insertPayment(any());
        verify(mq, atLeastOnce()).sendOneWay(eq("alipay-notify-topic"), any());
        var captor = ArgumentCaptor.forClass(Payment.class);
        verify(paymentDao, atLeast(10)).insertPayment(captor.capture());
        assertTrue(captor.getAllValues().stream().anyMatch(p -> Payment.TradeStatus.TRADE_SUCCESS.equals(p.getTradeStatus())));
        assertTrue(captor.getAllValues().stream().anyMatch(p -> Payment.TradeStatus.WAIT_BUYER_PAY.equals(p.getTradeStatus())));
        assertTrue(captor.getAllValues().stream().filter(p -> Payment.TradeStatus.TRADE_SUCCESS.equals(p.getTradeStatus()))
                .allMatch(p -> p.getBuyerPayAmount().compareTo(p.getTotalAmount()) == 0));
    }

    @Test
    void refundQueryMissingAndFound() {
        when(refundDao.selectRefundByOutRequestNo("RF1")).thenReturn(null);
        assertEquals("ACQ.TRADE_NOT_EXIST", service.refundQuery("{\"out_request_no\":\"RF1\"}").getSubCode());

        var refund = new Refund();
        refund.setOutTradeNo("OT1");
        refund.setOutRequestNo("RF1");
        refund.setRefundAmount(new BigDecimal("25"));
        refund.setGmtRefundPay(LocalDateTime.now());
        when(refundDao.selectRefundByOutRequestNo("RF1")).thenReturn(refund);
        var ret = service.refundQuery("{\"out_request_no\":\"RF1\",\"out_trade_no\":\"OT1\"}");
        assertEquals("10000", ret.getCode());
        assertEquals(Long.valueOf(25L), ret.getRefundAmount());
        assertEquals("REFUND_SUCCESS", ret.getRefundStatus());

        refund.setGmtRefundPay(null);
        assertEquals("REFUND_FAILED", service.refundQuery("{\"out_request_no\":\"RF1\"}").getRefundStatus());
    }

    @Test
    void downloadUrlQueryReturnsConfiguredUrl() {
        var ret = service.downloadUrlQuery();
        assertEquals("https://bill.example", ret.getBillDownloadUrl());
        assertEquals("10000", ret.getCode());
    }

    @Test
    void royaltyRelationBindAndEmptyList() {
        var empty = service.royaltyRelationBind("app", "{\"out_request_no\":\"R1\",\"receiver_list\":[]}");
        assertEquals("ACQ.RECEIVER_LIST_EMPTY", empty.getSubCode());
        verifyNoInteractions(relations);

        var ok = service.royaltyRelationBind("app",
                "{\"out_request_no\":\"R1\",\"receiver_list\":[{\"type\":\"userId\",\"account\":\"a1\"}]}");
        assertEquals("10000", ok.getCode());
        var captor = ArgumentCaptor.forClass(RoyaltyRelationVo.class);
        verify(relations).bindRoyaltyRelation(captor.capture());
        assertEquals("R1", captor.getValue().getOutRequestNo());
        assertEquals("app", captor.getValue().getAppId());
        assertEquals("a1", captor.getValue().getAccount());
    }

    @Test
    void royaltyRelationUnbindAndEmptyList() {
        var empty = service.royaltyRelationUnBind("app", "{\"out_request_no\":\"R1\",\"receiver_list\":[]}");
        assertEquals("ACQ.RECEIVER_LIST_EMPTY", empty.getSubCode());

        var ok = service.royaltyRelationUnBind("app",
                "{\"out_request_no\":\"R1\",\"receiver_list\":[{\"type\":\"userId\",\"account\":\"a1\"}]}");
        assertEquals("10000", ok.getCode());
        verify(relations).unbindRoyaltyRelation("app", "userId", "a1");
    }

    @Test
    void royaltyRelationQueryComputesPagination() {
        when(relations.coutRoyaltyRelation("app")).thenReturn(5);
        when(relations.queryRoyaltyRelationQuery("app", 2, 3)).thenReturn(List.of(new RoyaltyRelationVo()));
        var ret = service.royaltyRelationQuery("app", "{\"page_num\":2,\"page_size\":3}");
        assertEquals("10000", ret.getCode());
        assertEquals(2, ret.getTotal_page_num());
        assertEquals(5, ret.getTotal_record_num());
        assertEquals(2, ret.getCurrent_page_num());
        assertEquals(3, ret.getCurrent_page_size());

        when(relations.coutRoyaltyRelation("app")).thenReturn(6);
        when(relations.queryRoyaltyRelationQuery("app", 0, 3)).thenReturn(List.of());
        var exact = service.royaltyRelationQuery("app", "{\"page_num\":1,\"page_size\":3}");
        assertEquals(2, exact.getTotal_page_num());
    }

    @Test
    void settleOrderValidatesTradeReceiverAndMaxAmount() {
        when(paymentMapper.queryPaymentByTradeNo("T1")).thenReturn(null);
        assertEquals("ACQ.TRADE_NOT_EXIST", service.settleOrder("app",
                "{\"trade_no\":\"T1\",\"royalty_parameters\":[]}").getSubCode());

        var po = new AlipayPaymentPo();
        po.setTotalAmount(1000L);
        when(paymentMapper.queryPaymentByTradeNo("T1")).thenReturn(po);
        when(relations.existRelation("app", "userId", "u1")).thenReturn(null);
        var invalid = service.settleOrder("app",
                "{\"trade_no\":\"T1\",\"out_request_no\":\"S1\",\"royalty_parameters\":[{\"amount\":10,\"trans_out\":\"u1\",\"trans_out_type\":\"userId\"}]}");
        assertEquals("ACQ.ROYALTY_RECEIVER_INVALID", invalid.getSubCode());

        when(relations.existRelation("app", "userId", "u1")).thenReturn(new RoyaltyRelationVo());
        var tooMuch = service.settleOrder("app",
                "{\"trade_no\":\"T1\",\"out_request_no\":\"S1\",\"royalty_parameters\":[{\"amount\":300,\"trans_out\":\"u1\",\"trans_out_type\":\"userId\"}]}");
        assertEquals("ACQ.ALLOC_AMOUNT_VALIDATE_ERROR", tooMuch.getSubCode());
        verify(settles, never()).saveSettle(any(), any(), any(), any());

        var ok = service.settleOrder("app",
                "{\"trade_no\":\"T1\",\"out_request_no\":\"S1\",\"royalty_parameters\":[{\"amount\":100,\"trans_out\":\"u1\",\"trans_out_type\":\"userId\"}]}");
        assertEquals("10000", ok.getCode());
        assertEquals("T1", ok.getTradeNo());
        assertNotNull(ok.getSettleNo());
        verify(settles).saveSettle(eq("S1"), eq("T1"), anyString(), anyString());
    }

    @Test
    void querySettleMissingAndFound() {
        when(settles.querySettle("S1", "T1")).thenReturn(null);
        assertEquals("ACQ.TRADE_NOT_EXIST", service.querySettle(
                "{\"out_request_no\":\"S1\",\"trade_no\":\"T1\"}").getSubCode());

        var vo = new RoyaltySettleVo();
        vo.setCapturetime("2026-12-22 10:00:00");
        vo.setRoyalty("[{\"tans_out\":\"o\",\"tans_out_type\":\"ot\",\"tans_in\":\"i\",\"tans_in_type\":\"it\",\"amount\":12.5}]");
        when(settles.querySettle("S1", "T1")).thenReturn(vo);
        var ret = service.querySettle("{\"out_request_no\":\"S1\",\"trade_no\":\"T1\",\"royalty_parameters\":[]}");
        assertEquals("10000", ret.getCode());
        assertEquals(1, ret.getRoyalty_detail_list().size());
        var detail = ret.getRoyalty_detail_list().get(0);
        assertEquals("o", detail.getTrans_out());
        assertEquals("i", detail.getTrans_in());
        assertEquals(new BigDecimal("12.5"), detail.getAmount());
        assertEquals("SUCCESS", detail.getState());
    }
}
