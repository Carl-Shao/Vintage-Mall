package cn.vintage.order;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.dto.UserDto;
import cn.vintage.order.controller.vo.*;
import cn.vintage.order.dao.bo.Order;
import cn.vintage.order.dao.openfeign.dto.*;
import org.junit.jupiter.api.Test;
import java.time.Instant;
import static org.junit.jupiter.api.Assertions.*;

class OrderLifecycleTest {
    private final UserDto buyer = new UserDto(1L, "buyer", 0);
    private final UserDto seller = new UserDto(2L, "seller", 0);
    private final Instant now = Instant.parse("2026-12-22T00:00:00Z");

    private Order order(int delivery) {
        var product = new ProductDto(9L, 2L, "教材", 500L, "image", 4, 2, 3, 150L);
        var address = new AddressDto(7L, 3L, "校区", "3栋", "张同学", "123");
        return Order.create("VM-test", product, buyer.getId(), new OrderVo(9L, delivery, 7L, "南门", null), address, now);
    }

    @Test void shippingAndOwnership() {
        var order = order(2);
        assertEquals(650L, order.getTotalPrice());
        assertEquals("3栋", order.getAddress());
        assertThrows(BusinessException.class, () -> order.checkReader(new UserDto(8L,"other",0)));
        assertTrue(order.confirmPayment(10L,650L));
        assertFalse(order.confirmPayment(10L,650L));
        assertFalse(order.timeout(now.plusSeconds(900)));
        assertThrows(BusinessException.class, () -> order.deliver(buyer, new DeliverVo("track",null)));
        order.deliver(seller, new DeliverVo("track",null));
        assertThrows(BusinessException.class, () -> order.cancel(buyer));
        assertThrows(BusinessException.class, () -> order.confirmReceipt(seller));
        order.confirmReceipt(buyer);
        assertEquals(Order.COMPLETE, order.getStatus());
    }

    @Test void deadlineAndLatePayment() {
        var order = order(1);
        assertEquals(500L, order.getTotalPrice());
        assertFalse(order.timeout(now.plusSeconds(899)));
        assertTrue(order.timeout(now.plusSeconds(900)));
        assertTrue(order.confirmPayment(12L,500L));
        assertEquals(Order.CANCELLED,order.getStatus());
        assertFalse(order.confirmPayment(12L,500L));
        assertThrows(BusinessException.class, () -> order.confirmPayment(13L,500L));
    }
}
