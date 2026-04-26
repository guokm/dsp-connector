# EDC 连接器项目档案 (EDC-CONNECTOR AGENT)

> 更新时间：2026-04-21
> 本文件是 `services/edc-connector` 的长期上下文入口。凡是修改 Connector 运行时、EDC 扩展、Management API、DSP 协议、链上审计、数仓、Token、钱包代理、身份集成、端口或生产护栏，必须同步更新本文件。

## 模块定位
可信数据空间骨干，运行修改过后的 Eclipse Dataspace Components (EDC 0.16.0) 运行时，打通 P2P 数据转发以及与底座区块链打交互。

本项目是 TDS 数据交换底座，不承接企业门户里的员工、伙伴、申请、审批 UI 业务。企业应用层属于 `apps/enterprise-space`；钱包主档、充值和用户分账服务端所有权属于 `services/wallet-service`；身份主档和 VC 签发所有权属于 `services/identity-service`。

## 启动方式

构建整个 Connector 多模块工程：

```bash
mvn -q -DskipTests package -f services/edc-connector/pom.xml
```

运行 launcher fat jar：

```bash
cd services/edc-connector/launchers/connector
java -Dedc.fs.config=config.properties -jar target/connector-1.0.0-SNAPSHOT.jar
```

本地推荐使用项目级演示脚本启动完整双节点链路：

```bash
bash scripts/demo/demo-flow.sh
```

区块链总开关：

```bash
bash scripts/blockchain/blockchain-mode.sh on
bash scripts/blockchain/blockchain-mode.sh off
bash scripts/blockchain/blockchain-mode.sh status
```

默认 Provider 端口：

1. `8181`：default context，健康检查和版本。
2. `8182`：management context，EDC `/v3/*` 和 TDS `/tds/*`。
3. `8183`：protocol context，DSP 2025。
4. `8184`：control context，容器内控制口。

常用探活：

1. `http://localhost:8181/api/check/health`
2. `http://localhost:8182/api/management/tds/status`
3. `http://localhost:8182/api/management/tds/persistence`
4. `http://localhost:8182/api/management/tds/production-readiness`
5. `http://localhost:8183/api/protocol/.well-known/dspace-version`

## 技术栈

1. Java 21
2. Maven 多模块
3. Eclipse Dataspace Components 0.16.0
4. EDC Management API 与 DSP 2025 HTTP API
5. Jetty / Jersey / Jakarta REST
6. FISCO BCOS Java SDK 3.5.0
7. MyBatis-Plus / HikariCP / MySQL 8
8. EDC 官方 SQL Store / Postgres 16
9. Docker / Docker Compose
10. 手工 SPI 资源注册的自定义 EDC 扩展

## 当前功能总览

1. Provider / Consumer Connector 运行时组装。
2. 资产、策略、合同定义、目录、合同谈判、传输、EDR 和 AccessTokenData 持久化。
3. TDS Management API：`/tds/status`、`/tds/persistence`、`/tds/production-readiness` 等。
4. DID 注册、解析、节点发现和链上节点同步。
5. 合同谈判完成后的链上合同发起和状态查询。
6. TransferProcess 完成/终止/挂起后的审计补齐、链上封存和失败标记。
7. Token 奖励、本地台账和关链 `LOCAL_RECORDED` 模式。
8. 独立钱包服务代理：钱包主档、充值、分账查询和手工/补偿分账触发。
9. 独立身份服务集成：身份主档、VC 凭证、issuer 状态和 DCP/VC 预留。
10. `GroupWarehouse` 数据源、JDBC/HTTP 数仓执行器和在线查询模板治理。
11. 业务身份过滤器：`tds.identity.business-auth.*`，支持 header/api-key 模式。
12. P0 生产启动护栏，拒绝 legacy 管理认证、`iam-mock`、inline SQL、自动建表等不安全配置。

