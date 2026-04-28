# TDS 数据市场平台项目档案 (MARKET AGENT)

> 更新时间：2026-04-26
> 本文件是 `apps/market` 的长期上下文入口。凡是修改数据市场平台账号、组织、Connector、市场目录、订单、身份、账单、审计、前端路由或脚本，必须同步更新本文件。

## 1. 模块定位

`apps/market` 是 TDS V3.0 数据市场平台的应用模块。

它负责把多个入驻企业 Connector 发布的数据资产，聚合成统一的数据市场，并提供平台账号、入驻企业、Connector 注册、市场资产目录、市场订单、可信身份、账单结算和审计运营能力。

目录结构：

```text
apps/market
  backend   Spring Boot 数据市场后端
  frontend         Next.js + Ant Design 数据市场后台管理端
  portal-frontend  Next.js + Ant Design 蓝色数据资产市场用户端
  scripts          启动与校验脚本
```

## 2. 与现有模块的关系

1. `apps/market` 是平台级数据市场，不替代 Connector。
2. `apps/enterprise-space` 是入驻企业在平台内的企业协同工作台，负责企业内部发布、审批、伙伴、订阅和治理。
3. `services/edc-connector` 负责 Catalog、Negotiation、Transfer、DID 节点目录和底座审计，不承担用户注册。
4. `services/identity-service` 是 DID / VC / STS 的权威签发、校验和撤销边界。
5. `services/wallet-service` 是钱包主账本边界；数据市场通过可信数据空间底座统一接口读取钱包、交易和结算权威投影，只保存账单、结算镜像、walletSettlementId、traceId 和验签状态。

## 3. 当前实现范围

后端当前保留内存模式用于快速演示，同时已接入 MyBatis-Plus / MySQL 持久化模式用于生产验证。它已经覆盖：

1. 平台账号和代表身份上下文。
2. 入驻企业、组织成员和伙伴关系。
3. Connector 注册、健康检查、VC 签发、Catalog 同步、暂停和激活。
4. 多 Connector 市场资产目录。
5. 市场订单、审批、STS、交换执行和账单生成。
6. VC / STS 快照治理。
7. 审计查询。
8. public / portal / admin 语义 API facade：旧 `/api/data-market/*` 保持兼容，新用户端使用 `/api/data-market/public/*` 与 `/api/data-market/portal/*`，后台管理可使用 `/api/data-market/admin/*`。

生产部署默认应使用 `spring.profiles.active=mysql` 与 MyBatis-Plus 持久化；领域 API 和前端页面保持兼容。

## 4. 运行入口

后端默认端口：

```text
8097
```

后台管理端默认端口：

```text
3001
```

用户端默认端口：

```text
3002
```

生产部署中，后台管理端和用户端浏览器请求必须走同源 `/api/data-market/*`，由部署包前端 Nginx 网关代理到 Docker 内网 `tds-market-backend:8097`，不要把 `localhost:8097` 或服务器后端端口编进浏览器产物。

后台管理端和用户端都必须通过登录页获取市场会话 token；前端请求层不得内置 demo token 默认值，也不得通过 `NEXT_PUBLIC_MARKET_TOKEN` 或镜像 ARG/ENV 暴露会话兜底。

常用脚本：

```bash
bash apps/market/scripts/start-backend.sh
bash apps/market/scripts/start-admin-frontend.sh
bash apps/market/scripts/start-portal-frontend.sh
bash apps/market/scripts/start-frontend.sh  # 兼容别名，指向后台管理端
bash apps/market/scripts/verify.sh
```

后端 Swagger 入口：

```text
http://localhost:8097/swagger-ui.html
http://localhost:8097/v3/api-docs
```

## 5. 业务硬规则

1. 个人可以注册平台账号，但不能自助注册成任意企业员工或伙伴机构用户。
2. 企业协同空间可以做企业授权式开户、邀请、同步，不能开放任意公网自助入企。
3. Connector 不能承担用户注册、企业成员注册或伙伴用户注册。
4. Connector 入驻必须绑定 ownerOrgId、participantId、connectorDid、protocolAddress 和可信状态。
5. 市场目录只能展示资产名片和策略摘要，不能暴露 AssetDataAddress、数据库地址、账号密码、API Token、内部 SQL 或真实数据源路径。
6. VC / STS 权威边界在 identity-service；当前内存实现只是市场 API 演示口径，生产必须切回 identity-service。
7. 钱包主账本在 wallet-service，但市场生产查询入口必须优先走可信数据空间底座统一权威接口；市场账单只能保存业务镜像、walletSettlementId、traceId、验签状态和只读快照。
8. 每次组织、Connector、目录、订单、身份、交换和账单关键动作都要写审计。
9. 用户端 `portal-frontend` 不得出现 Connector 运维、组织审批、平台结算管理、全局审计等后台管理入口；这些能力只保留在 `frontend` 后台管理端。
10. 用户端公开资产市场可以匿名浏览；工作台、订单、交付、身份、账单、草稿和资产申请必须使用当前登录账号与其主体上下文。
11. 后台管理端浏览器调用优先使用 `/api/data-market/admin/**` 语义入口；旧 `/api/data-market/*` 只保留兼容和少量尚未迁移的治理动作。
12. 企业用户在市场端提交资产草稿后，市场只能等待企业协同空间治理审批事件；不得替代企业端审批。企业审批通过后，市场后台再做复核、调用可信数据空间 createAsset，并只抓取/保存企业端资产详情的脱敏展示快照；仅明确公开的详情链接可返回给用户，内部 detailUrl/detailApi 不得泄漏。
13. 市场端可展示可信数据空间底座返回的钱包/交易/结算投影和结算引用，但不得在本域内执行真实充值、扣款、分账或清结算。
14. 真实业务闭环整改以 V3.0 [数据市场真实业务闭环整改计划](/Users/guokemeng/own/code/dsp-connector/docs/roadmap/V3.0/数据市场真实业务闭环整改计划.md) 为主清单；完成一项整改并验证后，必须同步勾选该文档。
15. 除模拟数仓外，生产 profile 不允许使用本地身份、钱包、可信空间、Connector mock；身份以 identity-service 为准，钱包、交易、交换和结算状态以可信数据空间底座权威接口为准。

## 6. 文档维护

涉及 V3.0 市场架构、数据模型、API 或现有模块改造时，必须同步更新：

1. [V3.0 详细设计](/Users/guokemeng/own/code/dsp-connector/docs/roadmap/V3.0/数据市场平台详细设计与现有功能改造.md)
2. [V3.0 真实业务闭环整改计划](/Users/guokemeng/own/code/dsp-connector/docs/roadmap/V3.0/数据市场真实业务闭环整改计划.md)
3. [V3.0 文档索引](/Users/guokemeng/own/code/dsp-connector/docs/roadmap/V3.0/README.md)
4. 根目录 [AGENT.md](/Users/guokemeng/own/code/dsp-connector/AGENT.md)
