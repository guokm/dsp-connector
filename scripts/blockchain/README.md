# 区块链部署脚本

用于本地开关链、单机 FISCO BCOS 链部署，以及 CentOS7 链服务器部署包装。

## 脚本

| 脚本 | 用途 |
| --- | --- |
| `blockchain-mode.sh` | 本地开发环境开链、关链、查看链配置状态 |
| `deploy-local-chain.sh` | 根据 `deployment-package/blockchain/chain.env` 创建单机 FISCO BCOS 链、启动节点、导出证书并部署合约 |
| `deploy-centos7-chain.sh` | CentOS7 链服务器包装入口，支持 `prepare-host`、`deploy`、`status` |

## 本地部署联盟链

适合开发机、演示机、联调机。脚本默认读取 `docs/current/deployment-package/blockchain/chain.env`。

```bash
cd docs/current/deployment-package/blockchain
cp chain.env.example chain.env
vi chain.env
```

本地常用配置：

```dotenv
FISCO_NODE_HOST=127.0.0.1
FISCO_NODE_COUNT=1
FISCO_P2P_PORT_START=30300
FISCO_RPC_PORT_START=20200
TDS_BLOCKCHAIN_GROUP=group0
TDS_WALLET_SERVICE_IMAGE=<已推送或本机可拉取的 wallet-service 镜像>
```

回到仓库根目录执行：

```bash
cd ../../../..
bash scripts/blockchain/deploy-local-chain.sh
```

部署成功后会生成：

```text
docs/current/deployment-package/blockchain/output/certs/
docs/current/deployment-package/blockchain/output/.env.blockchain.local
docs/current/deployment-package/blockchain/runtime/
```

本地检查：

```bash
ps -ef | grep fisco-bcos | grep -v grep
ss -lntp | egrep '2020[0-9]|3030[0-9]'
lsof -nP -iTCP:20200 -sTCP:LISTEN
cat docs/current/deployment-package/blockchain/output/.env.blockchain.local
```

如果只想切换本地业务是否写链，用：

```bash
bash scripts/blockchain/blockchain-mode.sh on
bash scripts/blockchain/blockchain-mode.sh off
bash scripts/blockchain/blockchain-mode.sh status
```

## 服务器部署联盟链

适合链服务器和业务服务器分离的试点环境。以下示例把链部署到 `/opt/tds`。

本地上传链部署包和脚本：

```bash
ssh tds@chain-server 'mkdir -p /opt/tds/deployment-package /opt/tds/scripts'
rsync -av docs/current/deployment-package/blockchain/ tds@chain-server:/opt/tds/deployment-package/blockchain/
rsync -av scripts/blockchain/ tds@chain-server:/opt/tds/scripts/blockchain/
```

服务器准备配置：

```bash
ssh tds@chain-server
cd /opt/tds/deployment-package/blockchain
cp chain.env.example chain.env
vi chain.env
```

链服务器和业务服务器分离时，`FISCO_NODE_HOST` 不要写 `127.0.0.1`，要写业务服务器可访问的链服务器内网 IP 或域名：

```dotenv
FISCO_NODE_HOST=10.0.12.34
FISCO_NODE_COUNT=1
FISCO_RPC_PORT_START=20200
FISCO_P2P_PORT_START=30300
TDS_WALLET_SERVICE_IMAGE=<私服>/tds-wallet-service:<tag>
ACR_USERNAME=<可选，服务器已 docker login 可留空>
ACR_PASSWORD=<可选，服务器已 docker login 可留空>
```

CentOS7 服务器先安装依赖：

```bash
cd /opt/tds/deployment-package/blockchain
bash ../../scripts/blockchain/deploy-centos7-chain.sh prepare-host
```

部署链：

```bash
bash ../../scripts/blockchain/deploy-centos7-chain.sh deploy
bash ../../scripts/blockchain/deploy-centos7-chain.sh status
```

非 CentOS7 服务器需要自行安装 `docker`、`docker compose`、`curl`、`perl`、`openssl`、`awk`、`sed`、`ps` 后直接执行通用脚本：

```bash
TDS_CHAIN_PACKAGE_DIR=/opt/tds/deployment-package/blockchain \
bash /opt/tds/scripts/blockchain/deploy-local-chain.sh
```

## 接入业务部署包

链部署完成后，把链产物同步到业务服务器部署包：

```bash
cd /opt/tds/tds-production-deploy-package
mkdir -p conf/certs
scp tds@chain-server:/opt/tds/deployment-package/blockchain/output/certs/* conf/certs/
scp tds@chain-server:/opt/tds/deployment-package/blockchain/output/.env.blockchain.local /tmp/.env.blockchain.local
chmod 700 conf/certs
chmod 600 conf/certs/*
```

把 `/tmp/.env.blockchain.local` 中的值合并进业务 `.env`，并确认：

```dotenv
TDS_BLOCKCHAIN_ENABLED=true
TDS_WALLET_CHAIN_ENABLED=true
TDS_IDENTITY_CHAIN_ENABLED=true
TDS_CONTRACT_ANCHOR_ENABLED=true
TDS_TOKEN_ENABLED=true
TDS_IDENTITY_ANCHOR_ON_CHAIN=true
TDS_BLOCKCHAIN_RPC_NODE=<链服务器内网IP或域名>:20200
```

## 注意

1. `deploy-local-chain.sh` 第一次发现没有 `chain.env` 时会从模板创建文件并退出；修改后重新执行即可。
2. `FISCO_NODE_COUNT=4` 可在单机模拟 4 节点，端口会从 `FISCO_RPC_PORT_START` 和 `FISCO_P2P_PORT_START` 递增。
3. 服务器防火墙至少要允许业务服务器访问链 RPC 端口，默认 `20200`；多节点时放开 `20200-20203`。
4. 当前脚本用于创建新链，不是机构加入已有联盟链的入链包。
