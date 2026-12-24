SET NAMES utf8mb4;
USE `vintage_payment`;

DROP TABLE IF EXISTS `payment_refund_trans`;
DROP TABLE IF EXISTS `payment_pay_trans`;
DROP TABLE IF EXISTS `payment_channel`;

 -- 1. 支付渠道表
CREATE TABLE `payment_channel` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `appid` varchar(128) NOT NULL,
  `name` varchar(128) NOT NULL COMMENT '渠道名称(如模拟支付宝)',
  `sp_mchid` varchar(128) NOT NULL,
  `begin_time` datetime DEFAULT NULL,
  `end_time` datetime DEFAULT NULL,
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '0:有效 1:无效',
  `bean_name` varchar(256) NOT NULL COMMENT '适配器Bean名(如aliPayChannel)',
  `notify_url` varchar(256) DEFAULT NULL COMMENT '支付成功异步通知地址',
  `creator_id` bigint DEFAULT NULL,
  `creator_name` varchar(128) DEFAULT NULL,
  `modifier_id` bigint DEFAULT NULL,
  `modifier_name` varchar(128) DEFAULT NULL,
  `gmt_create` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `gmt_modified` datetime DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='支付渠道';

CREATE TABLE `payment_pay_trans` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `out_no` varchar(128) NOT NULL COMMENT '外部订单号(order_sn)',
  `trans_no` varchar(128) DEFAULT NULL COMMENT '支付宝交易号',
  `amount` bigint NOT NULL COMMENT '支付金额(分)',
  `buyer_id` bigint NOT NULL COMMENT '付款用户ID',
  `channel_id` bigint NOT NULL COMMENT '支付渠道ID',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '0:未支付 1:已支付 2:已退款 3:失败',
  `order_sync_at` datetime DEFAULT NULL COMMENT '订单查单或回调的下次执行时间',
  KEY `idx_order_sync` (`order_sync_at`),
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
