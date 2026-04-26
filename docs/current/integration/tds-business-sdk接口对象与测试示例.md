# TDS Business SDK 接口对象与测试示例

> 适用范围：`tds-business-sdk`  
> 更新时间：2026-04-14  
> 目标：让业务系统对接时，能直接按“接口 -> 请求对象 -> 响应对象 -> 示例测试”查表使用

## 1. 使用方式

当前 SDK 分两层：

- `org.tds.sdk.TdsSpaceClient`：保留原子 `JSON in / JSON out` 能力，适合联调和排障
- `org.tds.sdk.TdsTypedSpaceClient`：把接口包装成请求/响应对象，适合业务系统正式接入

推荐业务系统直接使用 `TdsTypedSpaceClient`。

补充说明：

1. `TdsTypedSpaceClient` 的公共业务字段现在已经全部收口到 concrete object。
2. 只有 `ListResult.raw`、`CatalogResponse.raw`、`DataExchangeStatusResponse.raw` 这类排障视图保留原始 JSON。
3. 如果业务侧还想直接拼原始 JSON，可继续使用 `TdsSpaceClient`。

## 2. 治理与身份接口

| SDK 方法 | 后端接口 | 请求对象 | 响应对象 | 测试示例 |
| --- | --- | --- | --- | --- |
| `getStatus()` | `GET /tds/status` | 无 | `StatusResponse` | `GovernanceTypedClientExamplesTest#getStatus_example` |
| `getIdentityIssuerStatus()` | `GET /tds/identity/status` | 无 | `IdentityIssuerStatusResponse` | `IdentityTypedClientExamplesTest#getIdentityIssuerStatus_example` |
| `getPersistence()` | `GET /tds/persistence` | 无 | `PersistenceResponse` | `GovernanceTypedClientExamplesTest#getPersistence_example` |
| `registerDid(...)` | `POST /tds/dids` | `DidRegistrationRequest` | `DidRegistrationResponse` | `GovernanceTypedClientExamplesTest#registerDid_example` |
| `resolveDid(...)` | `GET /tds/dids/{did}` | `String did` | `DidRegistrationResponse` | `GovernanceTypedClientExamplesTest#resolveDid_example` |
| `listNodes(...)` | `GET /tds/nodes` | `NodeListRequest` | `NodeDirectoryResponse` | `GovernanceTypedClientExamplesTest#listNodes_example` |
| `discoverNode(...)` | `POST /tds/nodes/discover` | `NodeDiscoveryRequest` | `NodeRecord` | `GovernanceTypedClientExamplesTest#discoverNode_example` |
| `syncNodes(...)` | `POST /tds/nodes/sync` | `NodeSyncRequest` | `NodeSyncResponse` | `GovernanceTypedClientExamplesTest#syncNodes_example` |
| `resolveNodeAddressByDid(...)` | 组合调用 `POST /tds/nodes/discover` | `String did` | `NodeAddressResolutionResponse` | `GovernanceTypedClientExamplesTest#resolveNodeAddressByDid_example` |

补充说明：

1. `DidRegistrationRequest` 现在除了 DID 字段，还支持 `participantId / displayName / organizationId / organizationName / identityType / identityFields / issueCredential`
2. 这让“注册 DID”和“初始化身份主档 + 是否自动签发首张凭证”能一次完成
3. `IdentityIssuerStatusResponse` 现在包含 `anchorOnChain / chainEnabled / chainReady / chainSourceMode / didRegistryAddress / lastError`
4. `DidRegistrationResponse.document` 现在除了基础 DID 字段，还能拿到 `identityFields / credentialStatus / credentialHash` 等链上身份快照字段

## 3. 身份颁发接口

