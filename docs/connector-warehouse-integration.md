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

## 2. 当前仓库已经具备的能力

- `GroupWarehouse` 的 EDC Source Type 已经具备真实查询能力：会做参数校验，并在运行时存在 `PipelineService` 时注册到 Data Plane。
- 已新增 `WarehouseQueryService`、JDBC/HTTP 执行器、模板白名单加载和参数解析。
- 传输流关闭时会自动触发一次审计记录封装，并调用 `TransferAuditService`。
- 区块链与审计逻辑改成了显式配置：默认关闭，不会在启动时伪造一条“传输完成”记录。
- 合约已经补了基础权限控制：DID 注册、存证写入、Token 增发都需要 owner / 授权角色。

## 3. 当前还缺的功能

下面这些能力仍未落地，所以现在还不能直接从真实数仓拉数到远端：

1. 缺 Data Plane 运行时组件。
说明：当前 launcher 只把自定义扩展打进了 boot 运行时，真正的数据面模块还没有组装进来，所以 `PipelineService` 大概率不可用。

2. 缺完整的 EDC 事件钩子。
说明：`GroupWarehouse` 数据流在输入流关闭时已经会触发本模块审计，但还没有覆盖所有 TransferProcess / DataPlane 生命周期事件。

3. 缺链上合约 Java Wrapper。
说明：目前没有生成 `DataContractNotary` / `IncentiveToken` 的 Java 调用封装，所以还不能真的发链上交易。

4. 缺资产注册代理层和前端控制台。
说明：前端仍是静态占位页，资产注册、审批、审计查询还需要管理 API 或自定义后端代理。

## 4. 现在怎么操作

### 4.1 本地构建与基础配置

1. 在 `edc-connector/launchers/connector/config.properties` 中先保持：
   - `tds.blockchain.enabled=false`
   - `tds.audit.enabled=false`
2. 如果要接入链，把证书放到 `edc-connector/launchers/connector/conf/certs/`，再打开：
   - `tds.blockchain.enabled=true`
   - `tds.blockchain.cert.path=conf/certs`
   - `tds.blockchain.account.keystore-dir=conf/certs`
3. 如果要把审计明细落到 MySQL，再打开：
   - `tds.audit.enabled=true`
   - 配好 `tds.audit.db.url/user/pass`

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

1. 补一个 `WarehouseQueryExecutor` 抽象。
说明：这一项已完成，当前已经拆成 `WarehouseQueryService + JDBC/HTTP Executor`。

2. 增加一个只读白名单机制。
说明：这一项已完成，当前支持 `conf/warehouse-queries.properties` 模板白名单；生产环境建议关闭 inline 模式。

3. 把 Data Plane 模块组装进 launcher。
说明：没有 Data Plane，就只有控制面和扩展类，真正的流式传输不会发生。

4. 给 `TransferAuditService` 接上真实事件源。
说明：当前 `GroupWarehouse` 在流关闭时会触发审计；还需要补齐失败、终止等完整 EDC 生命周期事件。

5. 生成并接入 FISCO BCOS 合约 Wrapper。
说明：需要能真实调用 DID、Notary、Token 合约，而不是只停留在配置和日志层。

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
