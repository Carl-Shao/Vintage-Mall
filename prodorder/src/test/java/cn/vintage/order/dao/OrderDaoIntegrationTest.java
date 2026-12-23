package cn.vintage.order.dao;

import cn.vintage.core.model.dto.UserDto;
import cn.vintage.order.OrderTestApplication;
import cn.vintage.order.controller.vo.OrderVo;
import cn.vintage.order.dao.bo.Order;
import cn.vintage.order.dao.openfeign.dto.AddressDto;
import cn.vintage.order.dao.openfeign.dto.ProductDto;
import cn.vintage.order.mapper.jpa.OrderTaskMapper;
import cn.vintage.order.mapper.po.OrderTask;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(classes = OrderTestApplication.class)
@ActiveProfiles("test")
@Transactional
class OrderDaoIntegrationTest {

    @Autowired
    private OrderDao orders;

    @Autowired
    private OrderTaskMapper tasks;

    @MockBean
    private RocketMQTemplate mq;

    private final UserDto buyer = new UserDto(1L, "buyer", 0);

    private Order newOrder(String sn) {
        var product = new ProductDto(9L, 2L, "教材", 500L, "image", 2, 2, 3, 150L);
        var address = new AddressDto(7L, 3L, "校区", "3栋", "张同学", "123");
        return Order.create(sn, product, buyer.getId(),
                new OrderVo(9L, 2, 7L, null, null), address, Instant.now());
    }

    @Test
    void saveAssignsIdAndGetRoundTrips() {
        var order = newOrder("VM-IT-1");
        orders.save(order, buyer);
        assertNotNull(order.getId());

        var loaded = orders.get("VM-IT-1", false);
        assertEquals(order.getId(), loaded.getId());
        assertEquals(Long.valueOf(650L), loaded.getTotalPrice());
        assertEquals(buyer.getId(), loaded.getBuyerId());
        assertEquals(Order.UNPAID, loaded.getStatus());

        assertEquals(1, orders.list(buyer.getId(), null, null, 1, 10).size());
        assertTrue(orders.list(999L, null, null, 1, 10).isEmpty());
    }

    @Test
    void lockedGetReturnsSameRow() {
        var order = newOrder("VM-IT-2");
        orders.save(order, buyer);
        assertEquals("VM-IT-2", orders.get("VM-IT-2", true).getOrderSn());
    }

    @Test
    void taskDueLockAndDelete() {
        var due = new OrderTask(OrderTask.Kind.TIMEOUT, "VM-IT-3", 9L,
                Instant.now().minusSeconds(5), Instant.now().plusSeconds(900));
        tasks.saveAndFlush(due);
        var future = new OrderTask(OrderTask.Kind.SOLD, "VM-IT-4", 9L,
                Instant.now().plusSeconds(900), Instant.now().plusSeconds(1800));
        tasks.saveAndFlush(future);

        var dueKeys = tasks.due(Instant.now(), PageRequest.of(0, 100));
        assertEquals(1, dueKeys.size());
        assertEquals(due.getTaskKey(), dueKeys.get(0));

        var locked = tasks.lock(due.getTaskKey());
        assertTrue(locked.isPresent());
        tasks.delete(locked.get());
        assertTrue(tasks.due(Instant.now(), PageRequest.of(0, 100)).isEmpty());
    }
}
