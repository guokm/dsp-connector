# Eclipse EDC 源码阅读总结

> 阅读对象：架构师、平台研发、集成研发、交付工程师  
> 阅读目标：在不反复跳源码的情况下，理解 Eclipse EDC Connector 的整体架构、启动方式、模块分层、核心链路和与 TDS 项目的衔接点  
> 基于版本：本地阅读仓库 `edc/upstream/connector`（2026-04-14 当前工作区快照）

## 1. 先给结论

Eclipse EDC 不是“一个带若干包的应用”，而是一套非常标准的插件式运行时框架。

它的基本设计思路是：

1. 用 `SPI` 定义能力边界
2. 用 `core` 提供默认核心实现
3. 用 `extensions` 按场景装配 API、SQL、HTTP、IAM、Data Plane 等能力
4. 用 `ServiceExtension` + `@Inject / @Provider / @Provides` 完成运行时装配
5. 用 `BaseRuntime` 在启动时通过 `ServiceLoader` 扫描并启动整套扩展

如果只用一句话概括 EDC Connector 源码：

它本质上是一个“围绕数据交换的可插拔控制面与协议运行时”，而不是一个写死流程的单体系统。

## 2. 这份源码有多大

对本地源码做了简单统计：

1. `settings.gradle.kts` 中一共包含约 `250` 个 Gradle module
2. `src/main/java` 下约有 `1579` 个 Java 源文件
3. 顶层大致分成：
   - `core`
   - `extensions`
   - `data-protocols`
   - `spi`
   - `system-tests`
   - `dist/bom`

因此，阅读 EDC 源码最忌讳的方式，是“从某个 API Controller 开始盲跳”。  
更有效的方式，是先抓住它的分层模型，再顺着启动链路和主业务链路看。

## 3. 顶层目录怎么理解

### 3.1 `spi`

这是整个框架最底层的能力契约层。

这里定义的不是业务流程，而是“别人可以扩展什么、替换什么”。

典型内容：

1. `spi/common/boot-spi`
2. `spi/common/core-spi`
3. `spi/common/web-spi`
4. `spi/control-plane/*-spi`
5. `spi/data-plane/*-spi`
6. `spi/common/auth-spi`

你可以把它理解成：

“EDC 官方先把插槽开好，core 和 extensions 再往里面填实现。”

### 3.2 `core`

`core` 是框架默认核心实现。

它包含：

1. 启动与运行时基础设施
2. 控制面核心能力
3. 数据面核心能力
4. Data Plane Selector
5. Policy Monitor

这里解决的是：

1. 状态机怎么跑
2. 资产、合同、传输怎么管理
3. 数据流怎么启动
4. 默认内存实现是什么

### 3.3 `extensions`

`extensions` 是 EDC 真正体现“产品化”和“可装配”的地方。

这里放的是：

1. API 暴露
2. 认证与鉴权
3. SQL 持久化
4. HTTP、JSON-LD、Jersey、Jetty
5. IAM、DID、VC、OAuth2
6. Data Plane HTTP、Kafka、Signaling、自注册

很多你在项目里“以为是核心能力”的东西，其实都不在 `core`，而在 `extensions`。

### 3.4 `data-protocols`

这个目录处理的是协议层，尤其是 DSP。

它不是简单放几个 DTO，而是完整拆了：

1. 协议 SPI
2. 协议 HTTP core
3. catalog/negotiation/transfer 三类消息处理
4. 2025 版本协议实现

这说明 EDC 把“协议版本”也当作可替换能力来处理，而不是写死在控制面里。

### 3.5 `system-tests`

这是理解 EDC 真实运行拓扑的高价值目录。

因为这里会告诉你：

1. 官方认为一个可工作的 runtime 应该装哪些模块
2. Control Plane / Data Plane / Selector 是怎么分开的
3. 端口应该怎么配
4. 端到端场景到底怎么验证

### 3.6 `dist/bom`

这里提供的是官方“装配清单”。

