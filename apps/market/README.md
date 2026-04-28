# TDS 数据市场平台

`apps/market` 是 V3.0 数据市场平台落地应用，现拆分为一个共享后端、一个后台管理端和一个蓝色用户端 marketplace。

## 1. 应用边界

```text
apps/market/backend          共享 Spring Boot 后端，保留旧 API 并提供 public / portal / admin 语义入口
apps/market/frontend         数据市场后台管理端（平台运营 / 运维 / 结算 / 审计）
apps/market/portal-frontend  数据资产市场用户端（蓝色 marketplace + 我的工作台）
apps/market/scripts          本地启动与验证脚本
```

### 用户端 `portal-frontend`

面向个人消费者、企业消费者和企业发布者，默认端口 `3002`。包含：

- `/`：蓝色 marketplace 首页、搜索、指标、精选资产、场景模块。
- `/datasets`：公开数据资产列表，支持关键词、主题域、价格模式、敏感级别筛选。
- `/datasets/[listingId]`：资产详情、样本摘要、字段字典、策略摘要、企业端脱敏详情快照、价格与交付说明、申请 CTA；公开 DTO 不暴露企业端内部 `detailUrl/detailApi`，只展示脱敏快照和企业显式标记为 `PUBLIC` 的公开详情链接。
- `/workspace`：我的工作台。
- `/workspace/orders`、`/workspace/deliveries`、`/workspace/identity`、`/workspace/billing`：用户侧订单、交付、可信身份、STS、钱包投影、账单。
- `/workspace/drafts`、`/workspace/drafts/new`：企业发布者资产草稿提交与维护；草稿先进入企业治理审批，审批通过后由市场端复核发布。
- `/login`、`/register`：用户登录和个人账号注册；公开注册只创建个人账号，企业/伙伴身份来自企业协同空间授权同步。

用户端不提供后台治理能力入口；Connector 运维、组织审批、平台结算管理和全局审计只属于管理端。

### 管理端 `frontend`

面向平台运营管理员、Connector 运维管理员、身份与结算管理员，默认端口 `3001`。包含：

- Dashboard / 数据市场后台管理控制台。
- Organizations / 入驻企业。
- Connectors / Connector 运维。
- Listings / 资产治理：冻结、恢复、下线、市场审核通过/驳回、重试可信空间建资产、重试企业端详情同步；仅在可信空间建资产与企业详情脱敏同步均成功后公开上架。
- Orders / 订单监管。
- Identity / 可信身份：VC、STS 和 可信数据空间底座钱包/交易/结算只读投影。
- Billing / 平台结算。
- Audit / 全局审计。
- `/login`：后台管理端登录；只有平台管理员会话可以进入管理控制台。

## 2. 后端 API 兼容与语义分层

旧接口继续可用：

```text
/api/data-market/*
```

新增语义入口：

```text
/api/data-market/public/*   公开市场浏览：overview、公开资产列表、资产详情（含企业端脱敏详情快照）
/api/data-market/portal/*   用户工作台：账号、上下文、订单、交付、身份、钱包投影、账单、资产草稿
/api/data-market/admin/*    后台管理：组织、Connector、资产治理、发布审核、可信空间建资产重试、身份、钱包投影、结算、审计
```

第一版 facade 复用 `MarketApplicationService` 与内存仓库，后续接入真实认证、VC / STS、Connector 交换和持久化时保持语义路径稳定。后台管理端优先调用 `/api/data-market/admin/**`，用户工作台优先调用 `/api/data-market/portal/**`。

## 3. 启动

后端：

```bash
bash apps/market/scripts/start-backend.sh
```

后台管理端：

```bash
bash apps/market/scripts/start-admin-frontend.sh
```

用户端：

```bash
bash apps/market/scripts/start-portal-frontend.sh
```

兼容脚本：

```bash
bash apps/market/scripts/start-frontend.sh
```

> `start-frontend.sh` 是后台管理端兼容别名，推荐新脚本中显式使用 `start-admin-frontend.sh`。

默认地址：

```text
后端：http://localhost:8097
后台管理端：http://localhost:3001
用户端：http://localhost:3002
Swagger：http://localhost:8097/swagger-ui.html
```

## 4. 校验

```bash
bash apps/market/scripts/verify.sh
```

校验应覆盖：

1. 后端 Maven 测试。
2. 后台管理端 Next.js 构建。
3. 用户端 Next.js 构建。

## 5. 容器镜像

后端镜像需要先打包 jar：

```bash
cd apps/market/backend
mvn -DskipTests package
docker build -t tds-market-backend:local .
```

后台管理端镜像：

```bash
cd apps/market/frontend
docker build -t tds-market-admin-frontend:local .
```

用户端镜像：

```bash
cd apps/market/portal-frontend
docker build -t tds-market-portal-frontend:local .
```

