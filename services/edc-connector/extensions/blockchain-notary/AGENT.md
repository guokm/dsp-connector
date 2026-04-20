# Notary 扩展维护日志 (BLOCKCHAIN-NOTARY AGENT)
## 职责
- 监听 `TransferProcess` 生命周期
- 在传输完成或失败时补齐本地审计与链上存证
- 提供数仓查询数据面的 `GroupWarehouse` 数据源能力

## 当前实现
- `BlockchainNotaryExtension` 已注册为显式 `@Extension`
- `TransferAuditService` 负责写 `audit_log`
- `TransferAuditListener` 负责在真实控制面事件中完成链上封存或失败标记
- `WarehouseDataPlaneExtension` 负责注册 `GroupWarehouse` 数据源
- `WarehouseQueryService` 已支持 JDBC / HTTP 两类执行器、模板白名单和 inline 安全校验
- `WalletServiceClient` 已支持对独立 `wallet-service` 的状态查询、钱包接口代理和分账触发调用

## 数据落点
- MySQL `tds_audit.audit_log`
- MySQL `tds_audit.did_cache`
- MySQL `tds_audit.platform_usage_ledger`
- 远程钱包服务 `tds_wallet.user_wallet_account`
- 远程钱包服务 `tds_wallet.wallet_settlement_ledger`
- 链上 `DataContractNotary`
- 链上 `UserWalletSettlement`

## 逻辑变更记录
- Init: 创建扩展实体框架。
- Feature: 停止启动时伪造传输完成记录，改成真实事件监听。
- Feature: 补齐 `GroupWarehouse` 数据面查询能力和审计闭环。
- Feature: 新增用户钱包与分账能力，支持资产按 `connectorId` 标记发布 Connector；当前 Connector 仅负责远程触发独立钱包服务，不再内置钱包主档和分账流水表。
- Feature: 已通过 `@Extension` 明确扩展身份，避免运行时发现漂移。
