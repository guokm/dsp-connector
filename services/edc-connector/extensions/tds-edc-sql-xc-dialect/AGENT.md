# TDS EDC SQL 信创方言模块项目档案 (TDS-EDC-SQL-XC-DIALECT AGENT)

> 更新时间：2026-04-21
> 本文件是 `services/edc-connector/extensions/tds-edc-sql-xc-dialect` 的长期上下文入口。凡是修改信创数据库方言、Dameng DDL、lease/upsert/分页/JSON 查询语义、接入方式或验证清单，必须同步更新本文件。

## 项目定位

本模块为 EDC 官方 SQL Store 提供信创数据库方言适配，第一版目标是 Dameng / 达梦数据库。

它当前是旁路模块，尚未加入 `services/edc-connector/pom.xml` 的 `<modules>`，也尚未加入 launcher 依赖，因此不会影响现有构建、镜像和运行方式。它只覆盖 EDC 控制面状态库 `tds_edc`，不处理 `tds_audit`、`tds_wallet`、`tds_identity` 或企业后台业务库。

## 启动方式

当前不随 Connector 默认启动。仅做模块级编译验证时使用：

```bash
mvn -q -DskipTests package -f services/edc-connector/extensions/tds-edc-sql-xc-dialect/pom.xml
```

真正启用时，需要先加入父工程 `<modules>`，再加入 launcher 依赖，并确保 Dameng JDBC 驱动进入运行时 classpath。启用步骤见下文“后续接入方式”。

## 技术栈

1. Java 21
2. Eclipse Dataspace Components 0.16.0 SQL Store SPI
3. Dameng / 达梦数据库
4. EDC SQL Lease
5. 手工 DDL：`src/main/resources/schema/dameng/tds-edc-state-schema.sql`
6. Maven 模块化接入

## 职责
- 配置值为 `tds.edc.sql.xc.kind=dameng` 时，为 EDC SQL Store 注册 Dameng statements providers。
- 使用 Dameng `MERGE INTO` 替代 EDC Postgres 默认的 `ON CONFLICT`。
- 使用 `CLOB` 保存 JSON 文本，避免 Postgres 专属 `::json` / `::jsonb` cast。
- 提供 Dameng 版 EDC 控制面状态库 DDL。

## 当前状态
- 当前模块是旁路模块，尚未加入 `services/edc-connector/pom.xml` 的 `<modules>`。
- 当前模块尚未加入 launcher 依赖，因此不会影响现有构建、镜像和运行方式。
- 当前模块已提供 `ServiceExtension` 注册文件，后续只要被加入 launcher classpath，就会注册 Dameng statements providers。
- 第一版使用 Dameng `MERGE INTO` 替代 EDC Postgres 默认的 `ON CONFLICT`。
- 第一版 JSON 字段按 `CLOB` 保存，写入时不追加 `::json` 之类的 Postgres cast。

## 接入结论
不是只在 `pom.xml` 引入模块、再改几项 `properties` 就完成。

`pom.xml` 引入和 `properties` 配置只解决“让 EDC 运行时加载 Dameng statements provider”和“让 EDC 连到 Dameng 数据源”两件事。第一版至少还必须完成以下事项：

1. Dameng JDBC 驱动必须进入 launcher 运行时 classpath，且版本要匹配当前 JDK。
2. `edc.sql.schema.autocreate` 必须关闭。EDC 官方 SQL Store 仍会把原始 Postgres schema 资源注册给 `sql-bootstrapper`，自动建表不适合第一版 Dameng。
3. 必须先用本模块的 `schema/dameng/tds-edc-state-schema.sql` 在 Dameng 当前 schema 下建表。
4. Dameng 登录用户、默认 schema、表名大小写规则要固定下来。本模块 SQL 使用未加引号的小写表名/字段名，建议在同一个 Dameng 用户默认 schema 下建表和运行。
5. 必须做 lease、upsert、分页、锁、JSON 条件查询的运行时验证。编译通过不代表数据库语义完全通过。

## 覆盖范围
本模块面向当前 TDS Connector 已装配的 EDC SQL Store：

| EDC Store | Statements Provider |
| --- | --- |
| AssetIndex | `DamengAssetStatements` |
| PolicyDefinitionStore | `DamengPolicyStoreStatements` |
| ContractDefinitionStore | `DamengContractDefinitionStatements` |
| ContractNegotiationStore | `DamengContractNegotiationStatements` |
| TransferProcessStore | `DamengTransferProcessStatements` |
| EndpointDataReferenceEntryIndex | `DamengEndpointDataReferenceEntryStatements` |
| AccessTokenDataStore | `DamengAccessTokenDataStatements` |
| SQL Lease | `DamengLeaseStatements` |

## 数据库表
目标库为 EDC 控制面状态库，逻辑名称建议仍为 `tds_edc`。在 Dameng 中更建议落成专用登录用户/默认 schema，而不是 Postgres 风格的 URL path 数据库名。

当前 Dameng DDL 放在：

```text
src/main/resources/schema/dameng/tds-edc-state-schema.sql
```

包含表：

```text
edc_lease
edc_asset
edc_policydefinitions
edc_contract_definitions
edc_contract_agreement
edc_contract_negotiation
edc_transfer_process
edc_edr_entry
edc_accesstokendata
```

DDL 中已通过 `COMMENT ON TABLE` 写清楚每张表的含义，并在 `CREATE TABLE` 的列定义里内联中文 `COMMENT` 写清楚每个字段的含义。执行时建议用 `disql` 或企业迁移工具按语句拆分执行，避免 JDBC 工具一次性提交多条 DDL 时定位问题困难。

