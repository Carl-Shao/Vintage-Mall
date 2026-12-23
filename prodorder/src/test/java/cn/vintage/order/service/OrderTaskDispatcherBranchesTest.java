package cn.vintage.order.service;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.InternalReturnObject;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.order.dao.OrderDao;
import cn.vintage.order.dao.bo.Order;
import cn.vintage.order.dao.openfeign.GoodsDao;
import cn.vintage.order.dao.openfeign.PaymentDao;
import cn.vintage.order.mapper.jpa.OrderTaskMapper;
import cn.vintage.order.mapper.po.OrderTask;
import org.apache.rocketmq.client.producer.SendResult;
import org.apache.rocketmq.client.producer.SendStatus;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OrderTaskDispatcherBranchesTest {
    private final OrderTaskMapper tasks = mock(OrderTaskMapper.class);
    private final OrderDao orders = mock(OrderDao.class);
    private final GoodsDao goods = mock(GoodsDao.class);
    private final PaymentDao payments = mock(PaymentDao.class);
    private final RocketMQTemplate mq = mock(RocketMQTemplate.class);
    private final TransactionTemplate tx = mock(TransactionTemplate.class);
    private final OrderTaskDispatcher dispatcher;

    {
        doAnswer(inv -> {
            Consumer<TransactionStatus> consumer = inv.getArgument(0);
            consumer.accept(mock(TransactionStatus.class));
            return null;
        }).when(tx).executeWithoutResult(any());
        dispatcher = new OrderTaskDispatcher(tasks, orders, goods, payments, mq, tx);
    }

    private SendResult ack(SendStatus status) {
        var result = mock(SendResult.class);
        when(result.getSendStatus()).thenReturn(status);
        return result;
    }

    private OrderTask schedule(OrderTask task) {
        when(tasks.due(any(Instant.class), any(Pageable.class))).thenReturn(List.of(task.getTaskKey()));
        when(tasks.lock(task.getTaskKey())).thenReturn(Optional.of(task));
        return task;
    }

    @Test
    void skipsTasksThatAreNotDueYet() {
        var task = schedule(new OrderTask(OrderTask.Kind.GUARD, "VM-future", 9L,
                Instant.now().plusSeconds(60), Instant.now().plusSeconds(900)));

        dispatcher.dispatch();

        verify(tasks, never()).delete(any(OrderTask.class));
        verifyNoInteractions(mq, goods, payments);
        assertEquals("GUARD:VM-future", task.getTaskKey());
    }

    @Test
    void expiredTimeoutTaskSendsImmediately() {
        var task = schedule(new OrderTask(OrderTask.Kind.TIMEOUT, "VM-past", 9L,
                Instant.now().minusSeconds(60), Instant.now().minusSeconds(1)));
        var sent = ack(SendStatus.SEND_OK);
        when(mq.syncSend(eq("Order-Timeout"), any(OrderTaskDispatcher.Event.class))).thenReturn(sent);

        dispatcher.dispatch();

        verify(mq).syncSend(eq("Order-Timeout"), any(OrderTaskDispatcher.Event.class));
        verify(tasks).delete(task);
    }

    @Test
    void timeoutTaskWithUnacknowledgedMessageIsRetried() {
        var task = schedule(new OrderTask(OrderTask.Kind.TIMEOUT, "VM-nack", 9L,
                Instant.now().minusSeconds(60), Instant.now().minusSeconds(1)));
        var timedOut = ack(SendStatus.FLUSH_DISK_TIMEOUT);
        when(mq.syncSend(eq("Order-Timeout"), any(OrderTaskDispatcher.Event.class)))
                .thenReturn(timedOut);
        var before = task.getDueAt();

        dispatcher.dispatch();

        verify(tasks, never()).delete(any(OrderTask.class));
        assertTrue(task.getDueAt().isAfter(before));
    }

    @Test
    void soldTaskCallsInternalGoodsEndpoint() {
        var task = schedule(new OrderTask(OrderTask.Kind.SOLD, "VM-sold", 9L,
                Instant.now().minusSeconds(5), Instant.now().plusSeconds(900)));
        when(goods.sold(9L, "VM-sold")).thenReturn(new InternalReturnObject<>());

        dispatcher.dispatch();

        verify(goods).sold(9L, "VM-sold");
        verify(tasks).delete(task);
    }

    @Test
    void soldTaskFailureIsRetried() {
        var task = schedule(new OrderTask(OrderTask.Kind.SOLD, "VM-sold-fail", 9L,
                Instant.now().minusSeconds(5), Instant.now().plusSeconds(900)));
        when(goods.sold(9L, "VM-sold-fail"))
                .thenReturn(new InternalReturnObject<>(ReturnNo.FIELD_NOTVALID.getErrNo(), "bad", null));

        dispatcher.dispatch();

        verify(tasks, never()).delete(any(OrderTask.class));
        assertTrue(task.getDueAt().isAfter(Instant.now()));
    }

    @Test
    void refundTaskUsesOrderTotalPrice() {
        var task = schedule(new OrderTask(OrderTask.Kind.REFUND, "VM-refund", 9L,
                Instant.now().minusSeconds(5), Instant.now().plusSeconds(900)));
        var order = new Order();
        order.setTotalPrice(650L);
        when(orders.get("VM-refund", false)).thenReturn(order);
        when(payments.refund("VM-refund", 650L)).thenReturn(new InternalReturnObject<>());

        dispatcher.dispatch();

        verify(payments).refund("VM-refund", 650L);
        verify(tasks).delete(task);
    }

    @Test
    void refundTaskFailureIsRetried() {
        var task = schedule(new OrderTask(OrderTask.Kind.REFUND, "VM-refund-fail", 9L,
                Instant.now().minusSeconds(5), Instant.now().plusSeconds(900)));
        var order = new Order();
        order.setTotalPrice(650L);
        when(orders.get("VM-refund-fail", false)).thenReturn(order);
        when(payments.refund("VM-refund-fail", 650L))
                .thenReturn(new InternalReturnObject<>(ReturnNo.INTERNAL_SERVER_ERR.getErrNo(), "down", null));

        dispatcher.dispatch();

        verify(tasks, never()).delete(any(OrderTask.class));
        assertTrue(task.getDueAt().isAfter(Instant.now()));
    }

    @Test
    void refundTaskPropagatesOrderLookupFailureAndRetries() {
        var task = schedule(new OrderTask(OrderTask.Kind.REFUND, "VM-refund-missing", 9L,
                Instant.now().minusSeconds(5), Instant.now().plusSeconds(900)));
        when(orders.get("VM-refund-missing", false))
                .thenThrow(new BusinessException(ReturnNo.RESOURCE_ID_NOTEXIST, "订单不存在"));

        dispatcher.dispatch();

        verify(tasks, never()).delete(any(OrderTask.class));
        assertTrue(task.getDueAt().isAfter(Instant.now()));
    }
}
