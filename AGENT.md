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
- 新增 `docs/V0.1/connector-warehouse-integration.md`，明确了 Connector 与数仓系统的对接流程、当前缺口和协作分工。
- `GroupWarehouse` 模块已补齐模板白名单、JDBC/HTTP 执行器和审计流封装；本地双 Connector 演示已验证真实目录查询、谈判、传输与钱包分账闭环，当前剩余缺口主要集中在链上自动部署脚本和生产化配置。
- `blockchain` 三个合约均已补充 owner / 授权角色控制，避免任意地址注册 DID、伪造存证或无限增发 Token。

## 2026-04-07 生产闭环增强
- `DIDRegistry.sol` 已扩展为完整 DID 生命周期合约，支持 `register / update / reactivate / deactivate` 与元数据查询；Java 侧 `FiscoDidService` 已同步支持幂等注册和链上解析。
- `DataContractNotary.sol` 已补齐 `INITIATED / COMPLETED / FAILED` 状态、失败原因与查询接口；控制面已通过 `TransferAuditListener` 在真实 `TransferProcess` 事件中完成链上封存或失败标记。
- `IncentiveToken.sol` 已新增基于 `rewardId` 的幂等奖励接口 `rewardTransfer`；`TokenRewardService` 已按 `contractId + nodeAddress` 生成幂等键，避免重复发放。
- `GroupWarehouse` 现在会在数据流关闭时记录 `transferId`、`dataHash`、`dataSizeBytes` 和奖励目标，再由控制面补齐真实 `contractId`，打通“数仓输出 -> 本地审计 -> 链上存证 -> Token 台账”的闭环。
- Connector Launcher 已新增只读 TDS Management API，用于统一查询区块链状态、DID、合约存证、传输审计和 Token 台账。
- EDC 控制面核心状态已切换到官方 Postgres SQL store：策略、合同定义、合同谈判、传输过程、EDR/AccessTokenData 不再是内存态，默认由 `tds-edc-postgres` 持久化；MySQL 继续仅承载自定义审计与 Token 台账。
- 前端已新增“接口总览”页，统一展示 Management API、DSP API、治理查询 API、运行入口和存储落点；当前同步文档为 `docs/V1.0/接口总览与存储说明.md`。
- 当前标准端口口径已按 EDC 0.16.0 源码收口：逻辑上存在 `default / management / protocol / control` 四个 HTTP context，且 `PortMappingRegistryImpl` 会按端口直接判重，不能共端口复用。项目现显式拆分为 `8181 = default`、`8182 = management`、`8183 = protocol`、`8184 = control`；宿主机默认公开 Provider `8181/8182/8183`、Consumer `8281/8282/8283`，`control` 仅保留容器内使用。其余基础端口为前端 `8088`、MySQL `3307`、Postgres `5433`、Mock Warehouse `8090`。

## 2026-04-09 数字钱包与用户分账模块
- 新增“数字钱包”业务能力：资产发布时除了节点 DID，还支持登记 `connectorId / connectorName`，明确这份资产发布到哪个 Connector。
- `platform_usage_ledger` 已扩展 Connector、钱包归属和用户分账结果字段，便于业务系统直接对接。
- 新增链上合约 `UserWalletSettlement.sol`，用于将“平台把多少收益分给哪个用户钱包”的事实锚定上链，不与节点级 Token 奖励混淆。
- 数字钱包已从 Connector 内置模块拆分为独立项目 `wallet-service`：使用 JDK 21 + Spring Boot 3.4.7，独立维护 `tds_wallet.user_wallet_account` 与 `tds_wallet.wallet_settlement_ledger`，并负责 `UserWalletSettlement` 链上存证。
- `edc-connector` 现仅保留钱包远程客户端与业务台账回写逻辑；`token-incentive` 在奖励确认后会自动调用独立钱包服务，按“钱包 DID - Connector DID”绑定关系生成用户分账流水，并兼容 `connectorId` 做业务路由。
- 前端“数字钱包”页与 `/tds/wallet*` 接口能力保留，但运行时已切换为经由 Connector 代理/转发到独立钱包服务；资产页同步新增 `connectorId / connectorName` 字段。

## 2026-04-09 数仓查询模板在线化
- `warehouse-queries.properties` 不再是唯一模板来源；运行时已新增 `warehouse_query_template` MySQL 维护表，优先从数据库读取 `queryTemplateId -> JDBC/HTTP 执行映射`。
- `warehouse-queries.properties` 保留为启动种子和兜底配置：当数据库表为空时自动导入默认模板；当数据库不可写时仍可作为只读回退源。
- `warehouse-queries.properties` 已补齐模板名称、说明、参数示例等维护元数据；仓库新增 `sql/warehouse_query_template_seed.sql`，可手工把默认模板种子写入 `tds_audit.warehouse_query_template`。
- Connector Management API 已新增 `/tds/warehouse-templates`、`/tds/warehouse-templates/bootstrap` 等接口，支持模板列表、详情、增改删和默认模板导入。
- 前端已新增“查询模板”页，供运营维护模板编号、参数示例、执行模式、目标地址、Header/Body 模板和启停状态；资产页继续只负责引用 `queryTemplateId`。

