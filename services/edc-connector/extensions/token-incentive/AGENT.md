# Token Incentive 扩展维护日志 (TOKEN-INCENTIVE AGENT)
## 职责
- 在传输完成后按数据量结算 TDST
- 维护链上奖励与本地台账双轨一致
- 提供余额与奖励记录查询

## 当前实现
- `TokenIncentiveExtension` 已注册为显式 `@Extension`
- `TokenRewardService` 已支持：
  - 依据 `contractId + nodeAddress` 生成 `rewardId`
  - 幂等链上奖励 `rewardTransfer`
  - 本地 `token_ledger` 台账查询
  - 余额查询
- 关链模式下如果没有可用节点地址，会退化成 `contractId + nodeDid` 作为幂等键，并把奖励状态记为 `LOCAL_RECORDED`
- `TransferRewardListener` 在真实 `TransferProcess.completed` 事件中触发奖励
- 奖励确认后会继续调用 `WalletServiceClient`，按钱包主档与 Connector DID 的绑定关系远程触发独立钱包服务生成用户分账流水

## 数据落点
- MySQL `tds_audit.token_ledger`
- 链上 `IncentiveToken`
- 远程钱包服务 `tds_wallet.wallet_settlement_ledger`
- 链上 `UserWalletSettlement`

## 逻辑变更记录
- Init: 创建扩展实体框架。
- Feature: 补齐奖励幂等、台账记录和余额查询。
- Feature: 奖励闭环已扩展到用户钱包二次分账，成功奖励后会自动调用独立 `wallet-service` 写用户分账流水和链上分账存证，并把结果回写到 `platform_usage_ledger`。
- Feature: 已通过 `@Extension` 明确扩展身份，避免运行时发现漂移。
- Feature: `TokenIncentiveExtension` 现在不会因为 `TDS_CHAIN_MASTER_ENABLED=false` 直接退出；链关闭时奖励仍写 `tds_audit.token_ledger`，状态记为 `LOCAL_RECORDED`，继续驱动钱包分账。
