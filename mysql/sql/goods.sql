SET NAMES utf8mb4;
USE `vintage_goods`;

DROP TABLE IF EXISTS `browse_record`;
DROP TABLE IF EXISTS `goods_report`;
DROP TABLE IF EXISTS `goods_favorite`;
DROP TABLE IF EXISTS `goods_product`;
DROP TABLE IF EXISTS `goods_category`;

CREATE TABLE `goods_category` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `name` varchar(128) NOT NULL COMMENT '分类名称',
  `pid` bigint NOT NULL DEFAULT '0' COMMENT '父分类ID',
  `sort_order` int NOT NULL DEFAULT '0' COMMENT '排序权重',
  `deleted` tinyint NOT NULL DEFAULT 0 COMMENT '0:有效 1:逻辑删除',
  `creator_id` bigint DEFAULT NULL COMMENT '创建人ID',
  `creator_name` varchar(128) DEFAULT NULL COMMENT '创建人名称',
  `modifier_id` bigint DEFAULT NULL COMMENT '修改人ID',
  `modifier_name` varchar(128) DEFAULT NULL COMMENT '修改人名称',
  `gmt_create` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `gmt_modified` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后修改时间',
  PRIMARY KEY (`id`),
  KEY `idx_pid` (`pid`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='商品两级分类表';

-- 初始化原型中的两级分类（id=0为公共父类）
SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO';
INSERT INTO `goods_category` (`id`, `name`, `pid`, `sort_order`, `creator_id`, `creator_name`) VALUES
(0, '公共父类', -1, 0, 1, 'admin'),
(1, '教科书', 0, 1, 1, 'admin'),
(2, '服饰', 0, 2, 1, 'admin'),
(3, '家具', 0, 3, 1, 'admin'),
(4, '数码', 0, 4, 1, 'admin'),
(5, '宿舍用品', 0, 5, 1, 'admin'),
(6, '学习用品', 0, 6, 1, 'admin'),
(7, '美妆', 0, 7, 1, 'admin'),
(8, '体育&户外', 0, 8, 1, 'admin'),
(9, '其他', 0, 9, 1, 'admin'),
(101, '经济学教材', 1, 1, 1, 'admin'),
(102, '包袋', 2, 1, 1, 'admin'),
(103, '针织衫', 2, 2, 1, 'admin'),
(104, '座椅', 3, 1, 1, 'admin'),
(105, '耳机与音频', 4, 1, 1, 'admin'),
(106, '键盘与外设', 4, 2, 1, 'admin'),
(107, '照明', 5, 1, 1, 'admin'),
(108, '备考讲义', 6, 1, 1, 'admin'),
(109, '化妆工具', 7, 1, 1, 'admin'),
(110, '跑步鞋', 8, 1, 1, 'admin'),
(111, '乐器', 9, 1, 1, 'admin');
SET SQL_MODE=@OLD_SQL_MODE;

CREATE TABLE `goods_product` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `seller_id` bigint NOT NULL COMMENT '卖家用户ID',
  `category_id` bigint NOT NULL COMMENT '二级分类ID',
  `title` varchar(128) NOT NULL COMMENT '商品标题',
  `price` bigint NOT NULL COMMENT '二手现价(分)',
  `original_price` bigint DEFAULT NULL COMMENT '原价(分)',
  `condition_level` tinyint NOT NULL DEFAULT '2' COMMENT '1:全新 2:近全新 3:九成新 4:八成新 5:七成新及以下',
  `delivery_type` tinyint NOT NULL DEFAULT '3' COMMENT '1:仅面交 2:仅邮寄 3:面交或邮寄',
  `freight_fee` bigint NOT NULL DEFAULT '0' COMMENT '邮寄固定运费(分)',
  `place` varchar(128) DEFAULT NULL COMMENT '面交地点(如东区宿舍/图书馆门口)',
  `region_id` bigint DEFAULT NULL COMMENT '所属区域ID',
  `cover_image` varchar(255) DEFAULT NULL COMMENT '封面图URL',
  `views` int NOT NULL DEFAULT '0' COMMENT '浏览量',
  `status` tinyint NOT NULL DEFAULT '2' COMMENT '0:禁售 1:下架 2:在售 3:已售出 4:交易中',
  `object_id` varchar(128) DEFAULT NULL COMMENT '关联MongoDB中goods_product_detail的_id',
  `deleted` tinyint NOT NULL DEFAULT 0 COMMENT '0:有效 1:逻辑删除',
  `creator_id` bigint DEFAULT NULL COMMENT '创建人ID',
  `creator_name` varchar(128) DEFAULT NULL COMMENT '创建人名称',
  `modifier_id` bigint DEFAULT NULL COMMENT '修改人ID',
  `modifier_name` varchar(128) DEFAULT NULL COMMENT '修改人名称',
  `gmt_create` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `gmt_modified` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后修改时间',
  PRIMARY KEY (`id`),
  KEY `idx_seller_id` (`seller_id`),
  KEY `idx_category_status` (`category_id`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='二手商品主表';

CREATE TABLE `goods_favorite` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `product_id` bigint NOT NULL COMMENT '商品ID',
  `creator_id` bigint DEFAULT NULL COMMENT '创建人ID',
  `creator_name` varchar(128) DEFAULT NULL COMMENT '创建人名称',
  `modifier_id` bigint DEFAULT NULL COMMENT '修改人ID',
  `modifier_name` varchar(128) DEFAULT NULL COMMENT '修改人名称',
  `gmt_create` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `gmt_modified` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后修改时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_product` (`user_id`, `product_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='商品收藏关系，取消收藏时物理删除';

CREATE TABLE `goods_report` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `reporter_id` bigint NOT NULL COMMENT '举报人ID',
  `product_id` bigint NOT NULL COMMENT '被举报商品ID',
  `reason` varchar(255) NOT NULL COMMENT '举报原因',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '0:待处理 1:已下架/禁售 2:驳回',
  `deleted` tinyint NOT NULL DEFAULT 0 COMMENT '0:有效 1:逻辑删除',
  `creator_id` bigint DEFAULT NULL COMMENT '创建人ID',
  `creator_name` varchar(128) DEFAULT NULL COMMENT '创建人名称',
  `modifier_id` bigint DEFAULT NULL COMMENT '修改人ID',
  `modifier_name` varchar(128) DEFAULT NULL COMMENT '修改人名称',
  `gmt_create` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `gmt_modified` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后修改时间',
  PRIMARY KEY (`id`),
  KEY `idx_product_id` (`product_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='商品举报表';

CREATE TABLE `browse_record` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `user_id` bigint NOT NULL COMMENT '浏览用户ID',
  `product_id` bigint NOT NULL COMMENT '被浏览商品ID',
  `last_viewed_at` datetime(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) COMMENT '最近一次实际浏览时间',
  `deleted` tinyint NOT NULL DEFAULT 0 COMMENT '0:有效 1:逻辑删除',
  `creator_id` bigint DEFAULT NULL COMMENT '创建人ID',
  `creator_name` varchar(128) DEFAULT NULL COMMENT '创建人名称',
  `modifier_id` bigint DEFAULT NULL COMMENT '修改人ID',
  `modifier_name` varchar(128) DEFAULT NULL COMMENT '修改人名称',
  `gmt_create` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `gmt_modified` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后修改时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_product` (`user_id`, `product_id`),
  KEY `idx_user_recent` (`user_id`, `deleted`, `last_viewed_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='用户最近浏览的商品';

-- 两个订单 topic 独立投递，撤单先到也须保留记录。
DROP TABLE IF EXISTS `goods_order_event`;
CREATE TABLE `goods_order_event` (
  `order_sn` varchar(64) NOT NULL COMMENT '订单号，同一次交易的两个事件共用',
  `product_id` bigint NOT NULL COMMENT '商品ID',
  `revoked` tinyint NOT NULL DEFAULT 0 COMMENT '是否已消费撤单',
  PRIMARY KEY (`order_sn`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='商品订单消费记录';
