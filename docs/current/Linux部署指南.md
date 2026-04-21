# TDS 可信数据空间底座 Linux 部署指南

> 版本：V1.0  
> 适用对象：交付工程师、运维工程师、平台研发  
> 更新日期：2026-04-11

配套索引：`docs/current/README.md`

> 生产 Linux 部署请优先使用新版流程：[生产Linux部署与私服镜像发布](/Users/guokemeng/own/code/dsp-connector/docs/current/生产Linux部署与私服镜像发布.md)。
> 本文保留通用部署背景、目录规划、链证书和运维说明；具体脚本以 `docs/current/deploy-package/deploy-production-linux.sh` 为准。

## 1. 文档目标

这份文档解决 3 件事：

1. 如何在 Linux 服务器上把当前底座稳定部署起来。
2. 区块链、钱包、双 Connector、前端、数据库分别怎么配置。
3. 部署完成后如何做健康检查、链路验证、升级和排障。

当前文档默认采用：

1. Docker Engine 20.10+
2. Docker Compose v2
3. Linux x86_64
4. 通过 `docker compose` 部署
5. 生产镜像先推送私有镜像仓库，再由服务器拉取

## 2. 部署架构建议

### 2.1 推荐最低部署形态

单机可用最小集：

1. `tds-mysql`
2. `tds-edc-postgres`
3. `tds-consumer-postgres`
4. `tds-wallet-service`
5. `tds-edc-connector`
6. `tds-edc-consumer`
7. `tds-frontend`
8. FISCO BCOS 本地链节点

适合：

1. 演示环境
2. 测试环境
3. 小规模试点

### 2.2 正式环境建议拆分

正式环境建议拆成至少 3 层：

1. 应用层：前端、Provider、Consumer、wallet-service
2. 数据层：MySQL、Postgres
3. 链层：FISCO BCOS 节点和证书目录

进一步建议：

1. MySQL、Postgres 使用独立托管实例或独立主机。
2. 区块链节点与应用节点分离。
3. Nginx / LB 放在前端和 API 前面做统一入口。

## 3. 服务器准备

### 3.1 推荐规格

测试 / 演示环境建议：

1. 8 Core CPU
2. 16 GB RAM
3. 100 GB SSD

试点环境建议：

1. 16 Core CPU
2. 32 GB RAM
3. 200 GB SSD

### 3.2 系统依赖

建议安装：

```bash
sudo apt-get update
sudo apt-get install -y docker.io docker-compose-plugin curl wget jq bash git
```

CentOS / Rocky / Anolis 等发行版则安装对应 docker 软件包。

### 3.3 Docker 检查

```bash
docker --version
docker compose version
```

要求：

1. `docker` 可正常运行。
2. `docker compose` 使用 v2 语法。

## 4. 目录规划建议

建议按下面方式部署：

```text
/opt/tds/
  ├── app/                    # 仓库代码
  ├── conf/
  │   ├── .env
  │   └── .env.blockchain.local
  ├── data/
  │   ├── mysql/
  │   └── postgres/
  ├── backup/
  └── logs/
```

推荐做法：

1. 代码和运行配置分离。
2. `.env`、链账户文件、证书目录放在受控目录。
3. 数据目录挂载独立磁盘或持久卷。

## 5. 代码和配置准备

### 5.1 拉取代码

```bash
cd /opt/tds
git clone <your-repo-url> app
cd app
```

### 5.2 必须准备的环境文件

当前仓库运行时主要依赖：

1. `.env`
2. `.env.blockchain.local`
3. `services/edc-connector/launchers/connector/conf/certs/`

### 5.3 推荐 `.env` 内容

