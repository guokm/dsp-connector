# TDS 业务系统 SDK 模块档案 (TDS-BUSINESS-SDK AGENT)

> 更新时间：2026-04-22
> 本文件是 `tds-business-sdk` 的长期上下文和接入说明。凡是新增、删除或修改 SDK 方法、请求对象、响应对象、后端 `/tds/*` 或关键 `/v3/*` 接口，都必须同步更新本文件、`README.md`、`docs/current/tds-business-sdk接口对象与测试示例.md` 和对应示例测试。

## 1. 模块定位

`tds-business-sdk` 是外部业务系统接入 TDS 可信数据空间的 Java SDK。

它统一通过 Connector Management API：

`http://<host>:8182/api/management`

访问底座能力，屏蔽 EDC 原生接口、DSP 协议细节、DID 发现、钱包分账、身份凭证、业务补录和交换状态聚合的复杂度。

## 1.1 技术栈

1. Java 21
2. Maven 独立工程
3. Java 11+ 标准 `HttpClient`
4. Jackson 2.17
5. JUnit Jupiter 示例测试
6. Java record 强类型请求/响应对象

## 1.2 当前功能

1. 提供 JSON 原子客户端 `TdsSpaceClient`。
2. 提供正式业务优先使用的强类型客户端 `TdsTypedSpaceClient`。
3. 封装 Connector `/tds/*` 治理、DID、节点、身份、钱包、Token、数仓模板接口。
4. 封装关键 EDC `/v3/*` 资产、策略、合同定义、目录、谈判和传输接口。
5. 提供 `publishDataOffering`、`startDataExchange`、`getExchangeStatus` 等高阶业务编排方法。
6. 提供可执行示例测试，作为外部业务系统接入样例和回归验证入口。

## 2. 客户端选择

SDK 当前有两条客户端线：

1. `TdsTypedSpaceClient`
   强类型客户端。正式业务系统优先使用这一条。请求和响应都是 Java record / concrete object，便于形成稳定契约。
2. `TdsSpaceClient`
   JSON 原子客户端。适合联调、排障、脚本化调用、临时访问未强类型化的新接口。输入支持 `String JSON`、`Map`、`JsonNode`，输出统一为 `JsonNode` 或 `ArrayNode`。

使用原则：

1. 生产业务代码优先用 `TdsTypedSpaceClient`。
2. 排障或还没有 typed object 的临时接口才用 `TdsSpaceClient`。
3. 不建议业务系统依赖 typed response 里的 `raw` 字段；`raw` 只用于排障和兼容观察。
4. 新增对外能力时，必须先补 typed client，再保留 raw client 原子方法。

## 3. 构建与依赖

本模块是独立 Maven 工程。

构建：

```bash
mvn -q -DskipTests package -f packages/tds-business-sdk/pom.xml
```

安装到本机 Maven 仓库，供其他模块引用：

```bash
mvn -q -DskipTests install -f packages/tds-business-sdk/pom.xml
```

运行示例测试：

```bash
mvn test -f packages/tds-business-sdk/pom.xml
```

业务系统依赖示例：

```xml
<dependency>
    <groupId>org.tds</groupId>
    <artifactId>tds-business-sdk</artifactId>
    <version>1.0.0-SNAPSHOT</version>
</dependency>
```

## 4. 快速开始

强类型客户端：

```java
import org.tds.sdk.TdsTypedSpaceClient;

import java.time.Duration;

var client = TdsTypedSpaceClient.builder()
        .managementBaseUrl("http://localhost:8182/api/management")
        .apiKey("password")
        .timeout(Duration.ofSeconds(15))
        .build();

var status = client.getStatus();
```

JSON 原子客户端：

```java
import org.tds.sdk.TdsSpaceClient;

var rawClient = TdsSpaceClient.builder()
        .managementBaseUrl("http://localhost:8182/api/management")
        .apiKey("password")
        .build();

var statusJson = rawClient.getStatus();
```

Builder 参数：

1. `managementBaseUrl`
   Connector management 入口，通常是 `http://localhost:8182/api/management`。
2. `apiKey`
   Management API 的 `x-api-key`，默认本地演示为 `password`。
3. `timeout`
   HTTP 超时时间。未传时使用 SDK 默认值。

## 5. 推荐接入流程

业务系统正式接入时，推荐按以下顺序使用：

1. `getStatus`
   确认 Connector、DID、钱包、身份、Token 和链路 readiness。
