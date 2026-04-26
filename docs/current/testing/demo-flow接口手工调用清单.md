# demo-flow 接口手工调用清单

> 对应脚本：`scripts/demo/demo-flow.sh`  
> 适用场景：不跑脚本，改为手工 `curl` 一步一步联调  
> 更新日期：2026-04-15  
> 使用方式：按本文顺序把命令逐条执行，不需要先在顶部定义 Shell 变量

## 1. 这份文档解决什么问题

`scripts/demo/demo-flow.sh` 会自动跑完双 Connector 的一整条交换闭环。  
这份文档把它改写成适合手工执行的 `curl` 清单，方便：

1. 单步联调
2. 单步定位失败点
3. 只重跑某一步，而不是整条脚本

## 2. 前置条件

先启动双节点环境：

```bash
docker compose -f docker-compose.yml -f docker-compose.two-node.yml up -d --build
```

## 3. 固定地址与固定 Header

### 3.1 宿主机入口

| 名称 | 地址 |
| --- | --- |
| Provider 管理口 | `http://localhost:8182/api/management` |
| Consumer 管理口 | `http://localhost:8282/api/management` |
| Provider 协议口 | `http://localhost:8183/api/protocol/2025-1` |
| Consumer 协议口 | `http://localhost:8283/api/protocol/2025-1` |
| Mock Warehouse 健康检查 | `http://localhost:8090/health` |
| Mock Warehouse 接收结果 | `http://localhost:8090/received` |

### 3.2 DSP 请求体里必须使用的容器内地址

下面两个地址不要写成 `localhost`，要原样填写：

1. `http://tds-edc-connector:8183/api/protocol/2025-1`
2. `http://tds-edc-consumer:8183/api/protocol/2025-1`

原因：

1. Catalog / Negotiation / Transfer 里的 DSP 请求不是浏览器发的
2. 真正发请求的是容器里的 Consumer Connector
3. 容器里访问 Provider 时看到的是 Docker 服务名，不是宿主机 `localhost`

### 3.3 管理接口通用 Header

所有 `8182 / 8282` 管理接口统一带：

```text
x-api-key: password
Content-Type: application/json
```

## 4. 本文示例里固定使用的业务值

为了让你能直接复制执行，这里统一用一组具体值。

如果你要重复跑，只需要改下面 5 个唯一值：

1. `asset-warehouse-risk-20260415-001`
2. `policy-free-20260415-001`
3. `contractdef-warehouse-20260415-001`
4. `APP-20260415-001`
5. `customer-risk-20260415-001.csv`

本文默认业务日期：

```text
2026-04-15
```

## 5. 手工执行步骤

### Step 0 预检环境

#### 0.1 Provider 健康检查

```bash
curl -s http://localhost:8181/api/check/health
```

#### 0.2 Consumer 健康检查

```bash
curl -s http://localhost:8281/api/check/health
```

#### 0.3 Mock Warehouse 健康检查

```bash
curl -s http://localhost:8090/health
```

#### 0.4 清空接收端缓存

```bash
curl -s -X POST http://localhost:8090/received/reset \
  -H "Content-Type: application/json" \
  -d '{}'
```

#### 0.5 看 Provider 当前治理状态

```bash
curl -s http://localhost:8182/api/management/tds/status \
  -H "x-api-key: password"
```

重点看：

1. `wallet.ready`
2. `exchangeEvents.ready`
3. 如果开链，再看 `blockchain.ready`

### Step 1 建立发布账号数字钱包

```bash
curl -s -X POST http://localhost:8182/api/management/tds/wallets \
  -H "Content-Type: application/json" \
  -H "x-api-key: password" \
  -d '{
    "walletUserId": "user-provider-001",
    "walletName": "风险中心钱包",
    "publisherUserId": "user-provider-001",
    "publisherOrgId": "org-provider",
    "ownerDeptId": "dept-risk-center",
    "connectorId": "connector-shanghai-provider",
    "connectorName": "Shanghai Provider Connector",
    "walletAddress": "0x1111111111111111111111111111111111111111",
    "walletDid": "did:tds:user-wallet-001",
    "settlementRatioBps": 7000,
    "status": "ACTIVE"
  }'
```

