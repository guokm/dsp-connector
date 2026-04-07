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
- `TransferRewardListener` 在真实 `TransferProcess.completed` 事件中触发奖励

## 数据落点
- MySQL `tds_audit.token_ledger`
- 链上 `IncentiveToken`

## 逻辑变更记录
- Init: 创建扩展实体框架。
- Feature: 补齐奖励幂等、台账记录和余额查询。
- Feature: 已通过 `@Extension` 明确扩展身份，避免运行时发现漂移。