## 6. 后续生产硬化

当前版本已具备首版生产化闭环的本地可验证实现，根目录 `PRODUCTION_DATA_MARKET_ARCHITECTURE.md` 记录了生产架构图，`/api/data-market/admin/production-readiness` 会返回 PASS / WARN / BLOCKED / EXTERNAL_REQUIRED、相关配置键、整改提示和仍需生产接入的缺口。真实上线前仍建议继续补齐：

1. 将 `tds.market.persistence.mode=mysql` 作为部署默认，并完成 MyBatis mapper 对所有核心表的读写切换。
2. Redis/统一 IAM/SSO 接入，替换本地 bearer session 身份，并完成 OIDC/JWT 网关、统一登出、token 刷新和租户映射。
3. identity-service / trusted-space 真实 VC、STS、Contract、Transfer adapter，生产证书和密钥托管不得硬编码。
4. 可信数据空间底座钱包/交易/结算状态接口对接；底座内部可对接 wallet-service，市场侧只保存 `market_wallet_snapshot`、`market_settlement_snapshot`、billing mirror、`walletSettlementId`、traceId 和验签状态。
5. Connector management registry 与真实数仓 adapter。
6. 镜像上传在 Linux 构建/发布机执行，使用 `scripts/release/push-images-to-registry.sh` 生成镜像清单后再打部署包。
7. HA/K8s/备份恢复/生产监控。

真实业务闭环整改以 [数据市场真实业务闭环整改计划](/Users/guokemeng/own/code/dsp-connector/docs/roadmap/V3.0/数据市场真实业务闭环整改计划.md) 为主清单。完成任一整改项后，必须在该文档中勾选并补充验证记录。除模拟数仓外，生产链路中的身份、钱包、可信数据空间、Connector、交易和结算状态都必须走真实服务。


## 7. 生产级最小闭环（MVP Production）

本应用已补齐 V3.0 数据市场首版生产化闭环的本地可验证实现：

- `backend/src/main/resources/sql/schema.sql` / `init.sql`：MySQL 8 兼容核心表结构与种子数据，覆盖账号、会话、主体上下文、企业同步记录、Listing、订单、交换执行、交付、VC/STS、账单展示台账、审计、Outbox、Retry、幂等。
- `application.yml`：默认 memory demo 模式可直接运行；`SPRING_PROFILES_ACTIVE=mysql` 使用 MySQL profile 和 SQL 初始化。
- Portal / Admin API 统一使用 `Authorization: Bearer <market-session-token>`，后端从 `market_session` 读取当前登录账号，拒绝通过 query/body `accountId` 冒充其他账号。
- 前端不再内置 demo token 默认值；本地开发可通过页面登录：
  - 管理端登录名：`market-admin`
  - 用户端登录名：`lisi`
- 前端构建与镜像不接受公开 token 兜底；所有会话 token 必须由登录接口签发并存入浏览器本地会话。
- Enterprise sync API：
  - `POST /api/data-market/integration/enterprise/assets/sync` 接收 `market.enterprise.asset-published.v1`。
  - `POST /api/data-market/integration/enterprise/memberships/sync` 接收 `market.enterprise.membership-authorized.v1`。
  - 需要 `X-Market-Service-Token`，默认 `market-dev-service-token`。
- 企业资产发布流程：市场用户提交草稿 → 企业协同空间审批 → 市场接收 `asset-published.v1` → 管理端市场复核 → 调用可信数据空间 `createAsset` adapter → 抓取企业端详情 URL/API 并脱敏入市场详情快照。
- Trusted-space 首版采用 mock adapter 语义：资产复核通过写 `TRUSTED_SPACE_CREATE_ASSET` outbox，订单创建/审批先校验当前代表主体有效身份，再写 exchange intent + outbox；STS/transfer 结果通过幂等 handler 更新 exchange、delivery、billing、audit。
- 管理端与用户端端口已拆分：Admin `3001`，Portal `3002`。

本地验证：

```bash
bash apps/market/scripts/verify.sh
bash apps/market/scripts/demo-production-flow.sh
# 如需跳过 docker MySQL 合同验证：
MARKET_SKIP_MYSQL_CONTRACT=1 bash apps/market/scripts/demo-production-flow.sh
```

可选容器依赖：

```bash
cd apps/market
docker compose up --build
```

> 当前实现保持真实数仓/Connector、identity-service 和可信数据空间底座钱包/交易/结算状态接口替换点，但不接真实数仓、不做真实资金清结算；接入真实 adapter 时应保持 `market_order`、`market_sts_grant`、`market_exchange_execution`、`market_delivery_record`、`market_audit_record`、`market_billing_record`、`market_wallet_snapshot`、`market_settlement_snapshot` 的核心流程不变。
