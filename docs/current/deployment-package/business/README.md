# Linux Docker Compose 部署文档

本目录是生产 / 预发 Linux 服务器的最小部署包。所有服务统一由 `docker compose` 启动，`scripts/` 只保留环境校验、拉镜像和启动三个薄封装，避免部署步骤散落。

## 1. 部署内容

一次 `docker compose up -d` 会启动以下服务：

1. MySQL：业务库、钱包库、身份库、审计库。
2. Redis：企业协同空间会话、幂等和缓存。
3. Provider Postgres：Provider Connector 控制面状态库。
4. Consumer Postgres：Consumer Connector 控制面状态库。
5. Mock Warehouse：演示数据源。
6. Wallet Service：钱包主档、充值、分账和链上钱包存证。
7. Identity Service：身份主档、VC、STS 签发 / introspect / 撤销。
8. Provider Connector：底座 Provider 节点、管理面、DSP 协议面。
9. Consumer Connector：底座 Consumer 节点、管理面、DSP 协议面。
10. Internal Console：底座内部控制台。
11. Enterprise Backend：企业协同空间后端。
12. Enterprise Frontend：企业协同空间前端，由前端 Nginx 网关对外提供同源 `/api` 代理。
13. Market Backend：数据市场后端，默认 MySQL 持久化。
14. Market Admin Frontend：数据市场后台管理端，由前端 Nginx 网关对外提供同源 `/api` 代理。
15. Market Portal Frontend：数据市场用户端，由前端 Nginx 网关对外提供同源 `/api` 代理。

## 2. 目录文件

1. `docker-compose.yml`：部署所有服务的唯一 Compose 文件。
2. `tds.env.production.example`：生产环境变量模板。
3. `private-registry-images.env`：镜像推送脚本生成的镜像清单；存在时由打包脚本自动带入。
4. `init.sql`：MySQL 初始化脚本；由打包脚本从 `infra/sql/init.sql` 带入。
5. `conf/certs/`：联盟链证书和交易账户挂载目录。
6. `nginx/`：企业协同空间、市场后台和市场用户端的前端网关配置，`/api/*` 转发到 Docker 内网后端服务。
7. `scripts/verify-env.sh`：检查 `.env` 关键变量是否齐全。
8. `scripts/verify-image-platform.sh`：校验当前服务器为 Linux x86_64，并确认镜像 manifest 包含 `linux/amd64`。
9. `scripts/pull-images.sh`：校验 `.env` 和镜像平台后拉取镜像。
10. `scripts/start.sh`：校验 `.env` 后启动服务。

## 3. Linux 构建机 / CI 构建并推送镜像

镜像上传必须在 Linux 构建机、Linux CI runner 或生产发布机执行。线上服务器是 Linux x86_64，因此 `scripts/release/push-images-to-registry.sh` 默认使用 `TARGET_PLATFORM=linux/amd64`，并会拒绝其他生产目标平台。开发机只允许在明确设置 `ALLOW_NON_LINUX_IMAGE_PUSH=1` 时做实验性 dry-run 或实验环境验证。

在 Linux 机器的源码仓库根目录执行：

```bash
PRIVATE_REGISTRY=registry.example.com \
PRIVATE_NAMESPACE=tds \
IMAGE_TAG=v1.0.0 \
TARGET_PLATFORM=linux/amd64 \
bash scripts/release/push-images-to-registry.sh
```

默认构建的业务前端使用同源相对 API，即浏览器请求 `/api/...`，由部署包里的前端 Nginx 网关转发到 `tds-enterprise-backend:8096` 或 `tds-market-backend:8097`。只有在明确需要浏览器直连外部 API 网关时，才设置 `ENTERPRISE_PUBLIC_API_BASE_URL` 或 `MARKET_PUBLIC_API_BASE_URL`。

脚本完成后会生成 `build/private-registry-images.env`。该文件会在生成部署包时自动复制进部署包。
如果只需要补推基础镜像或刷新镜像清单，可设置 `BUILD_CORE_IMAGES=false BUILD_ENTERPRISE_IMAGES=false BUILD_MARKET_IMAGES=false`，避免重复构建业务镜像。

