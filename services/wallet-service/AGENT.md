# 联盟链个人钱包项目管理档案 (WALLET-SERVICE AGENT)

## 模块定位
独立于 Connector 之外的联盟链个人钱包服务，负责维护用户钱包主档、分账流水，以及把平台到个人钱包的分账事实写入联盟链。

## 技术栈
- JDK 21
- Spring Boot 3.4.7
- MyBatis + MySQL
- FISCO BCOS Java SDK 3.5.0

## 当前职责
- 管理 `user_wallet_account` 钱包账户主档
- 管理 `wallet_settlement_ledger` 分账流水
- 管理 `wallet_recharge_ledger` DID 充值流水
- 提供钱包账户与分账流水 REST API
- 提供钱包 DID 充值接口，调用 `IncentiveToken.rewardTransfer` 给用户钱包地址补充链上余额
- 提供分账触发接口，按“钱包 DID - Connector DID”多对多绑定关系落分账，并兼容 `connectorId` 做平台路由
- 在链路可用时调用 `UserWalletSettlement` 合约完成链上存证
- 对外暴露 `/api/wallet/status`、`/api/wallet/wallets*`、`/api/wallet/wallet-recharges*`、`/api/wallet/wallet-settlements*`
- 默认使用 MySQL `tds_wallet`，并通过 `x-api-key` 与 Connector / 业务系统对接
- 暴露 Actuator `health / info / metrics / prometheus`，并通过 `X-Request-Id` 串联请求、错误响应和日志上下文
- 支持 `wallet.production-mode` / `TDS_PRODUCTION_MODE`，生产模式下拒绝默认 API Key、默认数据库密码和缺失链上账户/合约配置

## 维护要求
- 后续如果修改钱包表结构、REST 接口、链上存证逻辑或容器启动方式，必须同步更新本文件。

## 最近一次修复
- Fix: `wallet_settlement_ledger.tx_hash` 已扩展到 `VARCHAR(1024)`，启动时由 `WalletDatabaseSchemaSupport` 自动执行向前兼容升级，避免链 SDK 的超长错误串写库失败。
- Fix: 钱包分账链上存证失败时，`WalletApplicationService` 会先对 `CHAIN_ERROR:{reason}` 做安全截断，再写回台账与返回结果，避免 `/wallet-settlements/trigger` 因数据库长度限制返回 5xx。
- Feature: 钱包服务新增 `wallet.chain.account-file` 配置，默认由容器环境传入 `/app/conf/certs/chain-account.pem`；链上充值与分账存证统一使用这把交易账户私钥。
- Feature: 钱包服务新增 DID 充值能力：`WalletController` 暴露 `wallet-recharges` 接口，`WalletApplicationService` 负责充值台账、链上 `rewardTransfer`、本地余额回写与链上余额查询。
- Fix: `wallet_recharge_ledger.tx_hash` 同样已扩展到 `VARCHAR(1024)`，充值失败场景会安全截断 `CHAIN_ERROR:{reason}`，避免充值接口返回数据库长度异常。
- Feature: 关链模式下，钱包充值与钱包分账不再直接失败，而是分别写 `wallet_recharge_ledger`、`wallet_settlement_ledger`，状态统一记为 `LOCAL_RECORDED`，`tx_hash` 记为 `LOCAL_ONLY:CHAIN_DISABLED`。
- Feature: 钱包充值在关链模式下允许只依赖钱包 DID / 钱包主档继续入账，不再强依赖链上地址可用。
- Feature: 钱包服务已补齐 P0 生产基线：Prometheus 指标、`X-Request-Id` 追踪和 `WalletProductionReadinessGuard` 启动防误配。
