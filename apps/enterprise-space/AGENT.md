# 企业空间应用项目档案 (ENTERPRISE-SPACE AGENT)

> 更新时间：2026-04-22
> 本文件记录 `apps/enterprise-space` 的长期上下文、业务规则和维护约束。凡是修改本模块的后端服务、前端页面、SQL、身份规则、审批状态机、订阅回调或可信校验逻辑，必须同步更新本文件。

## 1. 模块定位

`apps/enterprise-space` 是 TDS 可信数据空间底座之上的企业应用层，定位为：

`企业统一身份中心 + 内外部协同门户`

它不替代 `edc-connector`、`wallet-service` 或 `identity-service`，而是把底座能力包装成企业用户、外部伙伴和运营人员能直接使用的业务门户。

当前面向对象：

1. 企业内部员工
2. 外部伙伴用户
3. 租户管理员
4. 数据运营人员
5. 审批人员
6. 平台治理人员

## 2. 技术基线

后端：

1. Java 21
2. Spring Boot 3.4.7
3. Spring Security 6
4. MyBatis-Plus
5. MySQL 8
6. Redis
7. Spring Scheduler
8. `tds-business-sdk`

前端：

1. Next.js
2. React 19
3. TypeScript
4. Ant Design
5. 本模块当前不依赖 `@ant-design/pro-components` 和 `@ant-design/charts`；首页图表使用轻量 SVG/CSS 实现，避免菜单页面 dev 首次编译过慢。

默认运行入口：

1. 后端端口：`8096`
2. 后端 Swagger：`http://localhost:8096/swagger-ui.html`
3. 前端端口：`3000`
4. 前端登录页：`http://localhost:3000/login`
5. 生产部署前端通过同源 `/api/enterprise-space/*` 访问后端，由部署包前端 Nginx 网关代理到 `tds-enterprise-backend:8096`，不要把 `localhost:8096` 编进浏览器产物。

## 3. 模块边界

### 3.1 本模块负责

1. 企业员工和外部伙伴统一登录
2. 租户、组织、部门、岗位、角色、权限和应用绑定
3. 本地账号、LDAP、OIDC/OAuth2 身份源配置与登录
4. 门户首页、数据目录、数据申请、资产发布和审批协同
5. 申请详情、申请项、附件和执行记录
6. 订阅任务、回调端点、回调日志、自动重试和使用记录
7. 治理中心，包括补偿任务、钱包结算、目录治理和可信身份治理
8. 可信签发方、VC 凭证、STS 授权的业务台账和页面操作
9. 通过 `tds-business-sdk` 调用 TDS 底座，不直接复刻 EDC 协议模型

### 3.2 本模块不负责

1. EDC 原生资产、策略、合同谈判和传输状态机的底层实现
2. FISCO BCOS 合约、链节点、链部署脚本和链上 ABI 演进
3. 钱包主档、充值、分账存证的服务端所有权
4. TDS 身份主档和 VC 凭证签发服务的底层所有权
5. Mock Warehouse 的样例数据和接收队列实现

这些职责分别属于 `edc-connector`、`blockchain`、`wallet-service`、`identity-service` 和 `tools/mock-warehouse`。

## 4. 后端分层

后端采用 `app / foundation / domain` 三层模型：

1. `app`
   启动类、Web 配置、过滤器、Controller 和全局异常处理。
2. `foundation`
   统一返回体、分页、异常、安全、租户上下文、TDS 集成、补偿、钱包结算协调、Redis 会话。
3. `domain`
   按业务域拆分，包括 `identity`、`tenant`、`partner`、`catalog`、`asset`、`applicationform`、`portal`、`workflow`、`subscription`、`audit`、`trust`、`workspace`。

Controller 只接收入参和声明接口，业务编排必须下沉到 application service，数据库访问必须收口到 repository / mapper。

## 5. 当前核心领域

### 5.1 `identity`

负责登录、登出、刷新令牌、当前用户、菜单权限和身份源登录。

当前规则：

