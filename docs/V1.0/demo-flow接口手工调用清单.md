# demo-flow 接口手工调用清单

> 对应脚本: `tools/demo-flow.sh`  
> 适用场景: 不跑脚本，改为手工 `curl` 一步一步联调  
> 更新日期: 2026-04-14

## 1. 这份文档解决什么问题

`demo-flow.sh` 会自动完成双 Connector 的一整条验证链路：

1. 建钱包
2. 发资产
3. 建策略
4. 建合同定义
5. Consumer 拉目录
6. Consumer 发起谈判
7. Consumer 发起传输
8. Provider 补录业务上下文
9. 接收端验收
10. 平台到用户钱包分账

这份文档把上面每一步改写成可以手工执行的接口调用清单，便于：

1. 逐步调试
2. 单步定位失败点
3. 联调时只重跑某一步，而不是整条脚本

## 2. 前置条件

先启动双节点环境：

```bash
docker compose -f docker-compose.yml -f docker-compose.two-node.yml up -d --build
```

建议本机准备：

```bash
curl --version
jq --version
python3 --version
```

说明：

1. 下文默认用 `jq` 提取返回字段
2. 如果本机没有 `jq`，也可以手工从响应 JSON 里复制字段

## 3. 先初始化一组变量

在终端里先执行一次：

```bash
export API_KEY=password

export PROVIDER_MGMT=http://localhost:8182/api/management
export CONSUMER_MGMT=http://localhost:8282/api/management

export PROVIDER_DSP=http://tds-edc-connector:8183/api/protocol/2025-1
export CONSUMER_CALLBACK=http://tds-edc-consumer:8183/api/protocol/2025-1
export DSP_PROTOCOL=dataspace-protocol-http:2025-1
export MGMT_CONTEXT=https://w3id.org/edc/connector/management/v2
export PROVIDER_PARTICIPANT_ID=tds-provider-participant

export DESTINATION_URL=http://mock-warehouse:8090/receive
export RECEIVER_STATUS_URL=http://localhost:8090/received
export RECEIVER_RESET_URL=http://localhost:8090/received/reset

export PROVIDER_CONNECTOR_ID=connector-shanghai-provider
export PROVIDER_CONNECTOR_NAME="Shanghai Provider Connector"
export PUBLISHER_USER_ID=user-provider-001
export PUBLISHER_ORG_ID=org-provider
export OWNER_DEPT_ID=dept-risk-center
export WALLET_NAME="风险中心钱包"
export WALLET_ADDRESS=0x1111111111111111111111111111111111111111
export WALLET_DID=did:tds:user-wallet-001
export SETTLEMENT_RATIO_BPS=7000

export REQUESTER_USER_ID=user-consumer-001
export REQUESTER_ORG_ID=org-consumer
export USAGE_PURPOSE=risk-model-training

TS=$(date +%s)
BIZ_DATE=$(date +%F)
APPROVAL_TICKET=APP-${TS}

ASSET_ID=asset-warehouse-risk-${TS}
POLICY_ID=policy-free-${TS}
CONTRACTDEF_ID=contractdef-warehouse-${TS}
```

## 4. 一个非常关键的地址说明

虽然你是从宿主机手工调用：

1. `http://localhost:8182/api/management`
2. `http://localhost:8282/api/management`

但是 `Catalog / Negotiation / Transfer` 请求体里的这两个字段，不能写 `localhost`：

1. `counterPartyAddress`
2. `callbackAddresses[].uri`

原因是：

1. 真正发 DSP 协议请求的是 Consumer Connector 服务端
2. 它发请求时看到的是 Docker 网络，不是你宿主机的 `localhost`

所以这里必须写：

```text
Provider DSP       = http://tds-edc-connector:8183/api/protocol/2025-1
Consumer Callback  = http://tds-edc-consumer:8183/api/protocol/2025-1
```

## 5. 手工执行步骤

### Step 0. 预检环境

