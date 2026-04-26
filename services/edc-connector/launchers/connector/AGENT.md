# Connector Launcher 项目档案 (LAUNCHER AGENT)

> 更新时间：2026-04-21
> 本文件是 `services/edc-connector/launchers/connector` 的长期上下文入口。凡是修改 launcher 依赖、SPI 注册、运行端口、配置项、Management API、认证方式、生产护栏或启动命令，必须同步更新本文件。

## 项目定位

本项目是 TDS EDC Connector 的启动组装包，负责把 EDC 原生运行时、控制面、数据面、DSP 2025 API、SQL Store、认证扩展和 TDS 自定义扩展合成一个可启动 fat jar。

它不直接承载独立业务服务；业务扩展逻辑应放在 `extensions/*`，本目录只负责装配、运行时配置、SPI 注册和管理接口暴露。

## 启动方式

构建 launcher：

```bash
mvn -q -DskipTests package -f services/edc-connector/launchers/connector/pom.xml
```

运行 launcher：

```bash
cd services/edc-connector/launchers/connector
java -Dedc.fs.config=config.properties -jar target/connector-1.0.0-SNAPSHOT.jar
```

Docker 镜像中入口等价于：

```bash
java -Dedc.fs.config=config.properties -jar app.jar
```

默认 Provider 端口：

1. `8181`：default context
2. `8182`：management context
3. `8183`：protocol context
4. `8184`：control context，仅容器内使用

## 技术栈

1. Java 21
2. Maven Shade Plugin fat jar
3. Eclipse Dataspace Components 0.16.0
4. EDC DSP 2025 HTTP API
5. EDC Management API
6. EDC SQL Store / Postgres
7. Jetty / Jersey / JSON-LD / Transform Lib
8. EDC `auth-tokenbased` / `auth-delegated`
9. 手工 `META-INF/services` SPI 注册

## 当前功能

1. 装配 EDC `boot`、`connector-core`、`control-plane-core`、`management-api`、`data-plane-http` 和 DSP 2025 运行时。
2. 装配 TDS 自定义扩展：`blockchain-core`、`blockchain-identity`、`blockchain-contract`、`blockchain-notary`、`token-incentive`。
3. 注册 `TdsJsonTransformerExtension`，修复 PUSH 传输阶段 JSON 泛型转换问题。
4. 注册 `TdsManagementApiExtension`，在 management context 下暴露 `/tds/*`。
5. 装配 EDC 官方 Postgres SQL Store，使资产、策略、合同定义、谈判、传输、EDR 和 AccessTokenData 持久化。
6. 暴露生产就绪检查 `/tds/production-readiness`。
7. 支持 management API `tokenbased` / `delegated` 认证装配。
8. 支持业务身份过滤器 `tds.identity.business-auth.*`。
9. 通过 `config.properties` 和 Compose 环境变量维护本地、双节点和生产部署口径。

## 文档维护硬规则

1. 修改 launcher 依赖、SPI 文件、shade 打包、fat jar 名称或主类启动方式时，必须更新本文件。
2. 修改 HTTP context、端口、路径、健康检查、认证方式或生产护栏时，必须同步更新本文件、根级 `AGENT.md`、Docker Compose、SDK 示例和部署文档。
3. 新增、删除或调整 `/tds/*` 管理接口时，必须同步更新本文件、`services/edc-connector/AGENT.md`、SDK、控制台接口总览页和对应扩展 `AGENT.md`。
4. 新增扩展依赖或移除扩展依赖时，必须同步更新本文件和父级 `services/edc-connector/AGENT.md` 的扩展清单。
5. 不允许只改 `pom.xml`、`config.properties` 或 SPI 资源，而让本文件继续描述旧 launcher 行为。