可回查：

```bash
curl -s "http://localhost:8182/api/management/tds/wallets/user-provider-001?connectorId=connector-shanghai-provider" \
  -H "x-api-key: password"
```

### Step 2 注册 GroupWarehouse 资产

```bash
curl -s -X POST http://localhost:8182/api/management/v3/assets \
  -H "Content-Type: application/json" \
  -H "x-api-key: password" \
  -d '{
    "@context": {
      "edc": "https://w3id.org/edc/v0.0.1/ns/"
    },
    "@id": "asset-warehouse-risk-20260415-001",
    "properties": {
      "name": "客户风险快照 (手工联调)",
      "description": "通过 GroupWarehouse 访问 mockCustomerRisk 模板",
      "contenttype": "text/csv",
      "version": "1.0",
      "connectorId": "connector-shanghai-provider",
      "connectorName": "Shanghai Provider Connector",
      "publisherUserId": "user-provider-001",
      "publisherOrgId": "org-provider",
      "ownerDeptId": "dept-risk-center"
    },
    "dataAddress": {
      "type": "GroupWarehouse",
      "queryTemplateId": "mockCustomerRisk",
      "queryParams": "2026-04-15|ALL",
      "nodeDid": "did:tds:warehouse-node",
      "connectorId": "connector-shanghai-provider",
      "connectorName": "Shanghai Provider Connector",
      "publisherUserId": "user-provider-001",
      "publisherOrgId": "org-provider",
      "ownerDeptId": "dept-risk-center",
      "fileName": "customer-risk-20260415-001.csv",
      "mediaType": "text/csv"
    }
  }'
```

说明：

1. 这一步只是注册查询型资产
2. 不会在这里直接调数仓

### Step 3 创建策略

```bash
curl -s -X POST http://localhost:8182/api/management/v3/policydefinitions \
  -H "Content-Type: application/json" \
  -H "x-api-key: password" \
  -d '{
    "@context": {
      "edc": "https://w3id.org/edc/v0.0.1/ns/",
      "odrl": "http://www.w3.org/ns/odrl/2/"
    },
    "@id": "policy-free-20260415-001",
    "policy": {
      "@type": "odrl:Set",
      "odrl:permission": []
    }
  }'
```

### Step 4 创建合同定义

```bash
curl -s -X POST http://localhost:8182/api/management/v3/contractdefinitions \
  -H "Content-Type: application/json" \
  -H "x-api-key: password" \
  -d '{
    "@context": {
      "edc": "https://w3id.org/edc/v0.0.1/ns/"
    },
    "@id": "contractdef-warehouse-20260415-001",
    "accessPolicyId": "policy-free-20260415-001",
    "contractPolicyId": "policy-free-20260415-001",
    "assetsSelector": [
      {
        "operandLeft": "https://w3id.org/edc/v0.0.1/ns/id",
        "operator": "=",
        "operandRight": "asset-warehouse-risk-20260415-001"
      }
    ]
  }'
```

### Step 5 Consumer 拉取目录

```bash
curl -s -X POST http://localhost:8282/api/management/v3/catalog/request \
  -H "Content-Type: application/json" \
  -H "x-api-key: password" \
  -d '{
    "@context": [
      "https://w3id.org/edc/connector/management/v2"
    ],
    "@type": "CatalogRequest",
    "counterPartyAddress": "http://tds-edc-connector:8183/api/protocol/2025-1",
    "counterPartyId": "tds-provider-participant",
    "protocol": "dataspace-protocol-http:2025-1",
    "querySpec": {
      "@type": "QuerySpec",
      "offset": 0,
      "limit": 50
    }
  }'
```

执行完以后，从返回体里复制两类值：

1. `dcat:dataset[].@id` 里要能看到 `asset-warehouse-risk-20260415-001`
2. 复制这个资产对应的 `odrl:hasPolicy[0].@id`，下一步当 `Offer ID` 用

### Step 6 Consumer 发起谈判

