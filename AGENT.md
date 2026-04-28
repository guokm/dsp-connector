# TDS 可信数据空间项目全局档案 (ROOT AGENT)

> 更新时间：2026-04-22
> 本文件是整个仓库的长期上下文入口。任何 AI 开发助手、研发人员或交付人员进入本仓库时，应先阅读本文件，再阅读目标模块目录下的 `AGENT.md`、`README.md` 和设计文档。

## 1. 项目总定位

本仓库是一个面向企业级数据流通场景的可信数据空间平台，项目名为：

`Trusted Data Space - TDS / 可信数据空间`

它不是单一前端或单一服务，而是一组围绕“可信主体身份、数据目录、合同谈判、数据传输、链上存证、积分激励、钱包分账、企业门户和统一身份”的完整工程集合。

当前项目已经从早期的三模块演示系统演进为：

1. 可信数据空间底座
2. EDC Connector 数据交换运行时
3. FISCO BCOS 联盟链信任层
4. 独立身份颁发服务
5. 独立个人钱包服务
6. 业务系统 Java SDK
7. 平台运营控制台
8. 企业统一身份与内外部协同门户
9. 本地演示、双节点联调和交付部署脚本
10. V3.0 数据市场平台

## 2. 全局硬规则

### 2.1 文档必须随逻辑变更同步更新

本仓库不允许只改代码、不改上下文文档。发生下列任一逻辑性质变更时，必须同步更新对应文档：

1. 新增、删除或调整模块职责
2. 新增、删除或调整 Controller、REST API、SDK 方法或前端 API 封装
3. 新增、删除或调整数据库表、关键字段、状态枚举或 SQL 初始化数据
4. 修改身份认证、授权、租户隔离、可信校验、幂等、防重、审计规则
5. 修改业务流程状态机，例如申请、审批、订阅、交换、分账、充值、链上存证
6. 修改 EDC 端口、DSP 协议地址、Management API、Data Plane、Connector 运行时行为
7. 修改区块链合约 ABI、合约状态语义、部署脚本、链上/关链落库模式
8. 修改前端路由、导航、页面职责、核心交互和后端接口契约
9. 修改 Docker Compose、启动脚本、环境变量、端口、存储落点或部署方式
10. 修改跨模块调用关系，例如 `apps/enterprise-space -> packages/tds-business-sdk -> services/edc-connector -> services/wallet-service / services/identity-service`

文档更新要求：

1. 修改发生在哪个模块，就更新哪个模块目录下的 `AGENT.md`。
2. 影响两个以上模块、运行链路、部署口径或项目总体边界时，同时更新根目录 `AGENT.md`。
3. 如果模块目录还没有有效 `AGENT.md`，必须先补齐，不得让逻辑规则只散落在代码里。
4. `README.md` 面向使用者和交付人员，`AGENT.md` 面向后续开发上下文；两者职责不同，不能互相替代。
5. 如果实现已经偏离旧文档，优先修正文档口径，再继续开发。

### 2.2 代码边界规则

1. `services/edc-connector` 负责底座运行时和 `/tds/*` 管理能力，不承接企业门户的员工、伙伴、审批 UI 业务。
2. `apps/enterprise-space` 负责企业统一身份、门户、申请、审批、订阅、治理视图和业务化封装，不直接改写 EDC 原生协议模型。
3. `services/wallet-service` 是钱包主档、充值和用户分账的唯一服务边界；Connector 只通过远程客户端转发或触发。
4. `apps/enterprise-space` 可以维护账单中心、结算单/发票导出、异常申诉、结算规则和三级钱包视图等企业运营表，但只能基于业务台账展示和审计，不得改写钱包主账本余额。
5. `services/identity-service` 是 TDS 可信身份主档、VC 凭证和签发状态的独立服务边界；企业应用侧只做可信治理台账和业务校验编排。
6. `packages/tds-business-sdk` 是业务系统集成首选入口；新增对外 `/tds/*` 或关键 `/v3/*` 能力时，优先补 typed client 和示例测试。
7. `apps/internal-console` 是底座运营控制台；`apps/enterprise-space/frontend` 是企业门户，两套前端不要混用路由和接口职责。
8. `infra/blockchain` 只维护链、合约和链部署脚本，不承载业务数据库状态机。
9. `tools/mock-warehouse` 只作为本地联调数仓，不应放入生产业务规则。