| SDK 方法 | 后端接口 | 请求对象 | 响应对象 | 测试示例 |
| --- | --- | --- | --- | --- |
| `upsertIdentityProfile(...)` | `POST /tds/identity/profiles` | `IdentityProfileRequest` | `IdentityProfileRecord` | `IdentityTypedClientExamplesTest#upsertIdentityProfile_example` |
| `listIdentityProfiles(...)` | `GET /tds/identity/profiles` | `IdentityProfileListRequest` | `IdentityProfileListResponse` | `IdentityTypedClientExamplesTest#listIdentityProfiles_example` |
| `getIdentityProfile(...)` | `GET /tds/identity/profiles/{identityId}` | `String identityId` | `IdentityProfileRecord` | 可参考 `upsertIdentityProfile` 的对象结构 |
| `getIdentityProfileByDid(...)` | `GET /tds/identity/profiles/by-did/{did}` | `String did` | `IdentityProfileRecord` | 可按 DID 场景直接调用 |
| `getIdentityProfileByParticipantId(...)` | `GET /tds/identity/profiles/by-participant/{participantId}` | `String participantId` | `IdentityProfileRecord` | 可按 participantId 场景直接调用 |
| `issueIdentityCredential(...)` | `POST /tds/identity/credentials/issue` | `IdentityCredentialIssueRequest` | `IdentityCredentialRecord` | `IdentityTypedClientExamplesTest#issueIdentityCredential_example` |
| `listIdentityCredentials(...)` | `GET /tds/identity/credentials` | `IdentityCredentialListRequest` | `IdentityCredentialListResponse` | 可按分页列表方式接入 |
| `getIdentityCredential(...)` | `GET /tds/identity/credentials/{credentialId}` | `String credentialId` | `IdentityCredentialRecord` | 可按凭证明细方式接入 |
| `getLatestActiveIdentityCredential(...)` | `GET /tds/identity/credentials/latest-active` | `IdentityCredentialLookupRequest` | `IdentityCredentialRecord` | 适合谈判前查询最新有效凭证 |
| `revokeIdentityCredential(...)` | `POST /tds/identity/credentials/{credentialId}/revoke` | `IdentityCredentialRevokeRequest` | `IdentityCredentialRecord` | `IdentityTypedClientExamplesTest#revokeIdentityCredential_example` |

身份校验来源约定：

1. `anchorOnChain=false` 时，业务系统和 Connector 都以 `identity-service` 返回的主档/凭证为准
2. `anchorOnChain=true` 时，业务系统仍可查 `identity-service` 台账，但 Connector 严格身份校验会优先使用链上 DID 文档里的身份快照

## 4. 钱包、分账与业务台账接口

| SDK 方法 | 后端接口 | 请求对象 | 响应对象 | 测试示例 |
| --- | --- | --- | --- | --- |
| `upsertWallet(...)` | `POST /tds/wallets` | `WalletAccountRequest` | `WalletAccountRecord` | `WalletTypedClientExamplesTest#upsertWallet_example` |
| `listWallets(...)` | `GET /tds/wallets` | `WalletListRequest` | `WalletListResponse` | `WalletTypedClientExamplesTest#listWallets_example` |
| `getWallet(...)` | `GET /tds/wallets/{walletUserId}` | `WalletLookupRequest` | `WalletAccountRecord` | `WalletTypedClientExamplesTest#getWallet_example` |
| `rechargeDid(...)` | `POST /tds/wallet-recharges` | `WalletRechargeRequest` | `WalletRechargeRecord` | `WalletTypedClientExamplesTest#rechargeDid_example` |
| `listWalletRecharges(...)` | `GET /tds/wallet-recharges` | `WalletRechargeListRequest` | `WalletRechargeListResponse` | `WalletTypedClientExamplesTest#listWalletRecharges_example` |
| `getWalletRecharge(...)` | `GET /tds/wallet-recharges/{rechargeId}` | `String rechargeId` | `WalletRechargeRecord` | `WalletTypedClientExamplesTest#getWalletRecharge_example` |
| `triggerWalletSettlement(...)` | `POST /tds/wallet-settlements/trigger` | `WalletSettlementTriggerRequest` | `WalletSettlementRecord` | `WalletTypedClientExamplesTest#triggerWalletSettlement_example` |
| `listWalletSettlements(...)` | `GET /tds/wallet-settlements` | `WalletSettlementListRequest` | `WalletSettlementListResponse` | `WalletTypedClientExamplesTest#listWalletSettlements_example` |
| `getWalletSettlement(...)` | `GET /tds/wallet-settlements/{settlementId}` | `String settlementId` | `WalletSettlementRecord` | `WalletTypedClientExamplesTest#getWalletSettlement_example` |
| `recordBusinessTransfer(...)` | `POST /tds/business/transfers` | `BusinessTransferRequest` | `BusinessTransferRecord` | `WalletTypedClientExamplesTest#recordBusinessTransfer_example` |
| `getBusinessTransfer(...)` | `GET /tds/business/transfers/{transferId}` | `String transferId` | `BusinessTransferRecord` | `WalletTypedClientExamplesTest#getBusinessTransfer_example` |
| `listBusinessSettlements(...)` | `GET /tds/business/settlements` | `BusinessSettlementListRequest` | `BusinessSettlementListResponse` | `WalletTypedClientExamplesTest#listBusinessSettlements_example` |
| `getTokens(...)` | `GET /tds/tokens` | `TokenListRequest` | `TokenOverview` | `WalletTypedClientExamplesTest#getTokens_example` |
| `getToken(...)` | `GET /tds/tokens/{nodeAddress}` | `String nodeAddress` | `TokenOverview` | `WalletTypedClientExamplesTest#getToken_example` |