如果线上 Linux x86_64 机器拉取后启动失败，或者部署包的镜像平台校验提示缺少 `linux/amd64`，不要继续 `docker compose up`。在 Linux x86_64 构建/发布机重新打一遍并推送：

```bash
PRIVATE_REGISTRY=registry.example.com \
PRIVATE_NAMESPACE=tds \
IMAGE_TAG=v1.0.1 \
TARGET_PLATFORM=linux/amd64 \
bash scripts/release/push-images-to-registry.sh
```

然后重新生成部署包，或把新的镜像 tag 更新进服务器 `.env` 后再次执行 `bash scripts/pull-images.sh`。

## 4. 生成部署包

在源码仓库根目录执行：

```bash
bash scripts/release/package-production-deploy.sh
```

产物：

```text
build/tds-production-deploy-package.tar.gz
```

## 5. 上传到 Linux 服务器

```bash
scp build/tds-production-deploy-package.tar.gz tds@prod-server:/opt/tds/
```

服务器上解压：

```bash
cd /opt/tds
tar -xzf tds-production-deploy-package.tar.gz
cd tds-production-deploy-package
```

也可以在源码仓库根目录使用本地一键脚本完成“生成 SSH key -> 打包 -> 上传 -> 远端拉镜像 -> 启动”：

```bash
TDS_SSH_HOST=prod-server \
TDS_SSH_USER=tds \
TDS_REMOTE_DIR=/opt/tds \
TDS_ENV_FILE=/path/to/production.env \
bash scripts/server/deploy-linux-oneclick.sh
```

首次执行时脚本会在 `build/ssh/tds_linux_deploy_ed25519` 生成本地部署私钥，并打印对应公钥。把 `.pub` 内容追加到 Linux 用户的 `~/.ssh/authorized_keys` 后，再重新执行上面的命令。私钥位于 `build/` 下，已被 `.gitignore` 忽略，不要复制到仓库或聊天消息里。

如果服务器允许密码登录，也可以让脚本调用 `ssh-copy-id`：

```bash
TDS_SSH_HOST=prod-server \
TDS_SSH_USER=tds \
TDS_INSTALL_PUBLIC_KEY=true \
TDS_ENV_FILE=/path/to/production.env \
bash scripts/server/deploy-linux-oneclick.sh
```

脚本默认不会覆盖服务器已有 `.env`。如需用本地生产配置替换服务器 `.env`：

```bash
TDS_SSH_HOST=prod-server \
TDS_ENV_FILE=/path/to/production.env \
TDS_REMOTE_OVERWRITE_ENV=true \
bash scripts/server/deploy-linux-oneclick.sh
```

为了避免误启动模板配置，脚本会拒绝包含 `CHANGE_ME`、`example.com` 或 `replace-with` 的 `.env`。只想上传和解压检查时，可显式跳过启动：

```bash
TDS_SSH_HOST=prod-server \
TDS_REMOTE_SKIP_START=true \
TDS_REMOTE_ALLOW_PLACEHOLDER_ENV=true \
bash scripts/server/deploy-linux-oneclick.sh
```

## 6. 准备 .env

```bash
cp tds.env.production.example .env
```

如果部署包里有 `private-registry-images.env`，把镜像地址追加到 `.env`：

```bash
cat private-registry-images.env >> .env
```

然后编辑 `.env`：

```bash
vi .env
```

必须替换：

1. 所有 `CHANGE_ME_*`。
2. 所有 `example.com`。
3. 所有 `replace-with-*`。
4. DID、公钥、链证书、合约地址和生产密钥。
5. 镜像地址、端口、域名和生产安全配置。

如果不上链，把链相关开关改成：

```dotenv
TDS_BLOCKCHAIN_ENABLED=false
TDS_WALLET_CHAIN_ENABLED=false
TDS_IDENTITY_CHAIN_ENABLED=false
TDS_CONTRACT_ANCHOR_ENABLED=false
TDS_TOKEN_ENABLED=false
TDS_IDENTITY_ANCHOR_ON_CHAIN=false
```

## 7. 准备证书

启用链能力时，把证书和交易账户放到：

