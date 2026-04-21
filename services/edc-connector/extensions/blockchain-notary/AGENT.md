# Blockchain Notary 扩展项目档案 (BLOCKCHAIN-NOTARY AGENT)

> 更新时间：2026-04-21
> 本文件是 `services/edc-connector/extensions/blockchain-notary` 的长期上下文入口。凡是修改 TransferProcess 审计、链上封存、数仓执行器、模板管理、钱包服务代理或本地台账字段，必须同步更新本文件。

## 1. 项目定位

`blockchain-notary` 是 TDS Connector 内部的传输审计、不可抵赖存证和数仓数据源扩展。

它不是独立服务，不单独启动；它由 launcher 装配进 `services/edc-connector` 运行时。它负责把 EDC `TransferProcess` 事件沉淀为本地审计、链上 Notary 状态，并提供 `GroupWarehouse` 数据源能力。

## 2. 启动方式

随 Connector 构建：

```bash
mvn -q -DskipTests package -f services/edc-connector/pom.xml
```

只构建本扩展：

```bash
mvn -q -DskipTests package -f services/edc-connector/extensions/blockchain-notary/pom.xml
```

运行时由 launcher 加载，无单独端口。对外能力通过 `/tds/transfers/{transferId}`、`/tds/business/transfers*`、`/tds/wallets*`、`/tds/wallet-settlements*`、`/tds/warehouse-templates*` 等 Connector Management API 暴露。

## 3. 技术栈

1. Java 21
2. Eclipse Dataspace Components 0.16.0 SPI
3. `TransferProcessObservable`
4. EDC Data Plane SPI / `DataSourceFactory`
5. MyBatis-Plus Core
6. HikariCP
7. MySQL Connector/J
8. Jackson
9. FISCO BCOS Java SDK 3.5.0
10. HTTP/JDBC 数仓执行器

## 4. 当前功能

1. `BlockchainNotaryExtension` 注册审计、数仓和钱包代理能力。
2. `TransferAuditService` 写入 `tds_audit.audit_log`。
3. `TransferAuditListener` 在真实控制面事件中完成链上封存或失败标记。
4. `WarehouseDataPlaneExtension` 注册 `GroupWarehouse` 数据源。
5. `WarehouseQueryService` 支持 JDBC / HTTP 两类执行器、模板白名单和 inline 安全校验。
6. `WarehouseTemplateService` 管理 `warehouse_query_template`，运行时优先读数据库，properties 只作默认种子和只读兜底。
7. `WalletServiceClient` 代理独立 `wallet-service` 的状态、钱包账户、充值、分账查询和分账触发能力。
8. `NodeDirectoryService` 把链上解析到的 DID 文档沉淀到 `did_cache`，形成节点目录缓存。

## 5. 数据落点

1. MySQL `tds_audit.audit_log`
2. MySQL `tds_audit.did_cache`
3. MySQL `tds_audit.platform_usage_ledger`
4. MySQL `tds_audit.warehouse_query_template`
5. 远程钱包服务 `tds_wallet.user_wallet_account`
6. 远程钱包服务 `tds_wallet.wallet_recharge_ledger`
7. 远程钱包服务 `tds_wallet.wallet_settlement_ledger`
8. 链上 `DataContractNotary`
9. 链上 `UserWalletSettlement`

## 6. 文档维护硬规则

1. 修改传输审计字段、TransferProcess 监听状态、链上封存或失败标记逻辑时，必须更新本文件、`blockchain-contract/AGENT.md`、控制台传输页和 SDK 交换状态说明。
2. 修改 `GroupWarehouse` 数据源、JDBC/HTTP 执行器、inline SQL 安全规则或模板字段时，必须更新本文件、Mock Warehouse、控制台模板页、SDK 数仓示例和接口总览。
3. 修改钱包服务代理路径、请求字段、响应字段或错误语义时，必须同步更新 `services/wallet-service/AGENT.md`、`token-incentive/AGENT.md` 和 SDK 钱包方法。
4. 修改 `did_cache` 节点目录缓存语义时，必须同步更新 `blockchain-identity/AGENT.md`、控制台节点目录页和 SDK 节点方法。
5. 修改审计或业务台账表结构时，必须同步更新 `infra/sql` 初始化 SQL、MyBatis 映射、兼容升级逻辑和本文件。
6. 不允许只改 Java 服务或 SQL，而让本文件继续描述旧审计、模板或钱包代理能力。

## 7. 逻辑变更记录

1. Init: 创建扩展实体框架。
2. Feature: 停止启动时伪造传输完成记录，改成真实事件监听。
3. Feature: 补齐 `GroupWarehouse` 数据面查询能力和审计闭环。
4. Feature: 新增用户钱包与分账能力，支持资产按 `connectorId` 标记发布 Connector；当前 Connector 仅负责远程触发独立钱包服务，不再内置钱包主档和分账流水表。
5. Feature: 通过 `@Extension` 明确扩展身份，避免运行时发现漂移。