## 2026-04-09 双 Connector 验收结论
- `tools/demo-flow.sh` 已升级为双节点端到端验收脚本，覆盖钱包建档、资产发布、目录查询、合同谈判、传输完成、业务补录、平台到用户的钱包分账，以及 MySQL 台账查询。
- Connector Launcher 已补齐 DSP 2025 HTTP API 运行时、`control-plane-api`、`transform-lib` 与手工 SPI 注册的 `TdsJsonTransformerExtension`，修复了双节点目录/谈判/传输完成链路中的运行时缺件问题。
- Mock Warehouse 已固定为单 worker，确保 `/receive` 与 `/received` 共享同一份内存接收队列，避免本地演示中出现“传输已推送但接收计数为 0”的假阴性。
- 2026-04-09 本地验收结果：双 Connector 传输状态达到 `COMPLETED`，接收端确认收到 1 条 PUSH 数据，钱包分账记录成功生成，`platform_usage_ledger` 分账状态更新为 `PENDING`，发布用户钱包余额增加到 `1`。
- 当前仍保留一个非阻塞告警：Provider 侧 `/tds/transfers/{transferId}` 对 Consumer 视角的传输 ID 可能返回 404，demo 脚本将其视为审计辅助告警，不影响主链路验收结论。

## 2026-04-10 区块链总开关与稳定性修复
- 新增稳定版一键区块链总开关：`bash tools/blockchain-mode.sh on|off|status`。`on` 会自动拉起本机 FISCO BCOS、编译并部署本地合约、生成 `.env.blockchain.local`，再重启前端、双 Connector 与钱包服务；`off` 会统一写回关闭态开关并停掉本机链节点。
- 本地 FISCO BCOS 节点启动方式已改为仓库内运行时 HOME + 双重 fork 脱离当前 shell，会话结束后节点也能继续提供 `20200-20203` RPC 端口，解决“开关打开后过一会儿链就断开”的问题。
- Solidity 编译已固定到 `evmVersion=paris`，兼容 FISCO BCOS 3.5.0，避免本地自动部署合约时出现 `invalid/undefined opcode`。
- Connector 与钱包的链路台账字段已统一扩展并做安全截断，`CHAIN_ERROR:{reason}` 类长错误不再导致奖励/钱包分账接口因为 `tx_hash` 列长度不够而返回 5xx。

## 2026-04-11 生产级链路收口
- 链上签名账户已从错误的 TLS 证书私钥 `sdk.key` 切换为专用交易账户 `conf/certs/chain-account.pem`；`blockchain/start_network.sh` 会在本地自动从 `node0/conf/node.pem` 同步生成该文件，Connector / wallet-service / 本地合约部署统一使用这把链账户私钥。
- `edc-connector` 与 `wallet-service` 新增显式账户文件配置：`tds.blockchain.account.file` / `TDS_BLOCKCHAIN_ACCOUNT_FILE` 与 `wallet.chain.account-file` / `TDS_WALLET_CHAIN_ACCOUNT_FILE`。
- 独立钱包服务已新增 DID 充值能力：新增 `wallet_recharge_ledger` 台账、`/api/wallet/wallet-recharges*` 接口、Connector 代理 `/tds/wallet-recharges*`、前端钱包充值弹窗与充值记录列表。
- Connector Management API 已新增 `POST /tds/dids`，业务系统可直接通过统一管理口注册或更新 DID 文档。
- 新增业务接入模块 `tds-business-sdk`，提供 `TdsSpaceClient`，统一以 JSON 输入输出方式封装钱包、资产、策略、合同、目录、谈判、传输和业务补录接口；当前推荐以 `registerDid -> publishDataOffering -> listAssets -> startDataExchange -> getExchangeStatus` 五步作为标准对接路径。
- `tools/demo-flow.sh` 已支持 `WALLET_TOP_UP_AMOUNT` 预充值开关；2026-04-11 本地实测结果为“钱包充值 CONFIRMED + 传输 COMPLETED + 钱包分账 ANCHORED + 最终余额正确回写”。
- Linux 部署口径已收口到 Docker Compose v2 + `host-gateway`，前端默认传输接收地址改为 `http://localhost:9999/receive`，避免浏览器环境依赖 `host.docker.internal`。

