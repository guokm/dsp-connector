# TDS Business SDK

面向业务系统的 Java SDK，统一通过 `http://<host>:8182/api/management` 对接数据空间，保持 `JSON in / JSON out`。

推荐业务系统只对接 5 组核心能力，节点发现作为通用配套能力：
- `registerDid(payload)`：注册或更新 DID
- `discoverNode(did)` / `listNodes(queryParams)` / `syncNodes(payload)`：发现、查看并同步其他 Connector 节点
- `publishDataOffering(payload)`：一次性发布资产、策略、合约
- `listAssets(offset, limit)` / `getAsset(assetId)`：查询资产
- `startDataExchange(payload)`：从目录、谈判到发起传输
- `getExchangeStatus(payload)`：统一查看谈判、传输、审计、链上状态

SDK 仍保留原子接口，适合联调或高级场景按步骤拆开控制。

## 构建

```bash
mvn -q -DskipTests package -f tds-business-sdk/pom.xml
```

## 快速开始

```java
import org.tds.sdk.TdsSpaceClient;

var client = TdsSpaceClient.builder()
        .managementBaseUrl("http://localhost:8182/api/management")
        .apiKey("password")
        .build();
```

## 核心接口

### 1. DID 注册

入参 JSON：

```json
{
  "did": "did:tds:biz-system-001",
  "publicKeyBase64": "BASE64_PUBLIC_KEY",
  "serviceEndpoint": "http://biz-system:18080/api/protocol/2025-1",
  "controller": "did:tds:biz-system-001",
  "active": true
}
```

返回 JSON 关键字段：
- `ready`：DID 服务是否可用
- `document.did`
- `document.serviceEndpoint`
- `document.active`

示例：

```java
var didResult = client.registerDid("""
        {
          "did": "did:tds:biz-system-001",
          "publicKeyBase64": "BASE64_PUBLIC_KEY",
          "serviceEndpoint": "http://biz-system:18080/api/protocol/2025-1",
          "active": true
        }
        """);
```

### 2. 节点发现

适用场景：
- 只知道对方 DID，不想在业务系统里维护 DSP 地址表
- 想把已发现节点沉淀到 Connector 本地缓存，给运营和前端节点目录共用
- 新节点刚加入时，希望直接从链上同步一批已注册节点

按 DID 发现单个节点：

```java
var node = client.discoverNode("did:tds:provider-node-001");
var protocolAddress = client.resolveNodeAddressByDid("did:tds:provider-node-001");
```

返回 JSON 关键字段：
- `did`
- `serviceEndpoint`
- `protocolAddress`
- `controller`
- `active`
- `local`
- `source`
- `cachedAt`

批量查看本地节点目录：

```java
var nodes = client.listNodes(Map.of(
        "keyword", "provider",
        "includeInactive", false,
        "limit", 50
));
```

从链上分页同步节点目录：

```java
var syncResult = client.syncNodes(Map.of(
        "offset", 0,
        "limit", 200,
        "includeInactive", false
));
```

说明：
- `listNodes` 读的是本地目录缓存
- `syncNodes` 会从链上拉取一页 DID 并回写本地目录缓存
- 如果返回“当前 DIDRegistry 不支持枚举”，说明链上还是旧合约，需要先部署新版 `DIDRegistry`

### 3. 发布资产、策略、合约

入参 JSON：

```json
{
  "asset": {
    "@context": { "edc": "https://w3id.org/edc/v0.0.1/ns/" },
    "@id": "asset-customer-risk-20260411",
    "properties": {
      "name": "客户风险名单",
      "description": "供联合风控调用",
      "contenttype": "text/csv"
    },
    "dataAddress": {
      "type": "GroupWarehouse",
      "queryTemplateId": "customer-risk-list",
      "queryParams": "{\"bizDate\":\"2026-04-11\"}",
      "nodeDid": "did:tds:warehouse-node"
    }
  },
  "policyDefinition": {
    "@context": {
      "edc": "https://w3id.org/edc/v0.0.1/ns/",
      "odrl": "http://www.w3.org/ns/odrl/2/"
    },
    "@id": "policy-customer-risk-20260411",
    "policy": {
      "@type": "odrl:Set",
      "odrl:permission": [
        {
          "odrl:action": { "odrl:type": "use" }
        }
      ]
    }
  },
  "contractDefinition": {
    "@context": { "edc": "https://w3id.org/edc/v0.0.1/ns/" },
    "@id": "contractdef-customer-risk-20260411",
    "accessPolicyId": "policy-customer-risk-20260411",
    "contractPolicyId": "policy-customer-risk-20260411",
    "assetsSelector": [
      {
        "operandLeft": "https://w3id.org/edc/v0.0.1/ns/id",
        "operator": "=",
        "operandRight": "asset-customer-risk-20260411"
      }
    ]
  }
}
```