### 2.3 可信与审计规则

1. 链开启时，DID、合同存证、传输审计、Token 奖励、钱包充值和钱包分账优先写入链上合约，并同步保留本地台账。
2. 链关闭时，不关闭业务能力；DID、奖励、钱包充值和分账进入数据库底账模式，状态统一使用 `LOCAL_RECORDED`，交易哈希使用 `LOCAL_ONLY:CHAIN_DISABLED` 或等价说明。
3. `DataContractNotary.sol` 是数据交换不可抵赖审计的最高等级事实源；数据库审计表用于查询、补偿和运营视图。
4. 钱包分账事实由 `UserWalletSettlement.sol` 记录，不与节点级 `IncentiveToken` 奖励混淆。
5. 伙伴访问目录、申请、资产发布、订阅或交换等可信数据空间能力时，企业应用层必须校验 DID、VC 和 STS 授权；内部员工身份可由企业 IAM 信任域旁路。

### 2.4 生产 P0 安全规则

1. 生产环境必须显式设置 `TDS_PRODUCTION_MODE=true`，不得用本地默认配置冒充生产。
2. Connector 生产模式下必须使用 EDC `tokenbased` 或 `delegated` 管理面认证，不允许继续依赖 legacy `x-api-key`。
3. Connector 生产模式下 `tds.identity.protocol.mode` 必须切到 `dcp`，不得使用 `iam-mock`。
4. 生产环境必须打开 DID、identity-service 凭证和 bootstrap 严格校验：`TDS_IDENTITY_NEGOTIATION_STRICT_DID=true`、`TDS_IDENTITY_NEGOTIATION_STRICT_IDENTITY=true`、`TDS_IDENTITY_BOOTSTRAP_STRICT=true`。
5. `/tds/*` 业务接口生产环境必须由企业 IAM / 网关先完成认证，再以受信 header 透传业务主体；不得把测试 `api-key` 模式作为生产口径。
6. 生产环境必须保持 `TDS_WAREHOUSE_ALLOW_INLINE=false`，数仓查询只能通过审批过的 `queryTemplateId`。
7. 生产环境必须关闭 `EDC_SQL_SCHEMA_AUTOCREATE`，数据库变更走迁移脚本和发布审批。
8. 钱包、身份和企业应用生产模式下不得使用 `password`、`rootroot`、`CHANGE_ME` 等默认密钥或密码。
9. Spring 服务必须保留 Actuator `health`、`metrics`、`prometheus` 和 `X-Request-Id`，便于监控、告警和日志追踪。
10. 生产配置模板只允许放在 `infra/production/env.production.example` 一类示例文件中，真实密钥必须进入 Secret Manager / KMS / Vault 或部署环境变量。

### 2.5 参与方部署形态规则

空间参与方接入不能默认只有“全量部署”一种口径，后续设计和交付必须同时区分两类形态：

1. 全量自治版：参与方本地部署 Connector、企业协同空间、身份服务、钱包服务、数据库、网关和必要链访问能力，适合大型企业、政企、金融和强私有化场景。
2. 精简接入版：参与方本地只部署轻量 Connector / Edge Agent、数据源适配器、本地 `AssetDataAddress` 和密钥引用；身份验证、VC/STS、钱包结算、参与方目录、管理面和公共审计由云端服务托管。
3. 精简版也必须支持发布本方资产、被其他空间发现、发现其他空间资产、发起合同协商和完成数据传输，不能降级为普通文件上传工具。
4. 精简版默认口径是“控制面云端托管、数据源本地控制”；真实数据源地址、数据库密码、API Token 和 `AssetDataAddress` 不进入公开 Catalog。
5. 精简版如需云端数据中转，必须具备加密、限时留存、自动清理、审计和可关闭能力。
6. 两种形态的详细产品和部署设计见 [空间参与方全量与精简部署方案](/Users/guokemeng/own/code/dsp-connector/docs/roadmap/participants/空间参与方全量与精简部署方案.md)。

### 2.6 政府/信创部署规则