```bash
curl -s -X POST http://localhost:8282/api/management/v3/contractnegotiations \
  -H "Content-Type: application/json" \
  -H "x-api-key: password" \
  -d '{
    "@context": [
      "https://w3id.org/edc/connector/management/v2"
    ],
    "@type": "ContractRequest",
    "counterPartyAddress": "http://tds-edc-connector:8183/api/protocol/2025-1",
    "providerId": "tds-provider-participant",
    "protocol": "dataspace-protocol-http:2025-1",
    "callbackAddresses": [
      {
        "@type": "CallbackAddress",
        "transactional": true,
        "uri": "http://tds-edc-consumer:8183/api/protocol/2025-1",
        "events": []
      }
    ],
    "policy": {
      "@id": "<把 Step 5 返回的 Offer ID 粘贴到这里>",
      "@type": "Offer",
      "assigner": "tds-provider-participant",
      "target": "asset-warehouse-risk-20260415-001",
      "permission": [],
      "prohibition": [],
      "obligation": []
    }
  }'
```

执行完以后，复制返回体里的：

1. `@id`，这就是 `Negotiation ID`

### Step 7 等待谈判完成

```bash
curl -s http://localhost:8282/api/management/v3/contractnegotiations/<把 Step 6 返回的 Negotiation ID 粘贴到这里> \
  -H "x-api-key: password"
```

你需要重复执行几次，直到看到：

1. `state = FINALIZED` 或 `AGREED`
2. `contractAgreementId` 已有值

然后复制：

1. `contractAgreementId`

### Step 8 Consumer 发起传输

```bash
curl -s -X POST http://localhost:8282/api/management/v3/transferprocesses \
  -H "Content-Type: application/json" \
  -H "x-api-key: password" \
  -d '{
    "@context": {
      "edc": "https://w3id.org/edc/v0.0.1/ns/"
    },
    "@type": "TransferRequest",
    "assetId": "asset-warehouse-risk-20260415-001",
    "contractId": "<把 Step 7 返回的 contractAgreementId 粘贴到这里>",
    "counterPartyAddress": "http://tds-edc-connector:8183/api/protocol/2025-1",
    "protocol": "dataspace-protocol-http:2025-1",
    "transferType": "HttpData-PUSH",
    "dataDestination": {
      "@type": "DataAddress",
      "type": "HttpData",
      "properties": {
        "baseUrl": "http://mock-warehouse:8090/receive"
      }
    }
  }'
```

执行完以后，复制返回体里的：

1. `@id`，这就是 `Transfer ID`

### Step 9 Provider 补录业务申请上下文

```bash
curl -s -X POST http://localhost:8182/api/management/tds/business/transfers \
  -H "Content-Type: application/json" \
  -H "x-api-key: password" \
  -d '{
    "transferId": "<把 Step 8 返回的 Transfer ID 粘贴到这里>",
    "contractId": "<把 Step 7 返回的 contractAgreementId 粘贴到这里>",
    "assetId": "asset-warehouse-risk-20260415-001",
    "connectorId": "connector-shanghai-provider",
    "connectorName": "Shanghai Provider Connector",
    "publisherUserId": "user-provider-001",
    "publisherOrgId": "org-provider",
    "ownerDeptId": "dept-risk-center",
    "requesterUserId": "user-consumer-001",
    "requesterOrgId": "org-consumer",
    "approvalTicket": "APP-20260415-001",
    "usagePurpose": "risk-model-training",
    "providerNodeDid": "did:tds:warehouse-node"
  }'
```

这一条在两种模式下都建议调，而且应该在传输完成前调。

原因：

1. 它负责把“谁申请、谁审批、用途是什么、奖励记给谁”写进 `platform_usage_ledger`
2. 开链以后，链上会记 DID、合同、奖励、分账等可信事实
3. 但链上并不会自动替你补齐这些业务字段
4. 钱包分账监听也会优先依赖这张业务台账查上下文

### Step 10 等待传输完成

```bash
curl -s http://localhost:8282/api/management/v3/transferprocesses/<把 Step 8 返回的 Transfer ID 粘贴到这里> \
  -H "x-api-key: password"
```

你需要重复执行几次，直到看到：

1. `state = COMPLETED`

### Step 11 校验接收端与 Provider 审计

