package cn.vintage.payment.service;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.payment.service.openfeign.AliPayService;
import cn.vintage.payment.service.openfeign.OrderClient;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.test.util.ReflectionTestUtils;

import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OrderSettlementTest {
    private final JdbcTemplate db = mock(JdbcTemplate.class);
    private final OrderSettlement service = new OrderSettlement(db, mock(AliPayService.class), mock(OrderClient.class));

    @SuppressWarnings("unchecked")
    private void stubPayment(long buyer, long amount, int status, LocalDateTime deadline) {
        when(db.queryForObject(anyString(), any(RowMapper.class), any())).thenAnswer(inv -> {
            var rs = mock(ResultSet.class);
            when(rs.getLong(1)).thenReturn(42L);
            when(rs.getLong(2)).thenReturn(buyer);
            when(rs.getLong(3)).thenReturn(amount);
            when(rs.getInt(4)).thenReturn(status);
            when(rs.getTimestamp(5)).thenReturn(Timestamp.valueOf(deadline));
            RowMapper<Object> mapper = inv.getArgument(1);
            return mapper.mapRow(rs, 0);
        });
    }

    @Test
    void startReturnsExistingPaymentIdWhenBuyerAndAmountMatch() {
        when(db.update(anyString(), (Object[]) any())).thenReturn(1);
        stubPayment(7L, 500L, 0, LocalDateTime.now().plusMinutes(15));
        assertEquals(42L, service.start("VM-1", 7L, 500L, LocalDateTime.now().plusMinutes(15)));
    }

    @Test
    void startRejectsMismatchedBuyerOrAmount() {
        when(db.update(anyString(), (Object[]) any())).thenReturn(1);
        stubPayment(8L, 500L, 0, LocalDateTime.now().plusMinutes(15));
        var ex = assertThrows(BusinessException.class,
                () -> service.start("VM-1", 7L, 500L, LocalDateTime.now().plusMinutes(15)));
        assertEquals(ReturnNo.FIELD_NOTVALID, ex.getErrno());
    }

    @Test
    void refundRejectsNonPositiveOrMismatchedAmount() {
        stubPayment(7L, 500L, 1, LocalDateTime.now().plusMinutes(15));
        assertEquals(ReturnNo.STATENOTALLOW, assertThrows(BusinessException.class,
                () -> service.refund("VM-1", 0L)).getErrno());
        assertEquals(ReturnNo.STATENOTALLOW, assertThrows(BusinessException.class,
                () -> service.refund("VM-1", 499L)).getErrno());
    }
}
