package cn.vintage.payment.service;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.InternalReturnObject;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.payment.service.openfeign.AliPayService;
import cn.vintage.payment.service.openfeign.OrderClient;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.test.util.ReflectionTestUtils;

import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OrderSettlementFullTest {
    private final JdbcTemplate db = mock(JdbcTemplate.class);
    private final AliPayService alipay = mock(AliPayService.class);
    private final OrderClient orders = mock(OrderClient.class);
    private final OrderSettlement service = new OrderSettlement(db, alipay, orders);
    private final ObjectMapper json = new ObjectMapper();

    {
        ReflectionTestUtils.setField(service, "channelId", 1L);
    }

    private void stubPayment(long id, long buyer, long amount, int status, LocalDateTime deadline) {
        when(db.queryForObject(anyString(), any(RowMapper.class), any())).thenAnswer(inv -> {
            var rs = mock(ResultSet.class);
            when(rs.getLong(1)).thenReturn(id);
            when(rs.getLong(2)).thenReturn(buyer);
            when(rs.getLong(3)).thenReturn(amount);
            when(rs.getInt(4)).thenReturn(status);
            when(rs.getTimestamp(5)).thenReturn(Timestamp.valueOf(deadline));
            RowMapper<Object> mapper = inv.getArgument(1);
            return mapper.mapRow(rs, 0);
        });
    }

    private ObjectNode node(String jsonText) throws Exception {
        return (ObjectNode) json.readTree(jsonText);
    }

    private void gatewayReturns(ObjectNode data) {
        when(alipay.orderGateway(anyString(), anyString())).thenReturn(new InternalReturnObject<>(data));
    }

    @Test
    void startReturnsInsertedIdAndRejectsAmountChange() {
        when(db.update(anyString(), (Object[]) any())).thenReturn(1);
        stubPayment(42L, 7L, 500L, 0, LocalDateTime.now().plusMinutes(15));
        assertEquals(42L, service.start("VM-1", 7L, 500L, LocalDateTime.now().plusMinutes(15)));

        stubPayment(43L, 7L, 499L, 0, LocalDateTime.now().plusMinutes(15));
        assertEquals(ReturnNo.FIELD_NOTVALID, assertThrows(BusinessException.class,
                () -> service.start("VM-1", 7L, 500L, LocalDateTime.now().plusMinutes(15))).getErrno());
    }

    @Test
    void reconcileSkipsLockedRowsAndSyncsOthers() {
        when(db.queryForList(anyString(), eq(String.class))).thenReturn(List.of("VM-1"));
        when(db.update(anyString(), (Object[]) any())).thenReturn(0, 0);
        service.reconcile();
        verify(alipay, never()).orderGateway(anyString(), anyString());

        reset(db);
        when(db.queryForList(anyString(), eq(String.class))).thenReturn(List.of("VM-1"));
        when(db.update(anyString(), (Object[]) any())).thenReturn(1);
        stubPayment(42L, 7L, 500L, 1, LocalDateTime.now().plusMinutes(15));
        when(orders.paid(eq("VM-1"), eq(42L), eq(500L))).thenReturn(new InternalReturnObject<>());

        service.reconcile();

        verify(db).update(contains("order_sync_at=null"), eq("VM-1"));
    }

    @Test
    void reconcileSwallowsSyncFailures() {
        when(db.queryForList(anyString(), eq(String.class))).thenReturn(List.of("VM-1"));
        when(db.update(anyString(), (Object[]) any())).thenReturn(1);
        stubPayment(42L, 7L, 500L, 0, LocalDateTime.now().plusMinutes(15));
        when(alipay.orderGateway(anyString(), anyString())).thenReturn(new InternalReturnObject<>(null));
        assertDoesNotThrow(service::reconcile);
    }

    @Test
    void syncCreatesOrderGatewayCallWhenTradeNotExistAndNotExpired() throws Exception {
        when(db.update(anyString(), (Object[]) any())).thenReturn(1);
        stubPayment(42L, 7L, 500L, 0, LocalDateTime.now().plusMinutes(15));
        // gateway() returns response.getData(); first query returns TRADE_NOT_EXIST, then app.pay returns any node
        when(alipay.orderGateway(eq("alipay.trade.query"), anyString()))
                .thenReturn(new InternalReturnObject<>(node("{\"sub_code\":\"ACQ.TRADE_NOT_EXIST\"}")));
        when(alipay.orderGateway(eq("alipay.trade.app.pay"), anyString()))
                .thenReturn(new InternalReturnObject<>(node("{}")));
        var method = OrderSettlement.class.getDeclaredMethod("sync", String.class);
        method.setAccessible(true);
        method.invoke(service, "VM-1");

        verify(alipay).orderGateway(eq("alipay.trade.app.pay"), anyString());
        verify(db, never()).update(argThat((String s) -> s.contains("status=1")), eq("VM-1"));
    }

    @Test
    void syncClosesLocalExpiredTradeNotExist() throws Exception {
        when(db.update(anyString(), (Object[]) any())).thenReturn(1);
        stubPayment(42L, 7L, 500L, 0, LocalDateTime.now().minusMinutes(1));
        when(alipay.orderGateway(eq("alipay.trade.query"), anyString()))
                .thenReturn(new InternalReturnObject<>(node("{\"sub_code\":\"ACQ.TRADE_NOT_EXIST\"}")));
        var method = OrderSettlement.class.getDeclaredMethod("sync", String.class);
        method.setAccessible(true);
        method.invoke(service, "VM-1");

        verify(db).update(contains("status=5"), eq("VM-1"));
    }

    @Test
    void syncClosesLocalWhenTradeClosed() throws Exception {
        when(db.update(anyString(), (Object[]) any())).thenReturn(1);
        stubPayment(42L, 7L, 500L, 0, LocalDateTime.now().plusMinutes(15));
        when(alipay.orderGateway(eq("alipay.trade.query"), anyString()))
                .thenReturn(new InternalReturnObject<>(node("{\"trade_status\":\"TRADE_CLOSED\"}")));
        var method = OrderSettlement.class.getDeclaredMethod("sync", String.class);
        method.setAccessible(true);
        method.invoke(service, "VM-1");

        verify(db).update(contains("status=5"), eq("VM-1"));
    }

    @Test
    void syncClosesChannelOrderWhenWaitBuyerPayAndExpired() throws Exception {
        when(db.update(anyString(), (Object[]) any())).thenReturn(1);
        stubPayment(42L, 7L, 500L, 0, LocalDateTime.now().minusMinutes(1));
        when(alipay.orderGateway(eq("alipay.trade.query"), anyString()))
                .thenReturn(new InternalReturnObject<>(node("{\"trade_status\":\"WAIT_BUYER_PAY\"}")));
        when(alipay.orderGateway(eq("alipay.trade.close"), anyString()))
                .thenReturn(new InternalReturnObject<>(node("{}")));
        var method = OrderSettlement.class.getDeclaredMethod("sync", String.class);
        method.setAccessible(true);
        method.invoke(service, "VM-1");

        verify(alipay).orderGateway(eq("alipay.trade.close"), anyString());
        verify(db, never()).update(argThat((String s) -> s.contains("status=1")), eq("VM-1"));
    }

    @Test
    void syncIgnoresPendingNonExpiredOrder() throws Exception {
        stubPayment(42L, 7L, 500L, 0, LocalDateTime.now().plusMinutes(15));
        when(alipay.orderGateway(eq("alipay.trade.query"), anyString()))
                .thenReturn(new InternalReturnObject<>(node("{\"trade_status\":\"WAIT_BUYER_PAY\"}")));
        var method = OrderSettlement.class.getDeclaredMethod("sync", String.class);
        method.setAccessible(true);
        method.invoke(service, "VM-1");

        verify(db, never()).update(anyString(), (Object[]) any());
        verifyNoInteractions(orders);
    }

    @Test
    void syncMarksPaidAndNotifiesOrder() throws Exception {
        when(db.update(anyString(), (Object[]) any())).thenReturn(1);
        stubPayment(42L, 7L, 500L, 0, LocalDateTime.now().plusMinutes(15));
        when(alipay.orderGateway(eq("alipay.trade.query"), anyString()))
                .thenReturn(new InternalReturnObject<>(node("{\"trade_status\":\"TRADE_SUCCESS\",\"out_trade_no\":\"VM-1\",\"total_amount\":500}")));
        when(orders.paid("VM-1", 42L, 500L)).thenReturn(new InternalReturnObject<>());
        var method = OrderSettlement.class.getDeclaredMethod("sync", String.class);
        method.setAccessible(true);
        method.invoke(service, "VM-1");

        verify(db).update(contains("status=1,success_time=now()"), eq("VM-1"));
        verify(orders).paid("VM-1", 42L, 500L);
        verify(db).update(contains("order_sync_at=null"), eq("VM-1"));
    }

    @Test
    void syncRejectsMismatchedAmount() throws Exception {
        stubPayment(42L, 7L, 500L, 0, LocalDateTime.now().plusMinutes(15));
        when(alipay.orderGateway(eq("alipay.trade.query"), anyString()))
                .thenReturn(new InternalReturnObject<>(node("{\"trade_status\":\"TRADE_FINISHED\",\"out_trade_no\":\"VM-1\",\"total_amount\":501}")));
        var method = OrderSettlement.class.getDeclaredMethod("sync", String.class);
        method.setAccessible(true);
        var ex = assertThrows(java.lang.reflect.InvocationTargetException.class, () -> method.invoke(service, "VM-1"));
        assertInstanceOf(IllegalStateException.class, ex.getCause());
    }

    @Test
    void syncPaidOrderResyncsOrderNotification() throws Exception {
        when(db.update(anyString(), (Object[]) any())).thenReturn(1);
        stubPayment(42L, 7L, 500L, 1, LocalDateTime.now().plusMinutes(15));
        when(orders.paid("VM-1", 42L, 500L)).thenReturn(new InternalReturnObject<>());
        var method = OrderSettlement.class.getDeclaredMethod("sync", String.class);
        method.setAccessible(true);
        method.invoke(service, "VM-1");

        verifyNoInteractions(alipay);
        verify(orders).paid("VM-1", 42L, 500L);
        verify(db).update(contains("order_sync_at=null"), eq("VM-1"));
    }

    @Test
    void gatewayNullResponseIsInternalError() throws Exception {
        stubPayment(42L, 7L, 500L, 0, LocalDateTime.now().plusMinutes(15));
        when(alipay.orderGateway(anyString(), anyString())).thenReturn(null);
        var method = OrderSettlement.class.getDeclaredMethod("sync", String.class);
        method.setAccessible(true);
        var ex = assertThrows(java.lang.reflect.InvocationTargetException.class, () -> method.invoke(service, "VM-1"));
        assertInstanceOf(IllegalStateException.class, ex.getCause());
    }

    @Test
    @SuppressWarnings("unchecked")
    void refundIssuesRefundWhenChannelHasNoRefundAndVerifiesSuccess() throws Exception {
        when(db.update(anyString(), (Object[]) any())).thenReturn(1);
        stubPayment(42L, 7L, 500L, 1, LocalDateTime.now().plusMinutes(15));
        when(alipay.orderGateway(eq("alipay.trade.fastpay.refund.query"), anyString()))
                .thenReturn(new InternalReturnObject<>(node("{\"sub_code\":\"ACQ.TRADE_NOT_EXIST\"}")),
                        new InternalReturnObject<>(node("{\"refund_status\":\"REFUND_SUCCESS\",\"refund_amount\":500}")));
        when(alipay.orderGateway(eq("alipay.trade.refund"), anyString()))
                .thenReturn(new InternalReturnObject<>(node("{}")));

        service.refund("VM-1", 500L);

        var order = ArgumentCaptor.forClass(String.class);
        verify(alipay, times(3)).orderGateway(order.capture(), anyString());
        assertEquals(List.of("alipay.trade.fastpay.refund.query", "alipay.trade.refund", "alipay.trade.fastpay.refund.query"), order.getAllValues());
        verify(db).update(contains("update payment_refund_trans set status=1,success_time=coalesce(success_time,now())"), eq("R-VM-1"));
        verify(db).update(startsWith("insert into payment_refund_trans"), any(Object[].class));
    }

    @Test
    void refundRejectsInvalidRequests() {
        stubPayment(42L, 7L, 500L, 1, LocalDateTime.now().plusMinutes(15));
        assertEquals(ReturnNo.STATENOTALLOW, assertThrows(BusinessException.class,
                () -> service.refund("VM-1", 0L)).getErrno());
        assertEquals(ReturnNo.STATENOTALLOW, assertThrows(BusinessException.class,
                () -> service.refund("VM-1", 499L)).getErrno());

        stubPayment(42L, 7L, 500L, 0, LocalDateTime.now().plusMinutes(15));
        assertEquals(ReturnNo.STATENOTALLOW, assertThrows(BusinessException.class,
                () -> service.refund("VM-1", 500L)).getErrno());
        verify(db, never()).update(startsWith("insert into payment_refund_trans"), any(Object[].class));
    }

    @Test
    void refundFailsWhenChannelRefundNotSuccessfulOrAmountMismatch() throws Exception {
        when(db.update(anyString(), (Object[]) any())).thenReturn(1);
        stubPayment(42L, 7L, 500L, 1, LocalDateTime.now().plusMinutes(15));
        when(alipay.orderGateway(eq("alipay.trade.fastpay.refund.query"), anyString()))
                .thenReturn(new InternalReturnObject<>(node("{\"refund_status\":\"REFUND_SUCCESS\",\"refund_amount\":400}")));

        var ex = assertThrows(BusinessException.class, () -> service.refund("VM-1", 500L));
        assertEquals(ReturnNo.STATENOTALLOW, ex.getErrno());
        assertEquals("退款尚未成功", ex.getMessage());
    }

    @Test
    void refundUsesExistingChannelRefundWithoutCallingRefundApi() throws Exception {
        when(db.update(anyString(), (Object[]) any())).thenReturn(1);
        stubPayment(42L, 7L, 500L, 1, LocalDateTime.now().plusMinutes(15));
        when(alipay.orderGateway(eq("alipay.trade.fastpay.refund.query"), anyString()))
                .thenReturn(new InternalReturnObject<>(node("{\"refund_status\":\"REFUND_SUCCESS\",\"refund_amount\":500}")));

        service.refund("VM-1", 500L);

        verify(alipay, never()).orderGateway(eq("alipay.trade.refund"), anyString());
        verify(db).update(contains("update payment_refund_trans set status=1"), eq("R-VM-1"));
    }

    @Test
    void refundPayloadCarriesRequestParameters() throws Exception {
        when(db.update(anyString(), (Object[]) any())).thenReturn(1);
        stubPayment(42L, 7L, 500L, 1, LocalDateTime.now().plusMinutes(15));
        when(alipay.orderGateway(eq("alipay.trade.fastpay.refund.query"), anyString()))
                .thenReturn(new InternalReturnObject<>(node("{\"refund_status\":\"REFUND_SUCCESS\",\"refund_amount\":500}")));
        service.refund("VM-1", 500L);

        var content = ArgumentCaptor.forClass(String.class);
        verify(alipay).orderGateway(eq("alipay.trade.fastpay.refund.query"), content.capture());
        var parsed = json.readTree(content.getValue());
        assertEquals("VM-1", parsed.get("out_trade_no").asText());
        assertEquals("R-VM-1", parsed.get("out_request_no").asText());
    }

    @Test
    void syncCreateOrderPayloadUsesAmount() throws Exception {
        stubPayment(42L, 7L, 500L, 0, LocalDateTime.now().plusMinutes(15));
        when(alipay.orderGateway(eq("alipay.trade.query"), anyString()))
                .thenReturn(new InternalReturnObject<>(node("{\"sub_code\":\"ACQ.TRADE_NOT_EXIST\"}")));
        when(alipay.orderGateway(eq("alipay.trade.app.pay"), anyString()))
                .thenReturn(new InternalReturnObject<>(node("{}")));
        var method = OrderSettlement.class.getDeclaredMethod("sync", String.class);
        method.setAccessible(true);
        method.invoke(service, "VM-1");

        var captor = ArgumentCaptor.forClass(String.class);
        verify(alipay).orderGateway(eq("alipay.trade.app.pay"), captor.capture());
        var parsed = json.readTree(captor.getValue());
        assertEquals("VM-1", parsed.get("out_trade_no").asText());
        assertEquals(500L, parsed.get("total_amount").asLong());
    }
}
