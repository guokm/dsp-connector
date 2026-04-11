# Token 部署与启用指南

> 适用范围：TDS 连接器的 TDST 激励能力、`/api/management/tds/tokens*` 管理接口、前端「Token 激励」页面

## 1. 先说结论

这个项目里的 Token 激励不是只看链上，也不是只看本地库，而是两条轨道一起工作：

- 链上最终账本：FISCO BCOS 上的 `IncentiveToken.sol`
- 本地结算台账：MySQL `tds_audit.token_ledger`

系统在传输完成后会按 `rewardId = contractId:nodeAddress` 发放奖励，先写本地台账，再尝试调用链上 `rewardTransfer()`。这样可以同时满足：

- 链上可核验余额与奖励记录
- 本地可快速查询最近奖励、失败原因和幂等状态

## 2. Token 数据到底存在哪里

### 2.1 链上

合约：`blockchain/solidity/contracts/IncentiveToken.sol`

链上保存的是：

- 节点余额 `balanceOf(address)`
- 总发行量 `totalSupply`
- 每笔奖励回执 `getRewardReceipt(rewardId)`
- `RewardRecorded`、`Mint` 等事件

### 2.2 本地数据库

库表：`tds_audit.token_ledger`

本地保存的是：

- `reward_id`
- `contract_id`
- `node_address`
- `reward_amount`
- `data_size_bytes`
- `tx_hash`
- `status`
- `create_time`

建议口径：

- 查询“最终余额”时，以链上 `IncentiveToken` 为准
- 查询“最近奖励列表、失败原因、补偿状态”时，以 `token_ledger` 为准

## 3. Token 接口返回值该怎么理解

管理接口：

- `GET /api/management/tds/tokens`
- `GET /api/management/tds/tokens/{nodeAddress}`

关键字段：

- `enabled`
  - `false` 表示 Token 模块没有打开，通常是 `tds.token.enabled=false`
- `ready`
  - `false` 表示模块已经注册，但链还没连通，或者合约地址未配置
- `recentRewards`
  - 本地台账里的最近奖励记录
- `balance`
  - 仅在传入 `nodeAddress` 且链可用时返回链上余额

当前版本约定：

- Token 模块未启用时，接口返回 `200`
- 返回体里会明确给出 `enabled: false` 和提示信息
- 如果你看到的还是 `503`，说明当前运行的还是旧镜像，需要重新构建并启动容器

## 4. 部署 IncentiveToken 合约

### 4.1 前置条件

- FISCO BCOS 网络已启动
- Connector 访问链所需的证书和账户目录已经准备好
- 你已经确认哪个链上地址代表当前 Connector 的签名账户

### 4.2 部署命令

在 FISCO Console 中执行：

```text
deploy IncentiveToken 1000000
```

含义：

- 初始发行 `1000000 TDST`
- 初始余额归合约部署者所有
- 部署者默认也是首个 `minter`

部署后记录：

- `IncentiveToken` 合约地址
- 部署者地址
- 计划给 Connector 使用的钱包地址

## 5. 给 Connector 授权 minter

这是生产必做项。

`TokenRewardService` 在发奖励时调用的是：

```text
rewardTransfer(rewardId, contractId, nodeAddress, amount)
```

这个方法受 `onlyMinter` 保护，所以必须让 Connector 的链上地址先获得 `minter` 权限。

在 FISCO Console 中，用合约 owner 执行：

```text
call IncentiveToken 0x<tokenAddr> setMinter 0x<connectorAddress> true
```

授权后建议立即验证：

```text
call IncentiveToken 0x<tokenAddr> balanceOf 0x<connectorAddress>
call IncentiveToken 0x<tokenAddr> totalSupply
```

说明：

- `connectorAddress` 必须和 `tds.blockchain.account.keystore-dir` 中实际使用的钱包一致
- 如果授权了错误地址，连接器仍会写本地台账，但链上奖励会失败，`token_ledger.status` 会变成 `FAILED`

## 6. Connector 配置项

编辑 `edc-connector/launchers/connector/config.properties`：

```properties
tds.blockchain.enabled=true
tds.blockchain.rpc.node=127.0.0.1:20200
tds.blockchain.cert.path=conf/certs
tds.blockchain.account.keystore-dir=conf/certs
tds.blockchain.contract.token.address=0x<IncentiveToken地址>

tds.token.enabled=true
tds.token.reward.bytes.per.token=1048576
tds.token.reward.default.node.address=0x<默认奖励节点地址>
tds.token.reward.default.node.did=did:tds:local-node

tds.audit.db.url=jdbc:mysql://tds-mysql:3306/tds_audit?useSSL=false&serverTimezone=Asia/Shanghai
tds.audit.db.user=root
tds.audit.db.pass=<your-password>
```

