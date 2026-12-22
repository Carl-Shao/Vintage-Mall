package cn.vintage.goods.service.dto;

public record ReportDto(Long id, Long productId, Long reporterId, String reason, int status) {}
