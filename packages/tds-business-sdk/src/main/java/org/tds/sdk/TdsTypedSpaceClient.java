package org.tds.sdk;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 对业务系统友好的强类型 SDK。
 * <p>
 * 底层仍复用 {@link TdsSpaceClient} 的原子调用能力，保留联调时可直接看 JSON 的优势；
 * 这一层则把常用接口全部包装成请求/响应对象，便于业务系统形成稳定契约。
 */
public final class TdsTypedSpaceClient {
    private final TdsSpaceClient rawClient;
    private final ObjectMapper objectMapper;

    private TdsTypedSpaceClient(Builder builder) {
        this.rawClient = TdsSpaceClient.builder()
                .managementBaseUrl(builder.managementBaseUrl)
                .apiKey(builder.apiKey)
                .timeout(builder.timeout)
                .build();
        this.objectMapper = new ObjectMapper().findAndRegisterModules();
    }

    public static Builder builder() {
        return new Builder();
    }

    /** 查询当前 Connector 的运行状态与 readiness。 */
    public StatusResponse getStatus() {
        return read(rawClient.getStatus(), StatusResponse.class);
    }

    /** 查询独立身份颁发服务状态。 */
    public IdentityIssuerStatusResponse getIdentityIssuerStatus() {
        return read(rawClient.getIdentityIssuerStatus(), IdentityIssuerStatusResponse.class);
    }

    /** 查询当前部署的持久化落点说明。 */
    public PersistenceResponse getPersistence() {
        return read(rawClient.getPersistence(), PersistenceResponse.class);
    }

    /** 注册或更新一个 DID 文档。 */
    public DidRegistrationResponse registerDid(DidRegistrationRequest request) {
        return read(rawClient.registerDid(request), DidRegistrationResponse.class);
    }

    /** 解析一个 DID 文档。 */
    public DidRegistrationResponse resolveDid(String did) {
        return read(rawClient.resolveDid(did), DidRegistrationResponse.class);
    }

    /** 查询本地节点目录缓存。 */
    public NodeDirectoryResponse listNodes(NodeListRequest request) {
        var raw = rawClient.listNodes(queryMap(
                "keyword", request == null ? null : request.keyword(),
                "includeInactive", request == null ? null : request.includeInactive(),
                "includeLocal", request == null ? null : request.includeLocal(),
                "limit", request == null ? null : request.limit()));
        return new NodeDirectoryResponse(
                text(raw, "localDid"),
                readList(raw.path("items"), new TypeReference<List<NodeRecord>>() {
                }),
                raw);
    }

    /** 按 DID 主动发现一个外部节点。 */
    public NodeRecord discoverNode(NodeDiscoveryRequest request) {
        return read(rawClient.discoverNode(request), NodeRecord.class);
    }

    /** 创建或更新身份主档。 */
    public IdentityProfileRecord upsertIdentityProfile(IdentityProfileRequest request) {
        return read(rawClient.upsertIdentityProfile(request), IdentityProfileRecord.class);
    }

    /** 查询身份主档分页列表。 */
    public IdentityProfileListResponse listIdentityProfiles(IdentityProfileListRequest request) {
        var raw = rawClient.listIdentityProfiles(queryMap(
                "participantId", request == null ? null : request.participantId(),
                "did", request == null ? null : request.did(),
                "identityType", request == null ? null : request.identityType(),
                "status", request == null ? null : request.status(),
                "offset", request == null ? null : request.offset(),
                "limit", request == null ? null : request.limit()));
        return new IdentityProfileListResponse(
                intValue(raw, "offset"),
                intValue(raw, "limit"),
                intValue(raw, "total"),
                readList(raw.path("items"), new TypeReference<List<IdentityProfileRecord>>() {
                }),
                raw);
    }

    /** 查询单个身份主档。 */
    public IdentityProfileRecord getIdentityProfile(String identityId) {
        return read(rawClient.getIdentityProfile(identityId), IdentityProfileRecord.class);
    }

    /** 按 DID 查询身份主档。 */
    public IdentityProfileRecord getIdentityProfileByDid(String did) {
        return read(rawClient.getIdentityProfileByDid(did), IdentityProfileRecord.class);
    }

    /** 按 participantId 查询身份主档。 */
    public IdentityProfileRecord getIdentityProfileByParticipantId(String participantId) {
        return read(rawClient.getIdentityProfileByParticipantId(participantId), IdentityProfileRecord.class);
    }

    /** 为某个身份签发 VC。 */
    public IdentityCredentialRecord issueIdentityCredential(IdentityCredentialIssueRequest request) {
        return read(rawClient.issueIdentityCredential(request), IdentityCredentialRecord.class);
    }

    /** 查询身份凭证分页列表。 */
    public IdentityCredentialListResponse listIdentityCredentials(IdentityCredentialListRequest request) {
        var raw = rawClient.listIdentityCredentials(queryMap(
                "identityId", request == null ? null : request.identityId(),
                "participantId", request == null ? null : request.participantId(),
                "did", request == null ? null : request.did(),
                "credentialStatus", request == null ? null : request.credentialStatus(),
                "offset", request == null ? null : request.offset(),
                "limit", request == null ? null : request.limit()));
        return new IdentityCredentialListResponse(
                intValue(raw, "offset"),
                intValue(raw, "limit"),
                intValue(raw, "total"),
                readList(raw.path("items"), new TypeReference<List<IdentityCredentialRecord>>() {
                }),
                raw);
    }

    /** 查询单张身份凭证。 */
    public IdentityCredentialRecord getIdentityCredential(String credentialId) {
        return read(rawClient.getIdentityCredential(credentialId), IdentityCredentialRecord.class);
    }

    /** 查询最新有效的身份凭证。 */
    public IdentityCredentialRecord getLatestActiveIdentityCredential(IdentityCredentialLookupRequest request) {
        var raw = rawClient.getLatestActiveIdentityCredential(queryMap(
                "participantId", request == null ? null : request.participantId(),
                "did", request == null ? null : request.did()));
        return read(raw, IdentityCredentialRecord.class);
    }

    /** 撤销一张身份凭证。 */
    public IdentityCredentialRecord revokeIdentityCredential(String credentialId, IdentityCredentialRevokeRequest request) {
        return read(rawClient.revokeIdentityCredential(credentialId, request), IdentityCredentialRecord.class);
    }

    /** 基于 VC 签发 STS 临时访问令牌。 */
    public StsTokenResponse issueStsToken(StsTokenIssueRequest request) {
        return read(rawClient.issueStsToken(request), StsTokenResponse.class);
    }

    /** 校验 STS 临时访问令牌。 */
    public StsTokenIntrospectionResponse introspectStsToken(StsTokenIntrospectRequest request) {
        return read(rawClient.introspectStsToken(request), StsTokenIntrospectionResponse.class);
    }

    /** 查询 STS 授权分页列表。 */
    public StsAccessGrantListResponse listStsGrants(StsAccessGrantListRequest request) {
        var raw = rawClient.listStsGrants(queryMap(
                "partnerOrgId", request == null ? null : request.partnerOrgId(),
                "credentialId", request == null ? null : request.credentialId(),
                "subjectDid", request == null ? null : request.subjectDid(),
                "status", request == null ? null : request.status(),
                "businessRefId", request == null ? null : request.businessRefId(),
                "offset", request == null ? null : request.offset(),
                "limit", request == null ? null : request.limit()));
        return new StsAccessGrantListResponse(
                intValue(raw, "offset"),
                intValue(raw, "limit"),
                intValue(raw, "total"),
                readList(raw.path("items"), new TypeReference<List<StsAccessGrantRecord>>() {
                }),
                raw);
    }

