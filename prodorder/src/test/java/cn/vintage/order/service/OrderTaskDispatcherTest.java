package cn.vintage.order.service;

import cn.vintage.order.dao.OrderDao;
import cn.vintage.order.dao.openfeign.GoodsDao;
import cn.vintage.order.dao.openfeign.PaymentDao;
import cn.vintage.order.mapper.jpa.OrderTaskMapper;
import cn.vintage.order.mapper.po.OrderTask;
import org.apache.rocketmq.client.producer.SendResult;
import org.apache.rocketmq.client.producer.SendStatus;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OrderTaskDispatcherTest {
    private final OrderTaskMapper tasks = mock(OrderTaskMapper.class);
    private final RocketMQTemplate mq = mock(RocketMQTemplate.class);
    private final TransactionTemplate tx = mock(TransactionTemplate.class);
    private final OrderTaskDispatcher dispatcher;

    {
        doAnswer(inv -> {
            Consumer<TransactionStatus> consumer = inv.getArgument(0);
            consumer.accept(mock(TransactionStatus.class));
            return null;
        }).when(tx).executeWithoutResult(any());
        dispatcher = new OrderTaskDispatcher(tasks, mock(OrderDao.class), mock(GoodsDao.class),
                mock(PaymentDao.class), mq, tx);
    }

    private SendResult ack() {
        var result = mock(SendResult.class);
        when(result.getSendStatus()).thenReturn(SendStatus.SEND_OK);
        return result;
    }

    @Test
    void dueGuardTaskIsSentAndDeleted() {
        var task = new OrderTask(OrderTask.Kind.GUARD, "VM-1", 9L,
                Instant.now().minusSeconds(5), Instant.now().plusSeconds(900));
        when(tasks.due(any(Instant.class), any(Pageable.class))).thenReturn(List.of(task.getTaskKey()));
        when(tasks.lock(task.getTaskKey())).thenReturn(Optional.of(task));
        var ackResult = ack();
        when(mq.syncSend(anyString(), any(OrderTaskDispatcher.Event.class))).thenReturn(ackResult);

        dispatcher.dispatch();

        verify(mq).syncSend(eq("Revoke-Order"), any(OrderTaskDispatcher.Event.class));
        verify(tasks).delete(task);
    }

    @Test
    void sendFailureRetriesLaterInsteadOfDeleting() {
        var task = new OrderTask(OrderTask.Kind.REVOKE, "VM-2", 9L,
                Instant.now().minusSeconds(5), Instant.now().plusSeconds(900));
        when(tasks.due(any(Instant.class), any(Pageable.class))).thenReturn(List.of(task.getTaskKey()));
        when(tasks.lock(task.getTaskKey())).thenReturn(Optional.of(task));
        when(mq.syncSend(anyString(), any(OrderTaskDispatcher.Event.class))).thenThrow(new RuntimeException("mq down"));
        var before = task.getDueAt();

        dispatcher.dispatch();

        verify(tasks, never()).delete(any(OrderTask.class));
        assertTrue(task.getDueAt().isAfter(before));
    }

    @Test
    void futureTimeoutTaskUsesDeliverTime() {
        var task = new OrderTask(OrderTask.Kind.TIMEOUT, "VM-3", 9L,
                Instant.now().minusSeconds(5), Instant.now().plusSeconds(900));
        when(tasks.due(any(Instant.class), any(Pageable.class))).thenReturn(List.of(task.getTaskKey()));
        when(tasks.lock(task.getTaskKey())).thenReturn(Optional.of(task));
        var ackResult = ack();
        when(mq.syncSendDeliverTimeMills(eq("Order-Timeout"), any(OrderTaskDispatcher.Event.class), anyLong())).thenReturn(ackResult);

        dispatcher.dispatch();

        verify(mq).syncSendDeliverTimeMills(eq("Order-Timeout"), any(OrderTaskDispatcher.Event.class), anyLong());
        verify(tasks).delete(task);
    }
}