2. `getPersistence`
   明确当前环境的数据落点，判断是链上模式还是本地底账模式。
3. `registerDid`
   注册或更新本业务系统 / Connector / 机构的 DID。
4. `upsertIdentityProfile`
   维护身份主档，把 `industry`、`memberLevel`、组织等字段放入身份模块。
5. `issueIdentityCredential`
   为身份签发 VC，供后续严格身份校验、DCP/VC 或企业可信治理使用。
6. `upsertWallet`
   为资产发布用户或机构维护钱包主档和 Connector 绑定。
7. `publishDataOffering`
   Provider 一次性发布资产、策略、合同定义。
8. `discoverNode` 或 `syncNodes`
   Consumer 发现 Provider DID，避免业务系统硬编码 DSP 地址。
9. `requestCatalog`
   拉取对端目录。
10. `startDataExchange`
    一次性发起谈判、等待谈判完成、发起传输和可选业务补录。
11. `getExchangeStatus`
    聚合查看谈判、传输、审计、链上合同和业务分账状态。

最短五步接入链路：

1. `registerDid`
2. `publishDataOffering`
3. `listAssets` 或 `requestCatalog`
4. `startDataExchange`
5. `getExchangeStatus`

## 6. 强类型接口总览

### 6.1 治理、状态和持久化

| Typed 方法 | 底层路径 | 作用 |
| --- | --- | --- |
| `getStatus()` | `GET /tds/status` | 查询 Connector、链、DID、审计、钱包、身份、Token readiness |
| `getIdentityIssuerStatus()` | `GET /tds/identity/status` | 查询独立身份颁发服务、issuer DID、VC 类型、链锚定状态 |
| `getPersistence()` | `GET /tds/persistence` | 查询控制面、审计、钱包、身份、链上合约的数据落点 |

关键响应对象：

1. `StatusResponse`
2. `IdentityIssuerStatusResponse`
3. `PersistenceResponse`

### 6.2 DID 与节点发现

| Typed 方法 | 底层路径 | 作用 |
| --- | --- | --- |
| `registerDid(DidRegistrationRequest)` | `POST /tds/dids` | 注册或更新 DID 文档，可同步身份主档和首张凭证 |
| `resolveDid(String did)` | `GET /tds/dids/{did}` | 解析 DID 文档 |
| `listNodes(NodeListRequest)` | `GET /tds/nodes` | 查询本地节点目录缓存 |
| `discoverNode(NodeDiscoveryRequest)` | `POST /tds/nodes/discover` | 按 DID 主动发现一个节点并写入缓存 |
| `discoverNode(String did)` | `POST /tds/nodes/discover` | DID 快捷发现方法 |
| `syncNodes(NodeSyncRequest)` | `POST /tds/nodes/sync` | 从链上分页同步节点目录到本地缓存 |
| `resolveNodeAddressByDid(String did)` | `POST /tds/nodes/discover` | 解析 DID 对应的 DSP 协议地址 |

常用对象：

1. `DidRegistrationRequest`
   关键字段：`did`、`participantId`、`displayName`、`organizationId`、`organizationName`、`identityType`、`publicKeyBase64`、`serviceEndpoint`、`identityFields`、`issueCredential`、`active`。
2. `NodeListRequest`
   关键字段：`keyword`、`includeInactive`、`limit`、`includeLocal`。
3. `NodeSyncRequest`
   关键字段：`offset`、`limit`、`includeInactive`。

使用示例：

```java
var did = client.registerDid(new TdsTypedSpaceClient.DidRegistrationRequest(
        "did:tds:biz-system-001",
        "tds-biz-participant",
        "Business Connector",
        "org-biz",
        "Business Org",
        "CONNECTOR",
        "BASE64_PUBLIC_KEY",
        "http://biz-system:18080/api/protocol/2025-1",
        "did:tds:biz-system-001",
        null,
        java.util.Map.of("industry", "finance", "memberLevel", "gold"),
        true,
        null,
        null,
        true));

var provider = client.discoverNode("did:tds:provider-node");
var protocolAddress = provider.protocolAddress();
```

### 6.3 身份主档与 VC 凭证