    /** 查询单个 STS 授权。 */
    public StsAccessGrantRecord getStsGrant(String grantId) {
        return read(rawClient.getStsGrant(grantId), StsAccessGrantRecord.class);
    }

    /** 按授权 ID 撤销 STS。 */
    public StsAccessGrantRecord revokeStsToken(String grantId, StsTokenRevokeRequest request) {
        return read(rawClient.revokeStsToken(grantId, request), StsAccessGrantRecord.class);
    }

    /** 按令牌或授权 ID 撤销 STS。 */
    public StsAccessGrantRecord revokeStsToken(StsTokenRevokeRequest request) {
        return read(rawClient.revokeStsToken(request), StsAccessGrantRecord.class);
    }

    /** 只传 DID 时的节点发现快捷方法。 */
    public NodeRecord discoverNode(String did) {
        return read(rawClient.discoverNode(did), NodeRecord.class);
    }

    /** 从链上或注册表批量同步节点目录到本地缓存。 */
    public NodeSyncResponse syncNodes(NodeSyncRequest request) {
        var raw = rawClient.syncNodes(request);
        return new NodeSyncResponse(
                text(raw, "localDid"),
                intValue(raw, "offset"),
                intValue(raw, "limit"),
                booleanValue(raw, "includeInactive"),
                intValue(raw, "syncedCount"),
                readList(raw.path("items"), new TypeReference<List<NodeRecord>>() {
                }),
                raw);
    }

    /** 解析某个 DID 当前可用的 DSP 协议地址。 */
    public NodeAddressResolutionResponse resolveNodeAddressByDid(String did) {
        return new NodeAddressResolutionResponse(did, rawClient.resolveNodeAddressByDid(did));
    }

    /** 创建或更新数字钱包主档。 */
    public WalletAccountRecord upsertWallet(WalletAccountRequest request) {
        return read(rawClient.upsertWallet(request), WalletAccountRecord.class);
    }

    /** 查询钱包主档列表。 */
    public WalletListResponse listWallets(WalletListRequest request) {
        var raw = rawClient.listWallets(queryMap(
                "walletUserId", request == null ? null : request.walletUserId(),
                "connectorDid", request == null ? null : request.connectorDid(),
                "connectorId", request == null ? null : request.connectorId(),
                "limit", request == null ? null : request.limit()));
        return new WalletListResponse(readList(raw.path("items"), new TypeReference<List<WalletAccountRecord>>() {
        }), raw);
    }

    /** 查询指定钱包主档详情。 */
    public WalletAccountRecord getWallet(WalletLookupRequest request) {
        if (request == null || blank(request.walletUserId())) {
            throw new TdsSdkException("walletUserId is required");
        }
        return read(rawClient.getWallet(request.walletUserId(), queryMap(
                "connectorDid", request.connectorDid(),
                "connectorId", request.connectorId())), WalletAccountRecord.class);
    }

    /** 给钱包 DID 充值。 */
    public WalletRechargeRecord rechargeDid(WalletRechargeRequest request) {
        return read(rawClient.rechargeDid(request), WalletRechargeRecord.class);
    }

    /** 查询钱包充值流水。 */
    public WalletRechargeListResponse listWalletRecharges(WalletRechargeListRequest request) {
        var raw = rawClient.listWalletRecharges(queryMap(
                "walletUserId", request == null ? null : request.walletUserId(),
                "walletDid", request == null ? null : request.walletDid(),
                "connectorDid", request == null ? null : request.connectorDid(),
                "connectorId", request == null ? null : request.connectorId(),
                "status", request == null ? null : request.status(),
                "limit", request == null ? null : request.limit()));
        return new WalletRechargeListResponse(readList(raw.path("items"), new TypeReference<List<WalletRechargeRecord>>() {
        }), raw);
    }

    /** 查询单笔钱包充值记录。 */
    public WalletRechargeRecord getWalletRecharge(String rechargeId) {
        return read(rawClient.getWalletRecharge(rechargeId), WalletRechargeRecord.class);
    }

    /** 手工或补偿触发一笔钱包分账。 */
    public WalletSettlementRecord triggerWalletSettlement(WalletSettlementTriggerRequest request) {
        return read(rawClient.triggerWalletSettlement(request), WalletSettlementRecord.class);
    }

    /** 查询钱包分账流水。 */
    public WalletSettlementListResponse listWalletSettlements(WalletSettlementListRequest request) {
        var raw = rawClient.listWalletSettlements(queryMap(
                "walletUserId", request == null ? null : request.walletUserId(),
                "connectorDid", request == null ? null : request.connectorDid(),
                "connectorId", request == null ? null : request.connectorId(),
                "limit", request == null ? null : request.limit()));
        return new WalletSettlementListResponse(readList(raw.path("items"), new TypeReference<List<WalletSettlementRecord>>() {
        }), raw);
    }

    /** 查询单笔钱包分账记录。 */
    public WalletSettlementRecord getWalletSettlement(String settlementId) {
        return read(rawClient.getWalletSettlement(settlementId), WalletSettlementRecord.class);
    }

    /** 回写一笔业务传输上下文。 */
    public BusinessTransferRecord recordBusinessTransfer(BusinessTransferRequest request) {
        return read(rawClient.recordBusinessTransfer(request), BusinessTransferRecord.class);
    }

    /** 查询单笔业务台账。 */
    public BusinessTransferRecord getBusinessTransfer(String transferId) {
        return read(rawClient.getBusinessTransfer(transferId), BusinessTransferRecord.class);
    }

    /** 查询业务分账台账列表。 */
    public BusinessSettlementListResponse listBusinessSettlements(BusinessSettlementListRequest request) {
        var raw = rawClient.listBusinessSettlements(queryMap(
                "publisherUserId", request == null ? null : request.publisherUserId(),
                "requesterUserId", request == null ? null : request.requesterUserId(),
                "limit", request == null ? null : request.limit()));
        return new BusinessSettlementListResponse(
                text(raw, "publisherUserId"),
                text(raw, "requesterUserId"),
                readList(raw.path("items"), new TypeReference<List<BusinessTransferRecord>>() {
                }),
                raw);
    }

    /** 查询 Token 概览。 */
    public TokenOverview getTokens(TokenListRequest request) {
        return read(rawClient.getTokens(queryMap(
                "nodeAddress", request == null ? null : request.nodeAddress(),
                "limit", request == null ? null : request.limit())), TokenOverview.class);
    }

    /** 查询指定节点地址的 Token 详情。 */
    public TokenOverview getToken(String nodeAddress) {
        return read(rawClient.getToken(nodeAddress), TokenOverview.class);
    }

    public ListResult<AssetRecord> listAssets() {
        return listAssets(new PageQuery(0, 50));
    }

    /** 查询资产列表。 */
    public ListResult<AssetRecord> listAssets(PageQuery request) {
        var offset = request == null ? 0 : request.offset();
        var limit = request == null ? 50 : request.limit();
        var raw = rawClient.listAssets(offset, limit);
        return new ListResult<>(readList(raw, new TypeReference<List<AssetRecord>>() {
        }), raw);
    }

    /** 查询单个资产详情。 */
    public AssetRecord getAsset(String assetId) {
        return read(rawClient.getAsset(assetId), AssetRecord.class);
    }