政府部门、事业单位、政企专网和信创云场景不能把普通生产部署包装成信创部署，必须遵守以下规则：

1. 政府交付必须使用明确的 `xc-*` profile，例如 `xc-dameng`、`xc-sm`、`xc-arm64`、`xc-offline`；未完成适配的 profile 只能标为“待验证”，不得写成已支持。
2. 新增或修改 Dockerfile、Compose、部署脚本、生产环境变量时，必须支持国产 OS 基础镜像、内网镜像仓库和目标 CPU 架构覆盖。
3. 新增或修改数据库表、SQL、MyBatis 查询、初始化数据或迁移脚本时，必须判断国产数据库兼容性；只支持 MySQL/Postgres 的写法必须在对应文档里说明原因和替换计划。
4. 业务摘要、签名、加密、VC、STS、链上存证、订阅回调和钱包结算不得新增散落的 `MessageDigest` / 固定 `SHA-256` 依赖，必须走可切换 SM3 / SM2 / SM4 的统一密码服务或明确标注兼容原因。
5. 政府部署包必须同时通过生产 P0 readiness 和信创专项 readiness；默认密码、Mock 身份、自动建表、inline SQL、公网下载、通用镜像和 `tools/mock-warehouse` 都不得进入正式交付步骤。
6. 信创适配、国产数据库、国密、离线供应链、目标 OS/CPU 或政府部署口径发生变化时，必须同步更新 [政府信创部署差距分析与改进计划](/Users/guokemeng/own/code/dsp-connector/docs/roadmap/government-xc/政府信创部署差距分析与改进计划.md) 以及受影响模块的 `AGENT.md`。

## 3. 当前技术基线

1. Java：JDK 21
2. 后端框架：Spring Boot 3.4.7、Spring Security 6、MyBatis / MyBatis-Plus、Maven
3. Connector：Eclipse Dataspace Components 0.16.0
4. 区块链：FISCO BCOS 3.5.0、Solidity
5. 底座前端：Vue 3 + Vite
6. 企业门户前端：Next.js + TypeScript + Ant Design
7. 数据库：MySQL 8、Postgres 16
8. 缓存与幂等：Redis
9. 本地演示：Docker Compose v2、Mock Warehouse、双 Connector 脚本

## 4. 仓库模块总览

### 4.1 `services/edc-connector`

可信数据空间底座运行时，基于 EDC 0.16.0 Maven 多模块工程。

核心职责：

1. 提供 Provider / Consumer Connector 运行时
2. 暴露 EDC Management API、DSP 2025 Protocol API 和 TDS `/tds/*` 管理接口
3. 维护资产、策略、合同定义、合同谈判、传输、EDR、AccessTokenData 等 EDC 核心状态
4. 对接 FISCO BCOS DID、合同存证、传输审计、Token 奖励
5. 对接独立 `wallet-service` 完成钱包账户、充值和用户分账
6. 对接独立 `identity-service` 完成身份主档、VC 凭证和 DCP/VC 相关预留能力
7. 维护数仓模板、JDBC/HTTP 查询执行器和 `GroupWarehouse` 数据源链路

状态落点：

1. Postgres `tds_edc`：EDC 官方控制面状态
2. MySQL `tds_audit`：自定义审计、Token 台账、业务补录、DID 缓存、数仓模板
3. FISCO BCOS：DID、传输存证、Token、钱包分账等最高等级可信事实

详细规则见：`services/edc-connector/AGENT.md`

### 4.2 `infra/blockchain`

联盟链与信任层，负责本地链、服务器链部署包、合约编译部署和链上观测。

当前合约：

1. `DIDRegistry.sol`：DID 注册、更新、停用、重新激活、查询和链上枚举
2. `DataContractNotary.sol`：传输发起、完成、失败和不可抵赖存证
3. `IncentiveToken.sol`：节点级 Token 激励、余额和幂等奖励收据
4. `UserWalletSettlement.sol`：平台到用户钱包的分账存证

标准开关：

1. `bash scripts/blockchain/blockchain-mode.sh on`
2. `bash scripts/blockchain/blockchain-mode.sh off`
3. `bash scripts/blockchain/blockchain-mode.sh status`

详细规则见：`infra/blockchain/AGENT.md`

