package cn.vintage.order.service.dto;

import cn.vintage.order.dao.bo.Order;
import java.time.Instant;

public record SimpleOrderDto(
        Long id, String orderSn, Long buyerId, Long sellerId,
        Long productId, String productName, String productImage, Integer deliveryType,
        Long totalPrice, Integer status, Instant gmtCreate) {
    public static SimpleOrderDto from(Order o) {
        return new SimpleOrderDto(
                o.getId(), o.getOrderSn(), o.getBuyerId(), o.getSellerId(),
                o.getProductId(), o.getProductName(), o.getProductImage(), o.getDeliveryType(),
                o.getTotalPrice(), o.getStatus(), o.getGmtCreate());
    }
}
