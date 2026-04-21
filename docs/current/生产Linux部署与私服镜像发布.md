# 生产 Linux 部署与私服镜像发布

> 适用范围：生产 / 预发 Linux 服务器  
> 部署内容：可信数据空间底座、双 Connector、钱包、身份服务、内部控制台、企业协同空间、Redis、MySQL、Postgres  
> 推荐入口：先推镜像到私服，再上传部署包到服务器，由服务器从私服拉镜像部署

## 1. 总体流程

```text
本地或 CI
  ├── 构建镜像
  ├── 推送到私有镜像仓库
  ├── 生成 private-registry-images.env
  └── 打包 deploy-package

生产 Linux 服务器
  ├── 解压 deploy-package
  ├── 准备 .env、链证书、交易账户
  ├── docker login 私服
  ├── bash deploy-production-linux.sh
  ├── bash apisix-admin-routes.sh
  └── bash deploy-production-linux.sh verify
```

## 2. 镜像清单

生产部署需要这些镜像：

1. `tds-edc-connector`
2. `tds-wallet-service`
3. `tds-identity-service`
4. `tds-frontend`
5. `tds-mock-warehouse`
6. `tds-enterprise-backend`
7. `tds-enterprise-frontend`
8. `mysql`
9. `postgres`
10. `redis`

镜像变量统一写入 `.env`：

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

## 3. 本地或 CI 推送到私服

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

1. `TARGET_PLATFORM=linux/amd64` 用于生产 Linux x86_64 服务器。
2. `ENTERPRISE_PUBLIC_API_BASE_URL` 会被编译进企业协同空间前端镜像，必须填浏览器可访问的公网后端入口，推荐与企业前端同域：`https://enterprise.example.com`。
3. 如果服务器可以直接拉 Docker Hub，允许设置 `PUSH_BASE_IMAGES=false`，但生产更建议把 MySQL、Postgres、Redis 也同步到私服。
4. 脚本完成后会生成 `build/private-registry-images.env`，把里面的镜像变量复制到服务器 `.env`。

兼容旧命令：

```bash
ACR_REGISTRY=crpi-xxx.cn-beijing.personal.cr.aliyuncs.com \
ACR_NAMESPACE=tds0411 \
ACR_USERNAME=<username> \
ACR_PASSWORD=<password> \
IMAGE_TAG=v1.0.0 \
TARGET_PLATFORM=linux/amd64 \
bash scripts/push-images-to-acr.sh
```

## 4. 生成服务器部署包

```bash
bash scripts/package-production-deploy.sh
```

生成文件：

```text
build/tds-production-deploy-package.tar.gz
```

部署包包含：

1. `docker-compose.apisix.yml`
2. `docker-compose.apisix.two-node.yml`
3. `deploy-production-linux.sh`
4. `deploy-centos7-apisix.sh`
5. `apisix-admin-routes.sh`
6. `tds.env.production.example`
7. `init.sql`
8. `conf/certs/README.md`
9. 如果已推镜像，还会带上 `private-registry-images.env`

## 5. 上传到生产 Linux

示例：

```bash
scp build/tds-production-deploy-package.tar.gz tds@prod-server:/opt/tds/
```

服务器上解压：

```bash
cd /opt/tds
tar -xzf tds-production-deploy-package.tar.gz
cd tds-production-deploy-package
```

## 6. 准备生产 `.env`

```bash
cp tds.env.production.example .env
```

如果部署包里有 `private-registry-images.env`，把镜像变量合并到 `.env`：

```bash
cat private-registry-images.env >> .env
```

然后编辑：

```bash
vi .env
```

必须替换：

1. 所有 `CHANGE_ME_*`
2. 所有 `example.com`
3. 所有 `replace-with-*`
4. 所有 DID 公钥
5. 所有合约地址，启用上链时不能保留 `0x0000000000000000000000000000000000000000`
6. 所有私服镜像地址
7. `APISIX_ADMIN_KEY`

## 7. 准备证书与交易账户

如果启用区块链能力，上传到：