| Typed 方法 | 底层路径 | 作用 |
| --- | --- | --- |
| `upsertIdentityProfile(IdentityProfileRequest)` | `POST /tds/identity/profiles` | 创建或更新身份主档 |
| `listIdentityProfiles(IdentityProfileListRequest)` | `GET /tds/identity/profiles` | 查询身份主档分页列表 |
| `getIdentityProfile(String identityId)` | `GET /tds/identity/profiles/{identityId}` | 查询单个身份主档 |
| `getIdentityProfileByDid(String did)` | `GET /tds/identity/profiles/by-did/{did}` | 按 DID 查询身份主档 |
| `getIdentityProfileByParticipantId(String participantId)` | `GET /tds/identity/profiles/by-participant/{participantId}` | 按 participantId 查询身份主档 |
| `issueIdentityCredential(IdentityCredentialIssueRequest)` | `POST /tds/identity/credentials/issue` | 签发 VC 凭证 |
| `listIdentityCredentials(IdentityCredentialListRequest)` | `GET /tds/identity/credentials` | 查询凭证分页列表 |
| `getIdentityCredential(String credentialId)` | `GET /tds/identity/credentials/{credentialId}` | 查询单张凭证 |
| `getLatestActiveIdentityCredential(IdentityCredentialLookupRequest)` | `GET /tds/identity/credentials/latest-active` | 查询最新有效凭证 |
| `revokeIdentityCredential(String, IdentityCredentialRevokeRequest)` | `POST /tds/identity/credentials/{credentialId}/revoke` | 撤销凭证 |
| `issueStsToken(StsTokenIssueRequest)` | `POST /tds/identity/sts/issue` | 基于可用 VC 向 identity-service 签发 STS 访问令牌 |
| `introspectStsToken(StsTokenIntrospectRequest)` | `POST /tds/identity/sts/introspect` | 校验 STS token、audience、scope 并返回授权上下文 |
| `listStsGrants(StsAccessGrantListRequest)` | `GET /tds/identity/sts` | 查询 STS 授权分页列表 |
| `getStsGrant(String grantId)` | `GET /tds/identity/sts/{grantId}` | 查询单条 STS 授权 |
| `revokeStsToken(String, StsTokenRevokeRequest)` | `POST /tds/identity/sts/{grantId}/revoke` | 按授权编号撤销 STS |
| `revokeStsToken(StsTokenRevokeRequest)` | `POST /tds/identity/sts/revoke` | 按 grantId 或 token 撤销 STS |

常用对象：

1. `IdentityProfileRequest`
   关键字段：`identityId`、`participantId`、`did`、`displayName`、`organizationId`、`organizationName`、`identityType`、`serviceEndpoint`、`issuerDid`、`status`、`identityFields`。
2. `IdentityCredentialIssueRequest`
   关键字段：`credentialId`、`identityId`、`participantId`、`did`、`credentialType`、`vcFormat`、`issuerDid`、`expirationDate`、`additionalClaims`。
3. `IdentityCredentialRevokeRequest`
   关键字段：`reason`。
4. `StsTokenIssueRequest`
   关键字段：`credentialId`、`participantId`、`did`、`partnerOrgId`、`subjectOrgId`、`requesterUserId`、`requesterOrgId`、`audience`、`scope`、`ttlMinutes`、`businessRefType`、`businessRefId`、`metadata`。
5. `StsTokenIntrospectRequest`
   关键字段：`token`、`audience`、`scope`。
6. `StsTokenRevokeRequest`
   关键字段：`grantId`、`token`、`reason`。
7. `StsAccessGrantListRequest`
   关键字段：`partnerOrgId`、`credentialId`、`subjectDid`、`status`、`businessRefId`、`offset`、`limit`。

使用示例：

```java
var issuer = client.getIdentityIssuerStatus();

var profile = client.upsertIdentityProfile(new TdsTypedSpaceClient.IdentityProfileRequest(
        "identity-biz-001",
        "tds-biz-participant",
        "did:tds:biz-system-001",
        "Business Connector",
        "org-biz",
        "Business Org",
        "CONNECTOR",
        "http://biz-system:18080/api/protocol/2025-1",
        issuer.issuerDid(),
        "ACTIVE",
        java.util.Map.of("industry", "finance", "memberLevel", "gold")));

var credential = client.issueIdentityCredential(new TdsTypedSpaceClient.IdentityCredentialIssueRequest(
        "vc-biz-001",
        profile.identityId(),
        profile.participantId(),
        profile.did(),
        "TdsConnectorIdentityCredential",
        "JSON_LD_VC",
        issuer.issuerDid(),
        "2027-12-31T23:59:59Z",
        java.util.Map.of("riskGrade", "A")));

var sts = client.issueStsToken(new TdsTypedSpaceClient.StsTokenIssueRequest(
        null,
        credential.credentialId(),
        credential.participantId(),
        credential.did(),
        "partner-org-a",
        "partner-org-a",
        "user-a",
        "org-a",
        "tds-catalog-api",
        "catalog:read transfer:start",
        60,
        "DATA_APPLICATION",
        "app-001",
        java.util.Map.of("source", "enterprise-space-app")));

var introspection = client.introspectStsToken(new TdsTypedSpaceClient.StsTokenIntrospectRequest(
        "Bearer " + sts.accessToken(),
        "tds-catalog-api",
        "catalog:read"));
```

