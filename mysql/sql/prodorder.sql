SET NAMES utf8mb4;
USE `vintage_prodorder`;

DROP TABLE IF EXISTS `review`;
DROP TABLE IF EXISTS `order_item`;
DROP TABLE IF EXISTS `order_info`;

CREATE TABLE `order_info` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `order_sn` varchar(64) NOT NULL COMMENT '唯一订单编号',
  `buyer_id` bigint NOT NULL COMMENT '买家ID',
  `seller_id` bigint NOT NULL COMMENT '卖家ID',
  `product_id` bigint NOT NULL COMMENT '成交商品ID',
  `product_name` varchar(128) NOT NULL COMMENT '下单时的商品标题',
  `product_image` varchar(255) DEFAULT NULL COMMENT '下单时的商品封面',
  `condition_level` tinyint NOT NULL COMMENT '下单时的商品成色，同goods_product.condition_level',
  `delivery_type` tinyint NOT NULL COMMENT '1:面交 2:邮寄',
  `consignee` varchar(64) DEFAULT NULL COMMENT '收货人/联系人',
  `region_id` bigint DEFAULT NULL COMMENT '地区ID',
  `region_name` varchar(255) DEFAULT NULL COMMENT '下单时的区域全称',
  `meet_at` datetime DEFAULT NULL COMMENT '约定面交时间',
  `address` varchar(255) DEFAULT NULL COMMENT '收货地址或约定面交地点',
  `mobile` varchar(32) DEFAULT NULL COMMENT '联系电话',
  `goods_price` bigint NOT NULL COMMENT '单件商品成交价快照(分)',
  `express_fee` bigint NOT NULL DEFAULT '0' COMMENT '运费(分)',
  `total_price` bigint NOT NULL COMMENT '订单应付总额(分)',
  `tracking_no` varchar(128) DEFAULT NULL COMMENT '快递单号',
  `handoff_note` varchar(255) DEFAULT NULL COMMENT '面交备注',
  `payment_id` bigint DEFAULT NULL COMMENT '支付流水ID',
  `message` varchar(255) DEFAULT NULL COMMENT '买家留言',
  `status` smallint NOT NULL DEFAULT '101' COMMENT '101:待付款 201:待发货/待面交 301:待收货 401:已完成 501:已取消 601:已退款',
  `reserved_product_id` bigint GENERATED ALWAYS AS
    (CASE WHEN `status` IN (501, 601) THEN NULL ELSE `product_id` END) STORED COMMENT '仍占用的商品ID，取消或全额退款后释放',
  `deleted` tinyint NOT NULL DEFAULT 0 COMMENT '0:有效 1:逻辑删除',
  `creator_id` bigint DEFAULT NULL COMMENT '创建人ID',
  `creator_name` varchar(128) DEFAULT NULL COMMENT '创建人名称',
  `modifier_id` bigint DEFAULT NULL COMMENT '修改人ID',
  `modifier_name` varchar(128) DEFAULT NULL COMMENT '修改人名称',
  `gmt_create` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `gmt_modified` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后修改时间',
  PRIMARY KEY (`id`),
  CONSTRAINT `ck_order_status` CHECK (`status` IN (101,201,301,401,501,601)),
  CONSTRAINT `ck_order_parties` CHECK (`buyer_id` <> `seller_id`),
  CONSTRAINT `ck_order_price` CHECK (`goods_price` >= 0 AND `express_fee` >= 0 AND `total_price` = `goods_price` + `express_fee`),
  UNIQUE KEY `uk_reserved_product` (`reserved_product_id`),
  CONSTRAINT `ck_order_delivery` CHECK (`delivery_type` IN (1,2)),
  UNIQUE KEY `uk_order_sn` (`order_sn`),
  KEY `idx_buyer_id` (`buyer_id`),
  KEY `idx_seller_id` (`seller_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='订单主表';

CREATE TABLE `review` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `order_id` bigint NOT NULL COMMENT '已完成的订单ID',
  `reviewer_role` tinyint NOT NULL COMMENT '1:买家评卖家 2:卖家评买家，双方身份取自订单',
  `rating` tinyint NOT NULL COMMENT '评分，1至5星',
  `content` varchar(1000) DEFAULT NULL COMMENT '评价正文',
  `deleted` tinyint NOT NULL DEFAULT 0 COMMENT '0:有效 1:逻辑删除',
  `creator_id` bigint DEFAULT NULL COMMENT '创建人ID',
  `creator_name` varchar(128) DEFAULT NULL COMMENT '创建人名称',
  `modifier_id` bigint DEFAULT NULL COMMENT '修改人ID',
  `modifier_name` varchar(128) DEFAULT NULL COMMENT '修改人名称',
  `gmt_create` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `gmt_modified` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后修改时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_reviewer_role` (`order_id`, `reviewer_role`),
  CONSTRAINT `fk_review_order` FOREIGN KEY (`order_id`) REFERENCES `order_info` (`id`),
  CONSTRAINT `ck_review_role` CHECK (`reviewer_role` IN (1,2)),
  CONSTRAINT `ck_review_rating` CHECK (`rating` BETWEEN 1 AND 5)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='订单双方互评';

DROP TABLE IF EXISTS `order_task`;
CREATE TABLE `order_task` (
  `task_key` varchar(96) PRIMARY KEY COMMENT '订单号及任务类型',
  `kind` varchar(16) NOT NULL,
  `order_sn` varchar(64) NOT NULL,
  `product_id` bigint NOT NULL,
  `due_at` datetime(3) NOT NULL COMMENT '下一次投递时间 UTC',
  `expires_at` datetime(3) NOT NULL COMMENT '下单支付期限 UTC',
  KEY `idx_due` (`due_at`, `task_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单跨服务任务，外部确认后删除';
