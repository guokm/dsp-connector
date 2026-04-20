# Blockchain Core 扩展维护日志 (BLOCKCHAIN-CORE AGENT)

## 职责
- 初始化 `BcosClientService`
- 读取链节点、群组、证书目录、密钥目录和国密开关
- 为 identity、contract、notary、token 四个扩展提供统一链连接上下文

## 当前实现
- 通过 `BcosCoreExtension` 注册 `BcosClientService`
- 未开启 `tds.blockchain.enabled=true` 时显式标记为 disabled，不再假装链可用
- 当证书或链配置错误时保留 `lastError`，供 `/tds/status` 查询

## 关键配置
- `tds.blockchain.enabled`
- `tds.blockchain.rpc.node`
- `tds.blockchain.group`
- `tds.blockchain.cert.path`
- `tds.blockchain.account.keystore-dir`
- `tds.blockchain.account.file`
- `tds.blockchain.sm-crypto`

## 维护要求
- 如果修改链证书挂载路径、默认群组、RPC 连接方式或国密开关逻辑，必须同步更新本文件。

## 最近一次修复
- Fix: `BcosClientService` 现已支持显式账户文件 `tds.blockchain.account.file`，并默认优先查找 `chain-account.pem / account.pem / node.pem`，避免把通讯证书私钥 `sdk.key` 误用为链上交易账户。
