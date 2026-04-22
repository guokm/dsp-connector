# 生产 Linux Docker Compose 部署与私服镜像发布

> 适用范围：生产 / 预发 Linux 服务器  
> 部署方式：私服镜像 + 单个 `docker-compose.yml`  
> 部署内容：可信数据空间底座、Provider Connector、Consumer Connector、钱包、身份服务、内部控制台、企业协同空间、Redis、MySQL、Postgres、Mock Warehouse

## 1. 总体流程

```text
本地或 CI
  ├── 构建应用镜像
  ├── 推送镜像到私服
  ├── 生成 private-registry-images.env
  └── 打包 tds-production-deploy-package.tar.gz

生产 Linux 服务器
  ├── 解压部署包
  ├── 准备 .env
  ├── 准备链证书和交易账户
  ├── docker login 私服
  ├── docker compose pull
  ├── docker compose up -d
  └── curl / docker compose ps 验证服务
```

本部署文档不包含网关层配置。需要公网入口时，由现场统一网关或负载均衡按端口转发。

## 2. 服务清单

`docs/current/deploy-package/docker-compose.yml` 会一次性启动：

1. `tds-mysql`
2. `tds-redis`
3. `tds-edc-postgres`
4. `tds-consumer-postgres`
5. `tds-mock-warehouse`
6. `tds-wallet-service`
7. `tds-identity-service`
8. `tds-edc-connector`
9. `tds-edc-consumer`
10. `tds-frontend`
11. `tds-enterprise-backend`
12. `tds-enterprise-frontend`

## 3. 镜像清单

生产部署需要这些镜像变量：

```dotenv
TDS_EDC_CONNECTOR_IMAGE=registry.example.com/tds/tds-edc-connector:v1.0.0
TDS_WALLET_SERVICE_IMAGE=registry.example.com/tds/tds-wallet-service:v1.0.0
TDS_IDENTITY_SERVICE_IMAGE=registry.example.com/tds/tds-identity-service:v1.0.0
TDS_FRONTEND_IMAGE=registry.example.com/tds/tds-frontend:v1.0.0
TDS_MOCK_WAREHOUSE_IMAGE=registry.example.com/tds/tds-mock-warehouse:v1.0.0
TDS_ENTERPRISE_BACKEND_IMAGE=registry.example.com/tds/tds-enterprise-backend:v1.0.0
TDS_ENTERPRISE_FRONTEND_IMAGE=registry.example.com/tds/tds-enterprise-frontend:v1.0.0
TDS_MYSQL_IMAGE=registry.example.com/tds/mysql:8.3
TDS_POSTGRES_IMAGE=registry.example.com/tds/postgres:16-alpine
TDS_REDIS_IMAGE=registry.example.com/tds/redis:7-alpine
```

## 4. 推送镜像到私服

在仓库根目录执行：

```bash
PRIVATE_REGISTRY=registry.example.com \
PRIVATE_NAMESPACE=tds \
PRIVATE_REGISTRY_USERNAME=<username> \
PRIVATE_REGISTRY_PASSWORD=<password> \
IMAGE_TAG=v1.0.0 \
TARGET_PLATFORM=linux/amd64 \
ENTERPRISE_PUBLIC_API_BASE_URL=https://enterprise.example.com \
bash scripts/push-images-to-registry.sh
```

说明：

1. `TARGET_PLATFORM=linux/amd64` 用于常见生产 Linux x86_64 服务器。
2. `ENTERPRISE_PUBLIC_API_BASE_URL` 会编译进企业协同空间前端镜像，必须填浏览器可访问的企业后端入口。
3. 如果服务器能直接拉 Docker Hub，可设置 `PUSH_BASE_IMAGES=false`；生产更建议把 MySQL、Postgres、Redis 也同步到私服。
4. 脚本完成后会生成 `build/private-registry-images.env`。

兼容旧 ACR 变量：

```bash
ACR_REGISTRY=crpi-xxx.cn-beijing.personal.cr.aliyuncs.com \
ACR_NAMESPACE=tds0411 \
ACR_USERNAME=<username> \
ACR_PASSWORD=<password> \
IMAGE_TAG=v1.0.0 \
TARGET_PLATFORM=linux/amd64 \
bash scripts/push-images-to-acr.sh
```

## 5. 生成部署包

```bash
bash scripts/package-production-deploy.sh
```

生成：

```text
build/tds-production-deploy-package.tar.gz
```

部署包包含：

1. `docker-compose.yml`
2. `tds.env.production.example`
3. `README.md`
4. `init.sql`
5. `conf/certs/README.md`
6. `private-registry-images.env`，如果本地已存在该文件

## 6. 上传并解压

