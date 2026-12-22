package cn.vintage.goods.controller.vo;

import jakarta.validation.constraints.*;

public record ReportVo(@NotBlank @Size(max=255) String reason) {}