## 2026-04-11 节点发现中心
- `tds_audit.did_cache` 已升级为节点目录缓存，除 DID 之外还保存 `public_key_b64`、`service_endpoint`、`controller`、`active`、`cached_at`，作为“其他 Connector 接入后如何被发现”的统一本地索引。
- Connector Management API 已新增 `GET /tds/nodes` 与 `POST /tds/nodes/discover`：前者返回“本节点 + 已缓存节点”，后者按 DID 主动解析其他节点并回写目录缓存。
- 前端已新增“节点目录”页 `/nodes`，运营可以直接按 DID 发现外部节点，复制 DID、协议地址和 SDK 推荐对接 JSON。
- `tds-business-sdk` 已新增 `discoverNode`、`listNodes`、`resolveNodeAddressByDid`，并支持在目录、谈判、传输、高阶交换接口里只传 DID，让 SDK 自动补全协议地址，不再要求业务方手工维护一份 DSP 地址表。

## 2026-04-11 链上节点全量同步
- `DIDRegistry.sol` 已新增链上枚举能力：`getDIDRecord`、`getDidCount`、`getDidAt`，新加入节点可以显式从链上分页同步已注册 DID，而不再只能“知道某个 DID 后单点解析”。
- `DidService` / `FiscoDidService` 已新增 DID 枚举接口；如果链上仍是旧版 DIDRegistry，Connector 会明确返回“当前合约不支持枚举，需要重部署新版合约”。
- Connector 管理口已新增 `POST /tds/nodes/sync`，用于把链上已注册节点同步到本地 `did_cache`；前端节点目录页也新增“同步链上节点”按钮。
- `tds-business-sdk` 已新增 `syncNodes`，业务系统可以在启动或首次对接时先同步全链节点目录，再继续走目录、谈判和传输流程。

## 2026-04-11 关链落库模式
- `bash tools/blockchain-mode.sh off` 的语义已从“关闭整套链相关业务”调整为“关闭链写入，但保留可信业务功能并改走数据库底账”。
- `blockchain-identity` 新增 `LocalDidService`，关链时 DID 注册、解析、列表和停用都直接落 `tds_audit.did_cache`，不再退化成不可用的 noop。
- `token-incentive` 在 `TDS_CHAIN_MASTER_ENABLED=false` 时仍会注册奖励监听器，Token 奖励会写入 `tds_audit.token_ledger`，状态标记为 `LOCAL_RECORDED`，并继续驱动后续钱包分账。
- `wallet-service` 在链关闭时会把充值和分账分别写入 `wallet_recharge_ledger`、`wallet_settlement_ledger`，状态同样记为 `LOCAL_RECORDED`，`tx_hash` 记为 `LOCAL_ONLY:CHAIN_DISABLED`。
- 前端 Token/钱包页已兼容 `LOCAL_RECORDED` 状态，运营可以直接看出当前是“表替链”模式，而不是误判为失败。

## 2026-04-11 私有仓库镜像部署
- `docker-compose.yml` 和 `docker-compose.two-node.yml` 已补充自定义镜像变量：`TDS_EDC_CONNECTOR_IMAGE`、`TDS_WALLET_SERVICE_IMAGE`、`TDS_FRONTEND_IMAGE`、`TDS_MOCK_WAREHOUSE_IMAGE`。
- 现在本地仍可 `docker compose build`，线上也可以通过 `.env` 指向阿里云个人仓库镜像，然后执行 `docker compose pull && docker compose up -d --no-build`。
- Provider 与 Consumer 共用同一个 `tds-edc-connector` 镜像，不需要拆成两个仓库；FISCO BCOS 仍按宿主机脚本启动，不走当前 Compose 的业务镜像仓库。

## 2026-04-13 双节点谈判配置修复
- Provider 的 `EDC_HOSTNAME` 与 `EDC_PARTICIPANT_ID` 已下沉到基础 `docker-compose.yml`，不再只依赖双节点覆盖文件。
- 这样即使先用单节点方式起过 Provider，再追加 Consumer 进行双节点联调，Provider 也能稳定拿到 `edc.participant.id`，避免 `tools/demo-flow.sh` 在 Step 7 谈判阶段长期停在 `REQUESTED`。

## 2026-04-13 EDC 端口模型二次收口
- 已按 Eclipse EDC 0.16.0 源码逐项核对当前 launcher 实际装载的 HTTP context：`default`、`management`、`protocol`、`control` 均已被引入，且 EDC 默认会把 `protocol` 绑到 `8282`、`control` 绑到 `9191`。
- 继续深挖到 `PortMappingRegistryImpl` 后确认：EDC 0.16.0 会按端口直接判重，`default / management / protocol / control` 不能共端口复用；此前“把 `protocol` 复用到 `8181`、把 `control` 复用到 `8182`”的思路会在启动阶段直接报 `A binding for port already exists`。
- 现已在 `config.properties`、`docker-compose.yml`、`docker-compose.two-node.yml` 中显式改为 `8181 = default`、`8182 = management`、`8183 = protocol`、`8184 = control`；宿主机默认公开 Provider `8181/8182/8183`、Consumer `8281/8282/8283`，`control` 仅保留容器内使用。
- 前端控制台现已拆分 Provider / Consumer 两套路由代理：资产、模板、钱包、治理查询走 Provider management；目录、谈判、传输走 Consumer management，不再把双节点职责混进一个 `/api/management`。

