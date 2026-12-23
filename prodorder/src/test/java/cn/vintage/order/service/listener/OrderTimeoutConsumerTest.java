package cn.vintage.order.service.listener;

import cn.vintage.order.service.OrderService;
import cn.vintage.order.service.OrderTaskDispatcher;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.*;

class OrderTimeoutConsumerTest {

    @Test
    void onMessageDelegatesTimeoutToOrderService() {
        var orders = mock(OrderService.class);
        var consumer = new OrderTimeoutConsumer(orders);

        consumer.onMessage(new OrderTaskDispatcher.Event("VM-9", 3L));

        verify(orders).timeout("VM-9");
    }
}
