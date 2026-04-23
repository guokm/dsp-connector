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
- `/datasets/[listingId]`：资产详情、样本摘要、字段字典、策略摘要、价格与交付说明、申请 CTA。
- `/workspace`：我的工作台。
- `/workspace/orders`、`/workspace/deliveries`、`/workspace/identity`、`/workspace/billing`：用户侧订单、交付、可信身份、账单。
- `/workspace/drafts`、`/workspace/drafts/new`：企业发布者资产草稿提交与维护。

用户端不提供后台治理能力入口；Connector 运维、组织审批、平台结算管理和全局审计只属于管理端。

### 管理端 `frontend`

面向平台运营管理员、Connector 运维管理员、身份与结算管理员，默认端口 `3001`。包含：

- Dashboard / 数据市场后台管理控制台。
- Organizations / 入驻企业。
- Connectors / Connector 运维。
- Listings / 资产治理。
- Orders / 订单监管。
- Identity / 可信身份。
- Billing / 平台结算。
- Audit / 全局审计。

## 2. 后端 API 兼容与语义分层

旧接口继续可用：

```text
/api/data-market/*
```

新增语义入口：

```text
/api/data-market/public/*   公开市场浏览：overview、公开资产列表、资产详情
/api/data-market/portal/*   用户工作台：账号、上下文、订单、交付、身份、账单、资产草稿
/api/data-market/admin/*    后台管理：组织、Connector、资产治理、订单、身份、结算、审计
```

第一版 facade 复用 `MarketApplicationService` 与内存仓库，后续接入真实认证、VC / STS、Connector 交换和持久化时保持语义路径稳定。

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

## 6. 后续生产化

当前后端使用内存仓库，适合演示和联调。生产化时建议补齐：

1. MySQL 表结构和 MyBatis / MyBatis-Plus repository。
2. Redis 会话和幂等。
3. 平台统一账号真实认证与 portal / admin 权限隔离。
4. identity-service VC / STS 真实调用。
5. wallet-service 账单与分账真实调用。
6. Connector management client registry。