## 后续接入方式
当前用户要求“不改动现有东西”，所以本模块没有接入父工程。后续真正启用时，按下列步骤接入：

1. 在 `services/edc-connector/pom.xml` 的 `<modules>` 中加入：

```xml
<module>extensions/tds-edc-sql-xc-dialect</module>
```

2. 在 launcher `services/edc-connector/launchers/connector/pom.xml` 加入依赖：

```xml
<dependency>
    <groupId>org.tds</groupId>
    <artifactId>tds-edc-sql-xc-dialect</artifactId>
    <version>${project.version}</version>
</dependency>
```

3. 加入 Dameng JDBC 驱动。驱动坐标以实际厂商包为准；如果不能从 Maven 仓库下载，建议用企业制品库或镜像构建时放入本地 repository。当前 EDC datasource pool 通过 JDBC `DriverManager` 建连，所以驱动 jar 需要能被运行时发现并注册。

4. 生产配置建议：

```properties
tds.edc.sql.xc.kind=dameng
edc.sql.schema.autocreate=false
edc.datasource.state.url=jdbc:dm://<host>:<port>
edc.datasource.state.user=<tds_edc_user_or_schema>
edc.datasource.state.password=<password>
edc.datasource.state.pool.connection.test.query=SELECT 1
edc.sql.store.asset.datasource=state
edc.sql.store.policy.datasource=state
edc.sql.store.contractdefinition.datasource=state
edc.sql.store.contractnegotiation.datasource=state
edc.sql.store.transferprocess.datasource=state
edc.sql.store.edr.datasource=state
edc.sql.store.accesstokendata.datasource=state
```

Dameng JDBC URL 通常不写 Postgres 风格的库名路径。`tds_edc` 更建议体现为 Dameng 登录用户/默认 schema；如果现场要求指定 schema，请按厂商驱动支持的连接属性处理，并保证建表和运行时使用同一 schema。

5. 先手工执行 Dameng DDL：

```text
schema/dameng/tds-edc-state-schema.sql
```

第一版不建议让 EDC `sql-bootstrapper` 自动建 Dameng 表，因为 EDC 官方 store 仍会排队原始 Postgres DDL 资源。先使用手工 DDL 或企业迁移工具建表。

6. 启动后检查日志中有：

```text
TDS Dameng SQL dialect providers initialized for EDC SQL stores.
```

同时确认没有 Postgres `ON CONFLICT`、`::json`、`::jsonb` 或 `??` 操作符相关 SQL 报错。

## 重要限制
- 第一版没有改写 EDC `SqlQueryStatement` 的分页生成逻辑，因此仍依赖 `LIMIT ? OFFSET ?` 可用。接入 Dameng 前必须在目标版本实测。
- 第一版仍依赖 EDC 通用查询里的 `FOR UPDATE` / `FOR UPDATE SKIP LOCKED` 语义。状态机并发场景必须实测。
- 第一版使用 Dameng `BOOLEAN` 列承接 EDC `PreparedStatement#setBoolean`。目标 Dameng 版本、兼容模式和 JDBC 驱动必须实测。
- 第一版使用 `CLOB` 保存 JSON 文本。目标驱动对 `PreparedStatement#setString` 写入 CLOB 的行为必须实测，必要时第二版补专门的 LOB 绑定。
- 第一版没有实现 JSON path 查询改写。普通创建、更新、按 ID 查询、状态推进优先验证；复杂 JSON 条件查询需要后续补 `DamengJsonFieldTranslator` 和自定义 query statement。
- `CONTAINS` / JSON contains 操作第一版返回不支持，遇到复杂 contains 查询应在测试阶段暴露出来。
- `ILIKE` 第一版降级为 `LIKE`，大小写不敏感语义需要第二版通过 `LOWER(column) LIKE LOWER(?)` 补齐。
- `MERGE INTO` 的 JDBC update count 必须实测。EDC lease 依赖 update count 判断是否拿到锁，如果 Dameng 驱动返回语义不同，需要定制 `QueryExecutor` 或 lease acquisition 实现。

## 验证清单
启用前至少验证：

1. 空库执行 `tds-edc-state-schema.sql` 成功。
2. `DamengLeaseStatements` 的 `MERGE INTO`：
   - 无 lease 时返回成功。
   - 未过期 lease 返回未成功。
   - 过期 lease 可更新 holder。
   - 并发获取同一资源时只有一个成功。
3. 创建资产、策略、合同定义成功。
4. 合同谈判可从发起推进到完成，`edc_contract_negotiation` 和 `edc_contract_agreement` 有记录。
5. 传输流程可推进到完成，`edc_transfer_process` 有状态更新。
6. Connector 重启后可以从 Dameng 恢复未完成状态。
7. 双节点 catalog、contract negotiation、transfer process 端到端通过。

## 维护要求
- 不要在本模块里改 EDC 状态机或 TDS 业务扩展逻辑。
- 不要把审计、钱包、身份服务的 MySQL 迁移混入本模块。
- 如果修改 DDL、lease、upsert、JSON 查询或分页逻辑，必须同步更新本文件的限制和验证清单。
- 如果本模块正式接入父工程或 launcher，必须同步更新 `services/edc-connector/AGENT.md`、launcher `AGENT.md`、根级 `AGENT.md` 和部署文档。
- 不允许只修改 statements provider 或 DDL，而让本文件继续描述旧数据库行为。