    /** 创建一个资产。 */
    public OperationResult createAsset(AssetUpsertRequest request) {
        var raw = rawClient.createAsset(request);
        return operation(raw, request == null ? "" : request.id());
    }

    public ListResult<PolicyDefinitionRecord> listPolicyDefinitions() {
        return listPolicyDefinitions(new PageQuery(0, 50));
    }

    /** 查询策略定义列表。 */
    public ListResult<PolicyDefinitionRecord> listPolicyDefinitions(PageQuery request) {
        var offset = request == null ? 0 : request.offset();
        var limit = request == null ? 50 : request.limit();
        var raw = rawClient.listPolicyDefinitions(offset, limit);
        return new ListResult<>(readList(raw, new TypeReference<List<PolicyDefinitionRecord>>() {
        }), raw);
    }

    /** 创建一个策略定义。 */
    public OperationResult createPolicyDefinition(PolicyDefinitionRequest request) {
        var raw = rawClient.createPolicyDefinition(request);
        return operation(raw, request == null ? "" : request.id());
    }

    /** 获取预填好的策略模板。 */
    public PolicyTemplateResponse getPolicyTemplate(PolicyTemplateQuery request) {
        var raw = rawClient.getPolicyTemplate(queryMap(
                "policyId", request == null ? null : request.policyId(),
                "purpose", request == null ? null : request.purpose(),
                "region", request == null ? null : request.region(),
                "consumerDid", request == null ? null : request.consumerDid(),
                "identityFieldName", request == null ? null : request.identityFieldName(),
                "identityFieldValue", request == null ? null : request.identityFieldValue(),
                "validFrom", request == null ? null : request.validFrom(),
                "validUntil", request == null ? null : request.validUntil()));
        return new PolicyTemplateResponse(
                text(raw, "@id", "id"),
                read(raw.path("@context"), JsonLdContext.class),
                read(raw.path("policy"), Policy.class),
                raw);
    }

    public ListResult<ContractDefinitionRecord> listContractDefinitions() {
        return listContractDefinitions(new PageQuery(0, 50));
    }

    /** 查询合同定义列表。 */
    public ListResult<ContractDefinitionRecord> listContractDefinitions(PageQuery request) {
        var offset = request == null ? 0 : request.offset();
        var limit = request == null ? 50 : request.limit();
        var raw = rawClient.listContractDefinitions(offset, limit);
        return new ListResult<>(readList(raw, new TypeReference<List<ContractDefinitionRecord>>() {
        }), raw);
    }

    /** 创建一个合同定义。 */
    public OperationResult createContractDefinition(ContractDefinitionRequest request) {
        var raw = rawClient.createContractDefinition(request);
        return operation(raw, request == null ? "" : request.id());
    }

    /** 获取预填好的合同定义模板。 */
    public ContractDefinitionTemplateResponse getContractDefinitionTemplate(ContractDefinitionTemplateQuery request) {
        var raw = rawClient.getContractDefinitionTemplate(queryMap(
                "definitionId", request == null ? null : request.definitionId(),
                "accessPolicyId", request == null ? null : request.accessPolicyId(),
                "contractPolicyId", request == null ? null : request.contractPolicyId(),
                "assetId", request == null ? null : request.assetId()));
        return new ContractDefinitionTemplateResponse(
                readList(normalizeArray(raw), new TypeReference<List<ContractDefinitionTemplateRecord>>() {
                }),
                raw);
    }

    /** 一次性发布资产、策略和合同定义。 */
    public PublishDataOfferingResponse publishDataOffering(PublishDataOfferingRequest request) {
        var raw = rawClient.publishDataOffering(request);
        return new PublishDataOfferingResponse(
                text(raw, "assetId"),
                text(raw, "policyId"),
                readList(raw.path("contractDefinitionIds"), new TypeReference<List<String>>() {
                }),
                read(raw.path("asset"), AssetRecord.class),
                read(raw.path("policyDefinition"), PolicyDefinitionRecord.class),
                readList(raw.path("contractDefinitions"), new TypeReference<List<ContractDefinitionRecord>>() {
                }),
                raw);
    }

    /** 拉取对端目录。 */
    public CatalogResponse requestCatalog(CatalogRequest request) {
        var raw = request == null
                ? rawClient.requestCatalog(Map.of())
                : rawClient.requestCatalog(
                        request.counterPartyAddress(),
                        firstNonBlank(request.counterPartyId(), request.counterPartyDid(), request.providerDid(), request.connectorDid()),
                        request.querySpec() == null
                                ? null
                                : objectMapper.convertValue(request.querySpec(), new TypeReference<Map<String, Object>>() {
                                }));
        return toCatalogResponse(raw);
    }

    public ListResult<NegotiationRecord> listNegotiations() {
        return listNegotiations(new PageQuery(0, 50));
    }

    /** 查询谈判列表。 */
    public ListResult<NegotiationRecord> listNegotiations(PageQuery request) {
        var raw = rawClient.listNegotiations(request == null ? 0 : request.offset(), request == null ? 50 : request.limit());
        return new ListResult<>(readList(raw, new TypeReference<List<NegotiationRecord>>() {
        }), raw);
    }

    /** 查询单笔谈判详情。 */
    public NegotiationRecord getNegotiation(String negotiationId) {
        return read(rawClient.getNegotiation(negotiationId), NegotiationRecord.class);
    }

    /** 发起一笔合同谈判。 */
    public OperationResult startNegotiation(NegotiationRequest request) {
        var raw = rawClient.startNegotiation(request);
        return operation(raw, text(raw, "@id", "id", "negotiationId"));
    }

    public ListResult<TransferRecord> listTransfers() {
        return listTransfers(new PageQuery(0, 50));
    }

    /** 查询传输流程列表。 */
    public ListResult<TransferRecord> listTransfers(PageQuery request) {
        var raw = rawClient.listTransfers(request == null ? 0 : request.offset(), request == null ? 50 : request.limit());
        return new ListResult<>(readList(raw, new TypeReference<List<TransferRecord>>() {
        }), raw);
    }

    /** 查询单笔传输流程详情。 */
    public TransferRecord getTransfer(String transferId) {
        return read(rawClient.getTransfer(transferId), TransferRecord.class);
    }

    /** 发起一笔数据传输。 */
    public OperationResult startTransfer(TransferRequest request) {
        var raw = rawClient.startTransfer(request);
        return operation(raw, text(raw, "@id", "id", "transferId"));
    }

    /** 查询合同链上状态与本地审计聚合视图。 */
    public ContractStatusResponse getContract(String contractId) {
        return read(rawClient.getContract(contractId), ContractStatusResponse.class);
    }

    /** 查询本地传输审计记录。 */
    public AuditLogRecord getTransferAudit(String transferId) {
        return read(rawClient.getTransferAudit(transferId), AuditLogRecord.class);
    }

    /** 一次性发起完整交换流程。 */
    public DataExchangeStartResponse startDataExchange(DataExchangeStartRequest request) {
        var raw = rawClient.startDataExchange(request);
        return new DataExchangeStartResponse(
                text(raw, "negotiationId"),
                text(raw, "contractAgreementId"),
                text(raw, "transferId"),
                toCatalogResponse(raw.path("catalog")),
                read(raw.path("negotiation"), NegotiationProgress.class),
                read(raw.path("transfer"), TransferRecord.class),
                read(raw.path("businessTransfer"), BusinessTransferRecord.class),
                raw);
    }