```dotenv
MYSQL_ROOT_PASSWORD=CHANGE_ME_STRONG_PASSWORD
TDS_EDC_STATE_DB_PASSWORD=CHANGE_ME_PG_PASSWORD
TDS_CONSUMER_STATE_DB_PASSWORD=CHANGE_ME_CONSUMER_PG_PASSWORD
TDS_EDC_API_KEY=CHANGE_ME_API_KEY
TDS_WALLET_API_KEY=CHANGE_ME_WALLET_KEY
TDS_BIND_HOST=127.0.0.1
TDS_FRONTEND_PORT=8088
TDS_MYSQL_PORT=3307
TDS_EDC_PG_PORT=5433
TDS_CONSUMER_PG_PORT=5434
TDS_WALLET_SERVICE_PORT=8091
TDS_PROVIDER_DID=did:tds:provider-node
TDS_CONSUMER_DID=did:tds:consumer-node
TDS_PROVIDER_DID_SERVICE_ENDPOINT=https://provider.example.com/api/protocol/2025-1
TDS_CONSUMER_DID_SERVICE_ENDPOINT=https://consumer.example.com/api/protocol/2025-1
TDS_EDC_CONNECTOR_IMAGE=registry.cn-hangzhou.aliyuncs.com/<namespace>/tds-edc-connector:v1.0.0
TDS_WALLET_SERVICE_IMAGE=registry.cn-hangzhou.aliyuncs.com/<namespace>/tds-wallet-service:v1.0.0
TDS_FRONTEND_IMAGE=registry.cn-hangzhou.aliyuncs.com/<namespace>/tds-frontend:v1.0.0
TDS_MOCK_WAREHOUSE_IMAGE=registry.cn-hangzhou.aliyuncs.com/<namespace>/tds-mock-warehouse:v1.0.0
TDS_MYSQL_IMAGE=registry.cn-hangzhou.aliyuncs.com/<namespace>/mysql:8.3
TDS_POSTGRES_IMAGE=registry.cn-hangzhou.aliyuncs.com/<namespace>/postgres:16-alpine
```

生产注意：

1. `.env` 不要提交仓库。
2. 所有密码和 API Key 用正式强口令。
3. 如果线上是“先推镜像到阿里云个人仓库，再由服务器拉取”，就在 `.env` 里把 4 个自定义镜像变量填成完整的 ACR 地址。
4. 如果线上机器不能直连 Docker Hub，也把 `TDS_MYSQL_IMAGE` 和 `TDS_POSTGRES_IMAGE` 一并指向阿里云个人仓库。
5. 如果前面已经有 APISIX 或其他网关，建议把 `TDS_BIND_HOST` 设成 `127.0.0.1`，只让网关访问这些宿主机端口。

## 6. MySQL 初始化

### 6.1 当前初始化脚本覆盖内容

当前已补全的 [init.sql](/Users/guokemeng/own/code/dsp-connector/infra/sql/init.sql) 会一次初始化：

1. `tds_audit`
2. `tds_wallet`

会创建的核心表包括：

1. `audit_log`
2. `token_ledger`
3. `platform_usage_ledger`
4. `warehouse_query_template`
5. `did_cache`
6. `user_wallet_account`
7. `wallet_connector_binding`
8. `wallet_settlement_ledger`
9. `wallet_recharge_ledger`

### 6.2 手工初始化方式

如果不依赖容器自动挂载初始化，可手工执行：

```bash
mysql -u root -p < infra/sql/init.sql
```

执行后建议检查：

```bash
mysql -u root -p -e "SHOW DATABASES LIKE 'tds_%';"
mysql -u root -p -e "USE tds_audit; SHOW TABLES;"
mysql -u root -p -e "USE tds_wallet; SHOW TABLES;"
```

## 7. 链证书和交易账户准备

### 7.1 当前必须准备的文件

目录：

```text
services/edc-connector/launchers/connector/conf/certs/
```

至少需要：

1. `ca.crt`
2. `sdk.crt`
3. `sdk.key`
4. `chain-account.pem`

其中最关键的是：

1. `chain-account.pem`

注意：

1. 当前交易签名账户已经统一使用 `chain-account.pem`。
2. 不要再把 `sdk.key` 当交易私钥。

### 7.2 权限建议

```bash
chmod 700 services/edc-connector/launchers/connector/conf/certs
chmod 600 services/edc-connector/launchers/connector/conf/certs/*
```

## 8. 区块链开关与启动方式

### 8.1 推荐方式

统一通过脚本控制：

```bash
bash scripts/blockchain-mode.sh on
bash scripts/blockchain-mode.sh off
bash scripts/blockchain-mode.sh status
```

### 8.2 为什么推荐脚本方式

因为脚本会同时做下面这些事：

1. 启动本地 FISCO BCOS 网络。
2. 编译合约。
3. 本地部署合约。
4. 生成 `.env.blockchain.local`。
5. 重启前端、Connector、wallet-service。

补充说明：

