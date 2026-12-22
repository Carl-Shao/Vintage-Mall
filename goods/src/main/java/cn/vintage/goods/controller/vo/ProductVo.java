package cn.vintage.goods.controller.vo;

import jakarta.validation.constraints.*;
import java.util.List;
import java.util.Map;

public record ProductVo(
        @NotNull @Positive Long categoryId,
        @NotNull @Size(min=1,max=128) String title,
        @NotNull @PositiveOrZero Long price,
        @PositiveOrZero Long originalPrice,
        @NotNull @Min(1) @Max(5) Integer conditionLevel,
        @NotNull @Min(1) @Max(3) Integer deliveryType,
        @PositiveOrZero Long freightFee,
        @Size(max=128) String place,
        @Positive Long regionId,
        @NotNull @Size(min=1,max=9) List<@NotBlank @Size(max=255) String> images,
        @NotNull @Size(min=1,max=10000) String description,
        @Size(max=100) Map<String,Object> extraAttrs) {}
