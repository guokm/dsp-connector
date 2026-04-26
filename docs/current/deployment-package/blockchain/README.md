# 联盟链独立部署包

这个目录用于“联盟链部署”和“业务应用部署”分离的场景。

目标是：

1. 不需要上传整个项目源码
2. 业务服务器只上传 `deployment-package/business`
3. 链服务器上传当前 `deployment-package/blockchain`，并同步上传 `scripts/blockchain`
4. 链部署完成后，只把证书、RPC 地址、合约地址回填给业务部署包

## 目录说明

1. `scripts/blockchain/deploy-local-chain.sh`
   跨环境通用的单机 FISCO BCOS 本地链部署脚本
2. `scripts/blockchain/deploy-centos7-chain.sh`
   CentOS7 测试服务器包装脚本，包含主机预检与部署入口
3. `chain.env.example`
   链部署环境模板
4. `build/contracts/`
   预编译合约产物
5. `CentOS7联盟链部署命令清单.md`
   从零到可用的服务器执行步骤

## 当前口径

1. 单机默认 `1` 节点
2. 如果只是本机联调或试点，`1` 节点就够
3. 如果要模拟“联盟链多节点”，可把 `FISCO_NODE_COUNT` 改成 `4`
4. 如果是真实生产联盟链，建议由独立链环境提供，不建议拿单机多进程当正式联盟链
5. 当前包用于“创建一条新链”，不是“让新机构加入已有链”的入链包

## 本地部署步骤

本地部署适合开发、演示和联调。它会在当前目录下生成 `runtime/`、`output/certs/` 和 `output/.env.blockchain.local`。

前置条件：

1. 本机已安装 Docker，且当前用户可以执行 `docker run`。
2. 本机可以访问 FISCO BCOS 下载源和 wallet-service 镜像仓库。
3. 本机端口 `20200`、`30300` 未被占用；如果 `FISCO_NODE_COUNT=4`，需要预留 `20200-20203` 和 `30300-30303`。

在仓库根目录执行：

```bash
cd docs/current/deployment-package/blockchain
cp chain.env.example chain.env
vi chain.env
```

本地最小配置：

```dotenv
FISCO_NODE_HOST=127.0.0.1
FISCO_NODE_COUNT=1
FISCO_RPC_PORT_START=20200
FISCO_P2P_PORT_START=30300
TDS_BLOCKCHAIN_GROUP=group0
TDS_WALLET_SERVICE_IMAGE=<本机可拉取的 wallet-service 镜像>
```

回到仓库根目录执行部署：

```bash
cd ../../../..
bash scripts/blockchain/deploy-local-chain.sh
```

检查本地链：

```bash
ps -ef | grep fisco-bcos | grep -v grep
ss -lntp | egrep '2020[0-9]|3030[0-9]'
lsof -nP -iTCP:20200 -sTCP:LISTEN
cat docs/current/deployment-package/blockchain/output/.env.blockchain.local
```

如果本地只是想开关业务写链能力，不重新建链，可以执行：

```bash
bash scripts/blockchain/blockchain-mode.sh on
bash scripts/blockchain/blockchain-mode.sh off
bash scripts/blockchain/blockchain-mode.sh status
```

## 服务器部署步骤

服务器部署适合链服务器和业务服务器分离的试点环境。以下示例使用 `/opt/tds`。

从本地上传链部署包和脚本：

```bash
ssh tds@chain-server 'mkdir -p /opt/tds/deployment-package /opt/tds/scripts'
rsync -av docs/current/deployment-package/blockchain/ tds@chain-server:/opt/tds/deployment-package/blockchain/
rsync -av scripts/blockchain/ tds@chain-server:/opt/tds/scripts/blockchain/
```

登录链服务器并配置：

```bash
ssh tds@chain-server
cd /opt/tds/deployment-package/blockchain
cp chain.env.example chain.env
vi chain.env
```

服务器最小配置：

```dotenv
FISCO_NODE_HOST=<业务服务器可访问的链服务器内网IP或域名>
FISCO_NODE_COUNT=1
FISCO_RPC_PORT_START=20200
FISCO_P2P_PORT_START=30300
TDS_BLOCKCHAIN_GROUP=group0
TDS_WALLET_SERVICE_IMAGE=<私服>/tds-wallet-service:<tag>
ACR_USERNAME=<可选，服务器已 docker login 可留空>
ACR_PASSWORD=<可选，服务器已 docker login 可留空>
```

如果链和业务不在同一台机器，`FISCO_NODE_HOST` 不能写 `127.0.0.1`，否则业务服务器无法访问链 RPC。

