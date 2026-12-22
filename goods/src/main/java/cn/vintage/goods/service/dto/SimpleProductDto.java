package cn.vintage.goods.service.dto;

public record SimpleProductDto(Long id, Long sellerId, Long categoryId, String title, Long price, String coverImage,
                               int status, int conditionLevel, int deliveryType, long freightFee) {}
