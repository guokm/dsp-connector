# CentOS7 联盟链部署命令清单

> 目标：把链服务器从“空机器”部署到“可给业务系统提供 RPC、证书、合约地址”  
> 适用范围：单机本地 FISCO BCOS 联调链、试点链  
> 默认口径：`1` 节点；如需模拟多节点，可把 `FISCO_NODE_COUNT=4`

## 1. 服务器准备

先登录链服务器：

```bash
ssh root@<链服务器IP>
```

创建目录：

```bash
mkdir -p /opt/tds
cd /opt/tds
```

## 2. 安装基础依赖

先确认系统版本：

```bash
cat /etc/centos-release
uname -m
```

安装基础工具：

```bash
yum install -y curl wget git bash perl which tar gzip unzip openssl
```

检查依赖：

```bash
curl --version
openssl version
perl -v
ps -ef | head
```

## 3. 安装 Docker

如果服务器还没有 Docker，执行：

```bash
yum remove -y docker \
  docker-client \
  docker-client-latest \
  docker-common \
  docker-latest \
  docker-latest-logrotate \
  docker-logrotate \
  docker-engine
```

```bash
yum install -y yum-utils
yum-config-manager --add-repo https://download.docker.com/linux/centos/docker-ce.repo
yum install -y docker-ce docker-ce-cli containerd.io docker-compose-plugin
```

启动 Docker：

```bash
systemctl enable docker
systemctl start docker
systemctl status docker --no-pager
```

检查版本：

```bash
docker --version
docker compose version
```

## 4. 上传独立链部署包

把本地目录 [deployment-package/blockchain](/Users/guokemeng/own/code/dsp-connector/docs/current/deployment-package/blockchain) 上传到服务器 `/opt/tds/`。

上传完成后，服务器上应看到：

```bash
cd /opt/tds
ls
```

预期至少包含：

```text
deployment-package/blockchain
```

进入链部署目录：

```bash
cd /opt/tds/deployment-package/blockchain
ls
```

预期至少包含：

```text
README.md
build/
chain.env.example
CentOS7联盟链部署命令清单.md
```

脚本文件统一放在 `/opt/tds/scripts/blockchain/`，预期至少包含：

```text
deploy-centos7-chain.sh
deploy-local-chain.sh
```

## 5. 准备链环境配置

复制模板：

```bash
cd /opt/tds/deployment-package/blockchain
cp chain.env.example chain.env
```

编辑配置：

```bash
vi chain.env
```

最小推荐配置如下：

```dotenv
FISCO_BCOS_VERSION=3.5.0
FISCO_NODE_HOST=127.0.0.1
FISCO_NODE_COUNT=1
FISCO_P2P_PORT_START=30300
FISCO_RPC_PORT_START=20200
TDS_BLOCKCHAIN_GROUP=group0
TDS_BLOCKCHAIN_SM_CRYPTO=false
TDS_TOKEN_INITIAL_SUPPLY=1000000
TDS_WALLET_SERVICE_IMAGE=crpi-uk2dt0zvrqi3waek.cn-beijing.personal.cr.aliyuncs.com/tds0411/tds-wallet-service:amd64-latest
ACR_USERNAME=
ACR_PASSWORD=
```

说明：

1. 单机联调用 `FISCO_NODE_COUNT=1` 即可
2. 如果想模拟多节点联盟链，可改成 `FISCO_NODE_COUNT=4`
3. 如果服务器还没 `docker login`，可把 `ACR_USERNAME` 和 `ACR_PASSWORD` 填进去

## 6. 登录镜像仓库

如果 `chain.env` 里已经填了账号密码，这一步可以跳过。  
否则手工登录：

```bash
docker login --username=<你的阿里云账号> crpi-uk2dt0zvrqi3waek.cn-beijing.personal.cr.aliyuncs.com
```

## 7. 执行联盟链部署

先做主机准备：

```bash
cd /opt/tds/deployment-package/blockchain
bash ../../scripts/blockchain/deploy-centos7-chain.sh prepare-host
```

再执行链部署：

```bash
cd /opt/tds/deployment-package/blockchain
bash ../../scripts/blockchain/deploy-centos7-chain.sh deploy
```

这个脚本会自动完成：

1. 下载 `build_chain.sh`
2. 生成本地 FISCO BCOS 网络
3. 启动链节点
4. 导出 SDK 证书和交易账户
5. 用 `wallet-service` 镜像里的引导工具部署 4 个业务合约
6. 生成业务接入所需的 `.env.blockchain.local`

## 8. 检查链节点是否启动成功

查看进程：

```bash
ps -ef | grep fisco-bcos | grep -v grep
```

查看监听端口：

```bash
ss -lntp | grep 20200
```

如果是 `4` 节点，再看：

```bash
ss -lntp | egrep '20200|20201|20202|20203'
```

查看日志：

```bash
find /opt/tds/deployment-package/blockchain/runtime/nodes -name nohup.out | sort
tail -n 50 /opt/tds/deployment-package/blockchain/runtime/nodes/127.0.0.1/node0/nohup.out
```

正常情况下，日志里会看到节点初始化完成和运行中的字样。

## 9. 检查输出文件

查看输出目录：

```bash
cd /opt/tds/deployment-package/blockchain
find output -maxdepth 2 -type f | sort
```

预期至少有：

```text
output/.env.blockchain.local
output/certs/ca.crt
output/certs/sdk.crt
output/certs/sdk.key
output/certs/chain-account.pem
```