它的意义不是业务逻辑，而是：

1. 告诉你哪些依赖是一组经过验证的组合
2. 方便你做自定义 runtime 的依赖裁剪

## 4. EDC 最核心的设计：ServiceExtension 运行时

EDC 的运行时核心不是 Spring，也不是 Jakarta CDI，而是自己的一套轻量扩展机制。

关键接口在：

`spi/common/boot-spi/src/main/java/org/eclipse/edc/spi/system/ServiceExtension.java`

### 4.1 `ServiceExtension` 生命周期

每个扩展都可以实现：

1. `initialize(ServiceExtensionContext context)`
2. `prepare()`
3. `start()`
4. `shutdown()`
5. `cleanup()`

含义分别是：

1. `initialize`：注入依赖后做初始化，可注册服务
2. `prepare`：所有扩展初始化后做准备工作，不建议再注册服务
3. `start`：真正开始对外工作
4. `shutdown`：停止服务
5. `cleanup`：释放更晚期资源

### 4.2 `ServiceExtensionContext`

上下文接口在：

`spi/common/boot-spi/src/main/java/org/eclipse/edc/spi/system/ServiceExtensionContext.java`

它承担两件事：

1. 读取配置
2. 注册/获取服务

这就是 EDC 的“轻量 IoC 容器”入口。

### 4.3 元模型注解

源码里反复出现这些注解：

1. `@Extension`
2. `@Inject`
3. `@Provider`
4. `@Provides`
5. `@Configuration`
6. `@Setting`
7. `@Settings`
8. `@Requires`

它们共同描述：

1. 这是一个扩展
2. 需要哪些依赖注入
3. 对外提供哪些服务
4. 需要哪些配置
5. 依赖哪些前置能力

这套注解不是“装饰”，而是运行时构图和装配的基础。

## 5. 启动链路：BaseRuntime 怎么把整个系统拉起来

真正的总入口是：

`core/common/boot/src/main/java/org/eclipse/edc/boot/system/runtime/BaseRuntime.java`

### 5.1 BaseRuntime 的启动步骤

源码里已经把步骤写得很清楚，大体是：

1. `createMonitor()`
2. `loadConfiguration()`
3. `createServiceExtensionContext()`
4. `buildDependencyGraph()`
5. `bootExtensions()`
6. 注册 shutdown hook

### 5.2 配置来源

`BaseRuntime` 内部用 `ConfigurationLoader`，组合：

1. 环境变量
2. 系统属性
3. 文件系统配置

这也是为什么你们 launcher 里用：

`-Dedc.fs.config=config.properties`

就能把整套运行时配置起来。

### 5.3 扩展是怎么发现的

`ExtensionLoader` 里走的是 `ServiceLoader` 机制。

对应源码：

`core/common/boot/src/main/java/org/eclipse/edc/boot/system/ExtensionLoader.java`

也就是说：

1. 只要某个模块把 `ServiceExtension` 实现在 `META-INF/services` 里注册出来
2. 它就能被 runtime 扫到

这也是你们当前 TDS 自定义扩展采用手工 `META-INF/services` 的根本原因。

### 5.4 依赖图是怎么构建的

核心在：

`core/common/boot/src/main/java/org/eclipse/edc/boot/system/DependencyGraph.java`

它会综合：

1. `@Provides`
2. `@Provider`
3. `@Inject`
4. `@Requires`

生成一个扩展依赖图，再做拓扑排序。

很关键的一点是：

EDC 不是随便按 classpath 顺序启动扩展，而是按依赖拓扑来启动。

### 5.5 扩展生命周期是怎么执行的

核心在：

`core/common/boot/src/main/java/org/eclipse/edc/boot/system/injection/lifecycle/ExtensionLifecycleManager.java`

顺序是：

1. 先注入 `@Inject` 字段
2. 调 `initialize`
3. 调 `@Provider` 方法注册服务
4. `context.freeze()`
5. 再统一调 `prepare`
6. 最后统一调 `start`