企业协同空间调用规则：

1. 企业协同空间通过 `TdsIdentityClient -> TdsTypedSpaceClient` 调用 STS，不直连 `identity-service`。
2. STS 权威记录在 `identity-service.tds_identity.sts_access_grant`；企业协同空间本地 `sts_access_grant` 只做页面、审计和业务关联镜像。
3. `accessToken` 只在签发响应中出现一次，SDK 不负责持久化明文 token；业务方需要立即交给调用方或短期安全缓存。

### 6.4 钱包、充值、分账、业务台账和 Token

| Typed 方法 | 底层路径 | 作用 |
| --- | --- | --- |
| `upsertWallet(WalletAccountRequest)` | `POST /tds/wallets` | 创建或更新钱包主档 |
| `listWallets(WalletListRequest)` | `GET /tds/wallets` | 查询钱包主档列表 |
| `getWallet(WalletLookupRequest)` | `GET /tds/wallets/{walletUserId}` | 查询指定用户钱包 |
| `rechargeDid(WalletRechargeRequest)` | `POST /tds/wallet-recharges` | 给钱包 DID 充值 |
| `listWalletRecharges(WalletRechargeListRequest)` | `GET /tds/wallet-recharges` | 查询钱包充值流水 |
| `getWalletRecharge(String rechargeId)` | `GET /tds/wallet-recharges/{rechargeId}` | 查询单笔充值 |
| `triggerWalletSettlement(WalletSettlementTriggerRequest)` | `POST /tds/wallet-settlements/trigger` | 手工或补偿触发钱包分账 |
| `listWalletSettlements(WalletSettlementListRequest)` | `GET /tds/wallet-settlements` | 查询钱包分账流水 |
| `getWalletSettlement(String settlementId)` | `GET /tds/wallet-settlements/{settlementId}` | 查询单笔分账 |
| `recordBusinessTransfer(BusinessTransferRequest)` | `POST /tds/business/transfers` | 回写业务传输上下文 |
| `getBusinessTransfer(String transferId)` | `GET /tds/business/transfers/{transferId}` | 查询单笔业务传输台账 |
| `listBusinessSettlements(BusinessSettlementListRequest)` | `GET /tds/business/settlements` | 查询业务分账台账 |
| `getTokens(TokenListRequest)` | `GET /tds/tokens` | 查询 Token 概览 |
| `getToken(String nodeAddress)` | `GET /tds/tokens/{nodeAddress}` | 查询指定节点 Token 余额与奖励 |

常用对象：

1. `WalletAccountRequest`
   关键字段：`walletUserId`、`walletDid`、`walletAddress`、`connectorDid`、`connectorId`、`connectorName`、`walletName`、`publisherOrgId`、`settlementRatioBps`、`enabled`。
2. `WalletAccountRecord`
   关键字段：`walletUserId`、`walletDid`、`walletAddress`、`connectorDid`、`connectorId`、`connectorName`、`walletName`、`publisherOrgId`、`settlementRatioBps`、`enabled`、`balance`、`status`、`createTime`、`updateTime`。`balance` 和 `status` 由 wallet-service / Connector 聚合返回，企业应用只能作为展示快照使用，不能作为企业侧最终主账本。
3. `WalletRechargeRequest`
   关键字段：`rechargeId`、`walletUserId`、`walletDid`、`walletAddress`、`connectorId`、`connectorDid`、`amount`、`operatorId`、`operatorName`、`reason`、`sourceType`。
4. `WalletSettlementTriggerRequest`
   关键字段：`transferId`、`contractId`、`assetId`、`rewardId`、`rewardAmount`、`rewardTxHash`、`rewardStatus`。
5. `BusinessTransferRequest`
   关键字段：`transferId`、`contractId`、`assetId`、`connectorId`、`connectorName`、`publisherUserId`、`publisherOrgId`、`ownerDeptId`、`requesterUserId`、`requesterOrgId`、`approvalTicket`、`usagePurpose`、`providerNodeDid`。