```text
conf/certs/
  ca.crt
  sdk.crt
  sdk.key
  chain-account.pem
```

建议权限：

```bash
chmod 700 conf/certs
chmod 600 conf/certs/*
```

## 8. 启动服务

登录私服：

```bash
docker login registry.example.com
```

拉取镜像：

```bash
bash scripts/pull-images.sh
```

`pull-images.sh` 默认会先执行 `scripts/verify-image-platform.sh`。它会检查当前机器是 Linux x86_64，并确认 `.env` 中所有镜像 manifest 都包含 `linux/amd64`。如果确认为私服 manifest 查询受限，可临时设置 `VERIFY_IMAGE_PLATFORM=false` 跳过，但生产发布建议先修复私服登录或重新构建镜像。

启动全部服务：

```bash
bash scripts/start.sh
```

`scripts/pull-images.sh` 和 `scripts/start.sh` 会自动选择 `docker compose` 插件入口；如果服务器只安装了 standalone `docker-compose`，也会自动兼容。

如果服务器本机已经运行 Redis 并占用 `6379`，可以只修改宿主机映射端口，例如在 `.env` 中设置 `TDS_REDIS_PORT=16379`；容器内服务仍通过 `tds-redis:6379` 通信。

查看状态：

```bash
docker compose --env-file .env -f docker-compose.yml ps
# 如果服务器只安装 standalone docker-compose：
docker-compose --env-file .env -f docker-compose.yml ps
```

查看日志：

```bash
docker compose --env-file .env -f docker-compose.yml logs -f --tail=200
# 如果服务器只安装 standalone docker-compose：
docker-compose --env-file .env -f docker-compose.yml logs -f --tail=200
```

停止服务：

```bash
docker compose --env-file .env -f docker-compose.yml down
# 如果服务器只安装 standalone docker-compose：
docker-compose --env-file .env -f docker-compose.yml down
```

生产环境不要执行 `down -v`，否则会删除数据卷。

## 9. 验证入口

按 `.env` 中的 `TDS_BIND_HOST` 和端口验证。默认只监听 `127.0.0.1`，可在服务器本机执行：

```bash
curl -sf http://127.0.0.1:8088
curl -sf http://127.0.0.1:3000/login
curl -sf -X POST -H 'Content-Type: application/json' -d '{}' http://127.0.0.1:3000/api/enterprise-space/iam/idp/list
curl -sf http://127.0.0.1:8096/actuator/health
curl -sf http://127.0.0.1:8097/actuator/health
curl -sf http://127.0.0.1:8097/swagger-ui.html
curl -sf http://127.0.0.1:3001
curl -sf -H 'Authorization: Bearer market-admin-demo-token' http://127.0.0.1:3001/api/data-market/overview
curl -sf http://127.0.0.1:3002
curl -sf -H 'Authorization: Bearer market-lisi-demo-token' http://127.0.0.1:3002/api/data-market/public/overview
curl -sf http://127.0.0.1:8091/actuator/health
curl -sf http://127.0.0.1:8092/actuator/health
curl -sf http://127.0.0.1:8181/api/check/health
curl -sf http://127.0.0.1:8183/api/protocol/.well-known/dspace-version
curl -sf http://127.0.0.1:8281/api/check/health
curl -sf http://127.0.0.1:8283/api/protocol/.well-known/dspace-version
```

如需外部浏览器直接访问，把 `TDS_BIND_HOST` 改成 `0.0.0.0`，并在服务器防火墙或云安全组放行对应端口。

## 10. 升级和回滚

升级：

1. 推送新镜像 tag。
2. 更新 `.env` 中的镜像地址。
3. 执行：

```bash
docker compose --env-file .env -f docker-compose.yml pull
docker compose --env-file .env -f docker-compose.yml up -d
# 如果服务器只安装 standalone docker-compose：
docker-compose --env-file .env -f docker-compose.yml pull
docker-compose --env-file .env -f docker-compose.yml up -d
```

回滚：

1. 把 `.env` 中镜像地址改回上一个稳定 tag。
2. 执行同样的 `pull` 和 `up -d`。

数据卷不会被删除，业务数据会保留。