`WalletAccountRecord` 当前关键字段包括 `walletUserId`、`walletDid`、`walletAddress`、`connectorDid`、`connectorId`、`connectorName`、`walletName`、`publisherOrgId`、`settlementRatioBps`、`enabled`、`balance`、`status`、`createTime`、`updateTime`。`balance` 和 `status` 用于业务侧展示 wallet-service 快照，不代表企业应用可直接改写钱包主账本。

## 5. 资产、策略、合同定义接口

| SDK 方法 | 后端接口 | 请求对象 | 响应对象 | 测试示例 |
| --- | --- | --- | --- | --- |
| `listAssets(...)` | `POST /v3/assets/request` | `PageQuery` | `ListResult<AssetRecord>` | `ResourceTypedClientExamplesTest#listAssets_example` |
| `getAsset(...)` | `GET /v3/assets/{assetId}` | `String assetId` | `AssetRecord` | `ResourceTypedClientExamplesTest#getAsset_example` |
| `createAsset(...)` | `POST /v3/assets` | `AssetUpsertRequest` | `OperationResult` | `ResourceTypedClientExamplesTest#createAsset_example` |
| `listPolicyDefinitions(...)` | `POST /v3/policydefinitions/request` | `PageQuery` | `ListResult<PolicyDefinitionRecord>` | `ResourceTypedClientExamplesTest#listPolicyDefinitions_example` |
| `createPolicyDefinition(...)` | `POST /v3/policydefinitions` | `PolicyDefinitionRequest` | `OperationResult` | `ResourceTypedClientExamplesTest#createPolicyDefinition_example` |
| `getPolicyTemplate(...)` | `GET /tds/templates/policy` | `PolicyTemplateQuery` | `PolicyTemplateResponse` | `ResourceTypedClientExamplesTest#getPolicyTemplate_example` |
| `listContractDefinitions(...)` | `POST /v3/contractdefinitions/request` | `PageQuery` | `ListResult<ContractDefinitionRecord>` | `ResourceTypedClientExamplesTest#listContractDefinitions_example` |
| `createContractDefinition(...)` | `POST /v3/contractdefinitions` | `ContractDefinitionRequest` | `OperationResult` | `ResourceTypedClientExamplesTest#createContractDefinition_example` |
| `getContractDefinitionTemplate(...)` | `GET /tds/templates/contract-definition` | `ContractDefinitionTemplateQuery` | `ContractDefinitionTemplateResponse` | `ResourceTypedClientExamplesTest#getContractDefinitionTemplate_example` |
| `publishDataOffering(...)` | 组合调用资产/策略/合同定义创建接口 | `PublishDataOfferingRequest` | `PublishDataOfferingResponse` | `ResourceTypedClientExamplesTest#publishDataOffering_example` |

补充说明：

- `ContractDefinitionTemplateResponse.items` 做了标准化处理
- 即使后端返回单个对象，SDK 也会统一包装成列表，便于业务系统批量处理
- `PolicyTemplateQuery` 现在支持 `identityFieldName / identityFieldValue`
- 推荐把 `industry=finance`、`memberLevel=gold` 这类准入条件写进身份字段，而不是写死在 DID 字符串里