### 4.3 `services/wallet-service`

独立个人钱包服务。

核心职责：

1. 管理 `tds_wallet.user_wallet_account`
2. 管理 `tds_wallet.wallet_recharge_ledger`
3. 管理 `tds_wallet.wallet_settlement_ledger`
4. 给钱包 DID 充值
5. 按 `walletDid <-> connectorDid` 绑定关系生成用户分账流水
6. 链开启时调用 `IncentiveToken` 和 `UserWalletSettlement`
7. 链关闭时进入 `LOCAL_RECORDED` 数据库底账模式

默认端口：`8091`
详细规则见：`services/wallet-service/AGENT.md`

### 4.4 `services/identity-service`

独立身份颁发服务。

核心职责：

1. 管理 `tds_identity.identity_profile`
2. 管理 `tds_identity.identity_credential_record`
3. 维护 TDS 可信主体身份字段
4. 签发、查询、撤销 VC 凭证
5. 签发、introspect、查询、撤销 STS 访问令牌；明文 token 只在签发响应返回一次
6. 为 Connector 的 DCP/VC、谈判身份强校验和企业应用可信治理提供身份源

默认端口：`8092`
详细规则见：`services/identity-service/AGENT.md`

### 4.5 `packages/tds-business-sdk`

业务系统 Java SDK。

核心职责：

1. 封装 TDS Management API 和关键 EDC `/v3/*` 接口
2. 提供 JSON 原子客户端 `TdsSpaceClient`
3. 提供强类型客户端 `TdsTypedSpaceClient`
4. 提供 DID 注册、节点发现、资产发布、目录查询、谈判、传输、钱包、模板等业务对象
5. 提供可执行示例测试，作为业务系统接入样例

推荐五步接入链路：

1. `registerDid`
2. `publishDataOffering`
3. `listAssets`
4. `startDataExchange`
5. `getExchangeStatus`

详细规则见：`packages/tds-business-sdk/AGENT.md`

### 4.6 `apps/internal-console`

底座运营控制台，Vue 3 + Vite。

核心页面：

1. 仪表盘
2. 资产
3. 合同
4. 传输
5. Token
6. 链上治理
7. 接口总览
8. 数字钱包
9. 查询模板
10. 节点目录

默认端口：容器对外 `8088`
详细规则见：`apps/internal-console/AGENT.md`

### 4.7 `apps/enterprise-space`

企业级应用层，定位为：

`企业统一身份中心 + 内外部协同门户`

它建立在 TDS 底座之上，面向内部员工、租户管理员、数据运营人员、审批人员和外部伙伴。

当前核心职责：

1. 企业员工和外部伙伴统一登录
2. 本地账号、LDAP、OIDC/OAuth2 身份源接入
3. 租户、组织、部门、角色、权限和应用授权
4. 数据目录业务化展示和目录治理
5. 数据申请、申请详情、申请项、附件和执行记录
6. 审批待办、审批实例、审批动作和状态流转
7. 订阅任务、回调端点、回调日志、自动重试和钱包结算触发
8. 可信身份治理，包括 trusted issuer、VC 凭证、STS 访问授权
9. 用户侧“我的可信身份”“我的钱包”和伙伴机构身份/钱包详情页签
10. 企业门户前端，使用 Next.js + Ant Design

最新业务硬规则：