    /** 查询一笔交换流程的聚合状态。 */
    public DataExchangeStatusResponse getExchangeStatus(ExchangeStatusRequest request) {
        var raw = rawClient.getExchangeStatus(request);
        return new DataExchangeStatusResponse(
                text(raw, "negotiationId"),
                text(raw, "transferId"),
                text(raw, "contractId"),
                read(raw.path("negotiation"), NegotiationRecord.class),
                read(raw.path("transfer"), TransferRecord.class),
                read(raw.path("transferAudit"), AuditLogRecord.class),
                read(raw.path("businessTransfer"), BusinessTransferRecord.class),
                read(raw.path("contract"), ContractStatusResponse.class),
                read(raw.path("statusSummary"), StatusSummary.class),
                raw);
    }

    /** 查询数仓模板列表。 */
    public WarehouseTemplateListResponse listWarehouseTemplates(WarehouseTemplateListRequest request) {
        var raw = rawClient.listWarehouseTemplates(queryMap(
                "keyword", request == null ? null : request.keyword(),
                "includeDisabled", request == null ? null : request.includeDisabled(),
                "limit", request == null ? null : request.limit()));
        return new WarehouseTemplateListResponse(
                booleanValue(raw, "editable"),
                text(raw, "sourceOfTruth"),
                readList(raw.path("items"), new TypeReference<List<WarehouseTemplateRecord>>() {
                }),
                raw);
    }

    /** 查询单个数仓模板详情。 */
    public WarehouseTemplateRecord getWarehouseTemplate(String templateId) {
        return read(rawClient.getWarehouseTemplate(templateId), WarehouseTemplateRecord.class);
    }

    /** 创建或更新数仓查询模板。 */
    public WarehouseTemplateRecord upsertWarehouseTemplate(WarehouseTemplateRequest request) {
        return read(rawClient.upsertWarehouseTemplate(toWarehouseTemplatePayload(request)), WarehouseTemplateRecord.class);
    }

    /** 把默认模板导入数据库。 */
    public WarehouseBootstrapResponse bootstrapWarehouseTemplates() {
        var raw = rawClient.bootstrapWarehouseTemplates();
        return new WarehouseBootstrapResponse(
                booleanValue(raw, "bootstrapped"),
                intValue(raw, "insertedCount"),
                intValue(raw, "updatedCount"),
                raw);
    }

    /** 删除一个数仓模板。 */
    public DeleteResult deleteWarehouseTemplate(String templateId) {
        var raw = rawClient.deleteWarehouseTemplate(templateId);
        return new DeleteResult(booleanValue(raw, "deleted"), text(raw, "templateId"), raw);
    }

    private OperationResult operation(JsonNode raw, String fallbackId) {
        return new OperationResult(firstNonBlank(text(raw, "@id", "id"), fallbackId), text(raw, "message"), raw);
    }

    private CatalogResponse toCatalogResponse(JsonNode raw) {
        if (raw == null || raw.isMissingNode() || raw.isNull()) {
            return null;
        }
        return new CatalogResponse(readCatalogDatasets(raw), raw);
    }

    private List<CatalogDataset> readCatalogDatasets(JsonNode raw) {
        var datasetNode = raw.path("dcat:dataset");
        if (!datasetNode.isArray()) {
            datasetNode = raw.path("datasets");
        }
        return readList(datasetNode, new TypeReference<List<CatalogDataset>>() {
        });
    }

    private JsonNode toWarehouseTemplatePayload(WarehouseTemplateRequest request) {
        if (request == null) {
            return null;
        }
        var payload = objectMapper.valueToTree(request);
        if (payload.isObject()) {
            var objectNode = (com.fasterxml.jackson.databind.node.ObjectNode) payload;
            objectNode.remove("headers");
            if (request.headers() != null && !request.headers().isEmpty()) {
                objectNode.put("headersJson", writeJson(request.headers()));
            }
        }
        return payload;
    }

    private <T> T read(JsonNode node, Class<T> type) {
        try {
            if (node == null || node.isMissingNode() || node.isNull()) {
                return null;
            }
            return objectMapper.treeToValue(node, type);
        } catch (Exception exception) {
            throw new TdsSdkException("Failed to convert JSON to " + type.getSimpleName() + ": " + exception.getMessage(), exception);
        }
    }

    private <T> List<T> readList(JsonNode node, TypeReference<List<T>> typeReference) {
        try {
            if (node == null || node.isNull() || node.isMissingNode() || !node.isArray()) {
                return List.of();
            }
            return objectMapper.convertValue(node, typeReference);
        } catch (IllegalArgumentException exception) {
            throw new TdsSdkException("Failed to convert JSON array: " + exception.getMessage(), exception);
        }
    }

    private Map<String, Object> queryMap(Object... keyValues) {
        var query = new LinkedHashMap<String, Object>();
        for (int index = 0; index < keyValues.length; index += 2) {
            var key = String.valueOf(keyValues[index]);
            var value = keyValues[index + 1];
            if (value == null) {
                continue;
            }
            if (value instanceof String stringValue && blank(stringValue)) {
                continue;
            }
            query.put(key, value);
        }
        return query;
    }

    private String text(JsonNode node, String... fieldNames) {
        if (node == null || node.isNull() || node.isMissingNode()) {
            return "";
        }
        for (var fieldName : fieldNames) {
            var candidate = node.get(fieldName);
            if (candidate != null && !candidate.isNull() && !candidate.isMissingNode()) {
                var value = candidate.asText("");
                if (!value.isBlank()) {
                    return value;
                }
            }
        }
        return "";
    }

    private Integer intValue(JsonNode node, String fieldName) {
        var candidate = node == null ? null : node.get(fieldName);
        return candidate != null && candidate.isInt() ? candidate.intValue() : null;
    }

    private Boolean booleanValue(JsonNode node, String fieldName) {
        var candidate = node == null ? null : node.get(fieldName);
        return candidate != null && candidate.isBoolean() ? candidate.booleanValue() : null;
    }

    private String firstNonBlank(String... values) {
        for (var value : values) {
            if (!blank(value)) {
                return value.trim();
            }
        }
        return "";
    }