这个顺序很重要，因为它解释了很多“为什么 initialize 可以注册服务，而 prepare 不该再注册”的设计约束。

## 6. EDC 的 HTTP / 端口模型

这一层是你们项目最需要对齐源码的一层。

### 6.1 WebService 是统一 HTTP 注册面

接口在：

`spi/common/web-spi/src/main/java/org/eclipse/edc/web/spi/WebService.java`

它只干一件事：

让扩展把资源注册到指定 context。

注册方式包括：

1. `registerResource(resource)`
2. `registerResource(contextAlias, resource)`
3. `registerDynamicResource(contextAlias, target, resource)`

### 6.2 JettyExtension 是默认 Web 容器

关键源码：

`extensions/common/http/jetty-core/src/main/java/org/eclipse/edc/web/jetty/JettyExtension.java`

它负责：

1. 注册默认 `default` context
2. 创建 `JettyService`
3. 提供 `PortMappingRegistry`

默认口径：

1. `web.http.port=8181`
2. `web.http.path=/api`

### 6.3 端口不能复用的原因

关键源码：

`extensions/common/http/jetty-core/src/main/java/org/eclipse/edc/web/jetty/PortMappingRegistryImpl.java`

这里是按“端口号”判重，不是按“端口 + path”判重。

因此在 0.16.0 下：

1. `default`
2. `management`
3. `protocol`
4. `control`

不能共享同一个物理端口。

这也是你们前面把 `protocol/control` 从默认端口显式拆出来的根本依据。

### 6.4 官方常见的 6 类 context

从源码和 system-tests 综合看，常见有 6 类：

1. `default`
2. `management`
3. `protocol`
4. `control`
5. `public`
6. `provision`

对应代表源码：

1. `default`
   - `JettyExtension`
2. `management`
   - `ManagementApiConfigurationExtension`
3. `protocol`
   - `DspApiBaseConfigurationExtension`
4. `control`
   - `ControlApiConfigurationExtension`
5. `public`
   - 官方 e2e data-plane 测试运行时中显式使用 `web.http.public.port`
6. `provision`
   - `DataPlaneProvisionHttpExtension`

### 6.5 各 context 的默认值

源码里能直接看到的默认值：

1. `default`
   - `8181`
   - `/api`
2. `management`
   - `8181`
   - `/api/management`
3. `protocol`
   - `8282`
   - `/api/protocol`
4. `control`
   - `9191`
   - `/api/control`
5. `provision`
   - `8765`
   - `/provisioning`

`public` 在 system tests 中常作为 dedicated data plane public endpoint 使用。

## 7. 控制面：EDC 真正的业务心脏

如果说启动和 HTTP 是“底盘”，那控制面就是 EDC 的业务心脏。

控制面相关核心目录：

1. `core/control-plane`
2. `extensions/control-plane`

### 7.1 ControlPlaneDefaultServicesExtension

源码：

`core/control-plane/control-plane-core/.../ControlPlaneDefaultServicesExtension.java`

它提供很多默认 in-memory 服务：

1. `AssetIndex`
2. `ContractDefinitionStore`
3. `ContractNegotiationStore`
4. `TransferProcessStore`
5. `PolicyDefinitionStore`
6. `DataspaceProfileContextRegistry`

这说明：

如果你不接 SQL，EDC 也能跑，只是用默认内存实现。

### 7.2 ControlPlaneServicesExtension

源码：

`core/control-plane/control-plane-aggregate-services/.../ControlPlaneServicesExtension.java`

这是控制面聚合服务层，负责把底层 store/manager 组装成上层 service。

典型对外服务：

1. `AssetService`
2. `CatalogService`
3. `CatalogProtocolService`
4. `ContractAgreementService`
5. `ContractDefinitionService`
6. `ContractNegotiationService`
7. `ContractNegotiationProtocolService`
8. `PolicyDefinitionService`
9. `TransferProcessService`
10. `TransferProcessProtocolService`
11. `VersionProtocolService`