状态口径：

1. 链上成功常见为 `ANCHORED`。
2. 链关闭但业务成功落库时为 `LOCAL_RECORDED`。
3. 前端或业务系统不应把 `LOCAL_RECORDED` 当失败。

使用示例：

```java
var wallet = client.upsertWallet(new TdsTypedSpaceClient.WalletAccountRequest(
        "publisher-001",
        "did:wallet:publisher-001",
        "0xabc",
        "did:tds:provider-node",
        "connector-shanghai-provider",
        "Shanghai Provider Connector",
        "Alice",
        "org-provider",
        6000,
        true));

var recharge = client.rechargeDid(new TdsTypedSpaceClient.WalletRechargeRequest(
        "recharge-001",
        wallet.walletUserId(),
        wallet.walletDid(),
        wallet.walletAddress(),
        wallet.connectorId(),
        wallet.connectorDid(),
        10L,
        "ops-01",
        "运营员",
        "初始化余额",
        "MANUAL"));
```

### 6.5 资产、策略和合同定义

| Typed 方法 | 底层路径 | 作用 |
| --- | --- | --- |
| `listAssets()` | `POST /v3/assets/request` | 查询资产列表，默认 offset 0 limit 50 |
| `listAssets(PageQuery)` | `POST /v3/assets/request` | 分页查询资产 |
| `getAsset(String assetId)` | `GET /v3/assets/{assetId}` | 查询资产详情 |
| `createAsset(AssetUpsertRequest)` | `POST /v3/assets` | 创建资产 |
| `listPolicyDefinitions()` | `POST /v3/policydefinitions/request` | 查询策略定义列表 |
| `listPolicyDefinitions(PageQuery)` | `POST /v3/policydefinitions/request` | 分页查询策略定义 |
| `createPolicyDefinition(PolicyDefinitionRequest)` | `POST /v3/policydefinitions` | 创建策略定义 |
| `getPolicyTemplate(PolicyTemplateQuery)` | `GET /tds/templates/policy` | 获取策略模板 |
| `listContractDefinitions()` | `POST /v3/contractdefinitions/request` | 查询合同定义列表 |
| `listContractDefinitions(PageQuery)` | `POST /v3/contractdefinitions/request` | 分页查询合同定义 |
| `createContractDefinition(ContractDefinitionRequest)` | `POST /v3/contractdefinitions` | 创建合同定义 |
| `getContractDefinitionTemplate(ContractDefinitionTemplateQuery)` | `GET /tds/templates/contract-definition` | 获取合同定义模板 |
| `publishDataOffering(PublishDataOfferingRequest)` | `POST /v3/assets` + `POST /v3/policydefinitions` + `POST /v3/contractdefinitions` | 一次性发布资产、策略和合同定义 |

常用对象：

1. `AssetUpsertRequest`
   包含 `id`、`AssetProperties`、`AssetDataAddress`、`AssetPrivateProperties`、`JsonLdContext`。
2. `AssetProperties`
   关键字段：`name`、`description`、`contentType`、`version`、`connectorId`、`connectorName`、`publisherUserId`、`publisherOrgId`、`ownerDeptId`、`language`。
3. `AssetDataAddress`
   关键字段：`type`、`endpoint`、`baseUrl`、`queryTemplateId`、`queryParams`、`nodeDid`、`transferType`、`fileName`、`mediaType`。
4. `PolicyDefinitionRequest`
   包含策略 ID、`Policy` 和 JSON-LD context。
5. `ContractDefinitionRequest`
   包含合同定义 ID、accessPolicyId、contractPolicyId、assetsSelector 和 JSON-LD context。

发布示例：

