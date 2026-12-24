SET NAMES utf8mb4;
USE `vintage_user`;

DROP TABLE IF EXISTS `user_address`;
DROP TABLE IF EXISTS `user_account`;

CREATE TABLE `user_account` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `username` varchar(64) NOT NULL COMMENT '登录用户名',
  `password` varchar(128) NOT NULL COMMENT '密码哈希',
  `nickname` varchar(64) NOT NULL COMMENT '昵称',
  `avatar` varchar(255) DEFAULT NULL COMMENT '头像URL',
  `mobile` varchar(32) NOT NULL COMMENT '手机号',
  `campus_id` varchar(64) DEFAULT NULL COMMENT '学号/校园认证标识',
  `role` tinyint NOT NULL DEFAULT '0' COMMENT '0:普通用户 1:平台管理员',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '0:正常 1:封禁',
  `point` int NOT NULL DEFAULT '100' COMMENT '校园信用分',
  `deleted` tinyint NOT NULL DEFAULT 0 COMMENT '0:有效 1:逻辑删除',
  `creator_id` bigint DEFAULT NULL COMMENT '创建人ID',
  `creator_name` varchar(128) DEFAULT NULL COMMENT '创建人名称',
  `modifier_id` bigint DEFAULT NULL COMMENT '修改人ID',
  `modifier_name` varchar(128) DEFAULT NULL COMMENT '修改人名称',
  `gmt_create` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `gmt_modified` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后修改时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_campus_id` (`campus_id`),
  UNIQUE KEY `uk_username` (`username`),
  UNIQUE KEY `uk_mobile` (`mobile`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='用户账号表';

-- 初始化平台管理员账号（初始化为禁用；配置密码哈希后启用）
INSERT INTO `user_account` (`id`, `username`, `password`, `nickname`, `mobile`, `campus_id`, `role`, `status`, `point`, `creator_id`, `creator_name`)
VALUES (1, 'admin', '!', '平台管理员', '13800000000', 'ADMIN001', 1, 1, 100, 1, 'admin');

CREATE TABLE `user_address` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `user_id` bigint NOT NULL COMMENT '所属用户ID',
  `region_id` bigint NOT NULL COMMENT '地区/校区ID',
  `region_name` varchar(255) NOT NULL COMMENT '保存地址时的区域全称',
  `address_detail` varchar(255) NOT NULL COMMENT '详细地址(如东区宿舍3栋)',
  `consignee` varchar(64) NOT NULL COMMENT '联系人',
  `mobile` varchar(32) NOT NULL COMMENT '联系电话',
  `is_default` tinyint NOT NULL DEFAULT '0' COMMENT '0:否 1:是',
  `deleted` tinyint NOT NULL DEFAULT 0 COMMENT '0:有效 1:逻辑删除',
  `creator_id` bigint DEFAULT NULL COMMENT '创建人ID',
  `creator_name` varchar(128) DEFAULT NULL COMMENT '创建人名称',
  `modifier_id` bigint DEFAULT NULL COMMENT '修改人ID',
  `modifier_name` varchar(128) DEFAULT NULL COMMENT '修改人名称',
  `gmt_create` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `gmt_modified` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后修改时间',
  `default_user_id` bigint GENERATED ALWAYS AS
    (CASE WHEN `deleted` = 0 AND `is_default` = 1 THEN `user_id` ELSE NULL END) STORED COMMENT '有效默认地址所属用户',
  PRIMARY KEY (`id`),
  CONSTRAINT `ck_address_default` CHECK (`is_default` IN (0,1)),
  UNIQUE KEY `uk_default_user` (`default_user_id`),
  KEY `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='用户地址簿';
