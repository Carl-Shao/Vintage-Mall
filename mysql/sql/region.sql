-- vintage_region: 表结构与 oomall-2022/mysql/sql/region.zip 中的 region_region 完整建表一致 (19 列)。
-- 全量行政区划数据 (约 68 万行 / 150MB) 不入仓库: 需要时在 vintage_region 库执行
--   unzip -p oomall-2022/mysql/sql/region.zip region.sql | mysql vintage_region
-- 下方仅保留原精简版的校园区域种子 (已补齐新列默认值), 供 C2C 校园交易场景使用。
SET NAMES utf8mb4;
USE `vintage_region`;

DROP TABLE IF EXISTS `region_region`;
CREATE TABLE `region_region` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `pid` bigint NOT NULL DEFAULT '0' COMMENT '父级ID',
  `level` tinyint unsigned NOT NULL DEFAULT '0' COMMENT '层级',
  `area_code` varchar(32) NOT NULL DEFAULT '0' COMMENT '行政代码',
  `zip_code` varchar(16) NOT NULL DEFAULT '0' COMMENT '邮政编码',
  `city_code` char(6) NOT NULL DEFAULT '' COMMENT '区号',
  `name` varchar(50) NOT NULL DEFAULT '' COMMENT '名称',
  `short_name` varchar(50) NOT NULL DEFAULT '' COMMENT '简称',
  `merger_name` varchar(50) NOT NULL DEFAULT '' COMMENT '组合名',
  `pinyin` varchar(30) NOT NULL DEFAULT '' COMMENT '拼音',
  `lng` decimal(10,6) NOT NULL DEFAULT '0.000000' COMMENT '经度',
  `lat` decimal(10,6) NOT NULL DEFAULT '0.000000' COMMENT '维度',
  `status` tinyint NOT NULL DEFAULT '0',
  `creator_id` bigint DEFAULT NULL,
  `creator_name` varchar(128) DEFAULT NULL,
  `modifier_id` bigint DEFAULT NULL,
  `modifier_name` varchar(128) DEFAULT NULL,
  `gmt_create` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `gmt_modified` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `pid_idx` (`level`,`pid`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='中国行政地区表';

-- 初始化校园区域示例数据（对齐原型中的交易地点）
SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO';
INSERT INTO `region_region` (`id`, `pid`, `level`, `area_code`, `zip_code`, `city_code`, `name`, `short_name`, `merger_name`, `pinyin`, `lng`, `lat`, `status`, `creator_id`, `creator_name`) VALUES
(0, -1, 0, '0', '0', '', '全部地区', '全部地区', '全部地区', '', 0.000000, 0.000000, 0, 1, 'admin'),
(1, 0, 1, '0', '0', '', '主校区', '主校区', '主校区', '', 0.000000, 0.000000, 0, 1, 'admin'),
(2, 1, 2, '0', '0', '', '宿舍区', '宿舍区', '主校区/宿舍区', '', 0.000000, 0.000000, 0, 1, 'admin'),
(3, 1, 2, '0', '0', '', '教学与公共区', '教学与公共区', '主校区/教学与公共区', '', 0.000000, 0.000000, 0, 1, 'admin'),
(101, 2, 3, '0', '0', '', '东区宿舍', '东区宿舍', '主校区/宿舍区/东区宿舍', '', 0.000000, 0.000000, 0, 1, 'admin'),
(102, 2, 3, '0', '0', '', '北区宿舍', '北区宿舍', '主校区/宿舍区/北区宿舍', '', 0.000000, 0.000000, 0, 1, 'admin'),
(103, 2, 3, '0', '0', '', '西区快递站', '西区快递站', '主校区/宿舍区/西区快递站', '', 0.000000, 0.000000, 0, 1, 'admin'),
(104, 3, 3, '0', '0', '', '图书馆门口', '图书馆门口', '主校区/教学与公共区/图书馆门口', '', 0.000000, 0.000000, 0, 1, 'admin'),
(105, 3, 3, '0', '0', '', '南门', '南门', '主校区/教学与公共区/南门', '', 0.000000, 0.000000, 0, 1, 'admin'),
(106, 3, 3, '0', '0', '', '体育馆', '体育馆', '主校区/教学与公共区/体育馆', '', 0.000000, 0.000000, 0, 1, 'admin'),
(107, 3, 3, '0', '0', '', '实验楼', '实验楼', '主校区/教学与公共区/实验楼', '', 0.000000, 0.000000, 0, 1, 'admin'),
(108, 3, 3, '0', '0', '', '音乐学院', '音乐学院', '主校区/教学与公共区/音乐学院', '', 0.000000, 0.000000, 0, 1, 'admin');
SET SQL_MODE=@OLD_SQL_MODE;
