package cn.vintage.alipay.model.vo;

import cn.vintage.alipay.model.bo.Refund;
import cn.vintage.alipay.util.AlipayReturnNo;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class AlipayModelCoverageTest {

    @Test
    void royaltyRelationQueryErrorConstructorAndDefault() {
        var vo = new RoyaltyRelationQueryRetVo(AlipayReturnNo.TRADE_NOT_EXIST);
        assertEquals("40004", vo.getCode());
        assertEquals("Business Failed", vo.getMsg());
        assertEquals("ACQ.TRADE_NOT_EXIST", vo.getSubCode());
        assertEquals("交易不存在", vo.getSubMsg());

        vo.setDefault();
        assertEquals("10000", vo.getCode());
        assertEquals("Success", vo.getMsg());
        assertEquals("SUCCESS", vo.getResult_code());
        assertNotNull(new RoyaltyRelationQueryRetVo());
    }

    @Test
    void refundQueryFullConstructorAndDefault() {
        var time = LocalDateTime.of(2026, 1, 2, 3, 4, 5);
        var vo = new RefundQueryRetVo("OT1", "RF1", 100L, 50L, "REFUND_SUCCESS", time);
        assertEquals("OT1", vo.getOutTradeNo());
        assertEquals("RF1", vo.getOutRequestNo());
        assertEquals(100L, vo.getTotalAmount());
        assertEquals(50L, vo.getRefundAmount());
        assertEquals("REFUND_SUCCESS", vo.getRefundStatus());
        assertEquals(time, vo.getGmtRefundPay());
        assertEquals("2013112011001004330000121536", vo.getTradeNo());

        var error = new RefundQueryRetVo(AlipayReturnNo.TRADE_NOT_EXIST);
        assertEquals("40004", error.getCode());
        assertEquals("ACQ.TRADE_NOT_EXIST", error.getSubCode());
        error.setDefault();
        assertEquals("10000", error.getCode());
        assertEquals("Success", error.getMsg());
        assertEquals("2013112011001004330000121536", error.getTradeNo());
    }

    @Test
    void refundStatusExposesDescription() {
        assertEquals("REFUND_SUCCESS", Refund.RefundStatus.REFUND_SUCCESS.getDescription());
    }
}
