package cn.vintage.order.dao.openfeign.dto;

public record ProductDto(Long id, Long sellerId, String title, Long price, String coverImage,
                         int status, int conditionLevel, int deliveryType, long freightFee) {}
