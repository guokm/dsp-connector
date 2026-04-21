# 联盟链个人钱包服务项目档案 (WALLET-SERVICE AGENT)

> 更新时间：2026-04-21
> 本文件是 `services/wallet-service` 的长期上下文入口。凡是修改钱包表结构、REST 接口、链上存证逻辑、充值/分账状态、生产护栏、环境变量或容器启动方式，必须同步更新本文件。

## 1. 项目定位

`wallet-service` 是独立于 Connector 的个人钱包服务，负责维护用户钱包主档、DID 充值流水、平台到用户钱包的分账流水，以及可选的联盟链存证。

Connector 不再内置钱包主档和分账流水表，只通过远程客户端调用本服务。本服务是 `tds_wallet` 库、钱包充值、用户钱包分账和 `UserWalletSettlement` 链上存证的唯一服务边界。

## 2. 启动方式

本地构建：

```bash
mvn -q -DskipTests package -f services/wallet-service/pom.xml
```

本地运行：

```bash
mvn spring-boot:run -f services/wallet-service/pom.xml
```

或运行打包后的 jar：

```bash
java -jar services/wallet-service/target/wallet-service-1.0.0-SNAPSHOT.jar
```

Docker Compose 中服务名为 `tds-wallet-service`，默认端口为 `8091`。

常用探活：

1. `http://localhost:8091/actuator/health`
2. `http://localhost:8091/actuator/prometheus`
3. `http://localhost:8091/api/wallet/status`

默认本地 API Key 为 `password`，生产环境必须改掉。

## 3. 技术栈

1. Java 21
2. Spring Boot 3.4.7
3. Spring Web
4. Spring Validation
5. Spring JDBC
6. MyBatis Spring Boot 3.0.4
7. MySQL 8
8. FISCO BCOS Java SDK 3.5.0
9. Micrometer + Prometheus
10. Docker / Docker Compose

## 4. 当前功能

1. 管理 `tds_wallet.user_wallet_account` 钱包账户主档。
2. 管理 `tds_wallet.wallet_connector_binding` 钱包 DID 与 Connector DID 的绑定关系。
3. 管理 `tds_wallet.wallet_recharge_ledger` 钱包 DID 充值流水。
4. 管理 `tds_wallet.wallet_settlement_ledger` 用户钱包分账流水。
5. 暴露钱包账户 REST API：`/api/wallet/wallets*`。
6. 暴露钱包充值 REST API：`/api/wallet/wallet-recharges*`。
7. 暴露钱包分账 REST API：`/api/wallet/wallet-settlements*`。
8. 提供 `/api/wallet/status` 状态接口，返回链、Token、合约和服务就绪状态。
9. 链可用时调用 `IncentiveToken.rewardTransfer` 给钱包 DID 充值。
10. 链可用时调用 `UserWalletSettlement` 记录平台到用户钱包的分账事实。
11. 链关闭时保留业务能力，充值和分账写入 MySQL，状态记为 `LOCAL_RECORDED`，交易哈希记为 `LOCAL_ONLY:CHAIN_DISABLED`。
12. 暴露 Actuator `health / info / metrics / prometheus`。
13. 通过 `X-Request-Id` 串联请求、错误响应和日志上下文。
14. 支持 `wallet.production-mode` / `TDS_PRODUCTION_MODE` 生产护栏，拒绝默认 API Key、默认数据库密码和缺失链上关键配置。

## 5. 数据与状态规则

1. 钱包账户主键语义以 `walletUserId` 为业务用户维度，同时保留 `walletDid`、`walletAddress`、`connectorDid` 和 `connectorId` 用于链上结算与平台路由。
2. 钱包 DID 与 Connector DID 的绑定是分账命中的核心依据，`connectorId` 只作为兼容和核账字段。
3. 分账金额按 Connector 侧奖励结果传入，本服务负责按钱包绑定、比例和启用状态生成最终分账流水。
4. 链异常、合约异常或 SDK 返回错误时，错误串必须安全截断后写入台账，避免数据库字段溢出导致接口 5xx。
5. `LOCAL_RECORDED` 是关链模式下的成功本地底账状态，不是失败状态。
6. 生产环境不得使用 `password`、`rootroot`、`CHANGE_ME` 等默认密钥或密码。

## 6. 文档维护硬规则

1. 修改钱包功能、充值功能、分账功能或状态枚举时，必须更新本文件的“当前功能”和“数据与状态规则”。
2. 修改 REST 路径、请求字段、响应字段、鉴权头或错误语义时，必须同步更新本文件、Connector 代理接口、SDK 和控制台钱包页。
3. 修改表结构时，必须同步更新 `src/main/resources/schema.sql`、对应 mapper/domain、兼容升级逻辑和本文件。
4. 修改链上充值或分账合约调用时，必须同步更新 `infra/blockchain/AGENT.md` 和 Connector/SDK 相关说明。
5. 修改端口、环境变量、Dockerfile 或 Compose 配置时，必须同步更新根级 `AGENT.md` 和本文件。
6. 不允许只改代码或 SQL，而让本文件继续描述旧的钱包能力。

## 7. 最近一次修复

1. Fix: `wallet_settlement_ledger.tx_hash` 已扩展到 `VARCHAR(1024)`，启动时由 `WalletDatabaseSchemaSupport` 自动执行向前兼容升级，避免链 SDK 的超长错误串写库失败。
2. Fix: 钱包分账链上存证失败时，`WalletApplicationService` 会先对 `CHAIN_ERROR:{reason}` 做安全截断，再写回台账与返回结果。
3. Feature: 新增 `wallet.chain.account-file` 配置，默认由容器环境传入 `/app/conf/certs/chain-account.pem`。
4. Feature: 新增 DID 充值能力，`WalletController` 暴露 `wallet-recharges` 接口，`WalletApplicationService` 负责充值台账、链上 `rewardTransfer`、本地余额回写与链上余额查询。
5. Fix: `wallet_recharge_ledger.tx_hash` 已扩展到 `VARCHAR(1024)`，充值失败场景会安全截断 `CHAIN_ERROR:{reason}`。
6. Feature: 关链模式下，钱包充值与钱包分账不再直接失败，而是写入本地台账，状态统一记为 `LOCAL_RECORDED`。
7. Feature: 钱包充值在关链模式下允许只依赖钱包 DID / 钱包主档继续入账，不再强依赖链上地址可用。
8. Feature: 钱包服务补齐 P0 生产基线：Prometheus 指标、`X-Request-Id` 追踪和 `WalletProductionReadinessGuard` 启动防误配。