1. 本地账号登录支持企业员工和外部伙伴。
2. LDAP 身份源支持直接 bind，也支持 manager 搜索后 bind。
3. OIDC/OAuth2 身份源走授权码回调，`state` 使用一次性登录票据号。
4. 跳转式身份源必须先调用 `/api/enterprise-space/iam/idp/authorize` 创建登录票据。
5. 回调入口 `/api/enterprise-space/iam/idp/callback` 只接受未使用、未过期票据。
6. 模拟回调用于本地联调，真实 OIDC/OAuth2 回调必须通过 token/userinfo 或 id_token 解析外部用户。
7. 外部身份认证成功后，必须映射到本地企业账号或伙伴账号，不能只凭外部身份自动创建高权限用户。
8. access token 前缀为 `esa-`，refresh token 前缀为 `esr-`。

### 5.2 `tenant`

负责租户、部门、员工、角色、权限、身份源配置和应用绑定。

当前规则：

1. 菜单和按钮权限从角色的 `permissionCodes` 解析。
2. 前端导航依赖后端菜单和本地路由配置共同工作。
3. 身份源配置写在租户域，但登录编排归 `identity` 域。

### 5.3 `partner`

负责外部伙伴机构、伙伴用户、邀请和认证。

当前规则：

1. 伙伴机构访问可信数据空间能力前，必须有 DID。
2. 伙伴机构身份同步状态必须是 `SYNCED / ACTIVE / READY` 之一。
3. 可用 VC 凭证是伙伴访问目录、申请、发布、订阅和交换的前置条件。

### 5.4 `catalog`

负责业务化目录缓存、目录查询、详情展示、目录治理和策略合同模板。

当前规则：

1. 目录列表查询必须先经过 `TrustAccessGuardService.requireCurrentUserTrustedAccess`。
2. 普通目录查询默认排除 `OFFLINE` 资产。
3. `viewScope=APPLY` 只展示 `governanceStatus=ACTIVE` 且 `applyStatus=OPEN` 的资产。
4. `viewScope=APPROVE` 展示 `ACTIVE` 且 `applyStatus` 为 `APPROVAL_REQUIRED / OPEN` 的资产。
5. `viewScope=PUBLISH` 按当前用户显示名匹配 provider，用于“我可发布/我发布的”视图。
6. 冻结资产：`governanceStatus=FROZEN`，`applyStatus=CLOSED`，保留可见但不可新申请。
7. 下线资产：`governanceStatus=OFFLINE`，`applyStatus=CLOSED`，普通目录隐藏。
8. 恢复资产：`governanceStatus=ACTIVE`，`applyStatus=OPEN`。
9. 每次治理动作必须写 `catalog_asset_governance_record` 和审计日志。
10. 策略/合同模板维护在 `catalog_policy_contract_template`，支持 `POLICY / CONTRACT` 类型和 `ENABLED / DISABLED` 状态。

### 5.5 `portal` 与 `applicationform`

负责门户里的发布单、申请单、申请详情、申请项、附件和执行记录。

当前规则：

1. 创建资产发布单后自动创建 `ASSET_PUBLISH` 审批实例。
2. 创建数据申请单前，伙伴用户必须通过可信访问校验。
3. 数据申请创建后自动写默认申请项。
4. 数据申请创建后自动写一条执行记录：
   - `executionType=SUBSCRIPTION` 时状态为等待审批后创建订阅任务
   - 其他情况按 `EXCHANGE` 等待审批后发起交换
5. 申请详情必须展示可信凭证编号、STS 授权编号和信任状态。
6. 申请详情必须聚合申请项、附件、执行记录、合同、传输和订阅信息。

### 5.6 `workflow`

负责审批实例、审批任务和审批动作。

当前规则：

1. 资产发布审批通过后，必须再次校验伙伴可信访问，再调用底座发布链路。
2. 数据申请一级审批通过后流转到“合规审批”。
3. 数据申请终审通过后，按申请单 `executionType` 分流：
   - `SUBSCRIPTION`：创建订阅任务，申请执行状态进入“订阅中”
   - 非 `SUBSCRIPTION`：调用底座交换链路，申请执行状态进入“交换中”
4. 订阅创建前必须校验伙伴对 `tds-subscription-api` 的可信访问。
5. 交换发起前必须校验伙伴对 `tds-exchange-api` 的可信访问。
6. 驳回、打回、转办、加签必须写审批动作和审计日志。
7. 非平台管理员只能查看同租户审批实例。

