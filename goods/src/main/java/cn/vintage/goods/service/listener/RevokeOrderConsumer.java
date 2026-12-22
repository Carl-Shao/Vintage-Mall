package cn.vintage.goods.service.listener;

import cn.vintage.goods.service.OrderStockService;
import lombok.RequiredArgsConstructor;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@RocketMQMessageListener(topic = "Revoke-Order", consumerGroup = "goods-revoke-order")
public class RevokeOrderConsumer implements RocketMQListener<OrderEvent> {
    private final OrderStockService stock;

    @Override public void onMessage(OrderEvent message) {
        stock.apply(message, true);
    }
}