```java
var asset = new TdsTypedSpaceClient.AssetUpsertRequest(
        "asset-customer-risk-20260420",
        new TdsTypedSpaceClient.AssetProperties(
                "客户风险名单",
                "供联合风控调用",
                "text/csv",
                "v1",
                "connector-shanghai-provider",
                "Shanghai Provider Connector",
                "publisher-001",
                "org-provider",
                "dept-risk",
                "zh-CN"),
        new TdsTypedSpaceClient.AssetDataAddress(
                "GroupWarehouse",
                null,
                null,
                "mockCustomerRisk",
                "2026-04-20|ALL",
                "did:tds:warehouse-node",
                "OUT",
                "risk.csv",
                "text/csv"),
        null);

var policy = client.getPolicyTemplate(new TdsTypedSpaceClient.PolicyTemplateQuery(
        "policy-risk-20260420",
        "risk-audit",
        "CN",
        "did:tds:consumer-node",
        "industry",
        "finance",
        "2026-04-20",
        "2026-12-31"));

var contractTemplates = client.getContractDefinitionTemplate(new TdsTypedSpaceClient.ContractDefinitionTemplateQuery(
        "contractdef-risk-20260420",
        policy.id(),
        policy.id(),
        asset.id()));

var published = client.publishDataOffering(new TdsTypedSpaceClient.PublishDataOfferingRequest(
        asset,
        new TdsTypedSpaceClient.PolicyDefinitionRequest(policy.id(), policy.policy(), policy.context()),
        contractTemplates.items().stream()
                .map(item -> new TdsTypedSpaceClient.ContractDefinitionRequest(
                        item.id(),
                        item.accessPolicyId(),
                        item.contractPolicyId(),
                        item.assetsSelector(),
                        item.context()))
                .toList()));
```

### 6.6 目录、谈判、传输和完整交换

| Typed 方法 | 底层路径 | 作用 |
| --- | --- | --- |
| `requestCatalog(CatalogRequest)` | `POST /v3/catalog/request` | 拉取 Provider 目录 |
| `listNegotiations()` | `POST /v3/contractnegotiations/request` | 查询谈判列表 |
| `listNegotiations(PageQuery)` | `POST /v3/contractnegotiations/request` | 分页查询谈判列表 |
| `getNegotiation(String negotiationId)` | `GET /v3/contractnegotiations/{negotiationId}` | 查询谈判详情 |
| `startNegotiation(NegotiationRequest)` | `POST /v3/contractnegotiations` | 发起合同谈判 |
| `listTransfers()` | `POST /v3/transferprocesses/request` | 查询传输列表 |
| `listTransfers(PageQuery)` | `POST /v3/transferprocesses/request` | 分页查询传输列表 |
| `getTransfer(String transferId)` | `GET /v3/transferprocesses/{transferId}` | 查询传输详情 |
| `startTransfer(TransferRequest)` | `POST /v3/transferprocesses` | 发起数据传输 |
| `getContract(String contractId)` | `GET /tds/contracts/{contractId}` | 查询链上合同和本地审计聚合状态 |
| `getTransferAudit(String transferId)` | `GET /tds/transfers/{transferId}` | 查询本地传输审计 |
| `startDataExchange(DataExchangeStartRequest)` | 多接口编排 | 一次性目录、谈判、等待谈判、传输、业务补录 |
| `getExchangeStatus(ExchangeStatusRequest)` | 多接口聚合 | 查询谈判、传输、审计、业务台账、链上合同和状态摘要 |

常用对象：

1. `CatalogRequest`
   关键字段：`counterPartyAddress`、`counterPartyId`、`counterPartyDid`、`providerDid`、`connectorDid`、`protocol`、`querySpec`。
2. `NegotiationRequest`
   支持直接传 `counterPartyAddress`，也支持只传 `counterPartyDid / providerDid` 让 SDK 解析地址。
3. `TransferRequest`
   支持直接传 `connectorAddress`，也支持只传 `connectorDid / providerDid / counterPartyDid` 让 SDK 解析地址。
4. `DataExchangeStartRequest`
   包含 `catalogRequest`、`negotiationRequest`、`transferRequest`、`businessTransfer`、`waitForNegotiation`、`waitForNegotiationSeconds`、`pollIntervalMillis`。
5. `ExchangeStatusRequest`
   `negotiationId`、`transferId`、`contractId` 至少传一项。

完整交换示例：

