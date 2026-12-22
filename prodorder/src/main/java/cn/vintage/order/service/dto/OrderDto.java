package cn.vintage.order.service.dto;

import cn.vintage.order.dao.bo.Order;
import java.time.Instant;

public record OrderDto(
        Long id, String orderSn, Long buyerId, Long sellerId,
        Long productId, String productName, String productImage, Integer conditionLevel,
        Integer deliveryType, String consignee, Long regionId, String regionName,
        String address, String mobile, Long goodsPrice, Long expressFee,
        Long totalPrice, String message, Integer status, String trackingNo,
        String handoffNote, Long paymentId, Instant gmtCreate) {
    public static OrderDto from(Order o) {
        return new OrderDto(
                o.getId(), o.getOrderSn(), o.getBuyerId(), o.getSellerId(),
                o.getProductId(), o.getProductName(), o.getProductImage(), o.getConditionLevel(),
                o.getDeliveryType(), o.getConsignee(), o.getRegionId(), o.getRegionName(),
                o.getAddress(), o.getMobile(), o.getGoodsPrice(), o.getExpressFee(),
                o.getTotalPrice(), o.getMessage(), o.getStatus(), o.getTrackingNo(),
                o.getHandoffNote(), o.getPaymentId(), o.getGmtCreate());
    }
}