建议同时确认：

- `tds.blockchain.contract.token.address` 已填写
- `tds.token.enabled=true`
- `conf/certs` 已挂载到容器内
- MySQL `tds_audit` 可访问

## 7. 重建并重启服务

如果你修改了后端代码或 `config.properties`，需要重新构建：

```bash
docker compose build --pull=false tds-edc-connector tds-frontend
docker compose up -d tds-edc-connector tds-frontend
```

如果只是变更了配置文件挂载，也建议执行同样命令，保证镜像、前端页面和容器状态一致。

## 8. 启用后的验证方法

### 8.1 看管理状态

```bash
curl -H "x-api-key: password" \
  http://localhost:8182/api/management/tds/status
```

重点看：

- `token.enabled`
- `token.ready`

### 8.2 查最近奖励

```bash
curl -H "x-api-key: password" \
  "http://localhost:8182/api/management/tds/tokens?nodeAddress=&limit=20"
```

未启用时，预期返回类似：

```json
{
  "nodeAddress": "",
  "enabled": false,
  "ready": false,
  "service": "IncentiveToken",
  "recentRewards": [],
  "message": "Token incentive is disabled. Set tds.token.enabled=true after IncentiveToken is deployed."
}
```

已启用后，预期返回类似：

```json
{
  "nodeAddress": "",
  "enabled": true,
  "ready": true,
  "recentRewards": [
    {
      "rewardId": "agreement-001:0xabc...",
      "contractId": "agreement-001",
      "nodeAddress": "0xabc...",
      "rewardAmount": 12,
      "dataSizeBytes": 12582912,
      "status": "CONFIRMED",
      "txHash": "0x1234..."
    }
  ]
}
```

### 8.3 查单个节点余额

```bash
curl -H "x-api-key: password" \
  http://localhost:8182/api/management/tds/tokens/0x<nodeAddress>
```

重点看：

- `balance`
- `recentRewards[].status`
- `recentRewards[].txHash`

### 8.4 查数据库台账

```sql
SELECT reward_id,
       contract_id,
       node_address,
       reward_amount,
       data_size_bytes,
       status,
       tx_hash,
       create_time
FROM token_ledger
ORDER BY id DESC
LIMIT 20;
```

状态解释：

- `PENDING`：本地已记账，链上还未确认
- `CONFIRMED`：链上已成功 mint
- `FAILED`：链上调用失败，需要排查合约权限、地址或链连接

### 8.5 直接查链上

在 FISCO Console 中执行：

```text
call IncentiveToken 0x<tokenAddr> balanceOf 0x<nodeAddress>
call IncentiveToken 0x<tokenAddr> totalSupply
call IncentiveToken 0x<tokenAddr> getRewardReceipt agreement-001:0xabc...
```

推荐排查顺序：

1. 先查 `/api/management/tds/tokens/{nodeAddress}`
2. 再查 MySQL `token_ledger`
3. 最后查 `IncentiveToken` 合约

## 9. 常见问题

### 9.1 为什么接口还是 `503`

这说明当前容器仍在跑旧版本后端。先重建：

```bash
docker compose build --pull=false tds-edc-connector tds-frontend
docker compose up -d tds-edc-connector tds-frontend
```

### 9.2 为什么 `enabled=true` 但 `ready=false`

通常是以下原因：

- `tds.blockchain.enabled=false`
- `tds.blockchain.contract.token.address` 为空
- `conf/certs` 没挂进去
- FISCO BCOS 节点不可达

### 9.3 为什么有本地台账但链上没余额

通常是以下原因：

- Connector 地址没有 `minter` 权限
- 合约地址配置错误
- 链连接失败
- 奖励接收地址不是合法的 `0x...` 地址

这种情况下先查 `token_ledger.tx_hash` 和 `status`。

### 9.4 奖励会不会重复发放

不会按同一个 `rewardId` 重复 mint。

当前幂等键规则是：

```text
rewardId = contractId + ":" + nodeAddress
```

同一份合同、同一个奖励接收节点重复触发时，会优先命中本地幂等检查，链上 `rewardTransfer()` 也会再次兜底防重。

## 10. 相关文档

- `docs/V0.1/业务对接指南.md`
- `docs/V0.1/链上数据查询指南.md`
- `docs/V1.0/接口总览与存储说明.md`
- `docs/V0.1/自定义策略与合同操作指南.md`
