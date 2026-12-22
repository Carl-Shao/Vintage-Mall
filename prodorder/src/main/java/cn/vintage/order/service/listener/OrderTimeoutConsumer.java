package cn.vintage.order.service.listener;

import cn.vintage.order.service.OrderService;
import cn.vintage.order.service.OrderTaskDispatcher.Event;
import lombok.RequiredArgsConstructor;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@RocketMQMessageListener(topic = "Order-Timeout", consumerGroup = "prodorder-timeout")
public class OrderTimeoutConsumer implements RocketMQListener<Event> {
    private final OrderService orders;
    @Override public void onMessage(Event event) { orders.timeout(event.orderSn()); }
}