查看链输出配置：

```bash
cat /opt/tds/deployment-package/blockchain/output/.env.blockchain.local
```

预期会看到：

1. `TDS_DID_CONTRACT_REGISTRY_ADDRESS`
2. `TDS_BLOCKCHAIN_CONTRACT_NOTARY_ADDRESS`
3. `TDS_BLOCKCHAIN_CONTRACT_TOKEN_ADDRESS`
4. `TDS_BLOCKCHAIN_CONTRACT_WALLET_SETTLEMENT_ADDRESS`
5. `TDS_CHAIN_ACCOUNT_ADDRESS`

## 10. 给业务部署包提供什么

链部署完成后，要把两类内容给业务部署包：

### 10.1 证书文件

把这些文件复制给业务部署包：

```bash
ca.crt
sdk.crt
sdk.key
chain-account.pem
```

### 10.2 配置参数

把下面这些值回填到业务 `.env`：

```bash
TDS_BLOCKCHAIN_RPC_NODE=<链服务器IP>:20200
TDS_BLOCKCHAIN_GROUP=group0
TDS_DID_CONTRACT_REGISTRY_ADDRESS=<从 output/.env.blockchain.local 获取>
TDS_BLOCKCHAIN_CONTRACT_NOTARY_ADDRESS=<从 output/.env.blockchain.local 获取>
TDS_BLOCKCHAIN_CONTRACT_TOKEN_ADDRESS=<从 output/.env.blockchain.local 获取>
TDS_BLOCKCHAIN_CONTRACT_WALLET_SETTLEMENT_ADDRESS=<从 output/.env.blockchain.local 获取>
TDS_WALLET_SETTLEMENT_CONTRACT_ADDRESS=<从 output/.env.blockchain.local 获取>
TDS_WALLET_TOKEN_CONTRACT_ADDRESS=<从 output/.env.blockchain.local 获取>
TDS_CHAIN_ACCOUNT_ADDRESS=<从 output/.env.blockchain.local 获取>
```

## 11. 如果链和业务在同一台机器

如果链和业务容器部署在同一台服务器，业务 `.env` 推荐写：

```dotenv
TDS_BLOCKCHAIN_RPC_NODE=host.docker.internal:20200
TDS_BLOCKCHAIN_GROUP=group0
```

前提是业务容器 Compose 里保留了：

```yaml
extra_hosts:
  - "host.docker.internal:host-gateway"
```

当前部署包已经兼容这个写法。

## 12. 如果链和业务不在同一台机器

业务 `.env` 里改成链服务器内网地址：

```dotenv
TDS_BLOCKCHAIN_RPC_NODE=10.10.10.20:20200
TDS_BLOCKCHAIN_GROUP=group0
```

同时确认：

1. 链服务器防火墙已放通 `20200`
2. 如果多节点模拟，还要按需放通 `20201~20203`
3. 业务服务器能连通链服务器

连通性测试：

```bash
telnet 10.10.10.20 20200
```

或：

```bash
nc -zv 10.10.10.20 20200
```

## 13. 停止和重启联盟链

停止：

```bash
ps -ef | grep fisco-bcos | grep -v grep | awk '{print $2}' | xargs -r kill
```

强制停止：

```bash
ps -ef | grep fisco-bcos | grep -v grep | awk '{print $2}' | xargs -r kill -9
```

重新拉起：

```bash
cd /opt/tds/deployment-package/blockchain
bash ../../scripts/blockchain/deploy-centos7-chain.sh deploy
```

## 14. 常见问题

### 14.1 脚本下载 build_chain.sh 失败

先测试网络：

```bash
curl -I https://github.com
curl -I https://osp-1257653870.cos.ap-guangzhou.myqcloud.com
```

如果外网受限，需要让运维提前把 `build_chain.sh` 放到：

```text
/opt/tds/deployment-package/blockchain/runtime/build_chain.sh
```

### 14.2 wallet-service 镜像拉不下来

先登录仓库，再手工拉镜像：

```bash
docker login --username=<你的阿里云账号> crpi-uk2dt0zvrqi3waek.cn-beijing.personal.cr.aliyuncs.com
docker pull crpi-uk2dt0zvrqi3waek.cn-beijing.personal.cr.aliyuncs.com/tds0411/tds-wallet-service:amd64-latest
```

### 14.3 想把 1 节点改成 4 节点

改 `chain.env`：

```dotenv
FISCO_NODE_COUNT=4
```

然后重新执行：

```bash
cd /opt/tds/deployment-package/blockchain
bash ../../scripts/blockchain/deploy-centos7-chain.sh deploy
```

脚本会自动把旧目录备份后按新节点数重建。

### 14.4 怎么判断链已经“可给业务接入”

满足下面 3 条就可以：

1. `ps -ef | grep fisco-bcos` 能看到链进程
2. `output/certs/` 下 4 个证书文件齐全
3. `output/.env.blockchain.local` 里 4 个合约地址和链账户地址都已生成

## 15. 推荐最终目录

链服务器推荐目录：

```text
/opt/tds/
  ├── deployment-package/blockchain/
  │   ├── chain.env
  │   ├── build/contracts/
  │   ├── runtime/
  │   └── output/
  └── scripts/blockchain/
      ├── deploy-centos7-chain.sh
      └── deploy-local-chain.sh
```

业务服务器推荐目录：

```text
/opt/tds/
  └── deployment-package/business/
      ├── .env
      ├── conf/certs/
      └── docker-compose.yml
```
