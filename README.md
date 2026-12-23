# Vintage-Mall

## Docker Compose 一键启动

compose 会一起构建并启动 7 个业务服务（gateway、user、goods、prodorder、payment、region、alipay）以及 MySQL、Redis、MongoDB（单节点副本集 rs0）、Nacos、RocketMQ（namesrv + broker）。

```bash
cp .env.example .env
# 修改 .env 里的 MYSQL_ROOT_PASSWORD、MYSQL_PASSWORD、VINTAGE_ADMIN_INITIAL_PASSWORD
# 如果本机装了 compose 插件，也可以把下面的 docker-compose 换成 docker compose
docker-compose up --build -d
```

启动完成后查看状态和日志：

```bash
docker-compose ps
docker-compose logs -f gateway user
```

默认只绑定到 `127.0.0.1`，端口如下（都可在 `.env` 中通过注释里的变量覆盖）：

| 服务 | 宿主机地址 | 说明 |
| --- | --- | --- |
| gateway | `http://127.0.0.1:8090` | 前端只需要连这里 |
| Nacos | `http://127.0.0.1:8850` | 控制台；gRPC 端口 `127.0.0.1:9850` |
| MySQL | `127.0.0.1:3308` | 避开 campus-study 已占用的 3307 |
| Redis | `127.0.0.1:6381` | 避开 campus-study 已占用的 6380 |
| MongoDB | `127.0.0.1:27018` | 副本集 `rs0` |
| RocketMQ namesrv | `127.0.0.1:9876` | 容器内应用连接 `rocketmq-namesrv:9876` |
| RocketMQ broker | `127.0.0.1:10911`、`127.0.0.1:10909` | 容器内应用连接 `rocketmq-broker:10911` |

说明：

- 各业务服务端口不对外暴露，服务之间通过 Nacos 服务发现互访。
- 首次启动且数据卷为空时，`mysql` 会按顺序执行 `mysql/sql/*.sql`、`deploy/mysql/08-grants.sql` 和 `deploy/mysql/09-payment-channel.sql`。
- `user` 首次启动时会把 `VINTAGE_ADMIN_INITIAL_PASSWORD` 写入管理员 `admin` 账号并启用该账号。
- 停止服务用 `docker-compose down`；需要清空数据库/中间件数据重新初始化时用 `docker-compose down -v`（会删除数据卷）。