## 逻辑变更记录:
- Init: 创建配置文件。
- Feature: 运行时已显式装配 `boot`、`connector-core`、`control-plane-core`、`management-api`、`data-plane-http`、DSP 2025 HTTP API 运行时、`control-plane-api`、`transform-lib` 和全部 TDS 自定义扩展，形成可启动的 fat jar。
- Feature: 新增 `TdsJsonTransformerExtension`，通过 launcher 自身的 SPI 资源把 `JsonValue -> Object` 泛型转换器注册进运行时，修复 PUSH 传输完成阶段的 DataAddress 反序列化问题。
- Feature: 新增 `TdsManagementApiExtension`，通过 launcher 自身的 SPI 资源把只读治理接口注册进 management API context。
- Feature: 引入 EDC 官方 Postgres SQL store 与 `sql-bootstrapper`，策略、合同定义、合同谈判、传输过程与 EDR 不再使用内存态；`config.properties` 默认区分 Postgres 状态库与 MySQL 审计库。
- Feature: Provider 默认对外端口已调整为 `8181/8182/8183`，双节点演示中的 Consumer 映射为 `8281/8282/8283`；容器健康检查同时覆盖 `/api/check/health`、`/api/management/tds/status` 和 `/api/protocol/.well-known/dspace-version`，把默认口、管理口、协议口一起纳入探测。
- Feature: 统一接口说明位置为 `apps/internal-console` 的“接口总览”页和 `docs/current/接口总览与存储说明.md`。
- Feature: 管理接口已新增钱包能力：`/tds/wallets` 与 `/tds/wallet-settlements` 当前作为独立 `wallet-service` 的代理入口，并在 `/tds/status`、`/tds/persistence` 中暴露钱包服务状态与落点。
- Feature: 管理接口已新增 `/tds/wallet-recharges`，用于手工给钱包 DID 充值；钱包状态响应也新增 `tokenReady` 与 Token 合约地址，便于前端和巡检脚本判断充值链路是否可用。
- Feature: 管理接口已新增 `POST /tds/dids`，对外支持通过统一管理口注册或更新 DID 文档，便于业务 SDK 和外部系统直接完成 DID 入链。
- Feature: 管理接口已新增 `GET /tds/nodes` 与 `POST /tds/nodes/discover`，前者返回“本节点 + did_cache 缓存”节点目录，后者支持按 DID 主动发现其他 Connector 节点并回写本地缓存。
- Feature: 管理接口已新增 `POST /tds/nodes/sync`，用于从链上分页同步已注册 DID 到本地节点目录缓存；如果链上仍是旧 DIDRegistry，会返回明确的“当前合约不支持枚举”提示。
- Feature: 管理接口已补齐业务补录与分账触发能力：`/tds/business/transfers` 用于回填业务申请上下文，`/tds/wallet-settlements/trigger` 用于平台到用户钱包的手工/补偿分账。
- Feature: 管理接口已新增数仓模板维护能力：`/tds/warehouse-templates` 支持模板列表、详情、增改删，`/tds/warehouse-templates/bootstrap` 支持把 `warehouse-queries.properties` 默认模板导入 MySQL 管理表。
- Feature: `scripts/demo/demo-flow.sh` 已基于当前 Launcher 运行时完成双 Connector 本地验收，验证了目录、谈判、传输、接收端落数、钱包分账与台账查询闭环。
- Feature: 当前 `config.properties` 已改为通过 `tds.wallet.service.*` 指向外部钱包服务；Launcher 不再把钱包主档/分账流水落到 Connector 自己的 `tds_audit` 库里。
- Feature: `/tds/persistence` 已补充 `warehouse_query_template` 落点说明，用于标识数仓查询模板在线维护表。
- Feature: Launcher 已补充官方认证扩展依赖 `auth-configuration`、`auth-tokenbased`、`auth-delegated`，为后续接企业 IAM / JWKS / delegated auth 预留正式装配位。
- Feature: `/tds/status` 已新增 `identity` 状态节点，统一暴露 management 认证模式、DSP 身份模式以及业务身份认证开关；同时新增 `/tds/identity/me` 调试入口，用于回显当前请求透传的业务主体。
- Feature: `tds.identity.business-auth.*` 已补成真实运行时能力：Launcher 会按需在 `/tds/*` 上注册业务身份过滤器，当前支持 `header` 与 `api-key` 两种模式，并默认放行 `/tds/status`。
- Doc: 已新增 `docs/current/端口、安全与身份认证说明.md` 与 `docs/current/tds-business-sdk接口对象与测试示例.md`，分别沉淀端口安全边界/身份接法和 SDK 接口对象/测试样例，作为对外交付与业务接入的标准口径。
- Fix: 结合 EDC 0.16.0 源码二次核对后，现已显式收口 4 个 HTTP context：`default`、`management`、`protocol`、`control`。由于 `PortMappingRegistryImpl` 会按物理端口直接判重，当前不能再把 `protocol/control` 与其他 context 共端口复用，现已明确改为 `8181 = default`、`8182 = management`、`8183 = protocol`、`8184 = control`，不再让运行时偷偷回落到默认的 `8282 / 9191`。
- Doc: 第三轮源码复查已把“官方常见 6 类 context”和“当前 launcher 实际启用 4 类 context”分开说明：`public` 与 `provision` 现仅作为 dedicated data plane 预留口径写入文档与配置注释位，不再和当前单 runtime 启用状态混淆。
- Fix: Provider 侧 `EDC_HOSTNAME` / `EDC_PARTICIPANT_ID` 已下沉到基础 `docker-compose.yml`，避免只重建单节点 Provider 时缺少 `edc.participant.id`，导致双节点 `demo-flow.sh` 卡在 Step 7 谈判 `REQUESTED`。
- Fix: `config.properties` 现内置 Provider 默认 `edc.hostname=tds-edc-connector` 与 `edc.participant.id=tds-provider-participant`，作为运行时兜底；双节点模式下 Consumer 继续依赖环境变量覆盖成自己的身份。
- Fix: 前端控制台现已拆分 Provider / Consumer 两套 management 代理入口，避免资产发布、治理查询、目录拉取、谈判、传输全部误走同一台 Connector 的管理口。
- Feature: `docker-compose.yml` 与 `docker-compose.two-node.yml` 现已把 `TDS_IDENTITY_PROTOCOL_MODE` 和 `TDS_IDENTITY_BUSINESS_AUTH_*` 透出到运行环境，测试环境无需再手改 `config.properties` 就能打开业务身份校验。

