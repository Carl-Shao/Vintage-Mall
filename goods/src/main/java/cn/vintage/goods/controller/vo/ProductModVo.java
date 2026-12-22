package cn.vintage.goods.controller.vo;

import jakarta.validation.constraints.*;
import java.util.List;
import java.util.Map;

public record ProductModVo(
        @Positive Long categoryId,
        @Size(min=1,max=128) String title,
        @PositiveOrZero Long price,
        @PositiveOrZero Long originalPrice,
        @Min(1) @Max(5) Integer conditionLevel,
        @Min(1) @Max(3) Integer deliveryType,
        @PositiveOrZero Long freightFee,
        @Size(max=128) String place,
        @Positive Long regionId,
        @Size(min=1,max=9) List<@NotBlank @Size(max=255) String> images,
        @Size(min=1,max=10000) String description,
        @Size(max=100) Map<String,Object> extraAttrs) {}