这一层很像你可以直接面向业务 API 的“服务 façade”。

### 7.3 CatalogService 其实只是“发消息”

源码：

`core/control-plane/control-plane-aggregate-services/.../CatalogServiceImpl.java`

它不会自己组 Catalog，而是构造 `CatalogRequestMessage`，然后交给：

`RemoteMessageDispatcherRegistry`

发送给对端。

这点很关键：

EDC 的 Catalog/Negotiation/Transfer，很多时候不是“本地 Controller 直接做完逻辑”，而是“控制面发远程协议消息 + 本地状态机异步推进”。

## 8. 合同谈判：状态机而不是同步调用

### 8.1 合同谈判管理器

源码主入口：

1. `ContractManagerExtension`
2. `AbstractContractNegotiationManager`
3. `ConsumerContractNegotiationManagerImpl`
4. `ProviderContractNegotiationManagerImpl`

### 8.2 ContractManagerExtension 做什么

源码：

`core/control-plane/control-plane-contract-manager/.../ContractManagerExtension.java`

它会创建并启动两套管理器：

1. Consumer Negotiation Manager
2. Provider Negotiation Manager

两边各自有独立状态机。

### 8.3 AbstractContractNegotiationManager 的核心思想

源码：

`core/control-plane/control-plane-contract-manager/.../AbstractContractNegotiationManager.java`

它的关键特征：

1. 继承 `AbstractStateEntityManager`
2. 基于状态进行批处理推进
3. 通过 `RemoteMessageDispatcherRegistry` 发协议消息
4. 通过 `ContractNegotiationObservable` 发事件

也就是说：

谈判不是一个同步 HTTP 调用链，而是“状态机 + 消息交换 + 事件通知”的组合。

### 8.4 这对 TDS 的意义

你们在 `NegotiationAnchorListener` 里监听谈判 finalized 去做链上锚定，完全符合 EDC 设计哲学。  
因为 EDC 官方本来就是用 observable/listener 的模式来让扩展挂接到状态机节点上。

## 9. 传输流程：控制面调度，数据面执行

### 9.1 TransferProcessManagerImpl

源码：

`core/control-plane/control-plane-transfer-manager/.../TransferProcessManagerImpl.java`

这是传输控制的核心状态机。

它负责：

1. 创建 `TransferProcess`
2. 基于状态推进消费者/提供者两侧流程
3. 与 DataFlowController 协调数据流准备和启动
4. 与对端交换 DSP transfer 消息
5. 处理 suspend / resume / complete / terminate

### 9.2 重要结论

EDC 的传输不是“控制面直接把数据搬了”。

而是：

1. 控制面先创建并推进传输状态
2. 控制面再协调数据面启动真实数据流
3. 数据面执行后通过 signaling / callback 把结果反馈回来

这也是为什么你们的审计、奖励、钱包分账最好挂在传输状态观察点上，而不是写死在 Controller 里。

## 10. 数据面：真实搬运数据的地方

### 10.1 DataPlaneFrameworkExtension

源码：

`core/data-plane/data-plane-core/.../DataPlaneFrameworkExtension.java`

这套 legacy Data Plane 还存在，但源码里已经明确标成：

`@Deprecated(since = "0.16.0")`

官方建议转向：

`Data Plane Signaling`

### 10.2 DataPlaneManagerImpl

源码：

`core/data-plane/data-plane-core/.../DataPlaneManagerImpl.java`

它负责：

1. 校验数据流能否处理
2. `provision`
3. `start`
4. `suspend`
5. `terminate`
6. 管理 `DataFlow` 状态机

### 10.3 PipelineServiceImpl

源码：

`core/data-plane/data-plane-core/.../PipelineServiceImpl.java`

这里体现了 EDC 数据面最本质的设计：

1. 先找 `DataSourceFactory`
2. 再找 `DataSinkFactory`
3. 匹配成功后创建 source/sink
4. 用 sink 去拉/推 source

所以 EDC 数据面天然适合扩展不同数据源和不同落点。