1. `on` 的语义是“启用链并把最终事实写链”。
2. `off` 的语义是“关闭链客户端与链写入，但 DID、奖励、钱包充值、钱包分账仍保留，改走数据库可信底账模式”。
3. 也就是说，`off` 不是“把整套可信数据空间能力全部关停”。

直接手工 `docker compose up -d` 的问题是：

1. 很容易回到默认链关闭态。
2. 容易出现链开关、合约地址、钱包链配置不一致。

### 8.3 `.env.blockchain.local` 的作用

这个文件是链运行态的事实来源，里面会写：

## 8.4 阿里云个人仓库部署口径

如果服务器只能从阿里云个人仓库拉镜像，当前建议这样规划：

最少创建 4 个仓库：

1. `tds-edc-connector`
2. `tds-wallet-service`
3. `tds-frontend`
4. `tds-mock-warehouse`

原因：

1. Provider 和 Consumer 共用同一个 `edc-connector` 镜像，不需要建两个仓库。
2. 区块链节点当前不是 Docker 镜像方式启动，而是宿主机脚本启动，所以不需要单独建 FISCO BCOS 镜像仓库。

如果线上机器不能访问 Docker Hub，想把数据库镜像也一起镜像到个人仓库，再额外准备 2 个仓库：

1. `mysql`
2. `postgres`

这样总数就是 6 个。

当前 Compose 已支持通过环境变量覆盖镜像地址：

1. `TDS_EDC_CONNECTOR_IMAGE`
2. `TDS_WALLET_SERVICE_IMAGE`
3. `TDS_FRONTEND_IMAGE`
4. `TDS_MOCK_WAREHOUSE_IMAGE`
5. `TDS_MYSQL_IMAGE`
6. `TDS_POSTGRES_IMAGE`

如果你当前就使用下面这组仓库，可以直接参考仓库根目录的 [.env.production.acr.example](/Users/guokemeng/own/code/dsp-connector/.env.production.acr.example)：

1. `crpi-uk2dt0zvrqi3waek.cn-beijing.personal.cr.aliyuncs.com/tds0411/tds-edc-connector`
2. `crpi-uk2dt0zvrqi3waek.cn-beijing.personal.cr.aliyuncs.com/tds0411/tds-wallet-service`
3. `crpi-uk2dt0zvrqi3waek.cn-beijing.personal.cr.aliyuncs.com/tds0411/tds-frontend`
4. `crpi-uk2dt0zvrqi3waek.cn-beijing.personal.cr.aliyuncs.com/tds0411/tds-mock-warehouse`
5. `crpi-uk2dt0zvrqi3waek.cn-beijing.personal.cr.aliyuncs.com/tds0411/mysql`
6. `crpi-uk2dt0zvrqi3waek.cn-beijing.personal.cr.aliyuncs.com/tds0411/postgres`

服务器侧推荐命令：

```bash
docker login --username=<your-acr-user> registry.cn-hangzhou.aliyuncs.com
docker compose pull
docker compose -f docker-compose.yml -f docker-compose.two-node.yml up -d --no-build
```

本地构建并推送时，推荐直接按目录 build：

```bash
docker build -t registry.cn-hangzhou.aliyuncs.com/<namespace>/tds-edc-connector:v1.0.0 ./services/edc-connector
docker build -t registry.cn-hangzhou.aliyuncs.com/<namespace>/tds-wallet-service:v1.0.0 ./services/wallet-service
docker build -t registry.cn-hangzhou.aliyuncs.com/<namespace>/tds-frontend:v1.0.0 ./apps/internal-console
docker build -t registry.cn-hangzhou.aliyuncs.com/<namespace>/tds-mock-warehouse:v1.0.0 ./tools/mock-warehouse

docker push registry.cn-hangzhou.aliyuncs.com/<namespace>/tds-edc-connector:v1.0.0
docker push registry.cn-hangzhou.aliyuncs.com/<namespace>/tds-wallet-service:v1.0.0
docker push registry.cn-hangzhou.aliyuncs.com/<namespace>/tds-frontend:v1.0.0
docker push registry.cn-hangzhou.aliyuncs.com/<namespace>/tds-mock-warehouse:v1.0.0
```

如果还要把数据库镜像也推到个人仓库：