### 5.7 `subscription`

负责订阅任务、回调端点、回调日志、自动重试和使用记录。

当前规则：

1. 审批通过的订阅申请由 `SubscriptionRepository.createTaskForApprovedApplication` 创建订阅任务。
2. `SubscriptionCallbackDispatcher.executeNow` 会立即发送回调并记录投递结果。
3. 回调地址包含 `example.com` 且 `enterprise.callback.simulate-example-endpoint=true` 时，默认模拟 `HTTP 200`，用于本地联调。
4. 回调成功后调用 `WalletSettlementCoordinator.settleSubscriptionDelivery` 触发钱包结算。
5. 回调失败会写 `nextRetryAt`，定时任务只处理失败、到期且未超过最大次数的记录。
6. 手工重试入口必须复用同一套回调分发逻辑。

### 5.8 `trust`

负责企业应用层可信身份治理。

当前规则：

1. `TrustManagementService.refreshIssuerStatus` 调用底座身份服务刷新 trusted issuer 状态；底座不可用时写本地 `LOCAL_FALLBACK / OBSERVING` 状态。
2. VC 签发优先调用 `identity-service`；失败时写本地 `ISSUE_FAILED` 凭证记录用于排障。
3. VC 校验优先调用底座；底座不可用时执行本地状态校验并写 `LOCAL_VALID / LOCAL_INVALID`。
4. VC 撤销优先调用底座；失败时本地先置为 `REVOKED_LOCAL / LOCAL_REVOKED`，保护业务入口。
5. STS 授权只允许基于可用 VC 凭证签发，签发、校验、撤销必须通过 `TdsIdentityClient -> TdsTypedSpaceClient -> Connector /tds/identity/sts* -> identity-service`；企业侧本地 `sts_access_grant` 只保留业务镜像、审计和页面查询，不再自行生成权威 Bearer token。
6. `TrustAccessGuardService` 是所有触达可信数据空间能力的伙伴访问守卫，不能绕过。
7. 内部员工走企业 IAM 信任域旁路，但仍需保留审计上下文。
8. 用户侧 `/identity`、`/wallet` 已接入可信身份、VC、STS、钱包快照和本地结算底账；钱包余额优先展示 wallet-service 快照，不可用时必须标记为 `LOCAL_LEDGER` 兜底来源。
9. `GET /api/enterprise-space/me/trust-profile`、`GET /api/enterprise-space/me/wallet` 是业务用户唯一入口，前端不得直连 `identity-service` 或 `wallet-service`。
10. 伙伴机构可信身份和机构钱包通过 `/api/enterprise-space/partner-organization/{partnerOrgId}/trust-profile`、`/wallet` 聚合，伙伴用户只能访问本机构数据。
11. 刷新可信身份、校验 VC、申请续期、同步钱包、导出钱包和申请结算复核都必须写操作审计。
12. `trust_subject_profile` 是企业空间可信主体业务快照，`TrustProfileQueryService` 每次聚合内部/伙伴可信身份时必须刷新该表。
13. VC 到期扫描由 `TrustCredentialExpiryReminder` 执行，命中 30 天内过期凭证时必须通知平台管理员并写操作审计。
14. `wallet_account_snapshot` 只保存 wallet-service 展示快照，不承担钱包主账本职责。
15. `wallet_settlement_review_request` 是结算异常人工复核入口；用户侧、伙伴侧提交复核后，结算台账应进入 `MANUAL_REVIEW` 口径，治理中心处理闭环。
16. `wallet_billing_statement` 是企业空间账单中心表，只汇总 `wallet_settlement_record` 可见台账，不直接改写 wallet-service 余额。
17. `wallet_settlement_export_record` 记录结算单、发票等导出动作；导出必须写操作审计，文件对象可使用内部对象标识，不在企业空间存私密账本原件。
18. `wallet_settlement_appeal_request` 是异常申诉入口；用户侧申诉必须关联结算台账，提交后同步把台账标记为 `MANUAL_REVIEW`。
19. `wallet_settlement_rule` 承载企业空间的财务制度配置，包括主体类型、币种、账期周期、分账比例、最低结算金额、自动对账和多币种开关；它不能替代 wallet-service 的真实分账账本。
20. 治理中心的钱包结算页必须同时展示台账、复核、账单、导出、申诉、规则和机构/用户/应用三级钱包视图，写接口必须限定平台管理员、伙伴管理员、治理、钱包或财务角色。

