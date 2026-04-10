# TDS Business SDK

面向业务系统的 Java SDK，统一通过 `http://<host>:8182/api/management` 对接数据空间，保持 `JSON in / JSON out`。

推荐业务系统只对接 5 组核心能力：
- `registerDid(payload)`：注册或更新 DID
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
  "serviceEndpoint": "http://biz-system:18080/api/dsp",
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
          "serviceEndpoint": "http://biz-system:18080/api/dsp",
          "active": true
        }
        """);
```

### 2. 发布资产、策略、合约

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

### 3. 查询资产

```java
var assets = client.listAssets(0, 50);
var asset = client.getAsset("asset-customer-risk-20260411");
```

返回值说明：
- `listAssets` 返回标准化后的数组
- `getAsset` 返回单个资产详情 JSON

### 4. 发起完整数据交换

入参 JSON：

```json
{
  "catalogRequest": {
    "counterPartyAddress": "http://provider-host:8282/api/protocol/2025-1",
    "counterPartyId": "tds-provider-participant"
  },
  "negotiationRequest": {
    "counterPartyAddress": "http://provider-host:8282/api/protocol/2025-1",
    "providerId": "tds-provider-participant",
    "offerId": "policy-customer-risk-20260411",
    "assetId": "asset-customer-risk-20260411",
    "callbackUrl": "http://consumer-host:8282/api/protocol/2025-1"
  },
  "transferRequest": {
    "assetId": "asset-customer-risk-20260411",
    "connectorAddress": "http://provider-host:8282/api/protocol/2025-1",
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
- `catalogRequest` 可选，不传时表示目录已提前拿到
- `negotiationRequest` 必填，支持完整 `ContractRequest` 或上面的简化字段
- `transferRequest` 必填，支持完整 `TransferRequest` 或简化字段
- 如果 `transferRequest.contractId` 没填，SDK 会自动用谈判结果里的 `contractAgreementId`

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
            "counterPartyAddress": "http://provider-host:8282/api/protocol/2025-1",
            "counterPartyId": "tds-provider-participant"
          },
          "negotiationRequest": {
            "counterPartyAddress": "http://provider-host:8282/api/protocol/2025-1",
            "providerId": "tds-provider-participant",
            "offerId": "policy-customer-risk-20260411",
            "assetId": "asset-customer-risk-20260411",
            "callbackUrl": "http://consumer-host:8282/api/protocol/2025-1"
          },
          "transferRequest": {
            "assetId": "asset-customer-risk-20260411",
            "connectorAddress": "http://provider-host:8282/api/protocol/2025-1",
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

### 5. 查看交换状态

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
2. `publishDataOffering`
3. `listAssets`
4. `startDataExchange`
5. `getExchangeStatus`

## 原子接口

如果业务方希望拆成多步控制，SDK 也保留了这些原子接口：
- `getStatus()`
- `getPersistence()`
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
