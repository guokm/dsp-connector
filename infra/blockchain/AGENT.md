# 区块链与信任层项目档案 (BLOCKCHAIN AGENT)

> 更新时间：2026-04-21
> 本文件是 `infra/blockchain` 的长期上下文入口。凡是修改链节点脚本、合约 ABI、合约状态语义、部署包、链上观测方式或开链/关链行为，必须同步更新本文件。

## 模块定位
负责作为整个可信数据空间的联盟链信任层和不可篡改事实源。它管理本地 FISCO BCOS 网络、Solidity 合约、合约编译部署、链上观测和开链/关链脚本。

本项目只维护链、合约和链部署脚本，不承载业务数据库状态机。业务台账分别落在 `services/edc-connector`、`services/wallet-service`、`services/identity-service` 和 `apps/enterprise-space`。

## 启动方式

本地推荐通过项目级总开关启动链能力：

```bash
bash scripts/blockchain/blockchain-mode.sh on
bash scripts/blockchain/blockchain-mode.sh status
bash scripts/blockchain/blockchain-mode.sh off
```

仅启动本地 FISCO BCOS 网络：

```bash
bash infra/blockchain/start_network.sh
```

编译合约：

```bash
npm install --prefix infra/blockchain
npm run compile --prefix infra/blockchain
```

`blockchain-mode.sh on` 会自动建链、编译合约、部署本地地址、写入 `.env.blockchain.local`，并重启相关运行时。`off` 的语义是关闭链写入，不关闭 TDS 业务；DID、Token、充值和分账会进入本地底账模式。

## 技术栈

1. FISCO BCOS 3.5.0
2. Solidity 0.8.x
3. Node.js ESM 脚本
4. `solc`
5. Bash 部署脚本
6. FISCO Console / WeBASE 观测工具

## 当前功能

1. 本地 FISCO BCOS 网络生成、启动和运行目录管理。
2. Solidity 合约编译，并固定 EVM 兼容策略以适配 FISCO BCOS 3.5.0。
3. 本地合约部署和地址回写。
4. 开链/关链模式切换。
5. DID 注册、更新、停用、重新激活和链上枚举。
6. 数据交换合同发起、完成、失败和不可抵赖存证。
7. 节点级 Token 激励、幂等奖励和余额查询。
8. 用户钱包分账存证。
9. 服务器链部署包和 CentOS7 测试服务器包装脚本。

## 智能合约结构与逻辑
位于 `./solidity/contracts/`:
- **`DIDRegistry.sol`**: 分布式身份字典，现已增加 `owner` / `registrar` 权限控制，并支持 DID 的 `register / update / reactivate / deactivate` 全生命周期、元数据查询，以及链上枚举 `getDIDRecord / getDidCount / getDidAt`。
- **`DataContractNotary.sol`**: 操作记录机，现已增加 `owner` / `recorder` 权限控制，并支持 `INITIATED / COMPLETED / FAILED` 生命周期状态、失败原因记录与完整链上查询。
- **`IncentiveToken.sol`**: TDS 项目内循环流转的结算积分 / Token 机制，现已增加 `owner` / `minter` 权限控制，并新增基于 `rewardId` 的幂等奖励接口 `rewardTransfer`。
- **`UserWalletSettlement.sol`**: 用户钱包分账存证合约，现已增加 `owner` / `recorder` 权限控制，用于记录某次传输在某个 Connector 上分给哪个用户钱包、分账数量和比例。

## 链上数据查看说明

### 查看对象
- **基础链数据**: 块高、区块内容、交易详情、交易回执。
- **业务合约状态**:
  - `DIDRegistry`: DID 文档与激活状态。
  - `DataContractNotary`: 数据交换存证记录。
  - `IncentiveToken`: Token 总量与账户余额。
  - `UserWalletSettlement`: 用户钱包分账存证记录。