```bash
curl -s http://localhost:8181/api/check/health | jq
curl -s http://localhost:8281/api/check/health | jq
curl -s http://localhost:8090/health | jq
curl -s -X POST "${RECEIVER_RESET_URL}" -H "Content-Type: application/json" -d '{}' | jq
curl -s "${PROVIDER_MGMT}/tds/status" -H "x-api-key: ${API_KEY}" | jq
```

重点看：

1. Provider / Consumer 都返回 `200`
2. `wallet.ready`
3. `exchangeEvents.ready`

### Step 1. 建立发布账号数字钱包

```bash
curl -s -X POST "${PROVIDER_MGMT}/tds/wallets" \
  -H "Content-Type: application/json" \
  -H "x-api-key: ${API_KEY}" \
  -d "{
    \"walletUserId\": \"${PUBLISHER_USER_ID}\",
    \"walletName\": \"${WALLET_NAME}\",
    \"publisherUserId\": \"${PUBLISHER_USER_ID}\",
    \"publisherOrgId\": \"${PUBLISHER_ORG_ID}\",
    \"ownerDeptId\": \"${OWNER_DEPT_ID}\",
    \"connectorId\": \"${PROVIDER_CONNECTOR_ID}\",
    \"connectorName\": \"${PROVIDER_CONNECTOR_NAME}\",
    \"walletAddress\": \"${WALLET_ADDRESS}\",
    \"walletDid\": \"${WALLET_DID}\",
    \"settlementRatioBps\": ${SETTLEMENT_RATIO_BPS},
    \"status\": \"ACTIVE\"
  }" | tee /tmp/tds-wallet.json | jq
```

预期：

1. 返回 `walletUserId`
2. 钱包状态是 `ACTIVE`

可回查：

```bash
curl -s "${PROVIDER_MGMT}/tds/wallets/${PUBLISHER_USER_ID}?connectorId=${PROVIDER_CONNECTOR_ID}" \
  -H "x-api-key: ${API_KEY}" | jq
```

### Step 2. 注册 GroupWarehouse 资产

```bash
curl -s -X POST "${PROVIDER_MGMT}/v3/assets" \
  -H "Content-Type: application/json" \
  -H "x-api-key: ${API_KEY}" \
  -d "{
    \"@context\": {
      \"edc\": \"https://w3id.org/edc/v0.0.1/ns/\"
    },
    \"@id\": \"${ASSET_ID}\",
    \"properties\": {
      \"name\": \"客户风险快照 (手工联调)\",
      \"description\": \"通过 GroupWarehouse 访问 mockCustomerRisk 模板\",
      \"contenttype\": \"text/csv\",
      \"version\": \"1.0\",
      \"connectorId\": \"${PROVIDER_CONNECTOR_ID}\",
      \"connectorName\": \"${PROVIDER_CONNECTOR_NAME}\",
      \"publisherUserId\": \"${PUBLISHER_USER_ID}\",
      \"publisherOrgId\": \"${PUBLISHER_ORG_ID}\",
      \"ownerDeptId\": \"${OWNER_DEPT_ID}\"
    },
    \"dataAddress\": {
      \"type\": \"GroupWarehouse\",
      \"queryTemplateId\": \"mockCustomerRisk\",
      \"queryParams\": \"${BIZ_DATE}|ALL\",
      \"nodeDid\": \"did:tds:warehouse-node\",
      \"connectorId\": \"${PROVIDER_CONNECTOR_ID}\",
      \"connectorName\": \"${PROVIDER_CONNECTOR_NAME}\",
      \"publisherUserId\": \"${PUBLISHER_USER_ID}\",
      \"publisherOrgId\": \"${PUBLISHER_ORG_ID}\",
      \"ownerDeptId\": \"${OWNER_DEPT_ID}\",
      \"fileName\": \"customer-risk-${TS}.csv\",
      \"mediaType\": \"text/csv\"
    }
  }" | tee /tmp/tds-asset.json | jq
```