## 常见问题补充

### 1. Connector 暴露哪些端口，各自做什么
- EDC 0.16.0 源码里，当前 launcher 依赖实际会注册 4 个 API context：
  - `default`：`web.http.*`
  - `management`：`web.http.management.*`
  - `protocol`：`web.http.protocol.*`
  - `control`：`web.http.control.*`
- 项目现已显式把这 4 个 context 拆成 4 个物理端口：
  - `8181`：`default`
  - `8182`：`management`
  - `8183`：`protocol`
  - `8184`：`control`（仅容器内使用）
- 具体职责：
  - `8181`：健康检查 `/api/check/health`、版本 `/api/v1/version` 等基础公开接口
  - `8182`：管理接口 `/api/management/v3/*`、TDS 增强治理 `/api/management/tds/*`
  - `8183`：DSP 2025 协议 `/api/protocol/2025-1/*`
  - `8184`：内部控制回调 `/api/control/*`
- 双 Connector 演示中，Provider 宿主机映射是 `8181/8182/8183`，Consumer 为 `8281 -> 8181`、`8282 -> 8182`、`8283 -> 8183`。容器间调用的协议地址统一使用各自容器内的 `8183`，而 `8184` 作为 `control` context 仅在容器内保留。

### 2. 注册到链上的地址是什么
- 当前仓库默认没有写死任何真实链上合约地址，以下配置项都需要在部署合约后自行回填：
  - `tds.did.contract.registry.address`
  - `tds.blockchain.contract.notary.address`
  - `tds.blockchain.contract.token.address`
  - `tds.blockchain.contract.wallet-settlement.address`
- 节点身份默认配置为 `did:tds:local-node`，默认对外服务地址是 `http://localhost:8183/api/protocol/2025-1`。如果开启 DID 注册，写到链上的通常就是这个 DID 及其 service endpoint。
- 默认链能力开关均为关闭状态，只有在 `tds.blockchain.enabled=true`、`tds.did.enabled=true` 等开关打开且地址配置完整后，才会真正发起链上注册 / 存证。
- 当前默认链交易账户文件为 `conf/certs/chain-account.pem`；如果在 Linux/生产环境中自定义账户路径，需要同步修改 `tds.blockchain.account.file`，不要再把 `sdk.key` 当成交易签名私钥。
- 当前 `config.properties` 还预留了身份对接配置：
  - `tds.identity.protocol.mode`
  - `tds.identity.business-auth.enabled`
  - `tds.identity.business-auth.mode`
  - `tds.identity.business-auth.issuer`
  - `tds.identity.business-auth.jwks-url`
  后续如需接企业统一认证，可结合 `web.http.management.auth.type=delegated` 和 `web.http.management.auth.dac.*` 一起启用。

### 3. 哪些流程有回调 / 监听功能
- 合同谈判流程有回调：`NegotiationAnchorListener` 实现 `ContractNegotiationListener`，在 `requested/finalized/terminated` 状态变更时被 EDC 回调。当前最关键的是 `finalized`，Provider 会在这里尝试把合约锚定上链。
- 传输流程有两套回调：
  - `TransferAuditListener` 实现 `TransferProcessListener`，在 `completed/terminated/suspended` 时补审计台账。
  - `TransferRewardListener` 实现 `TransferProcessListener`，在 `completed/terminated` 时做 Token 奖励和钱包分账。
- DSP 协议本身也支持 HTTP callback。`scripts/demo/demo-flow.sh` 发起谈判请求时会传 `callbackAddresses`，默认回调到 Consumer 容器内可达的 `http://tds-edc-consumer:8183/api/protocol/2025-1`。

### 4. launchers 在 Eclipse 里怎么启动
- Launcher fat jar 的主类是 `org.eclipse.edc.boot.system.runtime.BaseRuntime`，不是项目里单独写的 `main` 类。
- 推荐方式：
  1. 将 `edc-connector` 作为 Maven 多模块项目导入 Eclipse。
  2. 新建 `Run Configurations -> Java Application`。
  3. `Main class` 填 `org.eclipse.edc.boot.system.runtime.BaseRuntime`。
  4. `Project` 选择 `launchers/connector` 所在模块。
  5. `Working directory` 设为 `services/edc-connector/launchers/connector`。
  6. `VM arguments` 填 `-Dedc.fs.config=config.properties`。
- 如果工作目录不是 `launchers/connector`，则把 VM 参数改成绝对路径，例如：
  `-Dedc.fs.config=/Users/guokemeng/own/code/dsp-connector/services/edc-connector/launchers/connector/config.properties`
- 这和容器里的启动方式一致，本质上就是执行：
  `java -Dedc.fs.config=config.properties -jar app.jar`