## 内部核心扩展逻辑状态
此模块基于 Maven 管理，由 4 个自定义扩展（Extensions）与 1 个组装层（Launcher）组成：
1. **`blockchain-core`**: 已提供可配置的 `BcosClientService`，默认关闭，只有在证书和节点配置齐备后才初始化。
2. **`blockchain-identity`**: 已接入真实 DID 认证解析，支持 DID 注册、更新、重新激活、停用，以及链上解析缓存。
   - 关链模式下会自动切换到 `LocalDidService`，以 `tds_audit.did_cache` 作为本地 DID 注册表。
3. **`blockchain-contract`**: 已挂接 `ContractNegotiationObservable`，支持谈判完成时写入 `initiateTransfer`，并提供链上状态查询和失败标记。
4. **`blockchain-notary`**: 已注册 `TransferAuditService` 与 `TransferAuditListener`；数据面先落本地审计，控制面在真实 `TransferProcess` 完成/终止时补齐 `contractId` 并完成上链封存或失败标记。
   - 现已改为注册 `WalletServiceClient`，负责把钱包账户、分账流水和链上钱包存证请求转发到独立 `wallet-service` 项目。
   - 同一扩展现在也注册 `NodeDirectoryService`，把链上解析到的 DID 文档沉淀到 `did_cache`，形成节点目录缓存。
5. **`warehouse`**: 已具备 `WarehouseQueryService`、JDBC/HTTP 执行器、`GroupWarehouse` 数据源装配，以及“数据库优先、properties 兜底”的模板解析链路。
   - 查询模板现由 `WarehouseTemplateService` 统一管理：运行时优先读 `warehouse_query_template` 表；`warehouse-queries.properties` 仅作为默认种子和只读兜底源。
   - `warehouse-queries.properties` 已补齐 `name / description / parameterExample / parameterDescription / enabled` 元数据；`infra/sql/warehouse_query_template_seed.sql` 可直接把这些默认模板写入 MySQL。
   - Launcher 已暴露 `/tds/warehouse-templates*` 管理接口，前端新增“查询模板”页，支持在线维护 `queryTemplateId -> JDBC/HTTP` 映射、参数示例、Header/Body 模板与启停状态。
6. **`token-incentive`**: 已接入真实链上结算，支持幂等奖励 `rewardTransfer`、本地台账去重、链上余额查询，并通过控制面完成事件触发奖励。
   - 奖励确认后会继续触发用户钱包二次分账：按钱包主档下的 `walletDid <-> connectorDid` 绑定关系命中钱包账户，并通过远程钱包服务写分账流水和链上分账存证；`connectorId` 仅保留作业务路由与核账兼容字段。
   - 区块链总开关关闭时，本扩展不会退出，而是继续把奖励落到 `token_ledger`，状态记为 `LOCAL_RECORDED`。
7. **`connector (Launcher)`**: 已打包全部自定义扩展，支持手工 SPI 资源发现，并新增只读 TDS Management API。
   - 已新增 `tds.production-mode` 生产模式开关。生产模式下会在启动阶段拒绝 legacy `x-api-key`、`iam-mock`、身份非严格校验、inline SQL、自动建表和未启用企业 IAM header 透传等不安全配置。
   - 已新增 `/tds/production-readiness`，用于输出 P0 生产就绪检查结果。
   - 已新增 `/tds/identity/sts*` 代理接口，统一转发到 `identity-service` 的 STS 签发、introspect、查询和撤销接口，供 SDK 与企业协同空间调用。
8. **状态持久化**: 已接入 EDC 官方 Postgres SQL store，资产、策略、合同定义、谈判、传输、EDR 与 AccessTokenData 使用 `tds_edc` 库持久化；`tds_audit` 仅保留 Connector 自定义审计、奖励与业务台账，钱包主档/分账流水已迁到独立 `tds_wallet` 库。
9. **统一接口说明**: 前端 `/api-center` 与 `docs/current/接口总览与存储说明.md` 作为统一接口目录，业务与运维以该口径为准。

## 文档维护硬规则

