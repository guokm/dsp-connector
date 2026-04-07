# 全局项目管理档案 (ROOT AGENT)

## 当前状态与核心约定 (Status & Rules)
- **项目名:** 可信数据空间 (Trusted Data Space - TDS)
- **技术栈:** Vue 3 (前端), Java 21 / Maven / Eclipse EDC 0.16.0 (控制/连接器层), FISCO BCOS 3.5.0 / Solidity (区块链信任层)。
- **核心规约:** 本项目下的任意三个大子模块 (`frontend`, `edc-connector`, `blockchain`) 若发生任何**逻辑性质的修改**，AI 开发助手**必须**同步修改并更新对应目录下的 `AGENT.md`，以此保证上下文在多次会话中的持久一致性。

## 重大事务逻辑变更与决议录 (Architectural Decisions)
- **业务资产互换规则:** 采用 EDC 原生 P2P 管理接口解决从内部大数仓（如通过 JDBC / HTTP）暴露地址登记的数据。
- **审计日志规则:** FISCO BCOS 底层 `DataContractNotary.sol` 即担当数据空间唯一不可抵赖的最高等级防篡改审计日志流水引擎。

## 2026-04-07 AI 审查修复摘要
- **安全修复:** `config.properties` 明文密码 `123456` 已替换为占位符 `CHANGE_ME_BEFORE_DEPLOY`，并添加警告注释。
- **版本对齐:** `edc.dataplane.version` 从 `0.10.0` 修正为 `${edc.version}(0.16.0)`，消除 data-plane-spi 版本冲突。
- **Artifact 修复:** 父 `pom.xml` 中无效的 `spi-core` artifact 已移除（EDC 0.16.x 中不存在），保留正确的 `core-spi`。
- **Launcher 补全:** `launchers/connector/pom.xml` 补充了 `connector-core`、`control-plane-core`、`dsp`、`management-api`、`data-plane-http`、`control-plane-aggregate-services` 六个 EDC 运行时必需依赖，使连接器可正常启动并暴露 Management API。
- **Docker 修复:** `docker-compose.yml` 为 `tds-edc-connector` 添加了 healthcheck（轮询 `/api/check/health`），并将 `tds-frontend` 的 `depends_on` 升级为 `condition: service_healthy`，彻底解决启动竞争条件导致的前端 502 问题。
- **.gitignore 修复:** 原文件只覆盖 `backend/target/`，已补充 `edc-connector/**/target/`、IDE 文件、blockchain 节点证书/私钥路径。
- **前端依赖补全:** `frontend/package.json` 从单一 `vue` 补充为含 `vue-router`、`pinia`、`axios`、`element-plus` 的完整依赖集合，为后续业务页面开发就绪。

## 最近一次结构修复摘要
- `edc-connector` 已改为通过手工 SPI 资源发现扩展，不再依赖注解处理器生成 EDC 扩展声明，以保证 Maven + JDK 21 可稳定构建。
- 区块链接入与审计默认关闭，只有证书、合约地址、MySQL 配置齐备时才启用，避免服务启动时伪造“成功的传输完成事件”。
- 新增 `docs/connector-warehouse-integration.md`，明确了 Connector 与数仓系统的对接流程、当前缺口和协作分工。
- `GroupWarehouse` 模块已补齐模板白名单、JDBC/HTTP 执行器和审计流封装，当前剩余缺口集中在 Data Plane 完整运行时、链上 wrapper 和管理 API。
- `blockchain` 三个合约均已补充 owner / 授权角色控制，避免任意地址注册 DID、伪造存证或无限增发 Token。

## 2026-04-07 生产闭环增强
- `DIDRegistry.sol` 已扩展为完整 DID 生命周期合约，支持 `register / update / reactivate / deactivate` 与元数据查询；Java 侧 `FiscoDidService` 已同步支持幂等注册和链上解析。
- `DataContractNotary.sol` 已补齐 `INITIATED / COMPLETED / FAILED` 状态、失败原因与查询接口；控制面已通过 `TransferAuditListener` 在真实 `TransferProcess` 事件中完成链上封存或失败标记。
- `IncentiveToken.sol` 已新增基于 `rewardId` 的幂等奖励接口 `rewardTransfer`；`TokenRewardService` 已按 `contractId + nodeAddress` 生成幂等键，避免重复发放。
- `GroupWarehouse` 现在会在数据流关闭时记录 `transferId`、`dataHash`、`dataSizeBytes` 和奖励目标，再由控制面补齐真实 `contractId`，打通“数仓输出 -> 本地审计 -> 链上存证 -> Token 台账”的闭环。
- Connector Launcher 已新增只读 TDS Management API，用于统一查询区块链状态、DID、合约存证、传输审计和 Token 台账。
- EDC 控制面核心状态已切换到官方 Postgres SQL store：策略、合同定义、合同谈判、传输过程、EDR/AccessTokenData 不再是内存态，默认由 `tds-edc-postgres` 持久化；MySQL 继续仅承载自定义审计与 Token 台账。
- 前端已新增“接口总览”页，统一展示 Management API、DSP API、治理查询 API、运行入口和存储落点；同步文档为 `docs/接口总览与存储说明.md`。
- 当前标准端口口径：前端默认 `8088`，EDC 管理接口 `8182`，EDC DSP / 通用 API `8181`，MySQL `3307`，Postgres `5433`，Mock Warehouse `8090`。

## 全局五步实现进度 (5-Steps Plan Tracking)
- [x] Step 1: 基础设施及合约实现 (Blockchain) --> *已编写 Solidity 骨架*
- [x] Step 2: 核心桥接控制端开发 (EDC Connector)
- [ ] Step 3: 对外封装与代理支持 (API 代理层)
- [ ] Step 4: 可视化界面的集成对接 (Frontend)
- [ ] Step 5: E2E 集成验收与系统演示

（每次完成一个 Step 的里程碑，需在此更新进度）