## 2026-04-14 端口安全与 SDK 强类型化
- 已新增 `docs/V1.0/端口、安全与身份认证说明.md`，对照 EDC 0.16.0 源码把官方常见 6 类 context（`default / management / protocol / control / public / provision`）和当前单 runtime 实际启用的 4 类 context 分开说明，并补充了 `8185 / 8186` 的 dedicated data-plane 预留口径。
- Launcher 已显式引入 EDC 官方 `auth-configuration`、`auth-tokenbased`、`auth-delegated` 扩展依赖，并在 `config.properties` 中补充企业 IAM / JWKS / delegated auth 的预留配置说明。
- `/api/management/tds/status` 已新增 `identity` 节点，用于暴露当前 management 认证模式、DSP 身份模式以及业务身份认证状态；`/api/management/tds/identity/me` 现可直接回显当前请求透传进来的业务主体。
- `tds.identity.business-auth.*` 已不再只是配置预留：当前 Launcher 已真正注册 `/tds/*` 业务身份过滤器，支持 `header` 与 `api-key` 两种模式，同时默认放行 `/tds/status` 便于探活。
- `tds-business-sdk` 已新增 `TdsTypedSpaceClient`，在保留 `TdsSpaceClient` 原子 JSON 接口的同时，把 DID、节点发现、钱包、业务台账、资产、策略、合同、目录、谈判、传输、数仓模板等接口补成强类型请求/响应对象。
- `TdsTypedSpaceClient` 第二轮收口已把资产、策略、合同定义、目录、谈判、传输、交换状态、数仓模板等嵌套结构进一步拆成 concrete object；公共业务字段不再用 `Object / JsonNode` 承载，仅保留 `raw` 视图做排障。
- `tds-business-sdk` 已新增 49 个可执行示例测试，覆盖治理、钱包、资源、交换、模板五大类接口，且测试类和 typed client 公共方法都已补齐注释，可直接作为业务系统接入样例。
- 2026-04-14 第二轮复查已继续补齐两项生产化细节：一是新增 `docs/V1.0/tds-business-sdk接口对象与测试示例.md`，把各接口对应的请求对象、响应对象和示例测试方法逐项列清；二是将模板接口 `getPolicyTemplate / getContractDefinitionTemplate` 也收口为强类型对象，不再只返回通用 `TemplateResult`。
- `docs/V1.0/接口总览与存储说明.md` 已改为单 Connector 视角，聚焦一套 `8181/8182/8183/8184` 端口与一份 Postgres/MySQL/联盟链落点说明，避免文档层把双节点演示口径和单节点生产口径混在一起。
- 本地链环境稳定性也在本轮补强：`blockchain/start_network.sh` 现在会在历史 `nodes` 根目录残留时自动做根目录级备份，避免重复执行一键建链时因 `build_chain.sh` 的 “DIR already exist” 失败；实际验证后，本机 FISCO BCOS、双 Connector、钱包服务和 `tools/demo-flow.sh` 已恢复到链上 `ANCHORED` 闭环。
- `docs/V1.0/README.md` 已补成 V1.0 文档总索引，按“总览与架构 / 接口与对接 / 部署与运维 / 联盟链 / 业务操作”五类重新归档阅读路径；链侧 CentOS7 测试服务器也新增了 `docs/V1.0/chain-deploy-package/deploy-centos7-chain.sh` 包装脚本。

## 全局五步实现进度 (5-Steps Plan Tracking)
- [x] Step 1: 基础设施及合约实现 (Blockchain) --> *DID / Notary / Token / WalletSettlement 合约与权限控制已齐备*
- [x] Step 2: 核心桥接控制端开发 (EDC Connector) --> *控制面扩展、审计、奖励、钱包分账与 Postgres/MySQL 持久化已打通*
- [x] Step 3: 对外封装与代理支持 (API 代理层) --> *TDS Management API、业务查询接口与前端 `/api` 代理已完成*
- [x] Step 4: 可视化界面的集成对接 (Frontend) --> *资产、合同、传输、治理、钱包、接口总览页面均已接通*
- [x] Step 5: E2E 集成验收与系统演示 --> *双 Connector `tools/demo-flow.sh` 已验证目录、谈判、传输、分账、MySQL 台账闭环*

（每次完成一个 Step 的里程碑，需在此更新进度）