这一步只是注册“查询型资产”，不会立即去调数仓。

### Step 3. 创建策略

```bash
curl -s -X POST "${PROVIDER_MGMT}/v3/policydefinitions" \
  -H "Content-Type: application/json" \
  -H "x-api-key: ${API_KEY}" \
  -d "{
    \"@context\": {
      \"edc\": \"https://w3id.org/edc/v0.0.1/ns/\",
      \"odrl\": \"http://www.w3.org/ns/odrl/2/\"
    },
    \"@id\": \"${POLICY_ID}\",
    \"policy\": {
      \"@type\": \"odrl:Set\",
      \"odrl:permission\": []
    }
  }" | tee /tmp/tds-policy.json | jq
```

### Step 4. 创建合同定义

```bash
curl -s -X POST "${PROVIDER_MGMT}/v3/contractdefinitions" \
  -H "Content-Type: application/json" \
  -H "x-api-key: ${API_KEY}" \
  -d "{
    \"@context\": {
      \"edc\": \"https://w3id.org/edc/v0.0.1/ns/\"
    },
    \"@id\": \"${CONTRACTDEF_ID}\",
    \"accessPolicyId\": \"${POLICY_ID}\",
    \"contractPolicyId\": \"${POLICY_ID}\",
    \"assetsSelector\": [
      {
        \"operandLeft\": \"https://w3id.org/edc/v0.0.1/ns/id\",
        \"operator\": \"=\",
        \"operandRight\": \"${ASSET_ID}\"
      }
    ]
  }" | tee /tmp/tds-contractdef.json | jq
```

### Step 5. Consumer 拉取目录

```bash
curl -s -X POST "${CONSUMER_MGMT}/v3/catalog/request" \
  -H "Content-Type: application/json" \
  -H "x-api-key: ${API_KEY}" \
  -d "{
    \"@context\": [
      \"${MGMT_CONTEXT}\"
    ],
    \"@type\": \"CatalogRequest\",
    \"counterPartyAddress\": \"${PROVIDER_DSP}\",
    \"counterPartyId\": \"${PROVIDER_PARTICIPANT_ID}\",
    \"protocol\": \"${DSP_PROTOCOL}\",
    \"querySpec\": {
      \"@type\": \"QuerySpec\",
      \"offset\": 0,
      \"limit\": 50
    }
  }" | tee /tmp/tds-catalog.json | jq
```

提取 `offerId`：

```bash
OFFER_ID=$(jq -r --arg ASSET_ID "${ASSET_ID}" '.["dcat:dataset"][] | select(.["@id"] == $ASSET_ID) | .["odrl:hasPolicy"][0]["@id"]' /tmp/tds-catalog.json)
echo "${OFFER_ID}"
```

如果这里为空：

1. 资产可能没注册成功
2. 合同定义没有正确选中资产
3. `counterPartyAddress` 填错了

### Step 6. Consumer 发起谈判

```bash
curl -s -X POST "${CONSUMER_MGMT}/v3/contractnegotiations" \
  -H "Content-Type: application/json" \
  -H "x-api-key: ${API_KEY}" \
  -d "{
    \"@context\": [
      \"${MGMT_CONTEXT}\"
    ],
    \"@type\": \"ContractRequest\",
    \"counterPartyAddress\": \"${PROVIDER_DSP}\",
    \"providerId\": \"${PROVIDER_PARTICIPANT_ID}\",
    \"protocol\": \"${DSP_PROTOCOL}\",
    \"callbackAddresses\": [
      {
        \"@type\": \"CallbackAddress\",
        \"transactional\": true,
        \"uri\": \"${CONSUMER_CALLBACK}\",
        \"events\": []
      }
    ],
    \"policy\": {
      \"@id\": \"${OFFER_ID}\",
      \"@type\": \"Offer\",
      \"assigner\": \"${PROVIDER_PARTICIPANT_ID}\",
      \"target\": \"${ASSET_ID}\",
      \"permission\": [],
      \"prohibition\": [],
      \"obligation\": []
    }
  }" | tee /tmp/tds-negotiation-create.json | jq
```