1. 所有写请求可携带 `X-Idempotency-Key`，同一租户、同一用户、同一路径、同一 key 在 TTL 内只能提交一次；Redis 不可用时自动放行并记录告警。
2. 伙伴访问目录、创建申请、资产发布、订阅和交换前，必须通过 `TrustAccessGuardService` 校验 DID、VC 和 STS；内部员工走 IAM 信任域旁路。
3. 企业协同空间不得自行生成可信数据空间 STS 明文令牌，必须通过 SDK 调用 Connector `/tds/identity/sts*`，由 `identity-service` 作为权威签发、校验和撤销边界。
4. 目录资产支持 `ACTIVE / FROZEN / OFFLINE` 治理状态；默认目录查询不展示 `OFFLINE`，`APPLY` 视图仅展示 `ACTIVE + OPEN`。
5. 冻结资产保留目录可见性但关闭新申请；下线资产从普通目录隐藏；恢复资产重新开放申请。
6. 策略和合同模板由 `catalog_policy_contract_template` 维护，支持启用、停用和治理中心在线编辑。
6. 数据申请创建时会自动写默认申请项和执行记录；审批通过后按 `executionType` 分流到交换或订阅。
7. 订阅回调成功后触发钱包结算；失败回调按 `enterprise.callback.*` 配置自动重试。
8. 登录会话和刷新令牌采用 Redis 优先、MySQL 兜底；登出时必须同时撤销 access token 和 refresh token。
9. 企业协同空间用户侧钱包余额优先展示 `wallet_account_snapshot` 中的 wallet-service 同步快照；底座不可用时才标记为 `LOCAL_LEDGER` 并按本地 `wallet_settlement_record` 汇总兜底，不得混淆账本来源。
10. 伙伴用户只能查看本机构 DID、VC、STS、钱包账号和结算流水；跨机构访问必须由服务端拒绝，并保留刷新、校验、签发 STS、撤销、对账、导出、复核等操作审计。

默认端口：

1. 后端：`8096`
2. 前端：`3000`
3. 后端 Swagger：`http://localhost:8096/swagger-ui.html`

详细规则见：`apps/enterprise-space/AGENT.md`

### 4.8 `apps/market`

V3.0 数据市场平台，定位为：

`统一账号中心 + 入驻企业组织中心 + Connector 注册中心 + 多 Connector 资产市场 + 市场订单交易编排`

它是平台级数据市场应用，对外展示多个入驻企业 Connector 发布的资产介绍，对内纳管平台账号、组织成员关系、Connector DID / VC、市场 listing、订单、STS、交换、审计和账单。

当前核心职责：

1. 平台账号、代表身份上下文和应用权限入口。
2. 入驻企业、伙伴机构、个人主体和组织成员关系。
3. Connector 注册、健康检查、可信凭证、Catalog 同步、暂停和激活。
4. 多 Connector 市场资产目录和资产治理动作。
5. 市场订单、审批、STS 授权、跨 Connector 交换和账单镜像。
6. VC / STS 可信身份治理视图。
7. 平台审计中心。

边界规则：

1. `apps/market` 可以维护平台账号和组织授权关系，但 Connector 不允许承担用户注册逻辑。
2. 普通个人可以注册平台账号，但不能自助注册成任意企业员工或伙伴机构用户。
3. 数据市场目录不得暴露 Provider 的 `AssetDataAddress`、数据库地址、账号密码、API Token、内部 SQL、真实数据源路径，企业内部 `detailUrl/detailApi` 只能作为服务端抓取入口；只有企业明确标记为公开的详情链接才能下发用户端。
4. VC / STS 的生产权威边界仍在 `services/identity-service`；市场侧只做业务编排和镜像。
5. 钱包主账本仍在 `services/wallet-service`，但数据市场生产查询必须通过可信数据空间底座统一权威接口获取钱包、交易、结算状态；市场侧只做订单账单、结算展示镜像、`walletSettlementId`、`traceId` 和验签状态留存。
6. 用户端公开市场可以匿名浏览；订单、交付、身份、账单、草稿和申请动作必须绑定当前登录账号。
7. 市场后台管理端必须走管理员登录态，浏览器优先调用 `/api/data-market/admin/**` 语义入口。

默认端口：

1. 后端：`8097`
2. 后台管理端：`3001`
3. 用户端：`3002`

详细规则见：`apps/market/AGENT.md`

### 4.9 `tools/mock-warehouse`

本地模拟数仓服务，固定端口 `8090`。

职责：

1. 提供健康检查
2. 提供样例查询输出
3. 提供 `/receive` 和 `/received` 供 E2E PUSH 传输验证

详细规则见：`tools/mock-warehouse/AGENT.md`

### 4.9 `docs`

项目文档中心。

1. `docs/current`：当前底座能力、接口、端口、部署、链路、手工调用和生产差距
2. `docs/roadmap`：生产级平台建设蓝图、模块拆分、实施计划和生产缺口清单

## 5. 关键运行端口

底座 Provider Connector：

