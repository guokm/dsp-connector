# TDS 可信数据空间项目全局档案 (ROOT AGENT)

> 更新时间：2026-04-20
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
10. 修改跨模块调用关系，例如 `enterprise-space-app -> tds-business-sdk -> edc-connector -> wallet-service / identity-service`

文档更新要求：

1. 修改发生在哪个模块，就更新哪个模块目录下的 `AGENT.md`。
2. 影响两个以上模块、运行链路、部署口径或项目总体边界时，同时更新根目录 `AGENT.md`。
3. 如果模块目录还没有有效 `AGENT.md`，必须先补齐，不得让逻辑规则只散落在代码里。
4. `README.md` 面向使用者和交付人员，`AGENT.md` 面向后续开发上下文；两者职责不同，不能互相替代。
5. 如果实现已经偏离旧文档，优先修正文档口径，再继续开发。

### 2.2 代码边界规则

1. `edc-connector` 负责底座运行时和 `/tds/*` 管理能力，不承接企业门户的员工、伙伴、审批 UI 业务。
2. `enterprise-space-app` 负责企业统一身份、门户、申请、审批、订阅、治理视图和业务化封装，不直接改写 EDC 原生协议模型。
3. `wallet-service` 是钱包主档、充值和用户分账的唯一服务边界；Connector 只通过远程客户端转发或触发。
4. `identity-service` 是 TDS 可信身份主档、VC 凭证和签发状态的独立服务边界；企业应用侧只做可信治理台账和业务校验编排。
5. `tds-business-sdk` 是业务系统集成首选入口；新增对外 `/tds/*` 或关键 `/v3/*` 能力时，优先补 typed client 和示例测试。
6. `frontend` 是底座运营控制台；`enterprise-space-app/frontend` 是企业门户，两套前端不要混用路由和接口职责。
7. `blockchain` 只维护链、合约和链部署脚本，不承载业务数据库状态机。
8. `tools/mock-warehouse` 只作为本地联调数仓，不应放入生产业务规则。

### 2.3 可信与审计规则

1. 链开启时，DID、合同存证、传输审计、Token 奖励、钱包充值和钱包分账优先写入链上合约，并同步保留本地台账。
2. 链关闭时，不关闭业务能力；DID、奖励、钱包充值和分账进入数据库底账模式，状态统一使用 `LOCAL_RECORDED`，交易哈希使用 `LOCAL_ONLY:CHAIN_DISABLED` 或等价说明。
3. `DataContractNotary.sol` 是数据交换不可抵赖审计的最高等级事实源；数据库审计表用于查询、补偿和运营视图。
4. 钱包分账事实由 `UserWalletSettlement.sol` 记录，不与节点级 `IncentiveToken` 奖励混淆。
5. 伙伴访问目录、申请、资产发布、订阅或交换等可信数据空间能力时，企业应用层必须校验 DID、VC 和 STS 授权；内部员工身份可由企业 IAM 信任域旁路。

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

### 4.1 `edc-connector`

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

详细规则见：`edc-connector/AGENT.md`

### 4.2 `blockchain`

联盟链与信任层，负责本地链、服务器链部署包、合约编译部署和链上观测。

当前合约：

1. `DIDRegistry.sol`：DID 注册、更新、停用、重新激活、查询和链上枚举
2. `DataContractNotary.sol`：传输发起、完成、失败和不可抵赖存证
3. `IncentiveToken.sol`：节点级 Token 激励、余额和幂等奖励收据
4. `UserWalletSettlement.sol`：平台到用户钱包的分账存证

标准开关：

1. `bash tools/blockchain-mode.sh on`
2. `bash tools/blockchain-mode.sh off`
3. `bash tools/blockchain-mode.sh status`

详细规则见：`blockchain/AGENT.md`

### 4.3 `wallet-service`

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
详细规则见：`wallet-service/AGENT.md`

### 4.4 `identity-service`

独立身份颁发服务。

核心职责：

1. 管理 `tds_identity.identity_profile`
2. 管理 `tds_identity.identity_credential_record`
3. 维护 TDS 可信主体身份字段
4. 签发、查询、撤销 VC 凭证
5. 为 Connector 的 DCP/VC、谈判身份强校验和企业应用可信治理提供身份源

默认端口：`8092`
详细规则见：`identity-service/AGENT.md`

### 4.5 `tds-business-sdk`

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

详细规则见：`tds-business-sdk/AGENT.md`

### 4.6 `frontend`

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
详细规则见：`frontend/AGENT.md`

### 4.7 `enterprise-space-app`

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
9. 企业门户前端，使用 Next.js + Ant Design

最新业务硬规则：

