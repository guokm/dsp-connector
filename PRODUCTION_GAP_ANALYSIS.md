# 生产级数据市场缺失项分析

> 更新时间：2026-04-25  
> 范围：市场应用、企业协同空间、可信数据空间底座、身份颁发、账号协同、资产流通和生产运维。

## 结论摘要

当前仓库已经具备“可演示、可本地验证”的生产化雏形：市场后端有 MyBatis/MySQL 表结构、Swagger 中文描述、用户端/管理端分离、企业协同事件同步、订单/STS/交换/交付/账单/审计台账；企业协同空间有 MyBatis-Plus、Swagger、IAM、租户、审批、治理、补偿、钱包结算；底座 Connector 有 EDC 0.16、DID/VC、STS 代理、Postgres 持久化、生产模式护栏；identity-service 和 wallet-service 也有独立服务边界、MySQL、Actuator、Prometheus 和生产防误配。

距离真正“生产级多企业数据市场”还缺的核心不是单点页面或表，而是跨系统的真实运行控制面：统一 SSO、组织/账号主数据同步、真实 identity-service 签发、真实 Connector 管理面适配、真实 EDC 合同与 Transfer 回调、资产治理策略中心、不可抵赖审计、SLA/告警/容灾、正式发布流水线和完整压测/安全测试。

## 当前已有能力证据

| 领域 | 已有能力 | 代码或文档证据 |
| --- | --- | --- |
| 市场应用 | Admin/Portal 分离，Public/Portal/Admin API 语义分层 | `apps/market/README.md` |
| 市场持久化 | `market_account`、`market_listing`、`market_order`、`market_outbox_event` 等核心表，每个字段有 COMMENT | `apps/market/backend/src/main/resources/sql/schema.sql` |
| 市场生产就绪视图 | `/api/data-market/admin/production-readiness` 返回能力清单和缺口 | `apps/market/backend/src/main/java/org/tds/market/domain/application/MarketRepository.java` |
| 企业协同空间 | 登录、租户、目录、资产发布、申请审批、可信身份、治理、钱包结算、补偿任务 | `apps/enterprise-space/README.md` |
| 可信数据空间底座 | EDC 管理面、DSP、DID、合约、传输审计、Token、钱包代理、身份代理、生产护栏 | `services/edc-connector/AGENT.md` |
| 身份颁发 | identity profile、VC 签发/撤销、STS issue/introspect/revoke、生产防误配 | `services/identity-service/AGENT.md` |
| 钱包结算 | 钱包主档、Connector 绑定、充值、分账、链关闭本地底账、生产防误配 | `services/wallet-service/AGENT.md` |
| 架构蓝图 | 多企业 Connector、SSO、企业协同、身份、可信数据空间、Outbox 架构图 | `PRODUCTION_DATA_MARKET_ARCHITECTURE.md` |

## P0 缺失项

这些是上线前必须补齐或明确接入方案的内容。

| 编号 | 缺失项 | 为什么是 P0 | 当前缺口表现 | 建议补录 |
| --- | --- | --- | --- | --- |
| P0-01 | 全系统统一 SSO/OIDC/JWT 网关 | 没有统一身份入口，市场、企业协同空间、Connector 业务 header 无法形成可信链路 | 市场 readiness 明确是 bearer session + trusted-header seam；企业协同空间有本地/OAuth 身份源能力，但还未成为全系统统一 IdP/网关 | 引入统一 IAM 网关，统一 JWT issuer、JWKS、token 刷新、统一登出、租户映射、跨应用 session 续期和审计 |
| P0-02 | 账号协同主数据与离职/禁用回收 | 多企业场景必须保证一个用户代表哪些企业、哪些角色、哪些 Connector 可用 | 市场已有 subject context 和 membership 事件，但缺 HR/SCIM、禁用回收、权限对账 | 建立账号主数据同步协议、SCIM/HR webhook、离职回收任务、跨空间权限对账报表 |
| P0-03 | 生产 identity-service 真实签发接入 | DID/VC/STS 是可信数据空间的信任根 | 市场使用 `TrustedSpaceExchangeAdapter` 边界和本地 mock；Connector/identity-service 已有真实接口但需要部署级绑定 | 市场接入 identity-service endpoint、API key/MTLS、issuer DID、密钥托管、VC 模板、STS introspect、撤销回调 |
| P0-04 | 真实 Connector 管理面适配 | 生产市场要管理多个企业 Connector，而不是只登记静态地址 | 市场已有 registry、health、challenge、VC 生命周期，但健康检查和 catalog sync 仍偏本地语义 | 接 EDC `/v3` 和 `/tds/*` 管理接口，补充心跳、版本、证书、DID 挑战、catalog 增量同步和故障隔离 |
| P0-05 | 真实 EDC 合同协商和 Transfer 回调 | 资产流通闭环必须以底座真实合约/传输状态为准 | `LocalTrustedSpaceExchangeAdapter` 会直接返回 COMPLETED，本地闭环无法证明生产交换 | 实现生产 `TrustedSpaceExchangeAdapter`，编排 contract negotiation、agreement、transfer process、EDR、回调验签和结果回写 |
| P0-06 | 跨系统事件总线、Outbox/DLQ、重放 | 企业发布、成员授权、市场订单、底座交换都需要可追溯补偿 | 市场有 outbox/retry 表；企业空间有补偿任务，但跨服务统一事件规范不足 | 统一事件 envelope、schema version registry、幂等键、DLQ、重放 API、事件签名和 traceId |
| P0-07 | 生产 secrets/证书/密钥托管 | DID 私钥、API key、JWT key、数据库密码不能留在本地配置语义 | 多处 AGENT 已强调默认 API key/password 禁用；部署包需要真实 secret 管理 | 对接 KMS/Vault/K8s Secret，证书轮换、密钥版本、泄露吊销、配置审计 |
| P0-08 | 生产部署与运维闭环 | Linux x86_64 镜像只是发布前置，不能替代上线运维 | 已有 linux/amd64 镜像脚本和 deploy-package，但缺 K8s/HA/备份/发布策略全链路 | 补 Helm/K8s、健康探针、滚动/蓝绿发布、备份恢复、容量配置、发布回滚和运行手册 |
| P0-09 | 安全与合规基线 | 数据市场涉及企业数据、身份、审计、账单，必须有上线安全边界 | 有生产护栏，但缺完整的安全测试和合规证据包 | 接入 WAF/API 网关、限流、MFA 强制策略、审计不可篡改、PIPL/数据出境/数据处理协议、漏洞扫描和 SBOM |
| P0-10 | 端到端生产验收环境 | 不能只用本地 mock 证明上线可用 | 当前 verify/demo 脚本覆盖本地闭环，真实 identity/Connector/仓库/企业系统未全量联调 | 建一套 staging：真实 MySQL/Postgres/Redis、双 Connector、identity、wallet、企业空间、市场、mock+真实数仓适配 |