- **合约事件**:
  - `DIDRegistered`
  - `DIDDeactivated`
  - `TransferInitiated`
  - `TransferCompleted`
  - `Mint`
  - `Transfer`

### 项目内的标准查看前提
1. 先执行 `./infra/blockchain/start_network.sh` 启动本地 FISCO BCOS 网络。
2. 使用 **FISCO Console** 或 **WeBASE** 部署 `./solidity/contracts/` 下的合约。
3. 拿到合约地址后，再将地址回填到 `services/edc-connector/launchers/connector/config.properties` 中对应的 `tds.blockchain.contract.*.address` 配置。
4. 如果启用独立钱包服务链上存证，还需要把 `UserWalletSettlement` 合约地址回填到 `services/wallet-service` 的 `wallet.chain.settlement-contract-address` 配置。

### 推荐查看方式
- **WeBASE**: 适合看区块、交易、事件、合约调用记录，界面更直观。
- **FISCO Console**: 适合开发和排障，直接查块高、交易、合约字段。

### Console 常用查询
- 基础链信息:
  - `getBlockNumber`
  - `getBlockByNumber 1 false`
  - `getTransactionByHash 0x<txHash>`
  - `getTransactionReceipt 0x<txHash>`
- 合约状态:
  - `call DIDRegistry 0x<didRegistryAddr> getDIDDocument did:tds:warehouse-node`
  - `call DIDRegistry 0x<didRegistryAddr> getDIDMetadata did:tds:warehouse-node`
  - `call DataContractNotary 0x<notaryAddr> getTransferLog CN-1712345678901`
  - `call IncentiveToken 0x<tokenAddr> totalSupply`
  - `call IncentiveToken 0x<tokenAddr> balanceOf 0x<account>`
  - `call IncentiveToken 0x<tokenAddr> getRewardReceipt CN-1712345678901:0x<account>`
  - `call UserWalletSettlement 0x<walletSettlementAddr> getSettlement tp-001:user-provider-001:connector-shanghai-provider`

### 在本项目中最关键的链上观测点
- **身份上链情况**: 通过 `DIDRegistry` 查看某个 DID 是否已注册、当前文档内容是什么。
- **交换存证情况**: 通过 `DataContractNotary.transferLogs(contractId)` 查看某个数据交换流程是否已发起、是否完成、对应哈希是什么。
- **激励结算情况**: 通过 `IncentiveToken.balanceOf(address)` 和 `totalSupply` 查看余额与增发情况。
- **用户分账情况**: 通过 `UserWalletSettlement.getSettlement(settlementId)` 查看某次传输给用户钱包分了多少、分账比例是多少。

### 当前仓库的限制
- 仓库内已经提供两套自动化链部署入口：
  - 本地研发入口：`infra/blockchain/start_network.sh`
  - 服务器链部署脚本：`scripts/blockchain/deploy-local-chain.sh` 与 `scripts/blockchain/deploy-centos7-chain.sh`
- Java 侧链路已经接通到可运行状态：Connector 负责 DID / 合同 / 审计 / Token，独立 `wallet-service` 负责钱包充值与钱包分账链上写入。
- 如果合约还未部署，链上只能看到基础块与交易，看不到本项目的业务状态数据；这时系统会回退到 MySQL 可信底账模式。

## 文档维护硬规则

1. 合约 ABI、事件、字段、状态枚举或权限模型发生变化时，必须更新本文件、对应 Java 调用代码说明、SDK 示例和部署文档。
2. 修改 `DIDRegistry` 时，必须同步检查 `blockchain-identity`、节点目录同步、`/tds/nodes/sync` 和 SDK DID/节点方法。
3. 修改 `DataContractNotary` 时，必须同步检查 `blockchain-contract`、`blockchain-notary`、审计表、控制台合同/传输页面和文档。
4. 修改 `IncentiveToken` 或 `UserWalletSettlement` 时，必须同步检查 `token-incentive`、`wallet-service`、钱包页和 SDK 钱包示例。
5. 修改开链/关链脚本、运行目录、证书路径、交易账户或合约地址回写规则时，必须同步更新根级 `AGENT.md`、Connector launcher 文档和交付部署文档。
6. 不允许只改合约或脚本，而让本文件继续描述旧 ABI、旧启动方式或旧状态语义。

