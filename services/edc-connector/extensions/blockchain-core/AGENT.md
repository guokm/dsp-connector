# Blockchain Core 扩展项目档案 (BLOCKCHAIN-CORE AGENT)

> 更新时间：2026-04-21
> 本文件是 `services/edc-connector/extensions/blockchain-core` 的长期上下文入口。凡是修改链连接配置、证书路径、交易账户、FISCO 客户端初始化或状态暴露逻辑，必须同步更新本文件。

## 1. 项目定位

`blockchain-core` 是 TDS Connector 内部的链连接基础扩展，为 DID、合同存证、传输审计、Token 奖励和钱包分账相关扩展提供统一的 FISCO BCOS 客户端上下文。

它不是独立服务，不单独启动；它由 launcher 装配进 `services/edc-connector` 运行时。

## 2. 启动方式

随 Connector 构建：

```bash
mvn -q -DskipTests package -f services/edc-connector/pom.xml
```

只构建本扩展：

```bash
mvn -q -DskipTests package -f services/edc-connector/extensions/blockchain-core/pom.xml
```

运行时由 `services/edc-connector/launchers/connector` 通过 SPI/依赖加载，无单独端口。

## 3. 技术栈

1. Java 21
2. Eclipse Dataspace Components 0.16.0 SPI
3. FISCO BCOS Java SDK 3.5.0
4. EDC Monitor / ServiceExtension
5. 文件系统证书与交易账户配置

## 4. 当前功能

1. 通过 `BcosCoreExtension` 注册 `BcosClientService`。
2. 读取链节点、群组、证书目录、密钥目录、交易账户文件和国密开关。
3. 未开启 `tds.blockchain.enabled=true` 时显式标记为 disabled。
4. 当证书、账户或链配置错误时保留 `lastError`，供 `/tds/status` 查询。
5. 默认优先查找 `tds.blockchain.account.file`，避免把通讯证书私钥误当成链上交易账户。

## 5. 关键配置

1. `tds.blockchain.enabled`
2. `tds.blockchain.rpc.node`
3. `tds.blockchain.group`
4. `tds.blockchain.cert.path`
5. `tds.blockchain.account.keystore-dir`
6. `tds.blockchain.account.file`
7. `tds.blockchain.sm-crypto`

## 6. 文档维护硬规则

1. 修改链证书挂载路径、默认群组、RPC 连接方式、国密开关或交易账户选择逻辑时，必须更新本文件。
2. 修改 `BcosClientService` 状态字段时，必须同步更新 `/tds/status`、根级链路说明和相关前端展示。
3. 修改链关闭/链异常兜底语义时，必须同步检查 `blockchain-identity`、`blockchain-contract`、`blockchain-notary`、`token-incentive` 和钱包服务说明。
4. 不允许只改配置键或初始化逻辑，而让本文件继续描述旧链连接方式。

## 7. 最近一次修复

1. Fix: `BcosClientService` 支持显式账户文件 `tds.blockchain.account.file`，默认优先查找 `chain-account.pem / account.pem / node.pem`，避免把通讯证书私钥 `sdk.key` 误用为链上交易账户。