提取谈判 ID：

```bash
NEGOTIATION_ID=$(jq -r '."@id"' /tmp/tds-negotiation-create.json)
echo "${NEGOTIATION_ID}"
```

### Step 7. 等待谈判完成

轮询：

```bash
watch -n 3 "curl -s '${CONSUMER_MGMT}/v3/contractnegotiations/${NEGOTIATION_ID}' -H 'x-api-key: ${API_KEY}' | jq '{id: .\"@id\", state, contractAgreementId, errorDetail}'"
```

或者直接单次查：

```bash
curl -s "${CONSUMER_MGMT}/v3/contractnegotiations/${NEGOTIATION_ID}" \
  -H "x-api-key: ${API_KEY}" | tee /tmp/tds-negotiation-detail.json | jq
```

提取协议 ID：

```bash
AGREEMENT_ID=$(jq -r '.contractAgreementId' /tmp/tds-negotiation-detail.json)
echo "${AGREEMENT_ID}"
```

预期状态：

1. `FINALIZED`
2. 并且有 `contractAgreementId`

### Step 8. Consumer 发起传输

```bash
curl -s -X POST "${CONSUMER_MGMT}/v3/transferprocesses" \
  -H "Content-Type: application/json" \
  -H "x-api-key: ${API_KEY}" \
  -d "{
    \"@context\": {
      \"edc\": \"https://w3id.org/edc/v0.0.1/ns/\"
    },
    \"@type\": \"TransferRequest\",
    \"assetId\": \"${ASSET_ID}\",
    \"contractId\": \"${AGREEMENT_ID}\",
    \"counterPartyAddress\": \"${PROVIDER_DSP}\",
    \"protocol\": \"${DSP_PROTOCOL}\",
    \"transferType\": \"HttpData-PUSH\",
    \"dataDestination\": {
      \"@type\": \"DataAddress\",
      \"type\": \"HttpData\",
      \"properties\": {
        \"baseUrl\": \"${DESTINATION_URL}\"
      }
    }
  }" | tee /tmp/tds-transfer-create.json | jq
```

提取传输 ID：

```bash
TRANSFER_ID=$(jq -r '."@id"' /tmp/tds-transfer-create.json)
echo "${TRANSFER_ID}"
```

### Step 9. Provider 补录业务申请上下文

```bash
curl -s -X POST "${PROVIDER_MGMT}/tds/business/transfers" \
  -H "Content-Type: application/json" \
  -H "x-api-key: ${API_KEY}" \
  -d "{
    \"transferId\": \"${TRANSFER_ID}\",
    \"contractId\": \"${AGREEMENT_ID}\",
    \"assetId\": \"${ASSET_ID}\",
    \"connectorId\": \"${PROVIDER_CONNECTOR_ID}\",
    \"connectorName\": \"${PROVIDER_CONNECTOR_NAME}\",
    \"publisherUserId\": \"${PUBLISHER_USER_ID}\",
    \"publisherOrgId\": \"${PUBLISHER_ORG_ID}\",
    \"ownerDeptId\": \"${OWNER_DEPT_ID}\",
    \"requesterUserId\": \"${REQUESTER_USER_ID}\",
    \"requesterOrgId\": \"${REQUESTER_ORG_ID}\",
    \"approvalTicket\": \"${APPROVAL_TICKET}\",
    \"usagePurpose\": \"${USAGE_PURPOSE}\",
    \"providerNodeDid\": \"did:tds:warehouse-node\"
  }" | tee /tmp/tds-business-transfer.json | jq
```

这一步会写 `platform_usage_ledger`，后面的奖励、分账、追踪页都会用到这里的业务上下文。