## 6. 安全、会话与幂等

### 6.1 请求上下文

1. `RequestContextFilter` 负责解析 Bearer token、租户、用户、角色和 requestId。
2. `ApiAccessControlFilter` 按 `enterprise.security.require-authentication` 控制业务接口鉴权。
3. Swagger、OpenAPI、OPTIONS、actuator 等联调入口默认放行。
4. 响应必须暴露 `X-Request-Id`，便于前端、网关和日志系统串联排障。
5. 后端暴露 Actuator `health / info / metrics / prometheus`。
6. `enterprise.production-mode=true` 时，`EnterpriseProductionReadinessGuard` 会拒绝未开启认证、未开启 MFA、模拟回调、默认 TDS API Key、默认数据库密码和缺失底座地址等配置。

### 6.2 会话存储

1. `RedisEnterpriseSessionStore` 是 access token 的优先存储。
2. `RedisEnterpriseRefreshTokenStore` 是 refresh token 的优先存储。
3. MySQL 仍作为最终持久化和兜底。
4. Redis 不可用时，登录、鉴权和刷新不能中断，只退化到 DB 查询并记录 warn。
5. 登出必须删除 access token，并撤销与该 access token 关联的 refresh token。

### 6.3 写请求幂等

1. `IdempotencyFilter` 只处理 `POST / PUT / PATCH / DELETE`。
2. 客户端传 `X-Idempotency-Key` 时启用幂等保护。
3. Redis key 由租户、用户、HTTP 方法、路径和幂等 key 组成。
4. 默认 TTL 为 `enterprise.security.idempotency-ttl-seconds=600`。
5. 重复提交返回 HTTP `409`，响应体 code 为 `"409"`。
6. Redis 不可用时自动放行，避免基础设施异常阻断主链路。

## 7. 数据库与 SQL 规则

默认数据库：`escb`

SQL 文件：

1. `backend/src/main/resources/sql/schema.sql`
2. `backend/src/main/resources/sql/init.sql`

本模块新增或维护的关键表包括：

1. `catalog_asset_cache`
2. `catalog_asset_governance_record`
3. `catalog_policy_contract_template`
4. `trusted_issuer_registry`
5. `trusted_identity_credential`
6. `sts_access_grant`
7. `trust_subject_profile`
8. `wallet_account_snapshot`
9. `wallet_settlement_record`
10. `wallet_settlement_review_request`
11. `data_application_order`
12. `application_item`
13. `application_attachment`
14. `application_execution_record`
15. `workflow_template`
16. `workflow_instance`
17. `workflow_task`
18. `subscription_task`
19. `subscription_endpoint`
20. `subscription_callback_log`
21. `user_session_token`
22. `user_refresh_token`
23. `login_ticket`

SQL 维护规则：

1. 新表必须写入 `schema.sql`。
2. 关键字段扩展必须提供向前兼容 `alter table ... add column` 语句。
3. 初始化菜单、身份源、模板、样例数据必须写入 `init.sql`。
4. 状态枚举变更必须同步更新后端 VO/DTO、前端类型和页面显示。

## 8. 前端页面与 API 封装

前端目录：`apps/enterprise-space/frontend`

核心路由：

1. `/login`
2. `/login/callback`
3. `/home`
4. `/catalog`
5. `/applications`
6. `/publish`
7. `/approvals`
8. `/subscriptions`
9. `/identity`
10. `/wallet`
11. `/tenant`
12. `/partners`
13. `/governance`
14. `/audit`

API 封装规则：

1. 页面禁止直接写 `fetch`，必须通过 `src/lib/api/*`。
2. 类型统一维护在 `src/lib/types.ts`。
3. 登录、身份源和回调接口放 `src/lib/api/auth.ts`。
4. 目录接口放 `src/lib/api/catalog.ts`。
5. 治理中心接口放 `src/lib/api/governance.ts`。
6. 订阅接口放 `src/lib/api/subscription.ts`。
7. 用户侧可信身份和钱包接口放 `src/lib/api/identity-wallet.ts`。
8. 新增后端字段必须同步补 TypeScript 类型，不允许依赖 `any` 绕过。