    private boolean blank(String value) {
        return value == null || value.isBlank();
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception exception) {
            throw new TdsSdkException("Failed to convert object to JSON: " + exception.getMessage(), exception);
        }
    }

    public static final class Builder {
        private String managementBaseUrl;
        private String apiKey;
        private Duration timeout;

        public Builder managementBaseUrl(String managementBaseUrl) {
            this.managementBaseUrl = managementBaseUrl;
            return this;
        }

        public Builder apiKey(String apiKey) {
            this.apiKey = apiKey;
            return this;
        }

        public Builder timeout(Duration timeout) {
            this.timeout = timeout;
            return this;
        }

        public TdsTypedSpaceClient build() {
            return new TdsTypedSpaceClient(this);
        }
    }

    public record PageQuery(int offset, int limit) {
    }

    public record ListResult<T>(List<T> items, JsonNode raw) {
    }

    public record OperationResult(String id, String message, JsonNode raw) {
    }

    public record DeleteResult(Boolean deleted, String templateId, JsonNode raw) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record StatusResponse(
            BlockchainStatus blockchain,
            DidRuntimeStatus did,
            ServiceStatus contractAnchoring,
            ServiceStatus audit,
            ServiceStatus businessLedger,
            ServiceStatus token,
            WalletRuntimeStatus wallet,
            IdentityIssuerStatusResponse identityIssuer,
            IdentityRuntimeStatus identity) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record BlockchainStatus(Boolean enabled, Boolean ready, String peer, String group, String certPath,
            String keyStoreDir, Boolean smCrypto, String lastError) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record DidRuntimeStatus(Boolean ready, String localDid) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ServiceStatus(String service, Boolean ready) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record WalletRuntimeStatus(String service, Boolean enabled, Boolean ready, Boolean chainEnabled,
            Boolean chainReady, Boolean tokenReady, String peer, String group, String certPath,
            String keyStoreDir, Boolean smCrypto, String settlementContractAddress,
            String tokenContractAddress, String lastError) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record IdentityRuntimeStatus(String managementAuthMode, Boolean managementAuthConfigured,
            String managementAuthContext, String managementAuthAudience, String managementAuthJwksUrl,
            String protocolIdentityMode, String protocolIdentityProvider,
            List<String> protocolIdentityModes, Boolean identityIssuerIntegrated,
            Boolean businessAuthEnabled, String businessAuthMode, String businessAuthIssuer,
            String businessAuthJwksUrl, String recommendedNextStep) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record IdentityIssuerStatusResponse(String service, Boolean enabled, Boolean ready,
            String issuerDid, String issuerName, String protocolMode,
            Boolean chainEnabled, Boolean chainReady, Boolean anchorOnChain,
            String chainSourceMode, String peer, String group,
            String didRegistryAddress, String lastError,
            List<String> supportedFormats, List<String> supportedCredentialTypes,
            String message) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PersistenceResponse(PersistenceDomain controlPlane, PersistenceDomain auditAndRewards,
            PersistenceDomain walletService, PersistenceDomain identityService,
            PersistenceDomain blockchain) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PersistenceDomain(String database, String engine, String schema, String databaseName,
            String service, String runtime, String network, List<PersistenceStore> stores,
            List<PersistenceStore> tables, List<PersistenceStore> contracts) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PersistenceStore(String name, String description) {
    }

    public record DidRegistrationRequest(String did, String participantId, String displayName,
            String organizationId, String organizationName, String identityType,
            String publicKeyBase64, String serviceEndpoint, String controller, String industry,
            Map<String, Object> identityFields, Boolean issueCredential,
            String created, String updated, Boolean active) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record DidRegistrationResponse(Boolean ready, DidDocument document) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record DidDocument(String did, String controller, String serviceEndpoint,
            String publicKeyBase64, String industry, String participantId, String displayName,
            String organizationId, String organizationName, String identityType,
            String issuerDid, String identityStatus, String credentialId,
            String credentialType, String credentialStatus, String credentialHash,
            String credentialIssuedAt, Map<String, Object> identityFields,
            String created, String updated, Boolean active) {
    }

    public record IdentityProfileRequest(String identityId, String participantId, String did,
            String displayName, String organizationId, String organizationName,
            String identityType, String serviceEndpoint, String issuerDid, String status,
            Map<String, Object> identityFields) {
    }

    public record IdentityProfileListRequest(String participantId, String did, String identityType,
            String status, Integer offset, Integer limit) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record IdentityProfileRecord(Long id, String identityId, String participantId, String did,
            String displayName, String organizationId, String organizationName,
            String identityType, String serviceEndpoint, String issuerDid, String status,
            Map<String, Object> identityFields, Map<String, Object> credentialSubject,
            String createTime, String updateTime) {
    }

    public record IdentityProfileListResponse(Integer offset, Integer limit, Integer total,
            List<IdentityProfileRecord> items, JsonNode raw) {
    }

    public record IdentityCredentialIssueRequest(String credentialId, String identityId,
            String participantId, String did, String credentialType, String vcFormat,
            String issuerDid, String expirationDate, Map<String, Object> additionalClaims) {
    }

    public record IdentityCredentialListRequest(String identityId, String participantId, String did,
            String credentialStatus, Integer offset, Integer limit) {
    }

    public record IdentityCredentialLookupRequest(String participantId, String did) {
    }

    public record IdentityCredentialRevokeRequest(String reason) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record IdentityCredentialRecord(Long id, String credentialId, String identityId,
            String participantId, String did, String issuerDid, String issuerName,
            String credentialType, String vcFormat, String credentialStatus,
            String credentialHash, String issuedAt, String expirationDate,
            String revokedAt, String revocationReason, Map<String, Object> identityFields,
            Map<String, Object> subject, Map<String, Object> credential,
            String createTime, String updateTime) {
    }

    public record IdentityCredentialListResponse(Integer offset, Integer limit, Integer total,
            List<IdentityCredentialRecord> items, JsonNode raw) {
    }

    public record StsTokenIssueRequest(String grantId, String credentialId, String participantId,
            String did, String partnerOrgId, String subjectOrgId, String requesterUserId,
            String requesterOrgId, String audience, String scope, Integer ttlMinutes,
            String businessRefType, String businessRefId, Map<String, Object> metadata) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record StsTokenResponse(String grantId, String accessToken, String tokenFingerprint,
            String tokenType, String credentialId, String subjectDid, String partnerOrgId,
            String audience, String scope, String businessRefType, String businessRefId,
            String issuedAt, String expiresAt) {
    }

    public record StsTokenIntrospectRequest(String token, String audience, String scope) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record StsTokenIntrospectionResponse(Boolean active, String reason, String grantId,
            String tokenType, String credentialId, String identityId, String participantId,
            String subjectDid, String issuerDid, String partnerOrgId, String subjectOrgId,
            String requesterUserId, String requesterOrgId, String audience, String scope,
            String businessRefType, String businessRefId, String issuedAt, String expiresAt,
            String status, Map<String, Object> metadata) {
    }

    public record StsTokenRevokeRequest(String grantId, String token, String reason) {
    }

    public record StsAccessGrantListRequest(String partnerOrgId, String credentialId, String subjectDid,
            String status, String businessRefId, Integer offset, Integer limit) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record StsAccessGrantRecord(String grantId, String credentialId, String identityId,
            String participantId, String subjectDid, String issuerDid, String partnerOrgId,
            String subjectOrgId, String requesterUserId, String requesterOrgId, String audience,
            String scope, String tokenType, String tokenFingerprint, String businessRefType,
            String businessRefId, String status, String issuedAt, String expiresAt,
            String revokedAt, String revocationReason, String createTime, String updateTime,
            Map<String, Object> metadata) {
    }

    public record StsAccessGrantListResponse(Integer offset, Integer limit, Integer total,
            List<StsAccessGrantRecord> items, JsonNode raw) {
    }

    public record NodeListRequest(String keyword, Boolean includeInactive, Integer limit, Boolean includeLocal) {
    }

    public record NodeDiscoveryRequest(String did) {
    }

    public record NodeSyncRequest(Integer offset, Integer limit, Boolean includeInactive) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record NodeRecord(String did, String controller, String serviceEndpoint, String protocolAddress,
            String publicKeyBase64, String created, String updated, Boolean active,
            Boolean local, String source, String cachedAt) {
    }

    public record NodeDirectoryResponse(String localDid, List<NodeRecord> items, JsonNode raw) {
    }

    public record NodeSyncResponse(String localDid, Integer offset, Integer limit, Boolean includeInactive,
            Integer syncedCount, List<NodeRecord> items, JsonNode raw) {
    }

    public record NodeAddressResolutionResponse(String did, String protocolAddress) {
    }

    public record WalletAccountRequest(String walletUserId, String walletDid, String walletAddress,
            String connectorDid, String connectorId, String connectorName, String walletName,
            String publisherOrgId, Integer settlementRatioBps, Boolean enabled) {
    }

    public record WalletListRequest(String walletUserId, String connectorDid, String connectorId, Integer limit) {
    }

    public record WalletLookupRequest(String walletUserId, String connectorDid, String connectorId) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record WalletAccountRecord(Long id, String walletUserId, String walletDid, String walletAddress,
            String connectorDid, String connectorId, String connectorName, String walletName,
            String publisherOrgId, Integer settlementRatioBps, Boolean enabled,
            Long balance, String status, String createTime, String updateTime) {
    }

    public record WalletListResponse(List<WalletAccountRecord> items, JsonNode raw) {
    }

    public record WalletRechargeRequest(String rechargeId, String walletUserId, String walletDid,
            String walletAddress, String connectorId, String connectorDid, Long amount,
            String operatorId, String operatorName, String reason, String sourceType) {
    }

    public record WalletRechargeListRequest(String walletUserId, String walletDid, String connectorDid,
            String connectorId, String status, Integer limit) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record WalletRechargeRecord(Long id, String rechargeId, String walletUserId, String walletDid,
            String walletAddress, String connectorId, String connectorDid, Long amount,
            String operatorId, String operatorName, String reason, String sourceType,
            String status, String txHash, String createTime, String updateTime) {
    }

    public record WalletRechargeListResponse(List<WalletRechargeRecord> items, JsonNode raw) {
    }

    public record WalletSettlementTriggerRequest(String transferId, String contractId, String assetId,
            String rewardId, Long rewardAmount, String rewardTxHash, String rewardStatus) {
    }

    public record WalletSettlementListRequest(String walletUserId, String connectorDid, String connectorId,
            Integer limit) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record WalletSettlementRecord(Boolean recorded, String message, Long id, String settlementId,
            String transferId, String contractId, String assetId, String connectorId, String connectorName,
            String providerNodeDid, String publisherUserId, String publisherOrgId, String walletUserId,
            String walletName, String walletAddress, String walletDid, Integer settlementRatioBps,
            Long settlementAmount, String status, String txHash, String createTime, String updateTime) {
    }

    public record WalletSettlementListResponse(List<WalletSettlementRecord> items, JsonNode raw) {
    }

    public record BusinessTransferRequest(String transferId, String contractId, String assetId,
            String connectorId, String connectorName, String publisherUserId, String publisherOrgId,
            String ownerDeptId, String requesterUserId, String requesterOrgId,
            String approvalTicket, String usagePurpose, String providerNodeDid) {
    }

    public record BusinessSettlementListRequest(String publisherUserId, String requesterUserId, Integer limit) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record BusinessTransferRecord(Long id, String transferId, String contractId, String assetId,
            String connectorId, String connectorName, String publisherUserId, String publisherOrgId,
            String ownerDeptId, String requesterUserId, String requesterOrgId,
            String approvalTicket, String usagePurpose, String providerNodeDid,
            String rewardNodeAddress, String rewardNodeDid, String dataHash, Long dataSizeBytes,
            String transferStatus, String rewardStatus, Long rewardAmount, String rewardTxHash,
            String walletUserId, String walletName, String walletAddress, String walletDid,
            Integer settlementRatioBps, String settlementStatus, Long settlementAmount,
            String settlementTxHash, String createTime, String updateTime) {
    }

    public record BusinessSettlementListResponse(String publisherUserId, String requesterUserId,
            List<BusinessTransferRecord> items, JsonNode raw) {
    }

    public record TokenListRequest(String nodeAddress, Integer limit) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record TokenRewardRecord(Long id, String rewardId, String contractId, String nodeAddress,
            String nodeDid, Long rewardAmount, Long dataSizeBytes, String txHash,
            String status, String createTime) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record TokenOverview(String nodeAddress, Boolean enabled, Boolean ready, Long balance,
            String message, List<TokenRewardRecord> recentRewards) {
    }

    /**
     * 资产属性对象，覆盖数据资产发布时最常用的业务元信息。
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record AssetProperties(
            String name,
            String description,
            @JsonProperty("contenttype") String contentType,
            String version,
            String connectorId,
            String connectorName,
            String publisherUserId,
            String publisherOrgId,
            String ownerDeptId,
            String language) {
    }

    /**
     * 资产数据地址对象，兼容 GroupWarehouse、HttpData 等常见资产载荷。
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record AssetDataAddress(
            String type,
            String endpoint,
            String baseUrl,
            String queryTemplateId,
            String queryParams,
            String nodeDid,
            String transferType,
            String fileName,
            String mediaType) {
    }

    /**
     * 资产私有属性对象，对应业务申请人与用途等上下文字段。
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record AssetPrivateProperties(
            @JsonProperty("tds.business.requesterUserId") String requesterUserId,
            @JsonProperty("tds.business.requesterOrgId") String requesterOrgId,
            @JsonProperty("tds.business.approvalTicket") String approvalTicket,
            @JsonProperty("tds.business.usagePurpose") String usagePurpose) {
    }

    /**
     * 创建或更新资产时的强类型请求对象。
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record AssetUpsertRequest(
            @JsonProperty("@id") String id,
            AssetProperties properties,
            AssetDataAddress dataAddress,
            AssetPrivateProperties privateProperties,
            @JsonProperty("@context") JsonLdContext context) {
        /**
         * 兼容已有四参调用方式，未显式传上下文时保持旧行为。
         */
        public AssetUpsertRequest(
                String id,
                AssetProperties properties,
                AssetDataAddress dataAddress,
                AssetPrivateProperties privateProperties) {
            this(id, properties, dataAddress, privateProperties, null);
        }
    }

    /**
     * 资产详情响应对象。
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record AssetRecord(
            @JsonProperty("@id") String id,
            AssetProperties properties,
            AssetDataAddress dataAddress,
            AssetPrivateProperties privateProperties) {
    }

    /**
     * JSON-LD 常用上下文对象。
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record JsonLdContext(String edc, String odrl, String dcat, String dspace) {
    }

    /**
     * ODRL 动作对象。
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record PolicyAction(@JsonProperty("odrl:type") String type) {
    }

    /**
     * ODRL 约束表达式。
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class PolicyConstraint {
        private final String leftOperand;
        private final String operator;
        private final String rightOperand;

        public PolicyConstraint(String leftOperand, String operator, String rightOperand) {
            this.leftOperand = leftOperand;
            this.operator = operator;
            this.rightOperand = rightOperand;
        }

        @JsonCreator
        public static PolicyConstraint fromJson(
                @JsonProperty("leftOperand") String leftOperand,
                @JsonProperty("operator") String operator,
                @JsonProperty("rightOperand") String rightOperand,
                @JsonProperty("odrl:leftOperand") JsonNode odrlLeftOperand,
                @JsonProperty("odrl:operator") JsonNode odrlOperator,
                @JsonProperty("odrl:rightOperand") JsonNode odrlRightOperand) {
            return new PolicyConstraint(
                    firstNonBlank(leftOperand, readJsonLdValue(odrlLeftOperand)),
                    firstNonBlank(operator, readJsonLdValue(odrlOperator)),
                    firstNonBlank(rightOperand, readJsonLdValue(odrlRightOperand)));
        }

        @JsonIgnore
        public String leftOperand() {
            return leftOperand;
        }

        @JsonIgnore
        public String operator() {
            return operator;
        }

        @JsonIgnore
        public String rightOperand() {
            return rightOperand;
        }

        @JsonProperty("odrl:leftOperand")
        public Map<String, String> leftOperandNode() {
            return leftOperand == null || leftOperand.isBlank() ? null : Map.of("@id", normalizeLeftOperand(leftOperand));
        }

        @JsonProperty("odrl:operator")
        public Map<String, String> operatorNode() {
            return operator == null || operator.isBlank() ? null : Map.of("@id", normalizeOperator(operator));
        }

        @JsonProperty("odrl:rightOperand")
        public Map<String, String> rightOperandNode() {
            return rightOperand == null || rightOperand.isBlank() ? null : Map.of("@value", rightOperand);
        }

        private static String normalizeLeftOperand(String value) {
            var trimmed = value.trim();
            if (trimmed.startsWith("http://") || trimmed.startsWith("https://") || trimmed.contains(":")) {
                return trimmed;
            }
            // TDS 业务约束函数在 EDC 侧以 edc:<key> 注册，这里统一补齐 JSON-LD 前缀。
            return "edc:" + trimmed;
        }

        private static String normalizeOperator(String value) {
            var trimmed = value.trim();
            if (trimmed.startsWith("http://") || trimmed.startsWith("https://") || trimmed.contains(":")) {
                return trimmed;
            }
            return "odrl:" + trimmed;
        }

        private static String readJsonLdValue(JsonNode node) {
            if (node == null || node.isMissingNode() || node.isNull()) {
                return null;
            }
            if (node.isTextual()) {
                return node.asText();
            }
            if (node.hasNonNull("@id")) {
                return node.path("@id").asText();
            }
            if (node.hasNonNull("@value")) {
                return node.path("@value").asText();
            }
            return node.asText(null);
        }

        private static String firstNonBlank(String firstValue, String secondValue) {
            return firstValue == null || firstValue.isBlank() ? secondValue : firstValue;
        }
    }

    /**
     * 策略定义中的 permission / prohibition / obligation 条目。
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record PolicyPermission(
            @JsonProperty("odrl:action") PolicyAction action,
            @JsonProperty("odrl:target") String target,
            @JsonProperty("odrl:constraint")
            @JsonFormat(with = JsonFormat.Feature.ACCEPT_SINGLE_VALUE_AS_ARRAY)
            List<PolicyConstraint> constraints) {
    }

    /**
     * EDC/ODRL 策略对象。
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Policy(
            @JsonProperty("@id") String id,
            @JsonProperty("@type") String type,
            String assigner,
            String target,
            @JsonProperty("odrl:permission")
            @JsonFormat(with = JsonFormat.Feature.ACCEPT_SINGLE_VALUE_AS_ARRAY)
            List<PolicyPermission> permission,
            @JsonProperty("odrl:prohibition")
            @JsonFormat(with = JsonFormat.Feature.ACCEPT_SINGLE_VALUE_AS_ARRAY)
            List<PolicyPermission> prohibition,
            @JsonProperty("odrl:obligation")
            @JsonFormat(with = JsonFormat.Feature.ACCEPT_SINGLE_VALUE_AS_ARRAY)
            List<PolicyPermission> obligation) {
    }

    /**
     * 创建策略定义时的强类型请求对象。
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record PolicyDefinitionRequest(
            @JsonProperty("@id") String id,
            Policy policy,
            @JsonProperty("@context") JsonLdContext context) {
    }

    /**
     * 策略定义查询结果对象。
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PolicyDefinitionRecord(
            @JsonProperty("@id") String id,
            Policy policy) {
    }

    public record PolicyTemplateQuery(String policyId, String purpose, String region,
            String consumerDid, String identityFieldName, String identityFieldValue,
            String validFrom, String validUntil) {
    }

    /**
     * 策略模板对象，便于业务系统直接复用到资产发布流程。
     */
    public record PolicyTemplateResponse(String id, JsonLdContext context, Policy policy, JsonNode raw) {
    }

    /**
     * 合同定义里的资产筛选条件。
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record AssetSelectorCriterion(String operandLeft, String operator, String operandRight) {
    }

    /**
     * 创建合同定义时的强类型请求对象。
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record ContractDefinitionRequest(
            @JsonProperty("@id") String id,
            String accessPolicyId,
            String contractPolicyId,
            @JsonFormat(with = JsonFormat.Feature.ACCEPT_SINGLE_VALUE_AS_ARRAY)
            List<AssetSelectorCriterion> assetsSelector,
            @JsonProperty("@context") JsonLdContext context) {
    }

    /**
     * 合同定义查询结果对象。
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ContractDefinitionRecord(
            @JsonProperty("@id") String id,
            String accessPolicyId,
            String contractPolicyId,
            @JsonFormat(with = JsonFormat.Feature.ACCEPT_SINGLE_VALUE_AS_ARRAY)
            List<AssetSelectorCriterion> assetsSelector) {
    }

    public record ContractDefinitionTemplateQuery(String definitionId, String accessPolicyId,
            String contractPolicyId, String assetId) {
    }

    /**
     * 合同定义模板对象；SDK 会把单对象和数组两种返回统一成列表。
     */
    public record ContractDefinitionTemplateRecord(String id, JsonLdContext context, String accessPolicyId,
            String contractPolicyId,
            @JsonFormat(with = JsonFormat.Feature.ACCEPT_SINGLE_VALUE_AS_ARRAY)
            List<AssetSelectorCriterion> assetsSelector) {
        @JsonProperty("@id")
        public String id() {
            return id;
        }

        @JsonProperty("@context")
        public JsonLdContext context() {
            return context;
        }
    }

    public record ContractDefinitionTemplateResponse(List<ContractDefinitionTemplateRecord> items, JsonNode raw) {
    }

    /**
     * 一次性发布资产、策略、合同定义的聚合请求对象。
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record PublishDataOfferingRequest(AssetUpsertRequest asset,
            PolicyDefinitionRequest policyDefinition,
            @JsonProperty("contractDefinition")
            @JsonFormat(with = JsonFormat.Feature.ACCEPT_SINGLE_VALUE_AS_ARRAY)
            List<ContractDefinitionRequest> contractDefinition) {
    }

    /**
     * 一次性发布后的聚合响应对象。
     */
    public record PublishDataOfferingResponse(String assetId, String policyId, List<String> contractDefinitionIds,
            AssetRecord asset, PolicyDefinitionRecord policyDefinition,
            List<ContractDefinitionRecord> contractDefinitions, JsonNode raw) {
    }

    /**
     * QuerySpec 过滤条件对象。
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record QueryCriterion(String operandLeft, String operator, String operandRight) {
    }

    /**
     * Catalog Request 的 QuerySpec。
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record QuerySpec(
            @JsonProperty("@type") String type,
            Integer offset,
            Integer limit,
            @JsonFormat(with = JsonFormat.Feature.ACCEPT_SINGLE_VALUE_AS_ARRAY)
            List<QueryCriterion> filter) {
    }

    /**
     * 目录请求对象。
     */
    public record CatalogRequest(String counterPartyAddress, String counterPartyId, String counterPartyDid,
            String providerDid, String connectorDid, String protocol, QuerySpec querySpec) {
    }

    /**
     * 目录返回中的资产属性对象。
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CatalogAssetProperties(
            String name,
            String description,
            @JsonProperty("contenttype") String contentType,
            String version,
            String connectorId,
            String connectorName,
            String publisherUserId,
            String publisherOrgId,
            String ownerDeptId) {
    }

    /**
     * 目录返回中的访问服务对象。
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record AccessService(
            @JsonAlias({"endpointURL", "endpointUrl"}) String endpointUrl,
            @JsonAlias({"endpointType", "type"}) String endpointType,
            @JsonAlias({"endpointDescription", "description"}) String endpointDescription) {
    }

    /**
     * 目录返回中的 distribution 对象。
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CatalogDistribution(String format, String type, AccessService accessService) {
    }

    /**
     * 目录返回中的数据集对象。
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CatalogDataset(
            @JsonProperty("@id") String id,
            CatalogAssetProperties properties,
            @JsonAlias({"odrlPolicy", "odrl:hasPolicy"}) Policy odrlPolicy,
            @JsonAlias({"distribution", "dcat:distribution"})
            @JsonFormat(with = JsonFormat.Feature.ACCEPT_SINGLE_VALUE_AS_ARRAY)
            List<CatalogDistribution> distribution) {
    }

    public record CatalogResponse(List<CatalogDataset> datasets, JsonNode raw) {
    }

    /**
     * DSP callback 地址对象。
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record CallbackAddress(
            @JsonProperty("@type") String type,
            Boolean transactional,
            String uri,
            List<String> events) {
    }

    /**
     * 谈判场景下的简化 permission 表达式。
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record NegotiationPermission(String action, String target,
            @JsonFormat(with = JsonFormat.Feature.ACCEPT_SINGLE_VALUE_AS_ARRAY)
            List<PolicyConstraint> constraints) {
    }

    /**
     * 合同谈判请求对象；支持直接传完整 policy，也支持传 offerId + permissions 的简化方式。
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record NegotiationRequest(String counterPartyAddress, String counterPartyDid, String providerDid,
            String providerId, String protocol, String offerId, String assetId, Policy policy,
            @JsonFormat(with = JsonFormat.Feature.ACCEPT_SINGLE_VALUE_AS_ARRAY)
            List<NegotiationPermission> permissions,
            @JsonFormat(with = JsonFormat.Feature.ACCEPT_SINGLE_VALUE_AS_ARRAY)
            List<NegotiationPermission> prohibition,
            @JsonFormat(with = JsonFormat.Feature.ACCEPT_SINGLE_VALUE_AS_ARRAY)
            List<NegotiationPermission> obligation,
            String callbackUrl, List<CallbackAddress> callbackAddresses) {
    }

    /**
     * 谈判详情对象。
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record NegotiationRecord(
            @JsonProperty("@id") String id,
            String state,
            String contractAgreementId,
            String errorDetail,
            @JsonFormat(with = JsonFormat.Feature.ACCEPT_SINGLE_VALUE_AS_ARRAY)
            List<CallbackAddress> callbackAddresses,
            Policy policy) {
    }

    /**
     * 传输目标对象。
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record DataDestination(String type, String baseUrl) {
    }

    /**
     * 传输私有属性对象。
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record TransferPrivateProperties(
            @JsonProperty("tds.business.requesterUserId") String requesterUserId,
            @JsonProperty("tds.business.requesterOrgId") String requesterOrgId,
            @JsonProperty("tds.business.approvalTicket") String approvalTicket,
            @JsonProperty("tds.business.usagePurpose") String usagePurpose) {
    }

    /**
     * 传输发起请求对象。
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record TransferRequest(String assetId, String contractId, String connectorAddress, String connectorDid,
            String providerDid, String counterPartyDid, String protocol, String transferType,
            String destinationUrl, DataDestination dataDestination, TransferPrivateProperties privateProperties,
            String requesterUserId, String requesterOrgId, String approvalTicket, String usagePurpose) {
    }

    /**
     * 传输详情对象。
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record TransferRecord(
            @JsonProperty("@id") String id,
            String state,
            String assetId,
            String contractId,
            String contractAgreementId,
            String connectorAddress,
            String transferType,
            DataDestination dataDestination,
            TransferPrivateProperties privateProperties) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record OnChainStatus(String contractId, String providerDid, String consumerDid, String dataHash,
            String status, Long initiatedAt, Long completedAt, Long updatedAt, String failureReason) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record AuditLogRecord(Long id, String transferId, String contractId, String assetId,
            String transferType, String nodeDid, String connectorId, String connectorName,
            String publisherUserId, String publisherOrgId, String ownerDeptId,
            String requesterUserId, String requesterOrgId, String approvalTicket, String usagePurpose,
            String blockHash, String dataHash, Long dataSizeBytes, String status,
            String errorDetail, String rewardNodeAddress, String rewardNodeDid,
            String createTime, String rawQuery) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ContractStatusResponse(String contractId, OnChainStatus onChain,
            String onChainError, AuditLogRecord localAudit) {
    }

    public record DataExchangeStartRequest(CatalogRequest catalogRequest, NegotiationRequest negotiationRequest,
            TransferRequest transferRequest, BusinessTransferRequest businessTransfer,
            Boolean waitForNegotiation, Long waitForNegotiationSeconds, Long pollIntervalMillis) {
    }

    public record ExchangeStatusRequest(String negotiationId, String transferId, String contractId) {
    }

    /**
     * 交换发起流程中的谈判过程对象，保留 submitted/final 两个阶段。
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record NegotiationProgress(String negotiationId, NegotiationRecord submitted,
            @JsonProperty("final") NegotiationRecord finalState) {
    }

    /**
     * 一次性交换发起响应对象。
     */
    public record DataExchangeStartResponse(String negotiationId, String contractAgreementId, String transferId,
            CatalogResponse catalog, NegotiationProgress negotiation, TransferRecord transfer,
            BusinessTransferRecord businessTransfer, JsonNode raw) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record StatusSummary(String negotiationState, String transferState, String auditStatus,
            String onChainStatus, String settlementStatus, Boolean completed) {
    }

    /**
     * 完整交换状态聚合对象。
     */
    public record DataExchangeStatusResponse(String negotiationId, String transferId, String contractId,
            NegotiationRecord negotiation, TransferRecord transfer, AuditLogRecord transferAudit,
            BusinessTransferRecord businessTransfer, ContractStatusResponse contract,
            StatusSummary statusSummary, JsonNode raw) {
    }

    public record WarehouseTemplateListRequest(String keyword, Boolean includeDisabled, Integer limit) {
    }

    /**
     * 数仓查询模板请求对象。
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record WarehouseTemplateRequest(String templateId, String name, String description, String mode,
            String endpoint, String sqlText, String tableName, String httpMethod, String bodyTemplate,
            Map<String, String> headers, String fileName, String mediaType, Integer timeoutSeconds,
            Integer fetchSize, String nodeDid, String transferType, String parameterExample,
            String parameterDescription, Boolean enabled) {
    }

    /**
     * 数仓查询模板对象。
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record WarehouseTemplateRecord(Long id, String templateId, String name, String description,
            String mode, String endpoint, String sqlText, String tableName, String httpMethod,
            String bodyTemplate, String headersJson, Map<String, String> headers, String fileName,
            String mediaType, Integer timeoutSeconds, Integer fetchSize, String nodeDid,
            String transferType, String parameterExample, String parameterDescription,
            Boolean enabled, String source, Boolean editable, String createTime, String updateTime) {
    }

    public record WarehouseTemplateListResponse(Boolean editable, String sourceOfTruth,
            List<WarehouseTemplateRecord> items, JsonNode raw) {
    }

    public record WarehouseBootstrapResponse(Boolean bootstrapped, Integer insertedCount, Integer updatedCount,
            JsonNode raw) {
    }

    private JsonNode normalizeArray(JsonNode node) {
        if (node == null || node.isNull() || node.isMissingNode()) {
            return objectMapper.createArrayNode();
        }
        if (node.isArray()) {
            return node;
        }
        var array = objectMapper.createArrayNode();
        array.add(node);
        return array;
    }
}