CentOS7 服务器可直接执行包装脚本：

```bash
cd /opt/tds/deployment-package/blockchain
bash ../../scripts/blockchain/deploy-centos7-chain.sh prepare-host

bash ../../scripts/blockchain/deploy-centos7-chain.sh deploy
bash ../../scripts/blockchain/deploy-centos7-chain.sh status
```

非 CentOS7 服务器需要自行安装 `docker`、`docker compose`、`curl`、`perl`、`openssl`、`awk`、`sed`、`ps` 后执行通用脚本：

```bash
TDS_CHAIN_PACKAGE_DIR=/opt/tds/deployment-package/blockchain \
bash /opt/tds/scripts/blockchain/deploy-local-chain.sh
```

服务器防火墙至少要允许业务服务器访问链 RPC 端口，默认 `20200`。如果单机模拟 4 节点，需要放通 `20200-20203` 和 `30300-30303`。

## 脚本内部会做什么

`deploy-local-chain.sh` 或 `deploy-centos7-chain.sh deploy` 会：

1. 读取 `chain.env`。
2. 下载 FISCO BCOS `build_chain.sh`。
3. 生成单机 FISCO BCOS 节点网络。
4. 停止旧的本地链进程。
5. 启动新的 `fisco-bcos` 节点进程。
6. 校验节点进程和日志。
7. 导出 SDK 证书和链账户到 `output/certs/`。
8. 使用 `TDS_WALLET_SERVICE_IMAGE` 运行合约引导工具。
9. 部署 DID、合同存证、Token、钱包分账等合约。
10. 写出 `output/.env.blockchain.local`。

## 快速命令

本地：

```bash
cd docs/current/deployment-package/blockchain
cp chain.env.example chain.env
vi chain.env
cd ../../../..
bash scripts/blockchain/deploy-local-chain.sh
```

CentOS7 链服务器：

```bash
cd /opt/tds/deployment-package/blockchain
bash ../../scripts/blockchain/deploy-centos7-chain.sh prepare-host
bash ../../scripts/blockchain/deploy-centos7-chain.sh deploy
bash ../../scripts/blockchain/deploy-centos7-chain.sh status
```

## 执行结果

脚本成功后会产出：

1. `output/certs/`
   包含 `ca.crt`、`sdk.crt`、`sdk.key`、`chain-account.pem`
2. `output/.env.blockchain.local`
   包含合约地址、链账户地址和链开关

## 接下来怎么给业务部署包用

把以下内容复制到业务部署包：

1. `output/certs/*` -> `deployment-package/business/conf/certs/`
2. `output/.env.blockchain.local` 里的值 -> 回填到 `deployment-package/business/.env`

重点是这些参数：

1. `TDS_BLOCKCHAIN_RPC_NODE`
2. `TDS_BLOCKCHAIN_GROUP`
3. `TDS_DID_CONTRACT_REGISTRY_ADDRESS`
4. `TDS_BLOCKCHAIN_CONTRACT_NOTARY_ADDRESS`
5. `TDS_BLOCKCHAIN_CONTRACT_TOKEN_ADDRESS`
6. `TDS_BLOCKCHAIN_CONTRACT_WALLET_SETTLEMENT_ADDRESS`
7. `TDS_WALLET_SETTLEMENT_CONTRACT_ADDRESS`
8. `TDS_WALLET_TOKEN_CONTRACT_ADDRESS`
9. `TDS_CHAIN_ACCOUNT_ADDRESS`

## 说明

1. 这里的“独立链部署包”是为了避免上传整个项目源码
2. 它仍然是“单机本地链工具包”，适合演示、联调、试点
3. 如果你们有正式联盟链环境，业务部署不需要用这个包，直接接入外部链即可
4. 如果别的机构要加入已经存在的联盟链，不能直接用本包重新建链，需要走“机构申请、联盟管理员审批、节点证书发放、节点启动、`addObserver`/`addSealer` 准入、业务接入”流程

完整口径见 [联盟链从0到1搭建与机构入链说明](/Users/guokemeng/own/code/dsp-connector/docs/current/blockchain/联盟链从0到1搭建与机构入链说明.md)。

如果你们是 CentOS7 测试服务器，推荐先执行：

```bash
bash ../../scripts/blockchain/deploy-centos7-chain.sh prepare-host
bash ../../scripts/blockchain/deploy-centos7-chain.sh deploy
```

如果你要按服务器命令一步步执行，直接看 [CentOS7联盟链部署命令清单.md](/Users/guokemeng/own/code/dsp-connector/docs/current/deployment-package/blockchain/CentOS7联盟链部署命令清单.md)。