### 10.4 DataPlaneHttpExtension

源码：

`extensions/data-plane/data-plane-http/.../DataPlaneHttpExtension.java`

它做的事情很直接：

1. 注册 `HttpDataSourceFactory`
2. 注册 `HttpDataSinkFactory`

这就是为什么 `HttpData` 类型能在 EDC 中天然支持。

### 10.5 这对 TDS 数仓扩展的启发

你们当前的 `GroupWarehouse` 其实就是沿着 EDC 官方数据面扩展思路在做：

1. 自定义源类型
2. 自定义数据源工厂
3. 在数据流真正执行时再展开模板并访问数仓

这条路线是对的。

## 11. Data Plane Selector 与自注册

### 11.1 Selector 核心

源码：

`core/data-plane-selector/data-plane-selector-core/.../DataPlaneSelectorExtension.java`

它的职责是：

1. 在非嵌入式场景下选择合适的 Data Plane
2. 通过策略决定把哪个流交给哪个 Data Plane

### 11.2 自注册

源码：

`extensions/data-plane/data-plane-self-registration/.../DataPlaneSelfRegistrationExtension.java`

作用：

1. Data Plane 启动后向 Control Plane 注册自己
2. 声明支持哪些 source/sink/transferType
3. 用健康检查暴露注册是否完成

这意味着：

EDC 官方并不假设 Data Plane 一定和 Control Plane 在同一个进程里。

## 12. Data Plane Signaling：新版数据面协同路径

源码主入口：

1. `data-protocols/data-plane-signaling/.../DataPlaneSignalingApiExtension.java`
2. `extensions/data-plane/data-plane-signaling/data-plane-signaling-api/.../DataPlaneSignalingApiExtension.java`

这里要注意，源码里有两套名字接近的扩展：

1. 控制面侧的 signaling API
2. 数据面侧的 signaling API

它们共同完成：

1. Data Plane 注册
2. Transfer 状态通知
3. 数据流 provisioning / start / suspend / terminate

这也是 `control` context 重要性的根本原因。

## 13. DSP 协议层：EDC 不是“自己发 HTTP”，而是协议消息框架

### 13.1 DspHttpCoreExtension

源码：

`data-protocols/dsp/dsp-core/dsp-http-core/.../DspHttpCoreExtension.java`

它提供：

1. `DspHttpRemoteMessageDispatcher`
2. `DspRequestHandler`
3. `JsonLdRemoteMessageSerializer`
4. `DspProtocolTypeTransformerRegistry`
5. `DspRequestBasePathProvider`

这一层的本质是：

把控制面中的 catalog / negotiation / transfer 消息，序列化成 DSP HTTP 请求并发出去。

### 13.2 它依赖哪些关键能力

很重要的一组依赖：

1. `IdentityService`
2. `TokenDecorator`
3. `PolicyEngine`
4. `AudienceResolver`
5. `DataspaceProfileContextRegistry`

所以 DSP 协议层不是一个简单的 RestTemplate 调用器，它同时带着：

1. 身份
2. token
3. policy scope
4. profile/version

## 14. 官方身份认证：要分 Management 和 DSP 两层看

这部分最容易混淆。

### 14.1 Management API 认证

#### 入口

源码：

`extensions/common/auth/auth-configuration/.../ApiAuthenticationConfigurationExtension.java`

这层会读取：

`web.http.<context>.auth.*`

然后：

1. 按 `type` 找认证 provider
2. 生成 `AuthenticationService`
3. 注册 `AuthenticationRequestFilter`
4. 挂到对应 HTTP context 上

这说明：

Management API 的认证是“HTTP context 级别认证”。

#### tokenbased

源码：

1. `TokenBasedAuthenticationExtension`
2. `TokenBasedAuthenticationService`

机制非常直白：

1. 从配置或 Vault 拿 API Key
2. 校验请求头里的 `x-api-key`

#### delegated

源码：