### Step 10. 等待传输完成

轮询：

```bash
watch -n 3 "curl -s '${CONSUMER_MGMT}/v3/transferprocesses/${TRANSFER_ID}' -H 'x-api-key: ${API_KEY}' | jq '{id: .\"@id\", state, contractId, assetId, errorDetail}'"
```

或者单次查询：

```bash
curl -s "${CONSUMER_MGMT}/v3/transferprocesses/${TRANSFER_ID}" \
  -H "x-api-key: ${API_KEY}" | tee /tmp/tds-transfer-detail.json | jq
```

预期状态：

1. `COMPLETED`

### Step 11. 校验接收端与 Provider 审计

先看接收端：

```bash
curl -s "${RECEIVER_STATUS_URL}" | tee /tmp/tds-received.json | jq
```

预期：

1. `count >= 1`
2. `items[0].contentLength` 有值
3. `items[0].sha256` 有值

再看 Provider 审计：

```bash
curl -s "${PROVIDER_MGMT}/tds/transfers/${TRANSFER_ID}?contractId=${AGREEMENT_ID}&assetId=${ASSET_ID}" \
  -H "x-api-key: ${API_KEY}" | jq
```

说明：

1. 这里虽然路径参数还是 Consumer 侧 `TRANSFER_ID`
2. 但接口会继续用 `contractId / assetId` 做兜底反查
3. 因为当前运行态里，Provider / Consumer 内部 `transferId` 可能不同
4. 脚本版 `demo-flow.sh` 会在这里做一个短轮询，避免传输完成后立刻查询时碰到审计刚落库的时间差
5. 如果这一步仍查不到，再去看本文最后的交换追踪接口

### Step 12. 触发平台到用户的钱包分账

先计算奖励金额：

```bash
RECEIVED_BYTES=$(jq -r '.items[0].contentLength' /tmp/tds-received.json)
REWARD_AMOUNT=$(python3 - <<PY
import math
print(max(1, math.ceil(int("${RECEIVED_BYTES}") / 1048576)))
PY
)
REWARD_ID="${TRANSFER_ID}:manual-reward"
REWARD_TX_HASH="MANUAL_REWARD_${TS}"

echo "${RECEIVED_BYTES}"
echo "${REWARD_AMOUNT}"
```

再触发分账：

```bash
curl -s -X POST "${PROVIDER_MGMT}/tds/wallet-settlements/trigger" \
  -H "Content-Type: application/json" \
  -H "x-api-key: ${API_KEY}" \
  -d "{
    \"transferId\": \"${TRANSFER_ID}\",
    \"contractId\": \"${AGREEMENT_ID}\",
    \"assetId\": \"${ASSET_ID}\",
    \"rewardId\": \"${REWARD_ID}\",
    \"rewardAmount\": ${REWARD_AMOUNT},
    \"rewardTxHash\": \"${REWARD_TX_HASH}\",
    \"rewardStatus\": \"CONFIRMED\"
  }" | tee /tmp/tds-wallet-settlement-trigger.json | jq
```

提取分账信息：

```bash
SETTLEMENT_ID=$(jq -r '.settlementId' /tmp/tds-wallet-settlement-trigger.json)
SETTLEMENT_STATUS=$(jq -r '.status' /tmp/tds-wallet-settlement-trigger.json)
SETTLEMENT_AMOUNT=$(jq -r '.settlementAmount' /tmp/tds-wallet-settlement-trigger.json)

echo "${SETTLEMENT_ID}"
echo "${SETTLEMENT_STATUS}"
echo "${SETTLEMENT_AMOUNT}"
```

预期：

1. 关链模式: `LOCAL_RECORDED`
2. 开链模式: `ANCHORED`

### Step 13. 查询业务台账、钱包余额、分账流水

