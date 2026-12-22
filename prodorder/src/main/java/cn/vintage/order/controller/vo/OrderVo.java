package cn.vintage.order.controller.vo;

import jakarta.validation.constraints.*;

public record OrderVo(@NotNull @Positive Long productId, @NotNull @Min(1) @Max(2) Integer deliveryType,
                      @Positive Long addressId, @Size(max=255) String place, @Size(max=255) String message) {}