```text
conf/certs/
  ├── ca.crt
  ├── sdk.crt
  ├── sdk.key
  └── chain-account.pem
```

权限建议：

```bash
chmod 700 conf/certs
chmod 600 conf/certs/*
```

如果暂时不上链：

```dotenv
TDS_BLOCKCHAIN_ENABLED=false
TDS_WALLET_CHAIN_ENABLED=false
TDS_IDENTITY_CHAIN_ENABLED=false
TDS_CONTRACT_ANCHOR_ENABLED=false
TDS_TOKEN_ENABLED=false
TDS_IDENTITY_ANCHOR_ON_CHAIN=false
```

## 8. 执行生产部署

```bash
bash deploy-production-linux.sh
```

常用命令：

```bash
bash deploy-production-linux.sh ps
bash deploy-production-linux.sh verify
bash deploy-production-linux.sh logs
bash deploy-production-linux.sh restart
bash deploy-production-linux.sh down
```

如果服务器没有提前登录私服，可在 `.env` 配置：

```dotenv
PRIVATE_REGISTRY=registry.example.com
PRIVATE_REGISTRY_USERNAME=<username>
PRIVATE_REGISTRY_PASSWORD=<password>
```

脚本会自动执行 `docker login`。

## 9. 配置 APISIX 路由

如果 `.env` 中设置：

```dotenv
AUTO_APPLY_APISIX_ROUTES=true
```

部署脚本会自动写入路由。否则手工执行：

```bash
bash apisix-admin-routes.sh
```

推荐公网域名：

1. `https://provider.example.com`：内部控制台 + Provider Connector
2. `https://consumer.example.com`：Consumer Connector
3. `https://enterprise.example.com`：企业协同空间前端 + 企业后端 API

## 10. 验证清单

部署脚本会检查：

1. 内部控制台：`http://127.0.0.1:8088`
2. 企业前端：`http://127.0.0.1:3000/login`
3. 企业后端：`http://127.0.0.1:8096/actuator/health`
4. Wallet：`http://127.0.0.1:8091/actuator/health`
5. Identity：`http://127.0.0.1:8092/actuator/health`
6. Provider Connector：`http://127.0.0.1:8181/api/check/health`
7. Provider DSP：`http://127.0.0.1:8183/api/protocol/.well-known/dspace-version`
8. Consumer Connector：`http://127.0.0.1:8281/api/check/health`
9. Consumer DSP：`http://127.0.0.1:8283/api/protocol/.well-known/dspace-version`

生产管理面如果使用 `delegated` 或 `tokenbased`，脚本默认不会直接打 `/api/management/tds/*`。需要验证时设置：

```dotenv
TDS_VERIFY_MANAGEMENT_AUTH_HEADER=Authorization: Bearer <token>
```

然后执行：

```bash
bash deploy-production-linux.sh verify
```

## 11. 升级和回滚

升级：

1. 本地或 CI 重新推镜像，使用新 `IMAGE_TAG`。
2. 更新服务器 `.env` 中的镜像标签。
3. 执行：

```bash
bash deploy-production-linux.sh deploy
```

回滚：

1. 把 `.env` 中镜像标签改回上一个稳定版本。
2. 执行：

```bash
bash deploy-production-linux.sh deploy
```

数据卷不会被删除。只有执行 `down -v` 才会删除数据卷，生产禁止直接使用。

## 12. 上线前必须确认

1. `TDS_PRODUCTION_MODE=true`
2. `EDC_SQL_SCHEMA_AUTOCREATE=false`
3. 管理面不再使用 legacy `x-api-key`
4. `TDS_IDENTITY_PROTOCOL_MODE=dcp`
5. DID、公钥、serviceEndpoint 是正式值
6. `TDS_WAREHOUSE_ALLOW_INLINE=false`
7. 企业应用 `ENTERPRISE_SECURITY_MFA_REQUIRED=true`
8. 企业应用 `ENTERPRISE_CALLBACK_SIMULATE_EXAMPLE_ENDPOINT=false`
9. MySQL、Postgres、Redis 有备份策略
10. APISIX / 网关已启用 TLS、访问控制和日志审计