```bash
docker pull mysql:8.3
docker tag mysql:8.3 registry.cn-hangzhou.aliyuncs.com/<namespace>/mysql:8.3
docker push registry.cn-hangzhou.aliyuncs.com/<namespace>/mysql:8.3

docker pull postgres:16-alpine
docker tag postgres:16-alpine registry.cn-hangzhou.aliyuncs.com/<namespace>/postgres:16-alpine
docker push registry.cn-hangzhou.aliyuncs.com/<namespace>/postgres:16-alpine
```

如果希望按当前这套仓库地址一键构建并推送，可以直接运行：

```bash
bash scripts/push-images-to-acr.sh
```

如果要非交互登录，推荐：

```bash
export ACR_USERNAME=<your-acr-user>
export ACR_PASSWORD=<your-acr-password-or-token>
bash scripts/push-images-to-acr.sh
```

如果要给 CentOS7 常见的 `x86_64 / amd64` 服务器额外推一版镜像，可执行：

```bash
TARGET_PLATFORM=linux/amd64 \
IMAGE_TAG=amd64-latest \
MYSQL_IMAGE=crpi-uk2dt0zvrqi3waek.cn-beijing.personal.cr.aliyuncs.com/tds0411/mysql:8.3-amd64 \
POSTGRES_IMAGE=crpi-uk2dt0zvrqi3waek.cn-beijing.personal.cr.aliyuncs.com/tds0411/postgres:16-alpine-amd64 \
bash scripts/push-images-to-acr.sh
```

如果线上走 APISIX 代理，优先使用新的 [APISIX代理部署指南](/Users/guokemeng/own/code/dsp-connector/docs/current/APISIX代理部署指南.md) 和 [deploy-package/README.md](/Users/guokemeng/own/code/dsp-connector/docs/current/deploy-package/README.md)。

1. `TDS_CHAIN_MASTER_ENABLED`
2. `TDS_BLOCKCHAIN_ENABLED`
3. `TDS_DID_ENABLED`
4. `TDS_CONTRACT_ANCHOR_ENABLED`
5. `TDS_TOKEN_ENABLED`
6. `TDS_WALLET_CHAIN_ENABLED`
7. 各类合约地址

生产部署时建议把它纳入发布资产，不要靠人工临时重新生成。

## 9. 启动步骤

### 9.1 启动双节点环境

```bash
docker compose -f docker-compose.yml -f docker-compose.two-node.yml up -d --build
```

### 9.2 启用链能力

```bash
bash scripts/blockchain-mode.sh on
```

### 9.3 查看容器状态

```bash
docker compose -f docker-compose.yml -f docker-compose.two-node.yml ps
```

应至少看到：

1. `tds-mysql`
2. `tds-edc-postgres`
3. `tds-consumer-postgres`
4. `tds-wallet-service`
5. `tds-edc-connector`
6. `tds-edc-consumer`
7. `tds-frontend`

## 10. 部署后验证

### 10.1 基础健康检查

```bash
curl -sf http://localhost:8090/health
curl -sf http://localhost:8091/actuator/health
curl -sf http://localhost:8181/api/check/health
curl -sf http://localhost:8281/api/check/health
curl -sf http://localhost:8183/api/protocol/.well-known/dspace-version
curl -sf http://localhost:8283/api/protocol/.well-known/dspace-version
```

### 10.2 治理状态检查

```bash
curl -H "x-api-key: ${TDS_EDC_API_KEY:-password}" \
  http://localhost:8182/api/management/tds/status

curl -H "x-api-key: ${TDS_EDC_API_KEY:-password}" \
  http://localhost:8282/api/management/tds/status
```

链开启时重点看：

1. `blockchain.ready=true`
2. `did.ready=true`
3. `contractAnchoring.ready=true`
4. `token.ready=true`
5. `wallet.chainReady=true`

### 10.3 端到端验收

推荐直接执行：

```bash
bash scripts/demo-flow.sh
WALLET_TOP_UP_AMOUNT=10 bash scripts/demo-flow.sh
```

预期结果：

1. 钱包充值 `CONFIRMED`
2. 传输 `COMPLETED`
3. 钱包分账 `ANCHORED`

## 11. 域名、地址和回调配置

### 11.1 生产环境不能继续使用哪些地址

下面这些只能用于本地联调，不建议直接照搬到正式 Linux 环境：

1. `localhost`
2. `tds-edc-connector`
3. `tds-edc-consumer`
4. `host.docker.internal`

### 11.2 生产应替换为真实地址

必须替换的地址包括：