前端性能规则：

1. `npm run dev` 通过 `frontend/scripts/dev-with-warmup.mjs` 启动 Next dev，并在 Ready 后预热 `/home`、`/catalog`、`/applications`、`/publish`、`/approvals`、`/tenant`、`/partners`、`/identity`、`/wallet`、`/subscriptions`、`/governance`、`/audit`，避免左侧菜单首次点击时才触发路由编译。
2. `ConsoleShell` 会在浏览器空闲时预取菜单路由，并用 5 分钟 `sessionStorage` 缓存菜单和通知数据；修改菜单、通知或路由逻辑时必须同步检查这段缓存和预取逻辑。
3. 首页和菜单页不要重新引入重量级图表库；确需引入时必须说明首屏和 dev 编译影响，并同步更新本文件。

治理中心当前包含：

1. 补偿任务
2. 钱包结算
3. 钱包结算人工复核
4. 可信签发方
5. VC 凭证生命周期和到期扫描
6. STS 访问授权
7. 目录冻结、下线、恢复
8. 策略/合同模板维护

## 9. 关键后端接口

身份与会话：

1. `POST /api/enterprise-space/iam/login`
2. `POST /api/enterprise-space/iam/logout`
3. `POST /api/enterprise-space/iam/refreshToken`
4. `POST /api/enterprise-space/iam/idp/list`
5. `POST /api/enterprise-space/iam/idp/authorize`
6. `POST /api/enterprise-space/iam/idp/mockCallback`
7. `POST /api/enterprise-space/iam/idp/callback`

目录：

1. `POST /api/enterprise-space/catalog/list`
2. `GET /api/enterprise-space/catalog/detail`

目录治理：

1. `POST /api/enterprise-space/catalog-governance/freeze`
2. `POST /api/enterprise-space/catalog-governance/offline`
3. `POST /api/enterprise-space/catalog-governance/restore`
4. `POST /api/enterprise-space/catalog-governance/records/list`
5. `POST /api/enterprise-space/catalog-governance/template/list`
6. `POST /api/enterprise-space/catalog-governance/template/save`
7. `POST /api/enterprise-space/catalog-governance/template/enable`
8. `POST /api/enterprise-space/catalog-governance/template/disable`

可信身份治理：

1. `GET /api/enterprise-space/trust/issuer/status`
2. `POST /api/enterprise-space/trust/issuer/list`
3. `POST /api/enterprise-space/trust/issuer/save`
4. `POST /api/enterprise-space/trust/credential/list`
5. `POST /api/enterprise-space/trust/credential/issue`
6. `POST /api/enterprise-space/trust/credential/verify`
7. `POST /api/enterprise-space/trust/credential/revoke`
8. `POST /api/enterprise-space/trust/credential/expiry-scan`
9. `POST /api/enterprise-space/trust/sts/list`
10. `POST /api/enterprise-space/trust/sts/issue`

钱包结算治理：

1. `POST /api/enterprise-space/wallet-settlement/list`
2. `POST /api/enterprise-space/wallet-settlement/summary`
3. `POST /api/enterprise-space/wallet-settlement/reconcileAll`
4. `POST /api/enterprise-space/wallet-settlement/review/list`
5. `POST /api/enterprise-space/wallet-settlement/review/resolve`

用户侧可信身份与钱包：

1. `GET /api/enterprise-space/me/trust-profile`
2. `POST /api/enterprise-space/me/trust-profile/refresh`
3. `POST /api/enterprise-space/me/credential/verify`
4. `POST /api/enterprise-space/me/credential/renew-request`
5. `GET /api/enterprise-space/me/sts-grants`
6. `GET /api/enterprise-space/me/wallet`
7. `POST /api/enterprise-space/me/wallet/sync`
8. `POST /api/enterprise-space/me/wallet/reconcile`
9. `POST /api/enterprise-space/me/wallet/export`
10. `POST /api/enterprise-space/me/wallet/settlements/list`
11. `POST /api/enterprise-space/me/wallet/settlements/review-request`

