# Contract 扩展维护日志 (BLOCKCHAIN-CONTRACT AGENT)
## 职责
- 监听 EDC `ContractNegotiationObservable`
- 在合同谈判进入 `FINALIZED` 后写链上 `initiateTransfer`
- 提供合同链上状态查询和失败标记能力

## 当前实现
- `BlockchainContractExtension` 已注册为显式 `@Extension`
- `NegotiationAnchorListener` 负责在真实谈判事件中触发上链
- `DataContractOnChainService` 已支持：
  - `initiateTransfer`
  - `completeTransfer`
  - `markTransferFailed`
  - `queryTransferStatus`

## 依赖
- `BcosClientService`
- `DidService`
- `DataContractNotary` 合约地址

## 逻辑变更记录
- Init: 创建扩展实体框架。
- Feature: 补齐链上发起、完成、失败和查询闭环。
- Feature: 已通过 `@Extension` 明确扩展身份，避免运行时发现漂移。
