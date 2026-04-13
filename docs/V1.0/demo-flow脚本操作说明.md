# demo-flow 脚本操作说明

> 适用脚本：`tools/demo-flow.sh`  
> 更新日期：2026-04-13

## 1. 脚本作用

`demo-flow.sh` 用来验证当前仓库的双 Connector 端到端闭环，覆盖：

1. 钱包建档
2. 资产发布
3. 策略与合同定义创建
4. Consumer 拉目录
5. Consumer 发起谈判
6. Consumer 发起传输
7. Provider 回写业务台账
8. 接收端验收
9. 平台到用户钱包分账

## 2. 前置条件

先启动双节点环境：

```bash
docker compose -f docker-compose.yml -f docker-compose.two-node.yml up -d --build
```

再执行脚本：

```bash
bash tools/demo-flow.sh
```

## 3. 当前默认地址口径

### 3.1 宿主机入口

| 名称 | 地址 |
| --- | --- |
| Provider 管理口 | `http://localhost:8182/api/management` |
| Consumer 管理口 | `http://localhost:8282/api/management` |
| Provider 协议口 | `http://localhost:8183/api/protocol/2025-1` |
| Consumer 协议口 | `http://localhost:8283/api/protocol/2025-1` |

### 3.2 容器内地址

| 名称 | 地址 |
| --- | --- |
| Provider DSP 地址 | `http://tds-edc-connector:8183/api/protocol/2025-1` |
| Consumer callback 地址 | `http://tds-edc-consumer:8183/api/protocol/2025-1` |

注意：

1. `demo-flow.sh` 里 `counterPartyAddress` 和 `callbackAddresses.uri` 用的是容器内地址，不是宿主机 `localhost`
2. 因为真正发起 DSP 请求的是 Connector 服务端，而不是外面的 shell

## 4. 可覆盖环境变量

常用变量：

```bash
PROVIDER_DSP_URL=http://tds-edc-connector:8183/api/protocol/2025-1
CONSUMER_CALLBACK_URL=http://tds-edc-consumer:8183/api/protocol/2025-1
PROVIDER_CONNECTOR_ID=connector-shanghai-provider
PROVIDER_CONNECTOR_NAME="Shanghai Provider Connector"
PUBLISHER_USER_ID=user-provider-001
REQUESTER_USER_ID=user-consumer-001
WALLET_TOP_UP_AMOUNT=10
```

示例：

```bash
WALLET_TOP_UP_AMOUNT=10 \
PROVIDER_CONNECTOR_ID=connector-shanghai-provider \
PROVIDER_CONNECTOR_NAME="Shanghai Provider Connector" \
bash tools/demo-flow.sh
```

## 5. 步骤总览

### Step 0 预检环境

检查：

1. Provider 健康检查
2. Consumer 健康检查
3. Mock Warehouse 健康检查
4. 清空接收端缓存
5. 读取 `/tds/status` 判断钱包链路是否 ready

### Step 1 建立发布账号数字钱包

调用：

```text
POST /tds/wallets
```

写入：

1. `tds_wallet.user_wallet_account`
2. `tds_wallet.wallet_connector_binding`

### Step 2 注册 GroupWarehouse 资产

调用：

```text
POST /v3/assets
```

写入：

1. Provider Postgres `edc_asset`

关键字段：

1. `queryTemplateId=mockCustomerRisk`
2. `queryParams=${BIZ_DATE}|ALL`
3. `connectorId / connectorName`
4. `publisherUserId / publisherOrgId / ownerDeptId`

### Step 3 创建策略

调用：

```text
POST /v3/policydefinitions
```

写入：

1. Provider Postgres `edc_policydefinitions`

### Step 4 创建合同定义

调用：

```text
POST /v3/contractdefinitions
```

写入：

1. Provider Postgres `edc_contract_definitions`

### Step 5 Consumer 拉目录

调用：

```text
POST Consumer /v3/catalog/request
```

关键请求字段：

1. `counterPartyAddress=http://tds-edc-connector:8183/api/protocol/2025-1`
2. `counterPartyId=tds-provider-participant`
3. `protocol=dataspace-protocol-http:2025-1`

返回：

1. `dataset`
2. `offerId`