1. 所有写请求可携带 `X-Idempotency-Key`，同一租户、同一用户、同一路径、同一 key 在 TTL 内只能提交一次；Redis 不可用时自动放行并记录告警。
2. 伙伴访问目录、创建申请、资产发布、订阅和交换前，必须通过 `TrustAccessGuardService` 校验 DID、VC 和 STS；内部员工走 IAM 信任域旁路。
3. 目录资产支持 `ACTIVE / FROZEN / OFFLINE` 治理状态；默认目录查询不展示 `OFFLINE`，`APPLY` 视图仅展示 `ACTIVE + OPEN`。
4. 冻结资产保留目录可见性但关闭新申请；下线资产从普通目录隐藏；恢复资产重新开放申请。
5. 策略和合同模板由 `catalog_policy_contract_template` 维护，支持启用、停用和治理中心在线编辑。
6. 数据申请创建时会自动写默认申请项和执行记录；审批通过后按 `executionType` 分流到交换或订阅。
7. 订阅回调成功后触发钱包结算；失败回调按 `enterprise.callback.*` 配置自动重试。
8. 登录会话和刷新令牌采用 Redis 优先、MySQL 兜底；登出时必须同时撤销 access token 和 refresh token。

默认端口：

1. 后端：`8096`
2. 前端：`3000`
3. 后端 Swagger：`http://localhost:8096/swagger-ui.html`

详细规则见：`enterprise-space-app/AGENT.md`

### 4.8 `tools/mock-warehouse`

本地模拟数仓服务，固定端口 `8090`。

职责：

1. 提供健康检查
2. 提供样例查询输出
3. 提供 `/receive` 和 `/received` 供 E2E PUSH 传输验证

详细规则见：`tools/mock-warehouse/AGENT.md`

### 4.9 `docs`

项目文档中心。

1. `docs/V1.0`：当前底座能力、接口、端口、部署、链路、手工调用和生产差距
2. `docs/V2.0`：生产级平台建设蓝图、模块拆分、实施计划和企业应用设计
3. `docs/V0.1`：早期设计和历史材料，仅作追溯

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
3. `8091`：wallet-service
4. `8092`：identity-service
5. `8096`：enterprise-space-app backend
6. `3000`：enterprise-space-app frontend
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

`tools/blockchain-mode.sh on` 会拉起本地 FISCO BCOS，编译部署合约，写入 `.env.blockchain.local`，并重启相关运行时。

开链时：

1. DID 写入 `DIDRegistry`
2. 传输写入 `DataContractNotary`
3. Token 奖励写入 `IncentiveToken`
4. 钱包分账写入 `UserWalletSettlement`
5. 本地 MySQL 保留审计、查询和补偿台账

### 7.2 关链模式

`tools/blockchain-mode.sh off` 的语义是“关闭链写入，不关闭可信业务”。

关链时：

1. DID 写入 `tds_audit.did_cache`
2. Token 奖励写入 `tds_audit.token_ledger`
3. 钱包充值写入 `tds_wallet.wallet_recharge_ledger`
4. 钱包分账写入 `tds_wallet.wallet_settlement_ledger`
5. 状态标记为 `LOCAL_RECORDED`
6. 前端必须把 `LOCAL_RECORDED` 展示为表替链成功记录，而不是失败

## 8. 标准验证入口

常用脚本：

1. `bash tools/demo-flow.sh`：双 Connector 端到端验收
2. `bash tools/blockchain-mode.sh on|off|status`：区块链总开关
3. `enterprise-space-app/scripts/verify.sh`：企业应用校验脚本
4. `enterprise-space-app/scripts/start-backend.sh`：企业应用后端启动
5. `enterprise-space-app/scripts/start-frontend.sh`：企业应用前端启动

常用探活：

1. `http://localhost:8181/api/check/health`
2. `http://localhost:8182/api/management/tds/status`
3. `http://localhost:8183/api/protocol/.well-known/dspace-version`
4. `http://localhost:8091/actuator/health`
5. `http://localhost:8092/actuator/health`
6. `http://localhost:8096/swagger-ui.html`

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

2026-04-20，本仓库的全局文档口径已按企业应用层最新逻辑重写：

1. 强制文档回写范围从早期 `frontend / edc-connector / blockchain` 扩展为所有业务模块。
2. 补充 `enterprise-space-app` 作为正式应用层模块，而不是临时设计目录。
3. 明确企业应用新增规则：Redis 优先会话、刷新令牌、写请求幂等、身份源登录、可信身份治理、目录治理、申请可信校验、审批后交换/订阅分流、订阅回调自动重试和钱包结算触发。
4. 明确伙伴用户访问可信数据空间能力必须具备 DID、可用 VC 和 STS 授权，内部员工由企业 IAM 信任域承接。
5. 明确根级 `AGENT.md` 与各模块 `AGENT.md` 的职责分工。

## 11. 子模块文档索引

1. `edc-connector/AGENT.md`
2. `blockchain/AGENT.md`
3. `wallet-service/AGENT.md`
4. `identity-service/AGENT.md`
5. `tds-business-sdk/AGENT.md`
6. `frontend/AGENT.md`
7. `enterprise-space-app/AGENT.md`
8. `tools/mock-warehouse/AGENT.md`

每次跨模块变更后，必须检查本索引中相关文档是否需要同步更新。
