package cn.vintage.order.controller.vo;

import jakarta.validation.constraints.Size;

public record DeliverVo(@Size(max=128) String trackingNo, @Size(max=255) String handoffNote) {}