#### 11.1 看接收端有没有收到数据

```bash
curl -s http://localhost:8090/received
```

预期：

1. `count >= 1`
2. `items[0].contentLength` 有值
3. `items[0].sha256` 有值

#### 11.2 看 Provider 本地审计

```bash
curl -s "http://localhost:8182/api/management/tds/transfers/<把 Step 8 返回的 Transfer ID 粘贴到这里>?contractId=<把 Step 7 返回的 contractAgreementId 粘贴到这里>&assetId=asset-warehouse-risk-20260415-001" \
  -H "x-api-key: password"
```

说明：

1. 路径里虽然还是 Consumer 侧 `Transfer ID`
2. 但接口会继续用 `contractId + assetId` 做兜底反查
3. 因为当前运行态里，Provider 和 Consumer 内部 `transferId` 可能不同

预期：

1. 关链模式下常见是 `status = LOCAL_RECORDED`
2. 开链模式下常见是 `status = CHAIN_CONFIRMED`

### Step 12 触发平台到用户的钱包分账

当前默认 mock 数据只有几 KB，按脚本逻辑算出来的奖励金额就是 `1`，所以这里可以直接填 `rewardAmount = 1`。

```bash
curl -s -X POST http://localhost:8182/api/management/tds/wallet-settlements/trigger \
  -H "Content-Type: application/json" \
  -H "x-api-key: password" \
  -d '{
    "transferId": "<把 Step 8 返回的 Transfer ID 粘贴到这里>",
    "contractId": "<把 Step 7 返回的 contractAgreementId 粘贴到这里>",
    "assetId": "asset-warehouse-risk-20260415-001",
    "rewardId": "<把 Step 8 返回的 Transfer ID 粘贴到这里>:manual-reward",
    "rewardAmount": 1,
    "rewardTxHash": "MANUAL_REWARD_20260415_001",
    "rewardStatus": "CONFIRMED"
  }'
```

预期：

1. 关链模式下：`status = LOCAL_RECORDED`
2. 开链模式下：`status = ANCHORED`

### Step 13 查询业务台账、钱包余额、分账流水

#### 13.1 查业务台账

```bash
curl -s http://localhost:8182/api/management/tds/business/transfers/<把 Step 8 返回的 Transfer ID 粘贴到这里> \
  -H "x-api-key: password"
```

重点看：

1. `rewardStatus`
2. `settlementStatus`
3. `requesterUserId`
4. `approvalTicket`

#### 13.2 查钱包详情

```bash
curl -s "http://localhost:8182/api/management/tds/wallets/user-provider-001?connectorId=connector-shanghai-provider" \
  -H "x-api-key: password"
```

重点看：

1. `balance`

#### 13.3 查最近 5 条分账流水

```bash
curl -s "http://localhost:8182/api/management/tds/wallet-settlements?walletUserId=user-provider-001&connectorId=connector-shanghai-provider&limit=5" \
  -H "x-api-key: password"
```

重点看：

1. 最新一条 `settlementId`
2. 最新一条 `status`
3. 最新一条 `settlementAmount`

### Step 14 看交换追踪页面

页面地址：

```text
http://localhost:8088/exchange-trace
```

建议筛选：

1. `assetId = asset-warehouse-risk-20260415-001`
2. 或者直接按刚才的 `transferId`

你可以在这里看到：

1. Provider / Consumer 双方 Connector
2. 谈判状态
3. 传输状态
4. 奖励记录状态
5. 分账记录状态

## 6. `HttpData-PULL` 手工试验接口

这一节是补充试验流程，不替代上面的主流程。

### Pull Step A 发起 `HttpData-PULL` 传输

```bash
curl -s -X POST http://localhost:8282/api/management/v3/transferprocesses \
  -H "Content-Type: application/json" \
  -H "x-api-key: password" \
  -d '{
    "@context": {
      "edc": "https://w3id.org/edc/v0.0.1/ns/"
    },
    "@type": "TransferRequest",
    "assetId": "asset-warehouse-risk-20260415-001",
    "contractId": "<把 Step 7 返回的 contractAgreementId 粘贴到这里>",
    "counterPartyAddress": "http://tds-edc-connector:8183/api/protocol/2025-1",
    "protocol": "dataspace-protocol-http:2025-1",
    "transferType": "HttpData-PULL"
  }'
```