1. `8181`：EDC default context，健康检查和版本
2. `8182`：EDC management context，管理接口和 `/tds/*`
3. `8183`：EDC protocol context，DSP 2025
4. `8184`：EDC control context，容器内控制口，不默认对宿主机公开

双节点 Consumer Connector：

1. `8281`：Consumer default context
2. `8282`：Consumer management context
3. `8283`：Consumer protocol context

其他服务：

1. `8088`：底座 Vue 控制台
2. `8090`：Mock Warehouse
3. `8091`：services/wallet-service
4. `8092`：services/identity-service
5. `8096`：apps/enterprise-space backend
6. `3000`：apps/enterprise-space frontend
7. `3307`：底座 MySQL 宿主机端口
8. `5433`：Provider EDC Postgres 宿主机端口
9. `5434`：Consumer EDC Postgres 宿主机端口
10. `20200-20203`：本地 FISCO BCOS RPC

EDC 0.16.0 的 `default / management / protocol / control` 不能共端口复用；`PortMappingRegistryImpl` 会按端口判重，任何端口调整必须同步检查配置、Compose、前端代理、SDK 示例和文档。

## 6. 标准业务链路

### 6.1 底座数据交换链路

1. DID 注册或节点发现
2. Provider 发布资产、策略、合同定义
3. Consumer 查询目录
4. Consumer 发起合同谈判
5. 谈判完成后发起传输
6. Provider 数据面从数仓 JDBC/HTTP 模板拉取数据
7. Consumer 接收数据
8. 控制面记录传输完成
9. Notary 链上封存审计
10. Token 奖励生成
11. 钱包服务生成用户分账
12. 本地台账和前端视图更新

### 6.2 企业门户申请链路

1. 用户通过本地账号、LDAP 或 OIDC/OAuth2 登录
2. 门户加载租户、角色、菜单和权限
3. 用户浏览目录，伙伴用户先经过可信访问校验
4. 用户创建数据申请，写入申请单、默认申请项和执行记录
5. 工作流创建审批实例和待办
6. 审批通过后按 `executionType` 分流：
   - `EXCHANGE`：调用底座发起数据交换
   - `SUBSCRIPTION`：创建订阅任务并按调度回调
7. 订阅回调成功后触发钱包结算
8. 申请详情展示合同、传输、订阅、可信凭证、STS 授权和执行记录

## 7. 关链与开链模式

### 7.1 开链模式

`scripts/blockchain/blockchain-mode.sh on` 会拉起本地 FISCO BCOS，编译部署合约，写入 `.env.blockchain.local`，并重启相关运行时。

开链时：

1. DID 写入 `DIDRegistry`
2. 传输写入 `DataContractNotary`
3. Token 奖励写入 `IncentiveToken`
4. 钱包分账写入 `UserWalletSettlement`
5. 本地 MySQL 保留审计、查询和补偿台账

### 7.2 关链模式

`scripts/blockchain/blockchain-mode.sh off` 的语义是“关闭链写入，不关闭可信业务”。

关链时：

1. DID 写入 `tds_audit.did_cache`
2. Token 奖励写入 `tds_audit.token_ledger`
3. 钱包充值写入 `tds_wallet.wallet_recharge_ledger`
4. 钱包分账写入 `tds_wallet.wallet_settlement_ledger`
5. 状态标记为 `LOCAL_RECORDED`
6. 前端必须把 `LOCAL_RECORDED` 展示为表替链成功记录，而不是失败

## 8. 标准验证入口

常用脚本：

1. `bash scripts/demo/demo-flow.sh`：双 Connector 端到端验收
2. `bash scripts/blockchain/blockchain-mode.sh on|off|status`：区块链总开关
3. `apps/enterprise-space/scripts/verify.sh`：企业应用校验脚本
4. `bash scripts/server/verify-production-readiness.sh`：生产 P0 配置和脚本基线检查
5. `apps/enterprise-space/scripts/start-backend.sh`：企业应用后端启动
6. `apps/enterprise-space/scripts/start-frontend.sh`：企业应用前端启动

常用探活：

