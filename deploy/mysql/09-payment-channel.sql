SET NAMES utf8mb4;
USE `vintage_payment`;

-- payment 服务默认使用 channel_id=1 的有效渠道；本项目的 alipay 是模拟网关，不校验真实商户参数。
INSERT INTO `payment_channel`
  (`id`, `appid`, `name`, `sp_mchid`, `status`, `bean_name`, `notify_url`, `creator_id`, `creator_name`)
VALUES
  (1, 'vintage-alipay', '模拟支付宝', 'vintage-mall', 0, 'aliPayChannel', 'http://payment:8082/alipay/notify', 1, 'system')
ON DUPLICATE KEY UPDATE
  `appid` = VALUES(`appid`),
  `name` = VALUES(`name`),
  `sp_mchid` = VALUES(`sp_mchid`),
  `status` = VALUES(`status`),
  `bean_name` = VALUES(`bean_name`),
  `notify_url` = VALUES(`notify_url`);
