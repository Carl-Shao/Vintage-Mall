DROP TABLE IF EXISTS alipay_refund;
DROP TABLE IF EXISTS alipay_payment;

CREATE TABLE alipay_payment (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  out_trade_no VARCHAR(255) DEFAULT NULL,
  send_pay_date DATETIME DEFAULT NULL,
  total_amount BIGINT DEFAULT NULL,
  buyer_pay_amount BIGINT DEFAULT NULL,
  trade_status TINYINT DEFAULT NULL
);

CREATE TABLE alipay_refund (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  out_trade_no VARCHAR(255) DEFAULT NULL,
  out_request_no VARCHAR(255) DEFAULT NULL,
  total_amount BIGINT DEFAULT NULL,
  refund_amount BIGINT DEFAULT NULL,
  gmt_refund_pay DATETIME DEFAULT NULL,
  refund_status TINYINT DEFAULT NULL
);