伙伴机构可信身份与钱包：

1. `GET /api/enterprise-space/partner-organization/{partnerOrgId}/trust-profile`
2. `POST /api/enterprise-space/partner-organization/{partnerOrgId}/trust-profile/sync`
3. `POST /api/enterprise-space/partner-organization/{partnerOrgId}/credential/issue`
4. `POST /api/enterprise-space/partner-organization/{partnerOrgId}/credential/verify`
5. `POST /api/enterprise-space/partner-organization/{partnerOrgId}/credential/revoke`
6. `POST /api/enterprise-space/partner-organization/{partnerOrgId}/sts/issue`
7. `GET /api/enterprise-space/partner-organization/{partnerOrgId}/wallet`
8. `POST /api/enterprise-space/partner-organization/{partnerOrgId}/wallet/sync`
9. `POST /api/enterprise-space/partner-organization/{partnerOrgId}/wallet/reconcile`
10. `POST /api/enterprise-space/partner-organization/{partnerOrgId}/wallet/export`
11. `POST /api/enterprise-space/partner-organization/{partnerOrgId}/wallet/settlement-ratio`
12. `POST /api/enterprise-space/partner-organization/{partnerOrgId}/wallet/settlements/review-request`
13. `POST /api/enterprise-space/partner-organization/{partnerOrgId}/audit-records`

申请与审批：

1. `POST /api/enterprise-space/applications/create`
2. `POST /api/enterprise-space/applications/list`
3. `GET /api/enterprise-space/application-form/detail`
4. `POST /api/enterprise-space/application-form/item/save`
5. `PUT /api/enterprise-space/application-form/item/update`
6. `DELETE /api/enterprise-space/application-form/item/delete`
7. `POST /api/enterprise-space/approvals/todo/list`
8. `POST /api/enterprise-space/approvals/todo/approve`
9. `POST /api/enterprise-space/approvals/todo/reject`
10. `POST /api/enterprise-space/approvals/todo/returnForSupplement`
11. `POST /api/enterprise-space/approvals/todo/transfer`
12. `POST /api/enterprise-space/approvals/todo/addSign`

订阅：

1. `POST /api/enterprise-space/subscription-task/list`
2. `POST /api/enterprise-space/subscription-endpoint/list`
3. `POST /api/enterprise-space/callback-log/list`
4. `POST /api/enterprise-space/callback-log/retry`

## 10. 与底座集成规则

集成配置前缀：`enterprise.integration.tds`

当前默认：

1. Management API：`http://localhost:8182/api/management`
2. API Key：`password`
3. Provider DID：`did:tds:provider-node`
4. Consumer DID：`did:tds:consumer-node`
5. Protocol：`dataspace-protocol-http:2025-1`
6. Connector Protocol Address：`http://localhost:8183/api/protocol/2025-1`

集成规则：

1. 所有底座调用必须通过 `foundation.integration` 或 `tds-business-sdk`。
2. 调用底座时必须带租户、组织、用户、请求编号和业务编号上下文。
3. 调用失败必须写集成审计，必要时写补偿任务。
4. 业务服务不得直接拼接 EDC 原生复杂 JSON，优先使用 SDK 对象。
5. 涉及钱包结算、身份签发、资产发布、交换发起的链路必须保留可追溯业务编号。

## 11. 启动与验证

脚本目录：`apps/enterprise-space/scripts`

常用脚本：

1. `bootstrap-sdk.sh`
2. `start-backend.sh`
3. `start-frontend.sh`
4. `verify.sh`

本地启动后端：

```bash
bash apps/enterprise-space/scripts/start-backend.sh
```

本地启动前端：

```bash
bash apps/enterprise-space/scripts/start-frontend.sh
```

说明：`start-frontend.sh` 内部执行 `npm run dev`，当前会使用 `frontend/scripts/dev-with-warmup.mjs` 做菜单路由预热；如果绕过该脚本直接执行 `next dev`，开发环境下每个菜单首次点击仍可能出现按需编译耗时。

一键验证：

```bash
bash apps/enterprise-space/scripts/verify.sh
```

单独构建前端：

```bash
npm install --prefix apps/enterprise-space/frontend
npm run build --prefix apps/enterprise-space/frontend
```

