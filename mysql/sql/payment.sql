USE `vintage_payment`;

DROP TABLE IF EXISTS `payment_refund_trans`;
DROP TABLE IF EXISTS `payment_pay_trans`;
DROP TABLE IF EXISTS `payment_channel`;

CREATE TABLE `payment_pay_trans` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `out_no` varchar(128) NOT NULL COMMENT '外部订单号(order_sn)',
  `trans_no` varchar(128) DEFAULT NULL COMMENT '支付宝交易号',
  `amount` bigint NOT NULL COMMENT '支付金额(分)',
  `buyer_id` bigint NOT NULL COMMENT '付款用户ID',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '0:未支付 1:已支付 2:已退款 3:失败',
  `time_begin` datetime DEFAULT NULL COMMENT '支付开始时间',
  `time_expire` datetime DEFAULT NULL COMMENT '支付截止时间',
  `success_time` datetime DEFAULT NULL COMMENT '交易成功时间',
  `creator_id` bigint DEFAULT NULL COMMENT '创建人ID',
  `creator_name` varchar(128) DEFAULT NULL COMMENT '创建人名称',
  `modifier_id` bigint DEFAULT NULL COMMENT '修改人ID',
  `modifier_name` varchar(128) DEFAULT NULL COMMENT '修改人名称',
  `gmt_create` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `gmt_modified` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后修改时间',
  PRIMARY KEY (`id`),
  CONSTRAINT `ck_payment_amount` CHECK (`amount` >= 0),
  UNIQUE KEY `uk_out_no` (`out_no`),
  UNIQUE KEY `uk_alipay_trade_no` (`trans_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='支付交易流水';

CREATE TABLE `payment_refund_trans` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `pay_trans_id` bigint NOT NULL COMMENT '原支付流水ID',
  `out_no` varchar(128) NOT NULL COMMENT '退款单号',
  `trans_no` varchar(128) DEFAULT NULL COMMENT '渠道退款流水号',
  `amount` bigint NOT NULL COMMENT '退款金额(分)',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '0:待退款 1:成功 2:失败',
  `success_time` datetime DEFAULT NULL COMMENT '交易成功时间',
  `creator_id` bigint DEFAULT NULL COMMENT '创建人ID',
  `creator_name` varchar(128) DEFAULT NULL COMMENT '创建人名称',
  `modifier_id` bigint DEFAULT NULL COMMENT '修改人ID',
  `modifier_name` varchar(128) DEFAULT NULL COMMENT '修改人名称',
  `gmt_create` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `gmt_modified` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后修改时间',
  PRIMARY KEY (`id`),
  CONSTRAINT `ck_refund_amount` CHECK (`amount` > 0),
  UNIQUE KEY `uk_refund_out_no` (`out_no`),
  CONSTRAINT `fk_refund_payment` FOREIGN KEY (`pay_trans_id`) REFERENCES `payment_pay_trans` (`id`),
  KEY `idx_pay_trans_id` (`pay_trans_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='退款交易流水';
