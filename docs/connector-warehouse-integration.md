# Connector 与数仓系统对接说明

## 1. 目标链路

推荐的标准链路如下：

1. 数仓部门提供一个只读查询入口，形式可以是 JDBC 只读账号，或一个经过审批的 HTTP 查询网关。
2. Connector 团队在 EDC 里把资产注册成 `GroupWarehouse` 类型的数据地址，并写入查询入口、表名或 SQL 模板等元数据。
3. Consumer 通过 Catalog 看到该资产，完成合约协商后发起传输。
4. 如果运行时包含 EDC Data Plane，`WarehouseDataPlaneExtension` 会把 `GroupWarehouse` 请求交给 `WarehouseDataSourceFactory`。
5. `WarehouseDataSourceFactory` 校验 `queryEndpoint`、`tableName` / `querySql` 等参数，然后创建 `WarehouseDataSource`。
6. 未来的真实执行器会在这里连接数仓，拉取结果集，并把结果流式回传给 Consumer。
7. 传输完成后，控制面事件监听器调用 `TransferAuditService`，把明细写入 MySQL，并把哈希上链到 `DataContractNotary`。
8. 如需结算，再由 `token-incentive` 扩展调用 `IncentiveToken` 发放或结算 Token。

### 1.1 EDC 是怎么识别 `GroupWarehouse` 并走到数仓执行器的

`GroupWarehouse` 不是一个“备注字段”，而是 EDC Data Plane 用来选取数据源工厂的真实类型值。

可以按下面这条链路理解：

```mermaid
sequenceDiagram
    participant UI as "前端 / 运营"
    participant MGMT as "Management API"
    participant EDC as "EDC Control Plane"
    participant EXT as "WarehouseDataPlaneExtension"
    participant PIPE as "PipelineService"
    participant FACT as "WarehouseDataSourceFactory"
    participant QRY as "WarehouseQueryService"
    participant ACL as "WarehouseAccessControlService"
    participant EXEC as "JDBC/HTTP Executor"
    participant WH as "数仓 / Mock Warehouse"

    UI->>MGMT: 创建资产(dataAddress.type=GroupWarehouse, queryTemplateId, queryParams)
    MGMT->>EDC: 保存资产
    EXT->>PIPE: registerFactory(WarehouseDataSourceFactory)
    EXT->>EDC: registerSourceValidator("GroupWarehouse")
    Note over EXT,PIPE: 启动时完成注册

    UI->>EDC: 发起传输
    EDC->>PIPE: 构造 DataFlowStartMessage
    Note over EDC,PIPE: sourceType = sourceDataAddress.type = GroupWarehouse
    PIPE->>FACT: 按 supportedType() 匹配工厂
    FACT->>QRY: validate(requestId, assetId, sourceDataAddress)
    QRY->>ACL: resolvePlan()
    ACL->>ACL: 解析 queryTemplateId / queryParams / nodeDid
    ACL-->>QRY: 返回执行计划(mode=JDBC/HTTP)
    FACT->>QRY: createSource() 后执行 queryService.execute()
    QRY->>EXEC: 按 mode 选择 JDBC 或 HTTP 执行器
    EXEC->>WH: 发起真实查询
    WH-->>EXEC: 返回结果集 / 响应流
    EXEC-->>QRY: 生成 WarehouseQueryResult
    QRY-->>FACT: 返回 InputStream
    FACT-->>PIPE: 返回 WarehouseDataSource
    PIPE-->>EDC: 把数据流写入传输通道
```

这条链路里最关键的判断点有 3 个：

1. 资产创建时就把 `dataAddress.type` 写成 `GroupWarehouse`
2. `WarehouseDataPlaneExtension` 启动时把 `WarehouseDataSourceFactory` 注册给 `PipelineService`
3. 传输时 `PipelineService` 用 `sourceType` 去匹配 `DataSourceFactory.supportedType()`

当前项目中，对应代码位置是：

1. 前端构造资产：`frontend/src/api/edc.js`
2. 工厂类型声明：`WarehouseDataSourceFactory.TYPE = "GroupWarehouse"`
3. 启动注册：`WarehouseDataPlaneExtension.initialize()`
4. 模板解析：`WarehouseAccessControlService.resolvePlan()`
5. 实际执行：`WarehouseQueryService.execute()`

所以，EDC 并不是“猜测”这份资产要走哪条逻辑，而是严格根据 `sourceDataAddress.type` 这个值来选工厂。

## 2. 当前仓库已经具备的能力

- `GroupWarehouse` 的 EDC Source Type 已具备真实查询能力：会做参数校验，并在运行时存在 `PipelineService` 时注册到 Data Plane。
- 已新增 `WarehouseQueryService`、JDBC/HTTP 执行器、模板白名单加载和参数解析，默认推荐模板白名单模式。
- Data Plane 数据流关闭时会自动记录 `transferId`、`dataHash`、`dataSizeBytes` 和奖励目标，形成本地可追踪审计事实。
- Control Plane 已挂接 `TransferAuditListener` 和 `TransferRewardListener`，会在真实 `TransferProcess` 完成/终止时补齐 `contractId`，并完成链上封存、失败标记和 Token 结算。
- `DataContractNotary`、`IncentiveToken` 已有 Java 调用封装，不再只是配置占位。
- Launcher 已新增只读管理 API，可通过 `/api/management/tds/*` 查询状态、DID、合约、传输和 Token 信息。

## 3. 当前还缺的功能

当前已经不是演示骨架，但要达到完整生产级，还差下面几项：

