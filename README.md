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
  blockchain/            # FISCO BCOS、本地链、合约和链部署脚本
  sql/                   # 全局初始化 SQL

tools/
  mock-warehouse/        # 本地模拟数仓

scripts/                 # 项目级启动、演示、链模式和镜像推送脚本
docs/                    # 当前文档、生产路线图和历史归档
```

## 常用命令

```bash
# 底座双节点演示
bash scripts/demo-flow.sh

# 开启或关闭链写入
bash scripts/blockchain-mode.sh on
bash scripts/blockchain-mode.sh off
bash scripts/blockchain-mode.sh status

# 企业应用构建验证
bash apps/enterprise-space/scripts/verify.sh

# 生产 P0 配置和脚本基线检查
bash scripts/verify-production-readiness.sh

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
5. [docs/current/生产级P0基线与验证.md](/Users/guokemeng/own/code/dsp-connector/docs/current/生产级P0基线与验证.md)：生产模式、启动护栏、观测和验证口径
