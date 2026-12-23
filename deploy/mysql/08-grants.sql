-- 为应用账号 vintage 授权六个业务库（账号由 mysql 镜像的 MYSQL_USER/MYSQL_PASSWORD 创建）。
GRANT SELECT, INSERT, UPDATE, DELETE ON `vintage_user`.* TO 'vintage'@'%';
GRANT SELECT, INSERT, UPDATE, DELETE ON `vintage_goods`.* TO 'vintage'@'%';
GRANT SELECT, INSERT, UPDATE, DELETE ON `vintage_prodorder`.* TO 'vintage'@'%';
GRANT SELECT, INSERT, UPDATE, DELETE ON `vintage_payment`.* TO 'vintage'@'%';
GRANT SELECT, INSERT, UPDATE, DELETE ON `vintage_region`.* TO 'vintage'@'%';
GRANT SELECT, INSERT, UPDATE, DELETE ON `vintage_alipay`.* TO 'vintage'@'%';
FLUSH PRIVILEGES;