1. `DelegatedAuthenticationExtension`
2. `DelegatedAuthenticationService`

机制是：

1. 从 `Authorization: Bearer <token>` 取 token
2. 用 JWKS 公钥校验
3. 用 token validation rules 校验 audience / nbf / exp / iat

也就是说：

官方 delegated auth 已经是比较标准的企业 JWT 接法。

### 14.2 DSP 协议身份

DSP 这层不是直接复用 management auth。

它走的是：

1. `IdentityService`
2. `ProtocolTokenValidatorImpl`

关键源码：

1. `spi/common/core-spi/.../IdentityService.java`
2. `core/control-plane/control-plane-aggregate-services/.../ProtocolTokenValidatorImpl.java`
3. `extensions/common/iam/iam-mock/.../MockIdentityService.java`

这里的设计思想是：

1. 出站时由 `IdentityService.obtainClientCredentials()` 获取 token
2. 入站时由 `IdentityService.verifyJwtToken()` 校验 token
3. 再通过 `DataspaceProfileContextRegistry` 按协议版本提取 participant id

### 14.3 `iam-mock` 到底是什么

`MockIdentityService` 的意义不是“正式方案”，而是：

1. 让本地 DSP 联调不用真正接 IAM
2. 让协议链路先跑通
3. 让系统测试和开发调试成本更低

所以你们当前把官方认证依赖保留、但 DSP 默认还是 `iam-mock`，是合理的工程选择。

## 15. Participant Context：新版本 EDC 很关键的抽象

源码：

`core/common/participant-context-single-core/.../SingleParticipantContextDefaultServicesExtension.java`

它提供：

1. `SingleParticipantContextSupplier`
2. `ParticipantContextConfigStore`
3. `ParticipantIdentityResolver`

这里体现出一个重要变化：

EDC 现在把“参与方上下文”单独抽象出来了，而不是把 `participantId` 写死成一个全局常量。

对你们的意义是：

后面如果要支持更复杂的组织/租户/多参与方运行时，这层抽象非常关键。

## 16. 存储模型：默认内存，按扩展切 SQL

### 16.1 默认内存实现

如前面所说：

`ControlPlaneDefaultServicesExtension`

先提供 in-memory 默认实现，保证最小可运行。

### 16.2 SQL 扩展如何覆盖默认实现

以资产索引为例，源码：

`extensions/control-plane/store/sql/asset-index-sql/.../SqlAssetIndexServiceExtension.java`

它会：

1. 创建 SQL 版 `AssetIndex`
2. 注册到 context
3. 通过 `SqlSchemaBootstrapper` 加载 schema

这个模式在合同定义、谈判、传输、EDR、AccessTokenData 等 store 上都是一致的。

### 16.3 源码层设计含义

这说明 EDC 的存储切换不是“if else 选数据库”，而是：

1. 默认先有内存服务
2. SQL 扩展后注册同类型服务
3. runtime 最终拿到的是被覆盖后的实现

这和你们当前 launcher 用 Postgres 持久化控制面状态，完全一致。

## 17. API 暴露：真正的 HTTP 端点主要在 extensions

举个典型例子：

`extensions/control-plane/api/management-api/asset-api/.../AssetApiExtension.java`

它做的事情是：

1. 注册 validator
2. 取 management transformer registry
3. 注册 V3/V4 Controller
4. 给 Controller 挂 JSON-LD 拦截器

这说明：

EDC 把“服务能力”和“HTTP 暴露”分开了。

也就是：

1. core / services 负责业务语义
2. api extension 负责把语义暴露成 HTTP

所以你们新增 `/tds/*` 时放在 launcher 管理接口层，而不是改动官方 core，是正确做法。

## 18. system-tests 为什么很值得看

官方 `system-tests` 不是可有可无的样例，而是理解真实部署模型的捷径。

尤其是：

1. `management-api`
2. `protocol-2025-test`
3. `e2e-transfer-test`
4. `e2e-dataplane-tests`

例如：