1. 新增、删除或调整 `/tds/*`、EDC `/v3/*` 对外用法、DSP 端口或 Management API 认证方式时，必须更新本文件、launcher `AGENT.md`、SDK 和接口总览文档。
2. 修改任一扩展的职责、状态机、落库表、链上合约调用或事件监听时，必须同时更新该扩展目录下的 `AGENT.md`。
3. 修改 DID、身份、VC、DCP 或业务身份过滤规则时，必须同步更新 `services/identity-service/AGENT.md`、企业应用可信治理说明和根级 `AGENT.md`。
4. 修改钱包代理、充值、分账或 Token 奖励规则时，必须同步更新 `services/wallet-service/AGENT.md`、`token-incentive/AGENT.md`、SDK 和控制台钱包页说明。
5. 修改数仓模板字段、执行器、inline SQL 规则或默认模板时，必须同步更新 `blockchain-notary/AGENT.md`、Mock Warehouse、控制台模板页和 SDK 数仓示例。
6. 修改端口、Compose、Dockerfile、证书路径、交易账户或生产护栏时，必须同步更新根级 `AGENT.md` 和部署文档。
7. 不允许只修改 Java 扩展或配置，而让本文件继续描述旧的运行时能力。

## 逻辑修改变更日志 (Changelog)
- Init: 将原先的 Gradle 体系全面转换为 Maven 多模块工程 `pom.xml`，且 EDC 版本升级到了 0.16.0，引入 `fisco-bcos-java-sdk`。
- Fix: 移除对注解处理器生成扩展元数据的依赖，改成手工 `META-INF/services`，修复 JDK 21 下由旧版 Lombok 触发的编译失败。
- Fix: `blockchain-notary` 不再在启动时伪造一条传输完成记录，改为注册可复用的 `TransferAuditService`。
- Fix: `GroupWarehouse` 从错误的 `DataFlowController` 草稿改为符合 EDC SPI 的 `DataSourceFactory` 骨架，并补充对接文档。
- Fix: Launcher 已补齐 DSP 2025 HTTP API 运行时、`control-plane-api`、`transform-lib` 与手工 SPI 注册的 `TdsJsonTransformerExtension`，修复双节点目录查询、合同谈判、数据推送完成回调以及 `JsonObject -> Object` 转换失败问题。
- Fix: 对照 EDC 0.16.0 源码后，Launcher 现已显式配置 `web.http.protocol.*` 与 `web.http.control.*`。由于 `PortMappingRegistryImpl` 会按端口直接判重，当前不能再把 `protocol/control` 与其他 context 共端口复用，现已改为 `8181 = default`、`8182 = management`、`8183 = protocol`、`8184 = control`，不再依赖运行时默认的 `8282 / 9191`。
- Doc: 第三轮源码复查已进一步确认官方 connector/data-plane 组合常见 6 类 context：`default / management / protocol / control / public / provision`。当前单 runtime 仅启用前 4 类，`public / provision` 只在文档和 `config.properties` 中做 future dedicated data plane 预留，不宣称已启用。
- Feature: 生产化身份治理继续补强：Launcher 已把 `tds.identity.business-auth.*` 从“配置预留”升级为真实运行时过滤器，并提供 `/tds/identity/me` 作为企业网关透传调试接口。
- Feature: 运维交付侧已新增 `docs/current/README.md` 文档总索引，并把链侧 CentOS7 测试服务器脚本补成 `deploy-centos7-chain.sh`；本地链运行目录也已从源码模板目录分离到 `infra/blockchain/.local-chain-runtime/`。
- Feature: Launcher 已显式引入 EDC 官方 `auth-configuration`、`auth-tokenbased`、`auth-delegated` 依赖，并在 `/tds/status` 中新增 `identity` 节点，作为后续接企业身份认证时的观测与配置出口。
- Fix: 钱包分账触发链路现在会优先保留并回填 `connectorId / connectorName / publisherUserId / publisherOrgId / ownerDeptId / providerNodeDid` 等业务字段；分账金额按向上取整且最小为 `1` 的规则计算，避免奖励值较小时出现 `SKIPPED_ZERO_REWARD` 假失败。
- Fix: Token 台账与平台分账台账中的 `tx_hash / reward_tx_hash / settlement_tx_hash` 已扩展到 `VARCHAR(1024)`，并在 Java 侧统一做安全截断，避免链 SDK 返回超长 `CHAIN_ERROR:{reason}` 时把奖励/分账接口打成数据库 500。
- Feature: `GroupWarehouse` 已新增真实 JDBC / HTTP 查询执行器、模板白名单配置、inline SQL 安全限制，以及输入流关闭后的审计封装。
- Feature: 数仓查询模板现已升级为在线维护模式：`blockchain-notary` 新增 `WarehouseTemplateService`、MyBatis 映射和 `warehouse_query_template` 表，启动时会把文件模板导入数据库，运行时优先解析数据库模板。
- Feature: 审计与 Token 已按真实控制面事件闭环，使用 `TransferProcessObservable` 在 `completed / terminated / suspended` 事件中完成链上封存、失败标记和奖励发放。
- Feature: 新增用户数字钱包与分账闭环，现已进一步拆分为独立 `wallet-service` 项目；`blockchain-notary` 改为远程钱包客户端，`token-incentive` 在奖励确认后自动触发二次分账。
- Feature: Launcher 新增 `TdsManagementApiExtension`，在 management API context 下暴露 `/tds/status`、`/tds/dids/{did}`、`/tds/contracts/{contractId}`、`/tds/transfers/{transferId}`、`/tds/tokens/{nodeAddress}`。
- Feature: Launcher 管理接口已补齐 `POST /tds/dids`，业务系统可通过统一管理口完成 DID 注册/更新，不必再绕过 Connector 直接调用链服务。
- Feature: `blockchain-notary` 已把 `did_cache` 扩展为节点目录缓存结构；Launcher 管理接口新增 `/tds/nodes` 与 `/tds/nodes/discover`，支持按 DID 发现其他 Connector 并回写本地缓存。
- Feature: `blockchain-identity` 现已支持链上枚举 DID 文档；Launcher 管理接口新增 `/tds/nodes/sync`，可把新版 DIDRegistry 中的已注册节点同步到本地目录缓存。
- Feature: Launcher 已补充钱包接口：`/tds/wallets`、`/tds/wallet-settlements`，当前由 Connector 转发到独立钱包服务，并在 `/tds/persistence` 中明确钱包主档和分账流水落点。
- Feature: Launcher 已新增 `/tds/wallet-recharges` 代理接口，用于给钱包 DID 充值；`/tds/status` 中的钱包状态现已额外暴露 `tokenReady` 与钱包侧 Token 合约地址。
- Feature: Launcher 已补充 `sql-core`、`sql-bootstrapper`、`sql-pool-apache-commons`、`asset-index-sql`、`policy-definition-store-sql`、`contract-definition-store-sql`、`contract-negotiation-store-sql`、`transfer-process-store-sql`、`edr-index-sql`、`accesstokendata-store-sql` 与 `postgresql` 驱动，控制面核心状态默认写入 Postgres。
- Feature: 已明确控制面状态表落点：`edc_asset`、`edc_policydefinitions`、`edc_contract_definitions`、`edc_contract_negotiation`、`edc_contract_agreement`、`edc_transfer_process`、`edc_edr_entry`、`edc_accesstokendata`。
- Feature: 钱包模块已拆成独立 Spring Boot 3.4.7 项目 `wallet-service`，可单独打包部署；Connector 本地编译已验证不再依赖内置 `UserWalletService`。
- Fix: `blockchain-core` 现已支持显式交易账户文件 `tds.blockchain.account.file`；本地和容器运行时统一从 `conf/certs/chain-account.pem` 读取交易私钥，避免再次误用 `sdk.key`。
- Feature: `scripts/blockchain/blockchain-mode.sh off` 现在保留 `TDS_DID_ENABLED=true`、`TDS_TOKEN_ENABLED=true`，实现“关链不关业务”；DID、奖励、钱包分账和充值改由数据库底账承接。
- Feature: Connector 已补齐 P0 生产基线：`tds.production-mode` 启动护栏、`/tds/production-readiness` 运行时检查、生产模式下禁止 legacy 管理认证、`iam-mock`、inline SQL 和自动建表。

*注：后续在上述 4 大扩展内新增 Java 逻辑设计或任何对 EDC 原生核心机制的覆写，必须在此文件予以说明。*
