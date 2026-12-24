SET NAMES utf8mb4;
USE `vintage_alipay`;

DROP TABLE IF EXISTS `alipay_payment`;
CREATE TABLE `alipay_payment` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `out_trade_no` varchar(255) DEFAULT NULL,
  `send_pay_date` datetime DEFAULT NULL,
  `total_amount` bigint DEFAULT NULL,
  `buyer_pay_amount` bigint DEFAULT NULL,
  `trade_status` tinyint DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='模拟支付宝支付流水';

DROP TABLE IF EXISTS `alipay_refund`;
CREATE TABLE `alipay_refund` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `out_trade_no` varchar(255) DEFAULT NULL,
  `out_request_no` varchar(255) DEFAULT NULL,
  `total_amount` bigint DEFAULT NULL,
  `refund_amount` bigint DEFAULT NULL,
  `gmt_refund_pay` datetime DEFAULT NULL,
  `refund_status` tinyint DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='模拟支付宝退款流水';
