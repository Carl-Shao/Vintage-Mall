package cn.vintage.goods.service.dto;

import cn.vintage.goods.dao.bo.ProductDetail;
import cn.vintage.goods.dao.openfeign.dto.SimpleUserDto;

public record ProductDetailDto(SimpleProductDto product, SimpleUserDto seller, Long originalPrice, String place,
                               Long regionId, long views, ProductDetail detail) {}
