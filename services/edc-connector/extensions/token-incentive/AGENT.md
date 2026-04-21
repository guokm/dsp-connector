# Token Incentive 扩展项目档案 (TOKEN-INCENTIVE AGENT)

> 更新时间：2026-04-21
> 本文件是 `services/edc-connector/extensions/token-incentive` 的长期上下文入口。凡是修改 Token 奖励、幂等键、本地台账、关链模式、钱包二次分账或余额查询语义，必须同步更新本文件。

## 1. 项目定位

`token-incentive` 是 TDS Connector 内部的节点级 Token 激励扩展，负责在真实传输完成后生成 TDST 奖励、本地台账和钱包二次分账触发。

它不是独立服务，不单独启动；它由 launcher 装配进 `services/edc-connector` 运行时。用户钱包主档和最终分账流水不归本扩展所有，必须通过独立 `wallet-service` 写入。

## 2. 启动方式

随 Connector 构建：

```bash
mvn -q -DskipTests package -f services/edc-connector/pom.xml
```

只构建本扩展：

```bash
mvn -q -DskipTests package -f services/edc-connector/extensions/token-incentive/pom.xml
```

运行时由 launcher 加载，无单独端口。对外查询通过 `/tds/tokens*`、`/tds/business/settlements*` 和钱包相关代理接口暴露。

## 3. 技术栈

1. Java 21
2. Eclipse Dataspace Components 0.16.0 SPI
3. `TransferProcessObservable`
4. FISCO BCOS Java SDK 3.5.0
5. `IncentiveToken` Solidity 合约
6. MyBatis-Plus
7. HikariCP
8. MySQL Connector/J

## 4. 当前功能

1. `TokenIncentiveExtension` 注册奖励服务和传输监听器。
2. `TransferRewardListener` 在真实 `TransferProcess.completed` 事件中触发奖励。
3. `TokenRewardService` 按 `contractId + nodeAddress` 生成 `rewardId`。
4. 链上模式调用 `IncentiveToken.rewardTransfer`，保证奖励幂等。
5. 本地 `tds_audit.token_ledger` 保存奖励台账和查询结果。
6. 支持 Token 余额查询。
7. 关链模式下继续写本地台账，状态记为 `LOCAL_RECORDED`。
8. 奖励确认后调用 `WalletServiceClient`，按钱包主档与 Connector DID 的绑定关系远程触发独立钱包服务生成用户分账流水。
9. 分账结果会回写到 `platform_usage_ledger`，用于业务核账和控制台展示。

## 5. 数据落点

1. MySQL `tds_audit.token_ledger`
2. MySQL `tds_audit.platform_usage_ledger`
3. 链上 `IncentiveToken`
4. 远程钱包服务 `tds_wallet.wallet_settlement_ledger`
5. 链上 `UserWalletSettlement`

## 6. 文档维护硬规则

1. 修改奖励触发条件、奖励金额算法、幂等键、状态枚举或关链模式语义时，必须更新本文件。
2. 修改 `IncentiveToken` ABI、事件或奖励接口时，必须同步更新 `infra/blockchain/AGENT.md`、SDK Token 方法和控制台 Token 页。
3. 修改钱包二次分账触发参数、回写字段或错误语义时，必须同步更新 `services/wallet-service/AGENT.md`、`blockchain-notary/AGENT.md`、SDK 钱包示例和控制台钱包页。
4. 修改 `token_ledger` 或 `platform_usage_ledger` 表结构时，必须同步更新 `infra/sql`、MyBatis 映射、兼容升级逻辑和本文件。
5. 不允许只改奖励代码或 SQL，而让本文件继续描述旧 Token 和分账语义。

## 7. 逻辑变更记录

1. Init: 创建扩展实体框架。
2. Feature: 补齐奖励幂等、台账记录和余额查询。
3. Feature: 奖励闭环扩展到用户钱包二次分账，成功奖励后会自动调用独立 `wallet-service` 写用户分账流水和链上分账存证，并把结果回写到 `platform_usage_ledger`。
4. Feature: 通过 `@Extension` 明确扩展身份，避免运行时发现漂移。
5. Feature: `TokenIncentiveExtension` 不会因为 `TDS_CHAIN_MASTER_ENABLED=false` 直接退出；链关闭时奖励仍写 `tds_audit.token_ledger`，状态记为 `LOCAL_RECORDED`，继续驱动钱包分账。