返回 JSON 关键字段：
- `assetId`
- `policyId`
- `contractDefinitionIds`
- `asset`
- `policyDefinition`
- `contractDefinitions`

示例：

```java
var offeringResult = client.publishDataOffering("""
        {
          "asset": {
            "@context": { "edc": "https://w3id.org/edc/v0.0.1/ns/" },
            "@id": "asset-customer-risk-20260411",
            "properties": {
              "name": "客户风险名单",
              "description": "供联合风控调用",
              "contenttype": "text/csv"
            },
            "dataAddress": {
              "type": "GroupWarehouse",
              "queryTemplateId": "customer-risk-list",
              "queryParams": "{\"bizDate\":\"2026-04-11\"}",
              "nodeDid": "did:tds:warehouse-node"
            }
          },
          "policyDefinition": {
            "@context": {
              "edc": "https://w3id.org/edc/v0.0.1/ns/",
              "odrl": "http://www.w3.org/ns/odrl/2/"
            },
            "@id": "policy-customer-risk-20260411",
            "policy": {
              "@type": "odrl:Set",
              "odrl:permission": [
                {
                  "odrl:action": { "odrl:type": "use" }
                }
              ]
            }
          },
          "contractDefinition": {
            "@context": { "edc": "https://w3id.org/edc/v0.0.1/ns/" },
            "@id": "contractdef-customer-risk-20260411",
            "accessPolicyId": "policy-customer-risk-20260411",
            "contractPolicyId": "policy-customer-risk-20260411",
            "assetsSelector": [
              {
                "operandLeft": "https://w3id.org/edc/v0.0.1/ns/id",
                "operator": "=",
                "operandRight": "asset-customer-risk-20260411"
              }
            ]
          }
        }
        """);
```

### 4. 查询资产

```java
var assets = client.listAssets(0, 50);
var asset = client.getAsset("asset-customer-risk-20260411");
```

返回值说明：
- `listAssets` 返回标准化后的数组
- `getAsset` 返回单个资产详情 JSON

### 5. 发起完整数据交换

入参 JSON：

```json
{
  "catalogRequest": {
    "counterPartyDid": "did:tds:provider-node-001"
  },
  "negotiationRequest": {
    "providerDid": "did:tds:provider-node-001",
    "offerId": "policy-customer-risk-20260411",
    "assetId": "asset-customer-risk-20260411",
    "callbackUrl": "http://consumer-host:8283/api/protocol/2025-1"
  },
  "transferRequest": {
    "assetId": "asset-customer-risk-20260411",
    "connectorDid": "did:tds:provider-node-001",
    "destinationUrl": "http://consumer-host:9999/receive",
    "requesterUserId": "consumer-user-001",
    "requesterOrgId": "consumer-org-001",
    "approvalTicket": "APPROVAL-20260411-001",
    "usagePurpose": "联合风控"
  },
  "businessTransfer": {
    "connectorId": "connector-shanghai-provider",
    "connectorName": "上海提供方节点",
    "publisherUserId": "provider-user-001",
    "publisherOrgId": "provider-org-001",
    "ownerDeptId": "risk-center",
    "requesterUserId": "consumer-user-001",
    "requesterOrgId": "consumer-org-001",
    "approvalTicket": "APPROVAL-20260411-001",
    "usagePurpose": "联合风控",
    "providerNodeDid": "did:tds:warehouse-node"
  },
  "waitForNegotiation": true,
  "waitForNegotiationSeconds": 60,
  "pollIntervalMillis": 1000
}
```