## P1 缺失项

这些决定系统能不能被多个企业长期运营。

| 编号 | 缺失项 | 影响 | 建议补录 |
| --- | --- | --- | --- |
| P1-01 | 组织级 RBAC/ABAC 和职责分离 | 平台管理员、企业管理员、发布者、审批人、消费者边界不够硬 | 定义角色模板、权限点、数据范围、审批职责分离、特权操作二次确认 |
| P1-02 | 资产治理策略中心 | 上架资产没有统一分类、脱敏、水印、质量、生命周期口径 | 建 metadata 标准、敏感级别、策略模板、质量评分、血缘、保留/删除策略 |
| P1-03 | 合同/策略模板与市场商品模型 | 市场 listing 需要绑定可执行的 policy/contract，不只是摘要 | 建 policy DSL 映射、合同模板版本、价格策略、使用范围、撤销/续期规则 |
| P1-04 | 计量、账单、结算和争议处理 | 钱包和台账已有雏形，但市场级商业闭环不足 | 补使用计量、账单周期、平台分账、发票/导出、争议工单、对账异常治理 |
| P1-05 | Connector 生命周期管理 | 多企业 Connector 需要准入、升级、停用、证书轮换 | 补 Connector onboarding、版本兼容矩阵、证书到期提醒、暂停/隔离/迁移流程 |
| P1-06 | 数据产品质量与 SLA | 生产市场需要展示资产可靠性和可用性 | 补数据质量检查、样本验证、SLA 指标、可用性评分、历史失败率 |
| P1-07 | API 合同测试和消费者契约 | 市场、企业空间、底座接口变化容易互相打断 | 补 OpenAPI 合同测试、事件 schema 测试、向后兼容测试、SDK 示例验收 |
| P1-08 | 可观测性统一 | 各服务有部分 Actuator/Prometheus，但缺业务链路视角 | 统一 traceId、OpenTelemetry、业务指标、审计查询、告警规则、SLO 看板 |
| P1-09 | 审计不可抵赖与证据保全 | 审计表存在，但生产监管需要防篡改和证据链 | 补审计哈希链、链上锚定策略、归档、保全导出、审计查询权限 |
| P1-10 | 多租户隔离测试 | 代码有 tenant/data scope，但缺系统级越权证明 | 增加租户隔离自动化测试、批量权限 fuzz、跨租户审计抽样 |

## P2 缺失项

这些是规模化、商业化和体验提升项。

| 编号 | 缺失项 | 建议补录 |
| --- | --- | --- |
| P2-01 | 数据市场运营体系 | 推荐、专题、榜单、活动、供需撮合、运营指标 |
| P2-02 | 开发者生态 | SDK 文档、样例应用、沙箱租户、API key 自助管理 |
| P2-03 | 数据产品版本管理 | listing 多版本、变更公告、订阅迁移、历史合同兼容 |
| P2-04 | 机器可读合规策略 | 将 PIPL、行业合规、用途限制映射为可执行 policy |
| P2-05 | 成本/容量治理 | Connector 容量、数仓任务成本、传输成本、配额和预算 |
| P2-06 | 运营风控 | 异常申请、异常下载、频率异常、敏感资产访问风控 |