说明：

1. Pull 模式下故意不再填 `dataDestination`
2. 后续由 Consumer 根据 `EDR` 自己去拉数据

### Pull Step B 等待传输进入可拉取状态

```bash
curl -s http://localhost:8282/api/management/v3/transferprocesses/<把 Pull Step A 返回的 Transfer ID 粘贴到这里> \
  -H "x-api-key: password"
```

你需要重复执行几次，直到看到：

1. `state = STARTED`

### Pull Step C 读取 `EDR`

```bash
curl -s http://localhost:8282/api/management/v3/edrs/<把 Pull Step A 返回的 Transfer ID 粘贴到这里>/dataaddress \
  -H "x-api-key: password"
```

重点看：

1. `endpoint`
2. `authorization`
3. `authKey`
4. `endpointType`

### Pull Step D 用 `EDR` 真正拉数据

这一步不要再请求 `8182 / 8282` 管理口，而是：

1. 请求地址：直接把 Pull Step C 返回的 `endpoint` 原样粘贴进去
2. Header 名称：`Authorization`
3. Header 值：把 Pull Step C 返回的 `authorization` 原样粘贴进去

示意：

```bash
curl -s "<把 Pull Step C 返回的 endpoint 原样粘贴到这里>" \
  -H "Authorization: <把 Pull Step C 返回的 authorization 原样粘贴到这里>"
```

预期：

1. 返回 `200`
2. Body 直接就是 CSV 内容

### Pull Step E 常见错误

#### 6.1 `GET /v3/edrs/{transferId}/dataaddress` 返回 `404`

优先检查：

1. 这笔传输是不是确实用了 `transferType = HttpData-PULL`
2. 传输状态是不是已经到了 `STARTED`
3. 你查的是不是 Consumer 侧 `Transfer ID`

#### 6.2 `endpoint` 能拿到，但真正 GET 返回 `401 / 403`

优先检查：

1. 你有没有把 `authorization` 原样带进 `Authorization` Header
2. 有没有误把 `x-api-key` 当成拉数权限
3. 这份 `EDR` 是否已经过期

#### 6.3 把 Pull 和 Push 混用了

最常见的混用方式有：

1. `transferType = HttpData-PULL`，但请求体里又带了 `dataDestination`
2. Pull 模式下还去查 `http://localhost:8090/received`
3. 已经拿到 `EDR` 了，却还继续请求 `8182 / 8282` 想直接拿文件

## 7. 关链后，哪些表代替链

当执行：

```bash
bash scripts/blockchain/blockchain-mode.sh off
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

### 8.1 `counterPartyAddress` 写成 `localhost`

现象：

1. Catalog / Negotiation / Transfer 报 `502`

原因：

1. Consumer Connector 在容器内转发请求时，`localhost` 指向的是 Consumer 自己，不是 Provider

正确写法：

1. `http://tds-edc-connector:8183/api/protocol/2025-1`

### 8.2 谈判卡在 `REQUESTED`

优先检查：

1. Provider 是否带了正确的 `edc.participant.id`
2. `callbackAddresses.uri` 是否写成了 `http://tds-edc-consumer:8183/api/protocol/2025-1`
3. 你是不是误把协议口写成了 `8182`

### 8.3 传输完成但接收端没数据

优先检查：

1. `dataDestination.properties.baseUrl` 是否是 `http://mock-warehouse:8090/receive`
2. Mock Warehouse 是否正常运行
3. Provider 审计和交换追踪里有没有 `TRANSFER_COMPLETED`

### 8.4 开链了就不调 `/tds/business/transfers`

这是一种高频误解。

正确理解是：

1. 开链以后，链上负责记可信事实
2. 业务台账接口负责补录业务上下文
3. 这两件事不是替代关系，而是互补关系

如果不调：

1. 交换本身通常还能跑
2. 但 `platform_usage_ledger` 会缺申请人、审批单、用途等业务字段
3. 钱包分账监听在极端时序下也可能因为缺上下文而跳过