## 6. 目录、谈判、传输与聚合交换接口

| SDK 方法 | 后端接口 | 请求对象 | 响应对象 | 测试示例 |
| --- | --- | --- | --- | --- |
| `requestCatalog(...)` | `POST /v3/catalog/request` | `CatalogRequest` | `CatalogResponse` | `ExchangeTypedClientExamplesTest#requestCatalog_example` |
| `listNegotiations(...)` | `POST /v3/contractnegotiations/request` | `PageQuery` | `ListResult<NegotiationRecord>` | `ExchangeTypedClientExamplesTest#listNegotiations_example` |
| `getNegotiation(...)` | `GET /v3/contractnegotiations/{id}` | `String negotiationId` | `NegotiationRecord` | `ExchangeTypedClientExamplesTest#getNegotiation_example` |
| `startNegotiation(...)` | `POST /v3/contractnegotiations` | `NegotiationRequest` | `OperationResult` | `ExchangeTypedClientExamplesTest#startNegotiation_example` |
| `listTransfers(...)` | `POST /v3/transferprocesses/request` | `PageQuery` | `ListResult<TransferRecord>` | `ExchangeTypedClientExamplesTest#listTransfers_example` |
| `getTransfer(...)` | `GET /v3/transferprocesses/{id}` | `String transferId` | `TransferRecord` | `ExchangeTypedClientExamplesTest#getTransfer_example` |
| `startTransfer(...)` | `POST /v3/transferprocesses` | `TransferRequest` | `OperationResult` | `ExchangeTypedClientExamplesTest#startTransfer_example` |
| `getContract(...)` | `GET /tds/contracts/{contractId}` | `String contractId` | `ContractStatusResponse` | `ExchangeTypedClientExamplesTest#getContract_example` |
| `getTransferAudit(...)` | `GET /tds/transfers/{transferId}` | `String transferId` | `AuditLogRecord` | `ExchangeTypedClientExamplesTest#getTransferAudit_example` |
| `startDataExchange(...)` | 组合调用谈判、传输、业务补录 | `DataExchangeStartRequest` | `DataExchangeStartResponse` | `ExchangeTypedClientExamplesTest#startDataExchange_example` |
| `getExchangeStatus(...)` | 聚合查询谈判/传输/审计/业务台账/合同 | `ExchangeStatusRequest` | `DataExchangeStatusResponse` | `ExchangeTypedClientExamplesTest#getExchangeStatus_example` |

## 7. 数仓模板治理接口

| SDK 方法 | 后端接口 | 请求对象 | 响应对象 | 测试示例 |
| --- | --- | --- | --- | --- |
| `listWarehouseTemplates(...)` | `GET /tds/warehouse-templates` | `WarehouseTemplateListRequest` | `WarehouseTemplateListResponse` | `WarehouseTypedClientExamplesTest#listWarehouseTemplates_example` |
| `getWarehouseTemplate(...)` | `GET /tds/warehouse-templates/{templateId}` | `String templateId` | `WarehouseTemplateRecord` | `WarehouseTypedClientExamplesTest#getWarehouseTemplate_example` |
| `upsertWarehouseTemplate(...)` | `POST /tds/warehouse-templates` | `WarehouseTemplateRequest` | `WarehouseTemplateRecord` | `WarehouseTypedClientExamplesTest#upsertWarehouseTemplate_example` |
| `bootstrapWarehouseTemplates()` | `POST /tds/warehouse-templates/bootstrap` | 无 | `WarehouseBootstrapResponse` | `WarehouseTypedClientExamplesTest#bootstrapWarehouseTemplates_example` |
| `deleteWarehouseTemplate(...)` | `DELETE /tds/warehouse-templates/{templateId}` | `String templateId` | `DeleteResult` | `WarehouseTypedClientExamplesTest#deleteWarehouseTemplate_example` |

## 8. 测试怎么跑

运行全部 SDK 示例测试：

```bash
mvn test -f packages/tds-business-sdk/pom.xml
```

这些测试都基于本地 `HttpServer` stub，不依赖真实 Connector，也不依赖数据库和区块链，因此适合作为：

- 业务系统接入参考
- SDK 回归测试
- CI 中的快速契约检查