```bash
curl -s "${PROVIDER_MGMT}/tds/business/transfers/${TRANSFER_ID}" \
  -H "x-api-key: ${API_KEY}" | tee /tmp/tds-business-ledger.json | jq

curl -s "${PROVIDER_MGMT}/tds/wallets/${PUBLISHER_USER_ID}?connectorId=${PROVIDER_CONNECTOR_ID}" \
  -H "x-api-key: ${API_KEY}" | tee /tmp/tds-wallet-detail.json | jq

curl -s "${PROVIDER_MGMT}/tds/wallet-settlements?walletUserId=${PUBLISHER_USER_ID}&connectorId=${PROVIDER_CONNECTOR_ID}&limit=5" \
  -H "x-api-key: ${API_KEY}" | tee /tmp/tds-wallet-settlements.json | jq
```

重点看：

1. `platform_usage_ledger` 对应的 `rewardStatus / settlementStatus`
2. 钱包余额 `balance`
3. 最近分账流水 `items`

## 6. 如何查看交换追踪页面

前端页面地址：

```text
http://localhost:8088/exchange-trace
```

推荐直接带 `assetId` 打开，因为双方内部 ID 可能不同：

```text
http://localhost:8088/exchange-trace?assetId=<你的资产ID>
```

比如：

```text
http://localhost:8088/exchange-trace?assetId=asset-warehouse-risk-1776174650
```

这个页面会汇总：

1. Provider / Consumer 双方 Connector 状态
2. 双方各自看到的 `negotiationId / contractId / transferId / assetId`
3. 谈判、传输、奖励、分账时间线

## 7. 如果你不走页面，怎么直接查交换事件

Consumer 侧：

```bash
curl -s "${CONSUMER_MGMT}/tds/exchange-events?assetId=${ASSET_ID}&limit=50" \
  -H "x-api-key: ${API_KEY}" | jq
```

Provider 侧：

```bash
curl -s "${PROVIDER_MGMT}/tds/exchange-events?assetId=${ASSET_ID}&limit=50" \
  -H "x-api-key: ${API_KEY}" | jq
```

推荐按 `assetId` 查的原因是：

1. Provider / Consumer 的 `negotiationId` 可能不同
2. Provider / Consumer 的 `contractId` 可能不同
3. Provider / Consumer 的 `transferId` 也可能不同
4. `assetId` 才是这条交换链上最稳的共享键

## 8. 常见问题

### 8.1 `CatalogRequest` 报 502

优先检查：

1. `counterPartyAddress` 是否写成了 `localhost`
2. 是否用了 `8183/api/protocol/2025-1`
3. `counterPartyId` 是否是 `tds-provider-participant`

### 8.2 谈判记录里出现 `405 HTTP method POST is not supported by this URL`

通常说明：

1. 你把 DSP 协议请求打到了管理口
2. 或者 `counterPartyAddress` 端口写成了 `8182`

正确端口是：

1. Provider protocol: `8183`
2. Consumer protocol callback: `8183`

### 8.3 传输完成了，但 Provider 审计接口查不到

先不要急着判断失败，优先看：

1. `GET /tds/exchange-events?assetId=...`
2. `GET /tds/business/transfers/{transferId}`
3. 页面 `交换追踪`

当前实现里，Provider 和 Consumer 的内部 `transferId` 并不保证一致。

## 9. 一套最常用的手工执行顺序

如果你只想最快跑通一次，按下面顺序执行即可：

1. 先执行第 3 节变量初始化
2. 执行 Step 0 到 Step 4
3. 执行 Step 5，拿到 `OFFER_ID`
4. 执行 Step 6，拿到 `NEGOTIATION_ID`
5. 执行 Step 7，拿到 `AGREEMENT_ID`
6. 执行 Step 8，拿到 `TRANSFER_ID`
7. 执行 Step 9
8. 执行 Step 10
9. 执行 Step 11
10. 执行 Step 12
11. 执行 Step 13
12. 最后打开 `http://localhost:8088/exchange-trace?assetId=${ASSET_ID}`
