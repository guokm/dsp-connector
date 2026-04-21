# Blockchain Contract 扩展项目档案 (BLOCKCHAIN-CONTRACT AGENT)

> 更新时间：2026-04-21
> 本文件是 `services/edc-connector/extensions/blockchain-contract` 的长期上下文入口。凡是修改合同谈判监听、链上合同发起/完成/失败、Notary 合约调用或合同状态查询语义，必须同步更新本文件。

## 1. 项目定位

`blockchain-contract` 是 TDS Connector 内部的合同存证扩展，负责监听 EDC 合同谈判生命周期，并在谈判完成后把合同/传输起点锚定到 `DataContractNotary`。

它不是独立服务，不单独启动；它由 launcher 装配进 `services/edc-connector` 运行时，并被 `blockchain-notary` 复用来补齐传输完成或失败状态。

## 2. 启动方式

随 Connector 构建：

```bash
mvn -q -DskipTests package -f services/edc-connector/pom.xml
```

只构建本扩展：

```bash
mvn -q -DskipTests package -f services/edc-connector/extensions/blockchain-contract/pom.xml
```

运行时由 launcher 加载，无单独端口。对外查询通过 Connector Management API 的 `/tds/contracts/{contractId}` 聚合暴露。

## 3. 技术栈

1. Java 21
2. Eclipse Dataspace Components 0.16.0 SPI
3. `ContractNegotiationObservable`
4. FISCO BCOS Java SDK 3.5.0
5. `DataContractNotary` Solidity 合约

## 4. 当前功能

1. `BlockchainContractExtension` 注册链上合同服务。
2. `NegotiationAnchorListener` 监听真实 EDC 合同谈判事件。
3. 在谈判进入 `FINALIZED` 后调用 `initiateTransfer`。
4. `DataContractOnChainService` 支持 `initiateTransfer`、`completeTransfer`、`markTransferFailed` 和 `queryTransferStatus`。
5. 当链不可用或合约地址缺失时，错误信息必须可被上层审计和状态接口观察。

## 5. 关键依赖与配置

1. `BcosClientService`
2. `DidService`
3. `DataContractNotary` 合约地址：`tds.blockchain.contract.notary.address`
4. 合同锚定开关：`tds.contract.anchor.enabled`

## 6. 文档维护硬规则

1. 修改合同谈判状态监听、幂等键、合同 ID 选择或链上状态映射时，必须更新本文件。
2. 修改 `DataContractNotary` ABI、状态枚举或错误语义时，必须同步更新 `infra/blockchain/AGENT.md`、`blockchain-notary/AGENT.md` 和控制台合同/传输页面说明。
3. 修改 `/tds/contracts/{contractId}` 的聚合结果时，必须同步更新 launcher、SDK 和接口总览文档。
4. 修改链异常兜底方式时，必须同步检查审计、Token 奖励和钱包分账是否仍能正确落本地台账。
5. 不允许只改监听器或链服务，而让本文件继续描述旧合同存证语义。

## 7. 逻辑变更记录

1. Init: 创建扩展实体框架。
2. Feature: 补齐链上发起、完成、失败和查询闭环。
3. Feature: 通过 `@Extension` 明确扩展身份，避免运行时发现漂移。