### Step 6 Consumer 发起谈判

调用：

```text
POST Consumer /v3/contractnegotiations
```

关键请求字段：

1. `counterPartyAddress=http://tds-edc-connector:8183/api/protocol/2025-1`
2. `callbackAddresses[0].uri=http://tds-edc-consumer:8183/api/protocol/2025-1`

### Step 7 等待谈判完成

调用：

```text
GET Consumer /v3/contractnegotiations/{id}
```

目标状态：

1. `FINALIZED`
2. 或 `AGREED`

取出：

1. `contractAgreementId`

### Step 8 发起传输

调用：

```text
POST Consumer /v3/transferprocesses
```

关键请求字段：

1. `connectorAddress=http://tds-edc-connector:8183/api/protocol/2025-1`
2. `transferType=HttpData-PUSH`
3. `dataDestination.baseUrl=http://mock-warehouse:8090/receive`

### Step 9 补录业务申请上下文

调用：

```text
POST Provider /tds/business/transfers
```

写入：

1. `tds_audit.platform_usage_ledger`

### Step 10 等待传输完成

调用：

```text
GET Consumer /v3/transferprocesses/{id}
```

目标状态：

1. `COMPLETED`

### Step 11 校验接收端与审计

检查：

1. `mock-warehouse /received`
2. Provider `/tds/transfers/{transferId}`

写入：

1. `tds_audit.audit_log`

### Step 12 触发平台到用户的钱包分账

调用：

```text
POST Provider /tds/wallet-settlements/trigger
```

写入：

1. `tds_wallet.wallet_settlement_ledger`
2. `tds_audit.platform_usage_ledger.settlement_status`

如果链开启，还会继续写：

1. `UserWalletSettlement` 合约

### Step 13 查询业务台账与钱包流水

调用：

1. `GET /tds/business/transfers/{transferId}`
2. `GET /tds/wallets/{walletUserId}`
3. `GET /tds/wallet-settlements`

### Step 14 输出摘要

输出：

1. 资产 ID
2. 协议 ID
3. 传输 ID
4. 接收数据大小和哈希
5. 分账 ID、状态、金额
6. 钱包余额

## 6. 数据怎么交换出去

资产本身不是文件地址，而是 `GroupWarehouse` 查询型资产。

真正的数据流链路是：

1. Consumer 发起传输
2. Provider Data Plane 读取 `GroupWarehouse`
3. `queryTemplateId` 命中模板白名单
4. 模板展开成 HTTP 或 JDBC 查询
5. Provider 向数仓取回结果流
6. 再把结果按 `HttpData-PUSH` 推给接收端

以默认模板为例，最终会展开成类似：

```text
/query/customer_risk?bizDate=${0}&region=${1}
```

## 7. 关链模式下哪些表代替链

当执行：

```bash
bash tools/blockchain-mode.sh off
```

系统会切到“表替链”模式。主要替代表如下：

| 能力 | 关链时底账 |
| --- | --- |
| DID | `tds_audit.did_cache` |
| 传输审计 | `tds_audit.audit_log` |
| Token 激励 | `tds_audit.token_ledger` |
| 业务分账镜像 | `tds_audit.platform_usage_ledger` |
| 钱包充值 | `tds_wallet.wallet_recharge_ledger` |
| 钱包分账 | `tds_wallet.wallet_settlement_ledger` |

## 8. 常见错误

### 8.1 `counterPartyAddress` 填成 `localhost`

现象：

1. Catalog / Negotiation / Transfer 报 `502`

原因：

1. Consumer Connector 在容器内转发请求时，`localhost` 指向的是 Consumer 自己，不是 Provider

正确写法：

1. Docker 双节点演示用 `http://tds-edc-connector:8183/api/protocol/2025-1`

### 8.2 谈判卡在 `REQUESTED`

优先检查：

1. Provider 是否拿到了 `edc.participant.id`
2. Provider / Consumer 的 `callbackAddresses` 是否可达

### 8.3 传输完成但接收端没数据

优先检查：

1. `destinationUrl` 是否是 Provider 真能访问到的地址
2. Mock Warehouse 是否单 worker
3. Provider 审计与接收端计数是否一致
