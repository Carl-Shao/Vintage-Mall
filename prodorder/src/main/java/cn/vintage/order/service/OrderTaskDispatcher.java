package cn.vintage.order.service;

import cn.vintage.order.dao.OrderDao;
import cn.vintage.order.dao.openfeign.*;
import cn.vintage.order.mapper.jpa.OrderTaskMapper;
import cn.vintage.order.mapper.po.OrderTask;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.producer.*;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import java.time.Instant;
import static cn.vintage.order.dao.openfeign.Reply.check;

@Component
@Slf4j
@RequiredArgsConstructor
public class OrderTaskDispatcher {
    private final OrderTaskMapper tasks;
    private final OrderDao orders;
    private final GoodsDao goods;
    private final PaymentDao payments;
    private final RocketMQTemplate mq;
    private final TransactionTemplate transaction;
    public record Event(String orderSn, Long productId) {}

    @Scheduled(fixedDelayString = "${order.dispatch-interval-ms:1000}")
    public void dispatch() {
        for (String key : tasks.due(Instant.now(), PageRequest.of(0, 100))) {
            transaction.executeWithoutResult(tx -> tasks.lock(key).ifPresent(task -> {
                if (task.getDueAt().isAfter(Instant.now())) return;
                try {
                    send(task);
                    tasks.delete(task);
                } catch (RuntimeException ex) {
                    task.retryLater();
                    log.warn("订单任务 {} 将重试", key, ex);
                }
            }));
        }
    }

    private void send(OrderTask task) {
        String sn = task.getOrderSn();
        Event event = new Event(sn, task.getProductId());
        switch (task.getKind()) {
            case TIMEOUT -> {
                SendResult result = task.getExpiresAt().isAfter(Instant.now())
                        ? mq.syncSendDeliverTimeMills("Order-Timeout", event, task.getExpiresAt().toEpochMilli())
                        : mq.syncSend("Order-Timeout", event);
                requireAck(result);
            }
            case GUARD, REVOKE -> requireAck(mq.syncSend("Revoke-Order", event));
            case SOLD -> check(goods.sold(task.getProductId(), sn));
            case REFUND -> check(payments.refund(sn, orders.get(sn, false).getTotalPrice()));
        }
    }

    private void requireAck(SendResult result) {
        if (result == null || result.getSendStatus() != SendStatus.SEND_OK) throw new IllegalStateException("MQ 未确认接收");
    }
}