`system-tests/e2e-transfer-test/runner/.../CommercialDataspaceScenarioRunner.java`

这类代码会明确告诉你：

1. Control Plane 和 Data Plane 可以分 runtime 部署
2. 管理、协议、控制、public 等端口如何拆开
3. 两个 control plane + 两个 data plane 的商业场景如何跑通

对于做生产级可信空间底座的人来说，这部分比只看 API 文档更有价值。

## 19. dist/bom：官方推荐装配形态

`dist/bom` 下提供：

1. `controlplane-base-bom`
2. `controlplane-dcp-bom`
3. `controlplane-feature-sql-bom`
4. `dataplane-base-bom`
5. `dataplane-feature-sql-bom`

这类 BOM 的价值在于：

1. 帮你定义“哪些模块一起用是官方认可的”
2. 帮你避免 runtime 组装时随意拼依赖
3. 为自定义 launcher 提供安全起点

## 20. 对 TDS 项目的直接启发

结合你们当前项目，这次源码阅读后可以得出几个明确判断。

### 20.1 你们的 launcher 路线是正确的

原因：

1. EDC 官方就是鼓励用自定义 runtime + 自定义 ServiceExtension 装配
2. 你们把 TDS 能力放在自定义 extension 和 launcher 层，没有去硬改官方 core
3. 这条路线后续升级 EDC 版本时最可控

### 20.2 `/tds/*` 放在 management context 是合理的

因为：

1. 这些接口属于治理和运维增强接口
2. 它们不是 DSP 协议端点
3. 也不是 control 回调端点

### 20.3 业务身份认证单独再包一层是必要的

官方 `auth-tokenbased / auth-delegated` 解决的是：

1. 某个 HTTP context 是否允许访问

但业务系统真正关心的往往是：

1. 是哪个业务用户
2. 属于哪个组织
3. 有哪些角色
4. 属于哪个 connector / 钱包主体

所以你们现在新增的 `/tds/*` 业务身份过滤器，是对官方 management auth 的业务层补强，不是重复造轮子。

### 20.4 `public / provision` 暂不启用是合理的

因为从源码上看，它们明显属于 dedicated data plane 形态，而你们当前是单 runtime Connector 底座，不应该在文档里宣称“已经启用”。

### 20.5 当前设计还需要继续收口的地方

对照官方源码后，当前 TDS 设计已经走在正确路线上，但离“生产级可信数据空间底座”还有几处要持续收口。

#### 20.5.1 Management 认证还处在过渡态

当前项目已经把官方 `auth-configuration / auth-tokenbased / auth-delegated` 依赖带进来了，但实际默认运行口径仍然是：

1. `edc.api.auth.key=password`
2. `/api/management/*` 继续用 legacy API Key

这让本地联调很方便，但生产口径还不够稳。

更合理的演进路线是：

1. 生产切到 `web.http.management.auth.type=delegated`
2. 对接企业 IAM / JWKS
3. 再把 `/tds/*` 的业务主体校验作为第二层业务鉴权

也就是说，当前“能跑”不等于“认证模型已经完全收口”。

#### 20.5.2 DSP 协议身份仍然是联调模式

官方 DSP 身份链路是基于 `IdentityService` SPI 的。  
当前项目虽然没有绕开这套设计，但默认实现还是：

`tds.identity.protocol.mode=iam-mock`

这适合开发和联调，不适合正式跨组织互联。  
如果后续要做真实合作方接入，就要继续补：

1. 正式的协议身份凭证签发与校验
2. TLS 与网关暴露口径
3. DID `serviceEndpoint` 与真实网关地址一致性

#### 20.5.3 端口语义已经正确，但对外说明还要严格区分“运行时端口”和“宿主机映射端口”

从源码看，把 `default / management / protocol / control` 拆成四个独立端口是正确的。  
当前真正的问题不是端口拆错了，而是对外说明里很容易把下面三件事讲混：