1. `http://localhost:8181/api/check/health`
2. `http://localhost:8182/api/management/tds/status`
3. `http://localhost:8183/api/protocol/.well-known/dspace-version`
4. `http://localhost:8091/actuator/health`
5. `http://localhost:8092/actuator/health`
6. `http://localhost:8096/swagger-ui.html`
7. `http://localhost:8182/api/management/tds/production-readiness`
8. `http://localhost:8091/actuator/prometheus`
9. `http://localhost:8092/actuator/prometheus`
10. `http://localhost:8096/actuator/prometheus`

## 9. 当前里程碑

1. 基础链、DID、Notary、Token、WalletSettlement 合约已实现并接入本地链部署脚本。
2. EDC Connector 已支持资产、策略、合同、目录、谈判、传输、审计、奖励、钱包和节点目录。
3. EDC 控制面核心状态已由 Postgres 持久化，自定义审计和业务台账由 MySQL 承载。
4. 钱包服务已独立部署，支持充值、分账、链上存证和关链落库。
5. 身份服务已独立部署，支持身份主档、VC 凭证和 DCP/VC 预留集成。
6. Java SDK 已提供 JSON 客户端、强类型客户端和示例测试。
7. 底座控制台已覆盖资产、合同、传输、Token、钱包、模板、节点目录和接口总览。
8. 企业应用层已形成统一身份、租户组织、门户、目录、申请、审批、订阅、治理和可信身份闭环。

## 10. 最近一次全局逻辑变更摘要

2026-04-22，企业协同空间可信身份与钱包闭环增强：

1. 企业应用新增可信主体快照、钱包账户快照和钱包结算复核申请表。
2. `tds-business-sdk` 的钱包账号响应补充余额和状态字段，企业应用可同步 wallet-service 快照并在不可用时降级本地账本。
3. 企业应用补齐凭证到期扫描提醒、我的身份到期展示、我的钱包流水筛选和治理中心结算复核处理。
4. 可信身份与钱包详细验收口径以 `docs/roadmap/enterprise-space/企业协同空间可信身份与钱包功能设计.md` 和 `apps/enterprise-space/AGENT.md` 为准。

2026-04-21，本仓库完成生产级 Monorepo 目录重组，并补齐 P0 生产基线：

1. `apps/` 承载面向用户的应用：`apps/internal-console` 和 `apps/enterprise-space`。
2. `services/` 承载后端运行时服务：Connector、身份服务和钱包服务。
3. `packages/` 承载可复用 SDK：`packages/tds-business-sdk`。
4. `infra/` 承载区块链、SQL、部署和运行基础设施。
5. `scripts/` 承载项目级命令入口，`tools/` 只保留本地辅助工具。
6. 企业应用可信校验、目录治理、申请审批、订阅回调和钱包结算规则继续以 `apps/enterprise-space/AGENT.md` 为准。
7. 新增 `TDS_PRODUCTION_MODE`、Connector `/tds/production-readiness`、Spring Prometheus endpoint、`X-Request-Id` 和生产启动护栏。
8. 新增 [生产级P0基线与验证](/Users/guokemeng/own/code/dsp-connector/docs/current/security/生产级P0基线与验证.md) 与 `infra/production/env.production.example`。

## 11. 子模块文档索引

1. `apps/enterprise-space/AGENT.md`
2. `apps/internal-console/AGENT.md`
3. `services/edc-connector/AGENT.md`
4. `services/edc-connector/launchers/connector/AGENT.md`
5. `services/edc-connector/extensions/blockchain-core/AGENT.md`
6. `services/edc-connector/extensions/blockchain-identity/AGENT.md`
7. `services/edc-connector/extensions/blockchain-contract/AGENT.md`
8. `services/edc-connector/extensions/blockchain-notary/AGENT.md`
9. `services/edc-connector/extensions/token-incentive/AGENT.md`
10. `services/edc-connector/extensions/tds-edc-sql-xc-dialect/AGENT.md`
11. `services/wallet-service/AGENT.md`
12. `services/identity-service/AGENT.md`
13. `packages/tds-business-sdk/AGENT.md`
14. `infra/blockchain/AGENT.md`
15. `tools/mock-warehouse/AGENT.md`

每次跨模块变更后，必须检查本索引中相关文档是否需要同步更新。新增项目、服务、扩展、应用或工具时，必须在对应目录创建 `AGENT.md`，并把它加入本索引。