说明：
- `catalogRequest` 可选，不传时表示目录已提前拿到；如果只知道对方 DID，可直接传 `counterPartyDid`
- `negotiationRequest` 必填，支持完整 `ContractRequest` 或上面的简化字段；如果不传 `counterPartyAddress`，可传 `providerDid/counterPartyDid`
- `transferRequest` 必填，支持完整 `TransferRequest` 或简化字段；如果不传 `connectorAddress`，可传 `connectorDid/providerDid`
- `callbackUrl` 要填写 Provider 服务端真正可回调到的 Consumer 协议地址；双节点 Docker 演示默认是 `http://tds-edc-consumer:8183/api/protocol/2025-1`，生产建议替换成正式域名
- 如果 `transferRequest.contractId` 没填，SDK 会自动用谈判结果里的 `contractAgreementId`
- 如果没有显式传 `providerId/counterPartyId`，SDK 会优先使用 DID 作为参与方标识；如果你的 EDC 使用的是自定义 participant id，请显式传入

返回 JSON 关键字段：
- `catalog`
- `negotiation.submitted`
- `negotiation.final`
- `negotiationId`
- `contractAgreementId`
- `transfer`
- `transferId`
- `businessTransfer`

示例：

```java
var exchangeResult = client.startDataExchange("""
        {
          "catalogRequest": {
            "counterPartyDid": "did:tds:provider-node-001"
          },
          "negotiationRequest": {
            "providerDid": "did:tds:provider-node-001",
            "offerId": "policy-customer-risk-20260411",
            "assetId": "asset-customer-risk-20260411",
            "callbackUrl": "http://consumer-host:8283/api/protocol/2025-1"
          },
          "transferRequest": {
            "assetId": "asset-customer-risk-20260411",
            "connectorDid": "did:tds:provider-node-001",
            "destinationUrl": "http://consumer-host:9999/receive",
            "requesterUserId": "consumer-user-001",
            "requesterOrgId": "consumer-org-001",
            "approvalTicket": "APPROVAL-20260411-001",
            "usagePurpose": "联合风控"
          },
          "waitForNegotiation": true,
          "waitForNegotiationSeconds": 60,
          "pollIntervalMillis": 1000
        }
        """);
```

### 6. 查看交换状态

入参 JSON：

```json
{
  "negotiationId": "negotiation-id",
  "transferId": "transfer-id",
  "contractId": "contract-agreement-id"
}
```

三者至少传一项。最常用的是传 `transferId`，如果能同时传 `contractId`，状态会更完整。

返回 JSON 关键字段：
- `negotiation`
- `transfer`
- `transferAudit`
- `businessTransfer`
- `contract`
- `statusSummary.negotiationState`
- `statusSummary.transferState`
- `statusSummary.auditStatus`
- `statusSummary.onChainStatus`
- `statusSummary.settlementStatus`
- `statusSummary.completed`

示例：

```java
var status = client.getExchangeStatus("""
        {
          "transferId": "tp-123",
          "contractId": "agreement-123"
        }
        """);
```

## 推荐业务对接顺序

1. `registerDid`
2. `syncNodes` 先把链上节点目录同步到本地，或按需调用 `discoverNode`
3. `publishDataOffering`
4. `listAssets`
5. `startDataExchange`
6. `getExchangeStatus`

## 原子接口

如果业务方希望拆成多步控制，SDK 也保留了这些原子接口：
- `getStatus()`
- `getPersistence()`
- `listNodes(queryParams)`
- `discoverNode(did)`
- `syncNodes(payload)`
- `resolveNodeAddressByDid(did)`
- `upsertWallet(payload)`
- `listWallets(queryParams)`
- `rechargeDid(payload)`
- `listWalletRecharges(queryParams)`
- `triggerWalletSettlement(payload)`
- `recordBusinessTransfer(payload)`
- `createAsset(payload)`
- `createPolicyDefinition(payload)`
- `createContractDefinition(payload)`
- `requestCatalog(payload)`
- `listNegotiations(offset, limit)`
- `getNegotiation(negotiationId)`
- `startNegotiation(payload)`
- `listTransfers(offset, limit)`
- `getTransfer(transferId)`
- `startTransfer(payload)`
- `getContract(contractId)`
- `getTransferAudit(transferId)`
- `getBusinessTransfer(transferId)`