```java
var exchange = client.startDataExchange(new TdsTypedSpaceClient.DataExchangeStartRequest(
        new TdsTypedSpaceClient.CatalogRequest(
                null,
                null,
                "did:tds:provider-node",
                null,
                null,
                "dataspace-protocol-http:2025-1",
                new TdsTypedSpaceClient.QuerySpec("QuerySpec", 0, 20, null)),
        new TdsTypedSpaceClient.NegotiationRequest(
                null,
                "did:tds:provider-node",
                null,
                null,
                "dataspace-protocol-http:2025-1",
                "offer-001",
                "asset-customer-risk-20260420",
                null,
                java.util.List.of(new TdsTypedSpaceClient.NegotiationPermission("use", "asset-customer-risk-20260420", null)),
                null,
                null,
                "http://tds-edc-consumer:8183/api/protocol/2025-1",
                null),
        new TdsTypedSpaceClient.TransferRequest(
                "asset-customer-risk-20260420",
                null,
                null,
                "did:tds:provider-node",
                null,
                null,
                "dataspace-protocol-http:2025-1",
                "HttpData-PUSH",
                "http://localhost:9999/receive",
                null,
                null,
                "requester-001",
                "org-consumer",
                "approval-ticket-001",
                "risk-audit"),
        new TdsTypedSpaceClient.BusinessTransferRequest(
                null,
                null,
                "asset-customer-risk-20260420",
                "connector-shanghai-provider",
                "Shanghai Provider Connector",
                "publisher-001",
                "org-provider",
                "dept-risk",
                "requester-001",
                "org-consumer",
                "approval-ticket-001",
                "risk-audit",
                "did:tds:provider-node"),
        true,
        60L,
        1000L));

var status = client.getExchangeStatus(new TdsTypedSpaceClient.ExchangeStatusRequest(
        exchange.negotiationId(),
        exchange.transferId(),
        exchange.contractAgreementId()));
```

### 6.7 数仓模板治理

| Typed 方法 | 底层路径 | 作用 |
| --- | --- | --- |
| `listWarehouseTemplates(WarehouseTemplateListRequest)` | `GET /tds/warehouse-templates` | 查询数仓模板列表 |
| `getWarehouseTemplate(String templateId)` | `GET /tds/warehouse-templates/{templateId}` | 查询模板详情 |
| `upsertWarehouseTemplate(WarehouseTemplateRequest)` | `POST /tds/warehouse-templates` | 创建或更新模板 |
| `bootstrapWarehouseTemplates()` | `POST /tds/warehouse-templates/bootstrap` | 把默认 properties 模板导入数据库 |
| `deleteWarehouseTemplate(String templateId)` | `DELETE /tds/warehouse-templates/{templateId}` | 删除模板 |

常用对象：

1. `WarehouseTemplateListRequest`
   关键字段：`keyword`、`includeDisabled`、`limit`。
2. `WarehouseTemplateRequest`
   关键字段：`templateId`、`name`、`description`、`mode`、`endpoint`、`sqlText`、`tableName`、`httpMethod`、`bodyTemplate`、`headers`、`fileName`、`mediaType`、`timeoutSeconds`、`fetchSize`、`nodeDid`、`transferType`、`parameterExample`、`parameterDescription`、`enabled`。

模板维护示例：

```java
var template = client.upsertWarehouseTemplate(new TdsTypedSpaceClient.WarehouseTemplateRequest(
        "mockCustomerRisk",
        "客户风险查询",
        "风险明细模板",
        "HTTP",
        "http://mock-warehouse:8090/query/customer_risk?bizDate=${0}&region=${1}",
        null,
        null,
        "GET",
        null,
        null,
        "risk.csv",
        "text/csv",
        15,
        null,
        "did:tds:warehouse-node",
        "OUT",
        "2026-04-20|ALL",
        "bizDate|region",
        true));
```

## 7. JSON 原子客户端接口

`TdsSpaceClient` 暴露两类能力：

1. 通用 HTTP JSON 能力：
   - `getJson(String path)`
   - `getJson(String path, Map<String, ?> queryParams)`
   - `postJson(String path, Object payload)`
   - `postJson(String path, String jsonPayload)`
   - `deleteJson(String path)`
   - `getRawJson(...)`
   - `postRawJson(...)`
2. 与 typed client 对应的原子业务方法：
   - 状态：`getStatus`、`getIdentityIssuerStatus`、`getPersistence`
   - DID/节点：`registerDid`、`resolveDid`、`listNodes`、`discoverNode`、`syncNodes`、`resolveNodeAddressByDid`
   - 身份：`upsertIdentityProfile`、`listIdentityProfiles`、`getIdentityProfile`、`getIdentityProfileByDid`、`getIdentityProfileByParticipantId`、`issueIdentityCredential`、`listIdentityCredentials`、`getIdentityCredential`、`getLatestActiveIdentityCredential`、`revokeIdentityCredential`
   - 钱包：`upsertWallet`、`listWallets`、`getWallet`、`rechargeDid`、`listWalletRecharges`、`getWalletRecharge`、`triggerWalletSettlement`、`listWalletSettlements`、`getWalletSettlement`
   - 业务台账和 Token：`recordBusinessTransfer`、`getBusinessTransfer`、`listBusinessSettlements`、`getTokens`、`getToken`
   - 资源：`listAssets`、`getAsset`、`createAsset`、`listPolicyDefinitions`、`createPolicyDefinition`、`getPolicyTemplate`、`listContractDefinitions`、`createContractDefinition`、`getContractDefinitionTemplate`、`publishDataOffering`
   - 交换：`requestCatalog`、`listNegotiations`、`getNegotiation`、`startNegotiation`、`initiateNegotiation`、`listTransfers`、`getTransfer`、`startTransfer`、`initiateTransfer`、`getContract`、`getTransferAudit`、`startDataExchange`、`getExchangeStatus`
   - 数仓模板：`listWarehouseTemplates`、`getWarehouseTemplate`、`upsertWarehouseTemplate`、`bootstrapWarehouseTemplates`、`deleteWarehouseTemplate`