## 逻辑修改变更日志 (Changelog)
- Init: 搭建了本结构，并用纯 Solidity 初步实现了三个逻辑合约。尚未部署到真实存活的节点网络上。
- Fix: 为 DID、Notary、Token 三个合约补充最基础的治理权限控制，避免任意地址执行高风险操作。
- Feature: DID 合约补齐版本化更新、重新激活和元数据查询接口；Notary 合约补齐失败状态与查询接口；Token 合约补齐奖励幂等收据。
- Feature: 新增 `UserWalletSettlement` 合约，支持按 `settlementId` 记录 Connector 向用户数字钱包分账的链上事实。
- Feature: `UserWalletSettlement` 当前由独立 `wallet-service` 负责调用；Connector 不再直接维护钱包链上存证事务。
- Doc: 补充了链上数据查看说明，明确了基础链数据、合约状态、事件的查看路径，以及本项目当前的前置条件与限制。
- Fix: `start_network.sh` 改为在仓库内维护 FISCO 运行时 HOME，并通过双重 fork + `setsid` 方式拉起节点，避免“一键开链”后节点随着当前 shell/沙箱会话退出而被回收。
- Fix: `start_network.sh` 已补齐重复执行时的根目录级备份兜底。若历史 `nodes/127.0.0.1` 已被迁走但 `nodes` 根目录仍残留 `ca` 或旧备份目录，脚本会先整体备份 `nodes` 根目录，再重新生成链结构，避免 `build_chain.sh` 因 “DIR already exist” 中断。
- Fix: `compile-contracts.mjs` 已固定 `evmVersion=paris`，兼容 FISCO BCOS 3.5.0，避免部署 `DIDRegistry / DataContractNotary / IncentiveToken / UserWalletSettlement` 时触发 `invalid/undefined opcode`。
- Feature: `scripts/blockchain/blockchain-mode.sh` 现已成为标准的一键总开关：`on` 会自动建链、编译合约、部署本地地址并重启运行时；`off` 会统一写回关闭态环境变量、停掉本机 FISCO 节点并重启运行时。
- Fix: 本地链交易签名账户已与 SDK 通讯证书拆分；`start_network.sh` 会把 `nodes/127.0.0.1/node0/conf/node.pem` 同步为 `services/edc-connector/launchers/connector/conf/certs/chain-account.pem`，避免把 RSA 的 `sdk.key` 误当成 FISCO 交易账户。
- Feature: `scripts/blockchain/blockchain-mode.sh on` 部署本地合约时已显式传入 `--account-file conf/certs/chain-account.pem`，本地链上账户地址、DID 公钥和四个合约地址会统一写回 `.env.blockchain.local`。
- Feature: `DIDRegistry.sol` 已新增 DID 枚举能力，新加入节点可以通过链上遍历把已注册 DID 同步为本地节点目录；注意这属于 ABI / 存储结构升级，旧链若要使用该能力，需要重新部署最新版 DIDRegistry。
- Fix: `start_network.sh` 已把本地链运行目录从 `infra/blockchain/build_chain_ops/` 迁到 `infra/blockchain/.local-chain-runtime/`，避免历史失败目录、运行残留和源码模板混在一起。
- Feature: `scripts/blockchain/deploy-centos7-chain.sh` 已补齐 CentOS7 测试服务器包装脚本，可先 `prepare-host` 再 `deploy`，让链部署包更贴近测试环境交付。

*注：后续合约 ABI 结构改变、增加字段、构建建链网络脚本环境或开链/关链语义变动，均要求对本文件进行更新。*
