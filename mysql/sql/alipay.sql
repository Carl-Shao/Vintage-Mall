-- 模拟支付宝沙箱流水表
CREATE TABLE `alipay_trans` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `out_trade_no` varchar(128) NOT NULL COMMENT '商户订单号',
  `trade_no` varchar(128) NOT NULL COMMENT '模拟支付宝交易号',
  `total_amount` bigint NOT NULL COMMENT '金额(分)',
  `trade_status` varchar(32) NOT NULL COMMENT 'WAIT_BUYER_PAY / TRADE_SUCCESS / TRADE_CLOSED',
  `gmt_create` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `gmt_modified` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_out_trade_no` (`out_trade_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='模拟支付宝流水';