1. `TDS_PROVIDER_DID_SERVICE_ENDPOINT`
2. `TDS_CONSUMER_DID_SERVICE_ENDPOINT`
3. 传输接收端地址
4. 外部访问前端地址
5. 对外暴露的 Provider / Consumer 协议地址

## 12. 防火墙和端口策略

建议最少放通：

| 端口 | 用途 |
| --- | --- |
| `80/443` | 前端与反向代理 |
| `8181` | Provider 默认口，承载健康检查、版本等基础接口 |
| `8182` | Provider 管理口，承载 Management API、`/tds/*` |
| `8183` | Provider 协议口，承载 DSP 2025 |
| `8281` | Consumer 默认口 |
| `8282` | Consumer 管理口 |
| `8283` | Consumer 协议口 |
| `8091` | 钱包服务，若仅内网可不对公网开放 |
| `20200-20203` | FISCO BCOS 本地节点端口，若链单独部署按实际调整 |

数据库端口建议：

1. 不对公网开放。
2. 仅开放给应用节点所在内网。

## 13. systemd 托管建议

如果不想手工登录执行，可用 systemd 托管 Compose。

示例：

```ini
[Unit]
Description=TDS Dataspace Stack
After=docker.service
Requires=docker.service

[Service]
Type=oneshot
WorkingDirectory=/opt/tds/deploy-package
ExecStart=/usr/bin/docker compose -f docker-compose.apisix.yml -f docker-compose.apisix.two-node.yml up -d
ExecStop=/usr/bin/docker compose -f docker-compose.apisix.yml -f docker-compose.apisix.two-node.yml down
RemainAfterExit=yes
TimeoutStartSec=0

[Install]
WantedBy=multi-user.target
```

注意：

1. 如果链能力也需要自启动，建议使用独立的 `chain-deploy-package` 做链侧运维，不要把链启动和业务容器启动混成一个 systemd 单元。
2. CentOS7 测试服务器优先使用 `docs/current/chain-deploy-package/deploy-centos7-chain.sh`，先 `prepare-host` 再 `deploy`。
2. 避免服务启动过程中被 systemd 的默认超时误杀。

## 14. 升级流程建议

建议固定流程：

1. 备份 `.env`、`.env.blockchain.local`、证书目录和数据库。
2. 拉取新代码。
3. 检查 `docker-compose.yml`、`infra/sql/init.sql`、配置项是否有新增。
4. 构建新镜像。
5. 执行 `docker compose up -d --build`。
6. 如为链环境，重新执行 `bash scripts/blockchain-mode.sh status` 校验开关未丢。
7. 运行 `scripts/demo-flow.sh` 做验收。

## 15. 备份建议

### 15.1 必须备份的内容

1. MySQL 数据
2. Postgres 数据
3. `conf/certs`
4. `.env`
5. `.env.blockchain.local`

### 15.2 最低建议频率

1. 数据库每日备份
2. 配置和证书每次变更后立即备份

## 16. 常见问题

### 16.1 `blockchain.ready=false`

优先排查：

1. `chain-account.pem` 是否存在
2. `.env.blockchain.local` 是否存在
3. 合约地址是否已经写入
4. FISCO BCOS 节点是否在监听

### 16.2 钱包服务启动了，但 `wallet.chainReady=false`

优先排查：

1. 钱包链开关是否打开
2. `TDS_WALLET_SETTLEMENT_CONTRACT_ADDRESS` 是否为空
3. `TDS_WALLET_TOKEN_CONTRACT_ADDRESS` 是否为空
4. 钱包服务是否读到了正确证书目录和账户文件

### 16.3 传输回调地址不通

优先排查：

1. DID 中登记的 `serviceEndpoint` 是否是真实可达域名
2. Provider / Consumer 协议地址是否仍写成了容器名或本地地址
3. 反向代理是否转发了 `/api/protocol/2025-1`

## 17. 最后的部署建议

如果这是正式交付环境，建议把部署标准固定成下面 5 条：

1. 所有地址都用正式域名或内网固定地址，不保留本地默认值。
2. 所有密码、证书、账户文件都纳入密钥和发布资产管理。
3. 所有数据库和证书目录都做备份。
4. 所有链开关都通过 `scripts/blockchain-mode.sh` 管理。
5. 每次发版后都执行一次 `scripts/demo-flow.sh` 验证完整闭环。