```bash
scp build/tds-production-deploy-package.tar.gz tds@prod-server:/opt/tds/
```

服务器上执行：

```bash
cd /opt/tds
tar -xzf tds-production-deploy-package.tar.gz
cd tds-production-deploy-package
```

## 7. 准备 .env

```bash
cp tds.env.production.example .env
```

如果部署包里有 `private-registry-images.env`：

```bash
cat private-registry-images.env >> .env
```

编辑 `.env`：

```bash
vi .env
```

必须替换：

1. 所有 `CHANGE_ME_*`
2. 所有 `example.com`
3. 所有 `replace-with-*`
4. 正式 DID、公钥和 serviceEndpoint
5. 启用上链时的合约地址和链证书路径
6. 私服镜像地址
7. MySQL、Postgres、Redis、EDC、Wallet、Identity、企业应用密钥

端口默认绑定 `127.0.0.1`。如果要让外部机器直接访问服务端口，把：

```dotenv
TDS_BIND_HOST=0.0.0.0
```

并在服务器防火墙或云安全组放行对应端口。

## 8. 准备链证书

启用链能力时，把文件放到：

```text
conf/certs/
  ca.crt
  sdk.crt
  sdk.key
  chain-account.pem
```

权限建议：

```bash
chmod 700 conf/certs
chmod 600 conf/certs/*
```

如果不上链：

```dotenv
TDS_BLOCKCHAIN_ENABLED=false
TDS_WALLET_CHAIN_ENABLED=false
TDS_IDENTITY_CHAIN_ENABLED=false
TDS_CONTRACT_ANCHOR_ENABLED=false
TDS_TOKEN_ENABLED=false
TDS_IDENTITY_ANCHOR_ON_CHAIN=false
```

## 9. 启动

登录私服：

```bash
docker login registry.example.com
```

拉取镜像：

```bash
docker compose --env-file .env -f docker-compose.yml pull
```

启动所有服务：

```bash
docker compose --env-file .env -f docker-compose.yml up -d
```

查看状态：

```bash
docker compose --env-file .env -f docker-compose.yml ps
```

查看日志：

```bash
docker compose --env-file .env -f docker-compose.yml logs -f --tail=200
```

重启某个服务：

```bash
docker compose --env-file .env -f docker-compose.yml restart tds-identity-service
```

停止服务：

```bash
docker compose --env-file .env -f docker-compose.yml down
```

生产环境禁止随手执行 `down -v`，否则会删除数据卷。

## 10. 验证

默认 `TDS_BIND_HOST=127.0.0.1`，在服务器本机验证：

```bash
curl -sf http://127.0.0.1:8088
curl -sf http://127.0.0.1:3000/login
curl -sf http://127.0.0.1:8096/actuator/health
curl -sf http://127.0.0.1:8091/actuator/health
curl -sf http://127.0.0.1:8092/actuator/health
curl -sf http://127.0.0.1:8181/api/check/health
curl -sf http://127.0.0.1:8183/api/protocol/.well-known/dspace-version
curl -sf http://127.0.0.1:8281/api/check/health
curl -sf http://127.0.0.1:8283/api/protocol/.well-known/dspace-version
```

管理面如果启用 `delegated` 或 `tokenbased`，验证 `/api/management/tds/*` 时需要带正式令牌：

```bash
curl -sf \
  -H "Authorization: Bearer <token>" \
  http://127.0.0.1:8182/api/management/tds/status
```

## 11. 升级和回滚

升级：

1. 推送新镜像 tag。
2. 更新服务器 `.env` 中的镜像地址。
3. 执行：

```bash
docker compose --env-file .env -f docker-compose.yml pull
docker compose --env-file .env -f docker-compose.yml up -d
```

回滚：

1. 把 `.env` 中镜像地址改回上一个稳定 tag。
2. 执行同样的 `pull` 和 `up -d`。

数据卷不会被删除，业务数据会保留。

## 12. 上线前检查

1. `TDS_PRODUCTION_MODE=true`
2. `EDC_SQL_SCHEMA_AUTOCREATE=false`
3. 管理面不再使用 legacy `x-api-key`
4. `TDS_IDENTITY_PROTOCOL_MODE=dcp`
5. DID、公钥、serviceEndpoint 是正式值
6. `TDS_WAREHOUSE_ALLOW_INLINE=false`
7. 企业应用 `ENTERPRISE_SECURITY_MFA_REQUIRED=true`
8. 企业应用 `ENTERPRISE_CALLBACK_SIMULATE_EXAMPLE_ENDPOINT=false`
9. MySQL、Postgres、Redis 有备份策略
10. 服务器防火墙、安全组和 TLS 入口由现场统一网关或负载均衡负责