1. EDC 状态持久化仍是内存实现。
说明：当前 launcher 仍主要依赖内存态 store，适合单机或联调，不适合生产 HA；需要补 SQL/NoSQL 持久化 store。

2. 缺自动补偿 / 重试任务。
说明：链上封存或 Token 结算失败时，本地台账会记为 `CHAIN_FAILED` / `FAILED`，但还没有定时重试任务或人工补偿命令。

3. 缺部署自动化与数据库迁移体系。
说明：目前合约部署、角色授权、SQL 初始化仍需要人工执行，后续需要脚本化或接入 CI/CD 与 Flyway/Liquibase。

4. 缺完整的前端运维控制台。
说明：管理 API 已经就绪，但前端还没有把资产治理、审计查询、链上状态和奖励台账全量接进界面。

## 4. 现在怎么操作

### 4.1 本地构建与基础配置

1. 先初始化数据库：
   - 执行 `sql/init.sql`
2. 在 `edc-connector/launchers/connector/config.properties` 中先保持：
   - `tds.blockchain.enabled=false`
   - `tds.audit.enabled=true`
3. 如果要接入链，把证书放到 `edc-connector/launchers/connector/conf/certs/`，再打开：
   - `tds.blockchain.enabled=true`
   - `tds.blockchain.cert.path=conf/certs`
   - `tds.blockchain.account.keystore-dir=conf/certs`
4. 如果要把审计明细落到 MySQL，再确认：
   - 配好 `tds.audit.db.url/user/pass`
5. 如果要启用 DID / 合约存证 / Token，再依次打开：
   - `tds.did.enabled=true`
   - `tds.contract.anchor.enabled=true`
   - `tds.token.enabled=true`
6. 通过管理 API 查看运行状态：
   - `GET /api/management/tds/status`

### 4.2 冒烟验证数仓资产

当前代码支持用 `mockData` 验证 `GroupWarehouse` 的路由和流式输出骨架。可在资产的 `DataAddress` 里使用：

```json
{
  "type": "GroupWarehouse",
  "properties": {
    "fileName": "warehouse-sample.csv",
    "mockData": "user_id,score\n1001,98\n1002,76\n"
  }
}
```

这只能验证 Connector 的数据地址识别与流输出骨架，不能代表真实数仓已经打通。

### 4.3 真实数仓接入时建议的 DataAddress 字段

```json
{
  "type": "GroupWarehouse",
  "properties": {
    "queryTemplateId": "customerRiskByDate",
    "queryParams": "2026-04-06",
    "fileName": "customer-risk.csv"
  }
}
```

建议规则：

- `queryTemplateId` 指向 `conf/warehouse-queries.properties` 中已经评审通过的模板。
- `queryParams` 使用 `|` 分隔的顺序参数，例如 `2026-04-06|华东一区`。
- `fileName` 定义传输结果的下载名。

### 4.4 真实数仓接入时可选的 inline 模式

如果确实要在联调阶段快速直连，也可以开启：

- `tds.warehouse.allow.inline=true`

然后在 DataAddress 中直接给出：

```json
{
  "type": "GroupWarehouse",
  "properties": {
    "queryEndpoint": "jdbc:mysql://warehouse.example.com:3306/risk_dw",
    "querySql": "SELECT customer_id,risk_level FROM customer_risk_snapshot WHERE biz_date = ?",
    "queryParams": "2026-04-06",
    "jdbcUser": "warehouse_reader",
    "jdbcPassword": "******",
    "fileName": "customer-risk.csv"
  }
}
```

限制：

- inline `querySql` 只允许单条 `SELECT`
- 不允许分号、注释和 DDL / DML 关键字
- 生产环境建议始终关闭 inline 模式，改用模板白名单

## 5. Connector 团队还需要补哪些开发

1. 把 EDC 状态存储从内存切到持久化实现。
说明：这是生产高可用和节点重启恢复的前提。

2. 增加失败补偿任务。
说明：对 `audit_log.status=CHAIN_FAILED` 和 `token_ledger.status=FAILED` 做自动重放或人工重试。

3. 接入统一认证与权限控制。
说明：管理 API 目前依托 EDC management context，需要进一步按组织角色分层控制。

4. 给前端接上管理 API。
说明：目前业务侧已经有 API 可查，但可视化台账和治理界面还未收口。

## 6. 数仓部门需要怎么配合

数仓部门建议至少提供下面这些输入：

1. 访问方式。
说明：确认是 JDBC、HTTP 查询网关，还是中间查询服务；并给出连接地址、协议、TLS 要求。

2. 只读账号或服务身份。
说明：提供最小权限账号，只允许访问审批过的 schema / view / procedure。

3. 可发布的数据清单。
说明：明确哪些表、视图、指标可以被 Connector 暴露为资产，哪些绝对不能出域。

4. 查询模板与参数规范。
说明：定义允许的 SQL 模板、参数类型、分页规则、最大返回行数和超时阈值。

5. 数据安全要求。
说明：提供字段分级、脱敏规则、导出限制、审计保留期、异常访问告警要求。

6. 联调支持。
说明：在联调阶段配合提供测试数据集、慢 SQL 优化、网络白名单和连接排障支持。

## 7. 建议的联调分工

### Connector 团队

- 负责 EDC 资产注册、`GroupWarehouse` 数据地址规范、Data Plane 扩展、审计与链上存证。

### 数仓团队

- 负责提供稳定可控的查询入口、只读权限、SQL 模板治理、字段级安全规则。

### 双方联合

- 确定资产目录
- 确定查询 SLA
- 确定脱敏和审计字段
- 一起完成联调、压测、异常演练
