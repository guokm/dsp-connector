# EDC 连接器子系统管理档案 (EDC-CONNECTOR AGENT)

## 模块定位
可信数据空间骨干，运行修改过后的 Eclipse Dataspace Components (EDC 0.16.0) 运行时，打通 P2P 数据转发以及与底座区块链打交互。

## 内部核心扩展逻辑状态
此模块基于 Maven 管理，由 4 个自定义扩展（Extensions）与 1 个组装层（Launcher）组成：
1. **`blockchain-core`**: 已提供可配置的 `BcosClientService`，默认关闭，只有在证书和节点配置齐备后才初始化。
2. **`blockchain-identity`**: 仍为占位扩展，尚未接入真实 DID 认证解析。
3. **`blockchain-contract`**: 仍为占位扩展，尚未挂接真实 ContractNegotiation 监听。
4. **`blockchain-notary`**: 已注册 `TransferAuditService`；支持显式启用 MyBatis 审计，并可被数仓流关闭事件调用。
5. **`warehouse`**: 已具备 `WarehouseQueryService`、JDBC/HTTP 执行器、模板白名单、inline 安全校验和 `GroupWarehouse` 数据源装配；若运行时存在 `PipelineService` 会自动注册。
6. **`token-incentive`**: 仍为占位扩展，尚未接入真实链上结算。
7. **`connector (Launcher)`**: 已打包全部自定义扩展，并通过手工 SPI 资源进行运行时发现。

## 逻辑修改变更日志 (Changelog)
- Init: 将原先的 Gradle 体系全面转换为 Maven 多模块工程 `pom.xml`，且 EDC 版本升级到了 0.16.0，引入 `fisco-bcos-java-sdk`。
- Fix: 移除对注解处理器生成扩展元数据的依赖，改成手工 `META-INF/services`，修复 JDK 21 下由旧版 Lombok 触发的编译失败。
- Fix: `blockchain-notary` 不再在启动时伪造一条传输完成记录，改为注册可复用的 `TransferAuditService`。
- Fix: `GroupWarehouse` 从错误的 `DataFlowController` 草稿改为符合 EDC SPI 的 `DataSourceFactory` 骨架，并补充对接文档。
- Feature: `GroupWarehouse` 已新增真实 JDBC / HTTP 查询执行器、模板白名单配置、inline SQL 安全限制，以及输入流关闭后的审计封装。

*注：后续在上述 4 大扩展内新增 Java 逻辑设计或任何对 EDC 原生核心机制的覆写，必须在此文件予以说明。*
