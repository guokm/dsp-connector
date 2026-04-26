# TDS 可信数据空间

本仓库是面向生产级数据流通场景的可信数据空间 Monorepo，覆盖企业应用、EDC 连接器、可信身份、钱包结算、联盟链存证、业务 SDK、内部控制台、演示联调和交付部署资产。

## 目录结构

```text
apps/
  internal-console/      # 内部运营控制台，Vue 3 + Vite
  enterprise-space/      # 企业统一身份与内外部协同门户

services/
  edc-connector/         # EDC 可信数据空间底座运行时
  identity-service/      # DID / VC / 可信身份服务
  wallet-service/        # 用户钱包、充值和分账服务

packages/
  tds-business-sdk/      # 业务系统 Java SDK

infra/
  blockchain/            # FISCO BCOS、本地链、合约和链底层资产
  sql/                   # 全局初始化 SQL

tools/
  mock-warehouse/        # 本地模拟数仓

scripts/                 # 发布、部署、本地启动、链部署和演示脚本，按子目录分类
docs/                    # 当前文档和生产路线图
```

## 常用命令

```bash
# 底座双节点演示
bash scripts/demo/demo-flow.sh

# 本地一键启动
bash scripts/local/deploy.sh

# 推送 Linux 镜像到阿里云 ACR
ACR_REGISTRY=crpi-xxx.cn-beijing.personal.cr.aliyuncs.com \
ACR_NAMESPACE=tds0411 \
ACR_USERNAME=<username> \
ACR_PASSWORD=<password> \
IMAGE_TAG=v1.0.0 \
TARGET_PLATFORM=linux/amd64 \
bash scripts/release/push-images-to-acr.sh

# 生成生产部署包
bash scripts/release/package-production-deploy.sh

# 本地发起服务器一键部署
TDS_ENV_FILE=/path/to/production.env bash scripts/server/deploy-linux-oneclick.sh <linux-host>

# 开启或关闭链写入
bash scripts/blockchain/blockchain-mode.sh on
bash scripts/blockchain/blockchain-mode.sh off
bash scripts/blockchain/blockchain-mode.sh status

# 企业应用构建验证
bash apps/enterprise-space/scripts/verify.sh

# 企业协同空间前端
cd apps/enterprise-space/frontend
NEXT_PUBLIC_API_BASE_URL=http://localhost:8096 npm run dev -- --hostname 0.0.0.0 --port 3000

# 生产 P0 配置和脚本基线检查
bash scripts/server/verify-production-readiness.sh

# 单独构建核心模块
mvn -q -DskipTests package -f services/edc-connector/pom.xml
mvn -q -DskipTests package -f services/wallet-service/pom.xml
mvn -q -DskipTests package -f services/identity-service/pom.xml
mvn -q -DskipTests package -f packages/tds-business-sdk/pom.xml
npm run build --prefix apps/internal-console
```

## 文档入口

1. [AGENT.md](/Users/guokemeng/own/code/dsp-connector/AGENT.md)：项目全局上下文、边界规则和验证入口
2. [docs/README.md](/Users/guokemeng/own/code/dsp-connector/docs/README.md)：文档目录索引
3. [docs/current/README.md](/Users/guokemeng/own/code/dsp-connector/docs/current/README.md)：当前底座能力、接口和部署说明
4. [docs/roadmap/README.md](/Users/guokemeng/own/code/dsp-connector/docs/roadmap/README.md)：生产级建设蓝图和实施计划
5. [docs/current/security/生产级P0基线与验证.md](/Users/guokemeng/own/code/dsp-connector/docs/current/security/生产级P0基线与验证.md)：生产模式、启动护栏、观测和验证口径

## 企业协同空间身份与钱包入口

企业协同空间已提供用户侧和治理侧可信身份/钱包视图：

1. `/identity`：我的可信身份，展示本机构 DID、VC 凭证、到期提醒、校验状态、续期申请和 STS 授权。
2. `/wallet`：我的钱包，展示 wallet-service 快照或本地 `wallet_settlement_record` 兜底余额、结算流水筛选、对账、导出和复核入口。
3. `/partners`：伙伴接入页包含“可信身份”和“机构钱包”页签，用于平台或伙伴管理员查看机构 DID、VC、STS、钱包账号、分账比例、对账和复核动作。
4. `/governance`：治理中心包含可信凭证到期扫描、钱包结算对账和人工复核处理入口。

钱包余额优先来自 `wallet-service` 同步到 `wallet_account_snapshot` 的展示快照；底座不可用时降级为 `LOCAL_LEDGER`，页面和接口必须保留来源标识，不得把本地台账汇总伪装为钱包主账本。