1. Connector 运行时监听端口 `8181/8182/8183/8184`
2. Provider 宿主机端口 `8181/8182/8183`
3. Consumer 宿主机端口 `8281/8282/8283`

这会直接导致：

1. `catalog/request` 请求打错口
2. `counterPartyAddress` 填成 management 地址
3. 运维把 `8184` 误认为“服务没开”

所以这块不是代码问题，而是必须持续用文档、网关和脚本把口径压实。

#### 20.5.4 `/tds/*` 业务身份过滤器方向是对的，但默认关闭不适合直接上生产

源码上你们已经补了第二层业务身份能力，这是非常正确的增强。  
但当前默认配置仍然是：

1. `tds.identity.business-auth.enabled=false`
2. `tds.identity.business-auth.mode=none`

也就是说，当前 `/tds/*` 更多还是“管理面认证通过后即可访问”的状态。  
如果要直接对接企业业务系统，这一层最好至少切到：

1. `header` 模式，由企业网关透传可信主体
2. 或短期 `api-key` 模式做测试环境隔离

#### 20.5.5 `public / provision` 虽然预留了，但 dedicated data plane 能力还没有真正落地

这件事本身不是 bug，但必须讲清楚边界：

1. 现在预留 `8185/8186` 是为了兼容未来 dedicated data plane 架构
2. 不代表当前单 runtime 已具备完整的 dedicated data plane 生产能力
3. 如果后续真要拆 control plane / data plane，就还需要补 public/provision 对应的运行时、部署、网关、监控与权限模型

#### 20.5.6 DID、协议入口、网关域名三者未来必须统一

当前本地演示里可以先用：

`http://localhost:8183/api/protocol/2025-1`

但生产上真正稳定的口径应该是：

1. 外部合作方访问网关域名
2. DID `serviceEndpoint` 指向网关域名
3. 网关再转发到内部 `8183`

如果这三者不统一，后续合作方目录、谈判、协议调用和审计排障都会越来越乱。

## 21. 建议的源码阅读顺序

如果团队里有人要继续深入 EDC 源码，我建议按这个顺序读：

1. `BaseRuntime`
2. `ServiceExtension` / `ServiceExtensionContext`
3. `DependencyGraph` / `ExtensionLifecycleManager`
4. `JettyExtension` / `PortMappingRegistryImpl`
5. `ManagementApiConfigurationExtension`
6. `DspApiBaseConfigurationExtension`
7. `ControlApiConfigurationExtension`
8. `ControlPlaneDefaultServicesExtension`
9. `ControlPlaneServicesExtension`
10. `ContractManagerExtension`
11. `AbstractContractNegotiationManager`
12. `TransferProcessManagerImpl`
13. `DspHttpCoreExtension`
14. `ProtocolTokenValidatorImpl`
15. `DataPlaneManagerImpl`
16. `PipelineServiceImpl`
17. `DataPlaneHttpExtension`
18. `DataPlaneSelectorExtension`
19. `DataplaneSelfRegistrationExtension`
20. `CommercialDataspaceScenarioRunner`

按这条线读，基本就能把 EDC Connector 的 80% 关键结构串起来。

## 22. 最后的总体评价

从源码设计看，Eclipse EDC Connector 有几个非常鲜明的工程特征：

1. 它高度模块化，扩展边界清晰
2. 它把“协议、服务、HTTP 暴露、存储、身份、数据面”拆得很开
3. 它大量依赖状态机与消息分发，而不是同步式控制流
4. 它非常适合做“可信数据空间底座”，但不适合用传统业务系统思维去直接套

因此，做这类项目时最重要的不是“把官方接口全调起来”，而是：

1. 明确 runtime 装配边界
2. 明确哪些能力属于官方 core，哪些属于自定义治理增强
3. 明确哪些口是协议面，哪些口是管理面，哪些口是控制面
4. 明确哪些事实要落数据库，哪些事实要上链

这也是你们当前把 TDS 做成“EDC + 自定义扩展 + 联盟链 + 钱包 + 业务 SDK”底座的根本合理性所在。