## 按业务流程看缺失点

### 1. 用户注册与 SSO 登录

已有：市场注册验证码默认 `yyMMdd`，本地 bearer session，企业协同空间本地登录/OAuth 身份源/MFA 接口。

缺失：生产短信/邮件验证码、统一 OIDC/JWT 网关、统一登出、refresh token 生命周期、账号锁定策略全系统同步、租户映射、企业身份源自动绑定、异常登录风控。

### 2. 企业入驻与 Connector 管理

已有：市场组织、Connector registry、health、DID challenge、VC lifecycle；Connector 底座有 `/tds/status`、`/tds/production-readiness`、DID/节点目录。

缺失：企业资质审核、Connector 证书签发/轮换、真实健康探测、协议版本兼容、Connector 变更审批、停用隔离、Catalog 增量同步、企业自助诊断。

### 3. 企业协同空间上架资产

已有：企业空间有资产发布、审批、策略/合同模板、治理中心；市场支持 `asset-published.v1` 同步和 listing 台账。

缺失：事件总线和 schema registry、发布前数据质量门禁、敏感数据分类、资产版本兼容、下架/冻结传播、变更通知、跨系统补偿重放和事件验签。

### 4. 市场用户使用资产

已有：市场 Portal 可浏览、下单、审批、STS、exchange、delivery、billing 记录；防止通过 query/body 冒充账号。

缺失：真实订单审批策略、企业代表身份切换的 ABAC 校验、合同条款确认、额度/频次限制、使用目的审查、撤销授权、订单到期续期、争议处理。

### 5. 可信数据空间交换

已有：底座 Connector 支持 EDC 管理面、DSP、合同、传输、审计、Token 奖励；市场通过 adapter 隔离调用。

缺失：市场到真实 EDC 的 adapter、异步状态回调、EDR 安全交付、transfer 失败补偿、跨 Connector 双向证书校验、数据面访问控制、实际数仓任务结果回写。

### 6. 身份颁发与 STS

已有：identity-service 有 profile、VC、STS issue/introspect/revoke；Connector 有 STS 代理接口；企业空间有可信身份治理页面和本地镜像。

缺失：VC 模板和 claim 标准、签发审批、证书和私钥托管、DID 文档发布策略、凭证吊销列表、STS introspect 强制接入、跨服务凭证状态一致性、DCP 生产模式切换验收。

### 7. 账单、钱包与结算

已有：wallet-service 管钱包主档、充值、分账；企业空间有钱包结算、复核、申诉、导出；市场有 billing record。

缺失：市场级计量和结算规则、真实支付或清结算边界、平台抽成、发票、结算周期、跨企业对账、异常赔付、财务权限隔离。

### 8. 运维、审计和发布

已有：Actuator/Prometheus、生产护栏、linux/amd64 镜像脚本、部署包脚本。

缺失：统一日志/指标/链路追踪、SLO/告警、备份恢复演练、K8s/HA、灰度发布、容量压测、漏洞扫描、SBOM、审计归档和监管导出。

## 推荐落地路线

1. P0 第一阶段：统一 SSO、账号协同回收、identity-service 生产接入、真实 EDC adapter、Connector 管理面适配。
2. P0 第二阶段：staging 全链路环境、事件总线/DLQ、生产 secret、部署/备份/监控、安全基线。
3. P1 第一阶段：RBAC/ABAC、资产治理策略中心、合同模板、计量账单、Connector 生命周期。
4. P1 第二阶段：合同测试、租户隔离测试、统一可观测、审计不可篡改。
5. P2：市场运营、开发者生态、版本治理、机器可读合规、成本和风控。

## 验收建议

上线前至少要有以下证据：

1. 一个新用户通过生产 SSO 登录市场和企业协同空间，账号主体一致，退出后两端失效。
2. 企业 A 注册 Connector，完成 DID challenge、VC 签发、Catalog 同步和健康检查。
3. 企业 A 在协同空间发布资产，经审批同步到市场，市场 listing 含策略、合同、质量和敏感级别。
4. 用户 B 在市场申请资产，经审批后走真实 identity-service 签发 STS。
5. 市场调用真实 EDC Provider/Consumer 完成 contract negotiation 和 transfer，delivery/billing/audit 回写。
6. 交换失败时进入 outbox/DLQ，可重试、可重放、可审计。
7. Prometheus/日志/trace 能从用户申请追到 Connector transfer 和数仓交付。
8. 生产模式打开后，默认密码、mock IAM、inline SQL、自动建表、localhost DSP endpoint 等不安全配置会被拒绝。
9. 镜像 manifest 是 `linux/amd64`，并在 Linux x86_64 服务器完成拉取和启动验证。
10. 安全测试、租户隔离测试、备份恢复演练和回滚演练有记录。
