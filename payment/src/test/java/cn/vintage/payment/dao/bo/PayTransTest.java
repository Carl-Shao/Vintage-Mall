package cn.vintage.payment.dao.bo;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.ReturnNo;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.*;

class PayTransTest {

    private Channel channel() {
        var c = new Channel();
        c.setId(1L);
        return c;
    }

    private PayTrans payTrans(Byte status, Long amount) {
        var p = new PayTrans(LocalDateTime.now(), LocalDateTime.now().plusMinutes(30), 7L, amount, channel());
        p.setStatus(status);
        p.setRefundTransList(new ArrayList<>());
        return p;
    }

    @Test
    void allowStatusFollowsTransitionTable() {
        var p = new PayTrans();
        p.setStatus(PayTrans.NEW);
        assertTrue(p.allowStatus(PayTrans.CANCEL));
        assertTrue(p.allowStatus(PayTrans.FAIL));
        assertTrue(p.allowStatus(PayTrans.SUCCESS));
        assertFalse(p.allowStatus(PayTrans.WRONG));
        assertFalse(p.allowStatus(PayTrans.NEW));

        p.setStatus(PayTrans.SUCCESS);
        assertTrue(p.allowStatus(PayTrans.CHECKED));
        assertFalse(p.allowStatus(PayTrans.CANCEL));

        p.setStatus(PayTrans.CANCEL);
        assertFalse(p.allowStatus(PayTrans.SUCCESS));
        assertFalse(p.allowStatus(PayTrans.FAIL));
        assertFalse(p.allowStatus(null));
    }

    @Test
    void constructorGeneratesUniqueOutNo() {
        var a = payTrans(PayTrans.NEW, 100L);
        var b = payTrans(PayTrans.NEW, 100L);
        assertNotNull(a.getOutNo());
        assertNotNull(b.getOutNo());
        assertNotEquals(a.getOutNo(), b.getOutNo());
    }

    @Test
    void refundAmountAggregatesMultipleRefundsAndSkipsCancelled() {
        var refunds = new java.util.ArrayList<RefundTrans>();
        var a = new RefundTrans();
        a.setStatus(RefundTrans.NEW);
        a.setAmount(30L);
        var b = new RefundTrans();
        b.setStatus(RefundTrans.FAIL);
        b.setAmount(20L);
        var c = new RefundTrans();
        c.setStatus(RefundTrans.SUCCESS);
        c.setAmount(10L);
        var cancelled = new RefundTrans();
        cancelled.setStatus(RefundTrans.CANCEL);
        cancelled.setAmount(100L);
        refunds.add(a);
        refunds.add(b);
        refunds.add(c);
        refunds.add(cancelled);
        var p = payTrans(PayTrans.SUCCESS, 200L);
        p.setRefundTransList(refunds);

        // 退款列表包含 FAIL/SUCCESS/NEW 时均累计，CANCEL 不计入
        assertEquals(Long.valueOf(60L), p.getRefundAmount());
    }

    @Test
    void refundTransRequiresPaidPayTransAndWithinAmount() {
        var unpaid = payTrans(PayTrans.NEW, 100L);
        unpaid.setId(5L);
        var ex = assertThrows(BusinessException.class, () -> new RefundTrans(unpaid, 10L));
        assertEquals(ReturnNo.STATENOTALLOW, ex.getErrno());

        var paid = payTrans(PayTrans.SUCCESS, 100L);
        paid.setId(5L);
        ex = assertThrows(BusinessException.class, () -> new RefundTrans(paid, 101L));
        assertEquals(ReturnNo.PAY_REFUND_MORE, ex.getErrno());

        paid.setRefundTransList(new ArrayList<>());
        var refund = new RefundTrans(paid, 50L);
        assertNotNull(refund.getOutNo());
        assertEquals(RefundTrans.NEW, refund.getStatus());
        assertEquals(Long.valueOf(5L), refund.getPayTransId());
        assertEquals(Long.valueOf(50L), refund.getAmount());
    }
}