单独构建后端：

```bash
mvn -q -DskipTests package -f apps/enterprise-space/backend/pom.xml
```

默认后端数据库：

1. Host：`127.0.0.1`
2. Port：`3306`
3. Database：`escb`
4. Username：`root`
5. Password：`rootroot`

## 12. 最近一次逻辑变更摘要

2026-04-22，按《企业协同空间可信身份与钱包功能设计》补齐身份钱包闭环：

1. 新增 `trust_subject_profile`，可信主体聚合查询会同步内部/伙伴可信身份业务快照。
2. 新增 `wallet_account_snapshot`，同步机构钱包时优先拉取 wallet-service 钱包状态和余额，失败时保留本地台账兜底并标识来源。
3. 新增 `wallet_settlement_review_request`，用户侧和伙伴侧复核申请会进入治理中心处理闭环，并将关联结算标记为 `MANUAL_REVIEW`。
4. 新增可信凭证到期扫描接口和定时提醒，治理中心和我的可信身份页面展示凭证到期口径。
5. 治理中心新增钱包人工复核列表和处理动作，我的钱包页面新增流水关键字/状态筛选。

2026-04-21，前端菜单访问性能调整：

1. `frontend/package.json` 的 `dev` 脚本改为 `node scripts/dev-with-warmup.mjs`。
2. 新增 `frontend/scripts/dev-with-warmup.mjs`，Next dev Ready 后自动预热 10 个控制台菜单路由。
3. `ConsoleShell` 新增菜单路由空闲预取，并对菜单和通知加 5 分钟 `sessionStorage` 缓存。
4. 首页移除 `@ant-design/charts`，改为轻量 SVG/CSS 趋势图和环形图。
5. 前端移除未使用的 `@ant-design/pro-components`，降低本地 dev 编译依赖量。

2026-04-20，本模块已按最新业务逻辑补全上下文：

1. 新增真实 OIDC/OAuth2 授权码回调处理，`state` 绑定一次性登录票据。
2. 新增 LDAP 身份源认证客户端，支持 direct bind 和 search bind。
3. 登录会话与刷新令牌切换为 Redis 优先、MySQL 兜底。
4. 新增 `IdempotencyFilter`，支持写请求 `X-Idempotency-Key` 幂等保护。
5. 新增可信身份治理接口和前端视图，覆盖 trusted issuer、VC 签发/校验/撤销、STS 授权。
6. 新增 `TrustAccessGuardService`，伙伴访问目录、申请、发布、订阅、交换前必须校验 DID、VC 和 STS。
7. 新增目录治理能力，支持冻结、下线、恢复、治理记录和策略/合同模板维护。
8. 目录查询新增 `governanceStatus` 和 `viewScope` 规则，普通查询默认排除下线资产。
9. 申请单新增可信凭证、STS 授权和信任状态展示。
10. 审批通过后的执行链路按 `executionType` 分流为交换或订阅。
11. 订阅回调新增真实 HTTP 分发、模拟 example.com、失败重试和成功后钱包结算触发。
12. 前端登录页、回调页、数据申请页、治理中心和 API 类型已同步扩展。

## 13. 后续维护要求

1. 修改本模块任何业务流程、状态枚举、接口或页面时，必须同步更新本文件。
2. 修改 SQL 表结构时，必须同时更新 `schema.sql`、`init.sql`、后端实体、VO/DTO、前端类型。
3. 修改可信访问规则时，必须检查 `TrustAccessGuardService`、`WorkflowApplicationService`、`PortalCommandApplicationService` 和 `CatalogApplicationService`。
4. 修改登录或身份源规则时，必须检查 `IdentityApplicationService`、`OAuthIdentityProviderClient`、`LdapIdentityProviderClient`、登录页和回调页。
5. 修改订阅规则时，必须检查 `SubscriptionCallbackDispatcher`、`SubscriptionRepository`、钱包结算协调器和前端订阅页。
6. 修改治理中心页面时，必须检查 `governance.ts`、`types.ts`、`GovernancePage.tsx` 和对应后端 Controller。
7. 如果变更影响底座接口、钱包服务、身份服务或 SDK，同时更新根级 `AGENT.md` 和对应模块 `AGENT.md`。