JSON 原子客户端使用示例：

```java
var result = rawClient.registerDid("""
        {
          "did": "did:tds:biz-system-001",
          "participantId": "tds-biz-participant",
          "publicKeyBase64": "BASE64_PUBLIC_KEY",
          "serviceEndpoint": "http://biz-system:18080/api/protocol/2025-1",
          "active": true
        }
        """);

var did = result.path("document").path("did").asText();
```

## 8. 异常与排障

SDK 统一使用 `TdsSdkException` 表达调用异常。

异常信息来源：

1. 请求构造错误，例如必填参数为空。
2. HTTP 非 2xx 响应。
3. JSON 序列化或反序列化失败。
4. 高阶流程等待谈判超时。

排障建议：

1. 先调用 `getStatus()` 看 `ready` 字段。
2. 再调用 `getPersistence()` 确认当前是否开链、关链或本地底账模式。
3. DID 地址解析失败时，先调用 `discoverNode(did)`，必要时再调用 `syncNodes(...)`。
4. 交换没有完成时，分别查 `getNegotiation`、`getTransfer`、`getTransferAudit`、`getBusinessTransfer`、`getContract`。
5. typed response 看不出后端细节时，再查看对应 response 的 `raw`。
6. 链关闭时看到 `LOCAL_RECORDED` 是正常本地底账成功状态，不是异常。

## 9. 示例测试索引

示例测试是 SDK 的接入样例，也是回归测试：

1. `GovernanceTypedClientExamplesTest`
   覆盖状态、持久化、DID、节点发现、节点同步。
2. `IdentityTypedClientExamplesTest`
   覆盖身份签发服务状态、身份主档、VC 签发、凭证列表、凭证撤销。
3. `WalletTypedClientExamplesTest`
   覆盖钱包主档、充值、分账、业务补录、Token 查询。
4. `ResourceTypedClientExamplesTest`
   覆盖资产、策略、合同定义、模板和高阶发布。
5. `ExchangeTypedClientExamplesTest`
   覆盖目录、谈判、传输、合同状态、审计和完整交换。
6. `WarehouseTypedClientExamplesTest`
   覆盖数仓模板列表、详情、保存、导入和删除。

## 10. 维护要求

1. 新增 `/tds/*` 或关键 `/v3/*` 对外业务接口时，必须同步新增：
   - `TdsSpaceClient` 原子方法
   - `TdsTypedSpaceClient` 强类型方法
   - 请求/响应 record
   - 示例测试
   - `README.md`
   - 本文件
   - `docs/current/tds-business-sdk接口对象与测试示例.md`
2. 修改鉴权头、Management API 路径、默认端口或超时模型时，必须同步更新所有构造示例。
3. 修改完整交换流程入参时，必须同步检查 `startDataExchange`、`getExchangeStatus` 和 `ExchangeTypedClientExamplesTest`。
4. 修改 DID、身份、VC 或节点发现规则时，必须同步检查 `GovernanceTypedClientExamplesTest` 和 `IdentityTypedClientExamplesTest`。
5. 修改钱包、充值、分账、Token 或业务台账规则时，必须同步检查 `WalletTypedClientExamplesTest`。
6. 修改资产、策略、合同定义、模板或 EDC `/v3/*` payload 结构时，必须同步检查 `ResourceTypedClientExamplesTest`。
7. 修改数仓模板字段时，必须同步检查 `WarehouseTypedClientExamplesTest`、Connector 模板接口和前端模板页面。
8. 不允许只补 raw client 而不补 typed client；typed client 是正式接入面。
9. 不允许把业务系统必须依赖的字段只放在 `raw` 里；正式字段必须建成明确 record 字段。
