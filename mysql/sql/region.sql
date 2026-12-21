USE `vintage_region`;

DROP TABLE IF EXISTS `region_info`;

CREATE TABLE `region_info` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `pid` bigint NOT NULL DEFAULT '0' COMMENT '父级ID',
  `level` tinyint NOT NULL DEFAULT '1' COMMENT '1:校区/省 2:片区/市 3:楼栋/区',
  `name` varchar(128) NOT NULL COMMENT '地区名称',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '0:有效 1:停用',
  `deleted` tinyint NOT NULL DEFAULT 0 COMMENT '0:有效 1:逻辑删除',
  `creator_id` bigint DEFAULT NULL COMMENT '创建人ID',
  `creator_name` varchar(128) DEFAULT NULL COMMENT '创建人名称',
  `modifier_id` bigint DEFAULT NULL COMMENT '修改人ID',
  `modifier_name` varchar(128) DEFAULT NULL COMMENT '修改人名称',
  `gmt_create` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `gmt_modified` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后修改时间',
  PRIMARY KEY (`id`),
  KEY `idx_pid` (`pid`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='区域树表';

-- 初始化校园区域示例数据（对齐原型中的交易地点）
SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO';
INSERT INTO `region_info` (`id`, `pid`, `level`, `name`, `status`, `creator_id`, `creator_name`) VALUES
(0, -1, 0, '全部地区', 0, 1, 'admin'),
(1, 0, 1, '主校区', 0, 1, 'admin'),
(2, 1, 2, '宿舍区', 0, 1, 'admin'),
(3, 1, 2, '教学与公共区', 0, 1, 'admin'),
(101, 2, 3, '东区宿舍', 0, 1, 'admin'),
(102, 2, 3, '北区宿舍', 0, 1, 'admin'),
(103, 2, 3, '西区快递站', 0, 1, 'admin'),
(104, 3, 3, '图书馆门口', 0, 1, 'admin'),
(105, 3, 3, '南门', 0, 1, 'admin'),
(106, 3, 3, '体育馆', 0, 1, 'admin'),
(107, 3, 3, '实验楼', 0, 1, 'admin'),
(108, 3, 3, '音乐学院', 0, 1, 'admin');
SET SQL_MODE=@OLD_SQL_MODE;
