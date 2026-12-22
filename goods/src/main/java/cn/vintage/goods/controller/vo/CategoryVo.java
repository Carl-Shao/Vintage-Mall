package cn.vintage.goods.controller.vo;

import jakarta.validation.constraints.*;

public record CategoryVo(@NotBlank @Size(max=128) String name, @NotNull @PositiveOrZero Long pid, int sortOrder) {}
