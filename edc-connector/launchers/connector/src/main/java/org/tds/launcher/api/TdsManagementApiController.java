package org.tds.launcher.api;

import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.edc.spi.types.TypeManager;
import org.tds.contract.DataContractOnChainService;
import org.tds.contract.OnChainTransferStatus;
import org.tds.core.bcos.BcosClientService;
import org.tds.identity.DidService;
import org.tds.identity.model.DidDocument;
import org.tds.notary.TransferAuditService;
import org.tds.notary.audit.AuditLog;
import org.tds.notary.business.BusinessUsageService;
import org.tds.notary.business.PlatformUsageRecord;
import org.tds.token.TokenLedgerRecord;
import org.tds.token.TokenRewardService;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

@Path("/tds")
@Produces(MediaType.APPLICATION_JSON)
public class TdsManagementApiController {
    private final Supplier<BcosClientService> bcosClientServiceSupplier;
    private final Supplier<DidService> didServiceSupplier;
    private final Supplier<DataContractOnChainService> contractServiceSupplier;
    private final Supplier<TransferAuditService> auditServiceSupplier;
    private final Supplier<BusinessUsageService> businessUsageServiceSupplier;
    private final Supplier<TokenRewardService> tokenRewardServiceSupplier;
    private final boolean tokenEnabled;
    private final String localDid;
    private final TypeManager typeManager;

    public TdsManagementApiController(Supplier<BcosClientService> bcosClientServiceSupplier,
            Supplier<DidService> didServiceSupplier,
            Supplier<DataContractOnChainService> contractServiceSupplier,
            Supplier<TransferAuditService> auditServiceSupplier,
            Supplier<BusinessUsageService> businessUsageServiceSupplier,
            Supplier<TokenRewardService> tokenRewardServiceSupplier,
            boolean tokenEnabled,
            String localDid, TypeManager typeManager) {
        this.bcosClientServiceSupplier = bcosClientServiceSupplier;
        this.didServiceSupplier = didServiceSupplier;
        this.contractServiceSupplier = contractServiceSupplier;
        this.auditServiceSupplier = auditServiceSupplier;
        this.businessUsageServiceSupplier = businessUsageServiceSupplier;
        this.tokenRewardServiceSupplier = tokenRewardServiceSupplier;
        this.tokenEnabled = tokenEnabled;
        this.localDid = localDid;
        this.typeManager = typeManager;
    }

    @GET
    @Path("/status")
    public Response status() {
        var contractService = contractService();
        var auditService = auditService();
        var businessUsageService = businessUsageService();
        var tokenRewardService = tokenRewardService();
        var body = new LinkedHashMap<String, Object>();
        body.put("blockchain", blockchainStatus());
        body.put("did", didStatus());
        body.put("contractAnchoring", serviceStatus(contractService != null && contractService.isReady(), "DataContractNotary"));
        body.put("audit", serviceStatus(auditService != null, "TransferAuditService"));
        body.put("businessLedger", serviceStatus(businessUsageService != null && businessUsageService.isEnabled(), "BusinessUsageService"));
        body.put("token", serviceStatus(tokenRewardService != null && tokenRewardService.isChainReady(), "IncentiveToken"));
        return json(body);
    }

    @GET
    @Path("/dids/{did}")
    public Response resolveDid(@PathParam("did") String did) {
        var didService = didService();
        if (didService == null) {
            return unavailable("DidService is not registered");
        }

        var result = didService.resolve(did);
        if (result.succeeded()) {
            return json(Map.of(
                    "ready", didService.isReady(),
                    "document", mapDid(result.getContent())
            ));
        }
        return failure(result.getFailureDetail(), Response.Status.NOT_FOUND);
    }

    @GET
    @Path("/contracts/{contractId}")
    public Response contract(@PathParam("contractId") String contractId) {
        var contractService = contractService();
        var auditService = auditService();
        var body = new LinkedHashMap<String, Object>();
        body.put("contractId", contractId);

        if (contractService != null) {
            var chainResult = contractService.queryTransferStatus(contractId);
            if (chainResult.succeeded()) {
                body.put("onChain", mapOnChain(chainResult.getContent()));
            } else {
                body.put("onChainError", chainResult.getFailureDetail());
            }
        } else {
            body.put("onChainError", "DataContractOnChainService is unavailable");
        }

        var auditLog = auditService != null ? auditService.findLatestAudit(null, null, contractId) : null;
        body.put("localAudit", auditLog == null ? null : mapAudit(auditLog));
        return json(body);
    }

    @GET
    @Path("/transfers/{transferId}")
    public Response transfer(@PathParam("transferId") String transferId) {
        var auditService = auditService();
        if (auditService == null) {
            return unavailable("TransferAuditService is not registered");
        }

        var auditLog = auditService.findLatestAudit(transferId, null, null);
        if (auditLog == null) {
            return failure("No audit log found for transferId=" + transferId, Response.Status.NOT_FOUND);
        }
        return json(mapAudit(auditLog));
    }

    @POST
    @Path("/business/transfers")
    @Consumes(MediaType.APPLICATION_JSON)
    public Response recordTransferContext(BusinessTransferContextRequest request) {
        var businessUsageService = businessUsageService();
        if (businessUsageService == null) {
            return unavailable("BusinessUsageService is not registered");
        }
        if (request == null || request.getTransferId() == null || request.getTransferId().isBlank()) {
            return failure("transferId is required", Response.Status.BAD_REQUEST);
        }

        var record = new PlatformUsageRecord();
        record.setTransferId(request.getTransferId());
        record.setContractId(request.getContractId());
        record.setAssetId(request.getAssetId());
        record.setRequesterUserId(request.getRequesterUserId());
        record.setRequesterOrgId(request.getRequesterOrgId());
        record.setApprovalTicket(request.getApprovalTicket());
        record.setUsagePurpose(request.getUsagePurpose());

        var result = businessUsageService.recordTransferContext(record);
        if (result.failed()) {
            return failure(result.getFailureDetail(), Response.Status.BAD_REQUEST);
        }
        return json(mapUsage(result.getContent()));
    }

    @GET
    @Path("/business/transfers/{transferId}")
    public Response businessTransfer(@PathParam("transferId") String transferId) {
        var businessUsageService = businessUsageService();
        if (businessUsageService == null) {
            return unavailable("BusinessUsageService is not registered");
        }

        var record = businessUsageService.findByTransferId(transferId);
        if (record == null) {
            return failure("No business usage ledger found for transferId=" + transferId, Response.Status.NOT_FOUND);
        }
        return json(mapUsage(record));
    }

    @GET
    @Path("/business/settlements")
    public Response settlements(
            @QueryParam("publisherUserId") String publisherUserId,
            @QueryParam("requesterUserId") String requesterUserId,
            @DefaultValue("20") @QueryParam("limit") int limit) {
        var businessUsageService = businessUsageService();
        if (businessUsageService == null) {
            return unavailable("BusinessUsageService is not registered");
        }

        return json(Map.of(
                "publisherUserId", publisherUserId == null ? "" : publisherUserId,
                "requesterUserId", requesterUserId == null ? "" : requesterUserId,
                "items", businessUsageService.findRecent(publisherUserId, requesterUserId, limit).stream().map(this::mapUsage).toList()
        ));
    }

    @GET
    @Path("/tokens")
    public Response tokens(@QueryParam("nodeAddress") String nodeAddress,
            @DefaultValue("20") @QueryParam("limit") int limit) {
        var tokenRewardService = tokenRewardService();
        if (tokenRewardService == null) {
            return json(tokenUnavailableBody(nodeAddress, false));
        }

        var body = new LinkedHashMap<String, Object>();
        body.put("nodeAddress", nodeAddress == null ? "" : nodeAddress);
        body.put("enabled", tokenEnabled);
        body.put("ready", tokenRewardService.isChainReady());
        body.put("recentRewards", tokenRewardService.findRecentRewards(nodeAddress, limit).stream().map(this::mapReward).toList());
        if (nodeAddress != null && !nodeAddress.isBlank()) {
            body.put("balance", tokenRewardService.queryBalance(nodeAddress));
        }
        return json(body);
    }

    @GET
    @Path("/tokens/{nodeAddress}")
    public Response token(@PathParam("nodeAddress") String nodeAddress) {
        var tokenRewardService = tokenRewardService();
        if (tokenRewardService == null) {
            return json(tokenUnavailableBody(nodeAddress, true));
        }

        var body = new LinkedHashMap<String, Object>();
        body.put("nodeAddress", nodeAddress);
        body.put("enabled", tokenEnabled);
        body.put("ready", tokenRewardService.isChainReady());
        body.put("balance", tokenRewardService.queryBalance(nodeAddress));
        body.put("recentRewards", tokenRewardService.findRecentRewards(nodeAddress, 20).stream().map(this::mapReward).toList());
        return json(body);
    }

    @GET
    @Path("/persistence")
    public Response persistence() {
        var body = new LinkedHashMap<String, Object>();
        body.put("controlPlane", Map.of(
                "database", "tds-edc-postgres",
                "engine", "PostgreSQL",
                "schema", "public",
                "databaseName", "tds_edc",
                "stores", List.of(
                        store("assets", "EDC AssetIndex SQL store"),
                        store("policyDefinitions", "EDC PolicyDefinition SQL store"),
                        store("contractDefinitions", "EDC ContractDefinition SQL store"),
                        store("contractNegotiations", "EDC ContractNegotiation SQL store"),
                        store("transferProcesses", "EDC TransferProcess SQL store"),
                        store("edrs", "EDC EDR SQL store"),
                        store("accessTokenData", "EDC AccessTokenData SQL store"))));
        body.put("auditAndRewards", Map.of(
                "database", "tds-mysql",
                "engine", "MySQL",
                "databaseName", "tds_audit",
                "tables", List.of(
                        store("audit_log", "Local transfer audit cache and reconciliation ledger"),
                        store("token_ledger", "Reward settlement ledger and tx history"),
                        store("platform_usage_ledger", "Business publish/use/settlement ledger for platform accounts"))));
        body.put("blockchain", Map.of(
                "network", "FISCO BCOS",
                "contracts", List.of(
                        store("DIDRegistry", "DID identities and service endpoints"),
                        store("DataContractNotary", "Contract anchoring and transfer state"),
                        store("IncentiveToken", "TDST balance and on-chain reward minting"))));
        return json(body);
    }

    @GET
    @Path("/templates/policy")
    public Response policyTemplate(
            @DefaultValue("policy-custom-demo") @QueryParam("policyId") String policyId,
            @QueryParam("purpose") String purpose,
            @QueryParam("region") String region,
            @QueryParam("consumerDid") String consumerDid,
            @QueryParam("validFrom") String validFrom,
            @QueryParam("validUntil") String validUntil) {
        return json(buildPolicyDefinitionTemplate(policyId, purpose, region, consumerDid, validFrom, validUntil));
    }

    @GET
    @Path("/templates/contract-definition")
    public Response contractDefinitionTemplate(
            @DefaultValue("contractdef-custom-demo") @QueryParam("definitionId") String definitionId,
            @DefaultValue("policy-custom-demo") @QueryParam("accessPolicyId") String accessPolicyId,
            @DefaultValue("policy-custom-demo") @QueryParam("contractPolicyId") String contractPolicyId,
            @QueryParam("assetId") String assetId) {
        return json(buildContractDefinitionTemplate(definitionId, accessPolicyId, contractPolicyId, assetId));
    }

    private Map<String, Object> blockchainStatus() {
        var bcosClientService = bcosClientService();
        var body = new LinkedHashMap<String, Object>();
        body.put("enabled", bcosClientService != null && bcosClientService.isEnabled());
        body.put("ready", bcosClientService != null && bcosClientService.isReady());
        body.put("peer", bcosClientService == null ? "" : bcosClientService.getPeerIpPort());
        body.put("group", bcosClientService == null ? "" : bcosClientService.getGroup());
        body.put("certPath", bcosClientService == null ? "" : bcosClientService.getCertPath());
        body.put("keyStoreDir", bcosClientService == null ? "" : bcosClientService.getKeyStoreDir());
        body.put("smCrypto", bcosClientService != null && bcosClientService.isSmCrypto());
        body.put("lastError", bcosClientService == null ? "" : bcosClientService.getLastError());
        return body;
    }

    private Map<String, Object> didStatus() {
        var didService = didService();
        var body = new LinkedHashMap<String, Object>();
        body.put("ready", didService != null && didService.isReady());
        body.put("localDid", localDid);
        return body;
    }

    private BcosClientService bcosClientService() {
        return bcosClientServiceSupplier == null ? null : bcosClientServiceSupplier.get();
    }

    private DidService didService() {
        return didServiceSupplier == null ? null : didServiceSupplier.get();
    }

    private DataContractOnChainService contractService() {
        return contractServiceSupplier == null ? null : contractServiceSupplier.get();
    }

    private TransferAuditService auditService() {
        return auditServiceSupplier == null ? null : auditServiceSupplier.get();
    }

    private BusinessUsageService businessUsageService() {
        return businessUsageServiceSupplier == null ? null : businessUsageServiceSupplier.get();
    }

    private TokenRewardService tokenRewardService() {
        return tokenRewardServiceSupplier == null ? null : tokenRewardServiceSupplier.get();
    }

    private Map<String, Object> serviceStatus(boolean ready, String name) {
        var body = new LinkedHashMap<String, Object>();
        body.put("service", name);
        body.put("ready", ready);
        return body;
    }

    private Map<String, Object> mapDid(DidDocument document) {
        var body = new LinkedHashMap<String, Object>();
        body.put("did", document.getDid());
        body.put("controller", document.getController());
        body.put("serviceEndpoint", document.getServiceEndpoint());
        body.put("publicKeyBase64", document.getPublicKeyBase64());
        body.put("created", document.getCreated());
        body.put("updated", document.getUpdated());
        body.put("active", document.isActive());
        return body;
    }

    private Map<String, Object> mapOnChain(OnChainTransferStatus status) {
        var body = new LinkedHashMap<String, Object>();
        body.put("contractId", status.contractId());
        body.put("providerDid", status.providerDid());
        body.put("consumerDid", status.consumerDid());
        body.put("dataHash", status.dataHash());
        body.put("status", status.statusLabel());
        body.put("initiatedAt", status.initiatedAt());
        body.put("completedAt", status.completedAt());
        body.put("updatedAt", status.updatedAt());
        body.put("failureReason", status.failureReason());
        return body;
    }

    private Map<String, Object> mapAudit(AuditLog auditLog) {
        var body = new LinkedHashMap<String, Object>();
        body.put("id", auditLog.getId());
        body.put("transferId", auditLog.getTransferId());
        body.put("contractId", auditLog.getContractId());
        body.put("assetId", auditLog.getAssetId());
        body.put("transferType", auditLog.getTransferType());
        body.put("nodeDid", auditLog.getNodeDid());
        body.put("publisherUserId", auditLog.getPublisherUserId());
        body.put("publisherOrgId", auditLog.getPublisherOrgId());
        body.put("ownerDeptId", auditLog.getOwnerDeptId());
        body.put("requesterUserId", auditLog.getRequesterUserId());
        body.put("requesterOrgId", auditLog.getRequesterOrgId());
        body.put("approvalTicket", auditLog.getApprovalTicket());
        body.put("usagePurpose", auditLog.getUsagePurpose());
        body.put("blockHash", auditLog.getBlockHash());
        body.put("dataHash", auditLog.getDataHash());
        body.put("dataSizeBytes", auditLog.getDataSizeBytes());
        body.put("status", auditLog.getStatus());
        body.put("errorDetail", auditLog.getErrorDetail());
        body.put("rewardNodeAddress", auditLog.getRewardNodeAddress());
        body.put("rewardNodeDid", auditLog.getRewardNodeDid());
        body.put("createTime", auditLog.getCreateTime());
        body.put("rawQuery", auditLog.getRawQuery());
        return body;
    }

    private Map<String, Object> mapReward(TokenLedgerRecord reward) {
        var body = new LinkedHashMap<String, Object>();
        body.put("id", reward.getId());
        body.put("rewardId", reward.getRewardId());
        body.put("contractId", reward.getContractId());
        body.put("nodeAddress", reward.getNodeAddress());
        body.put("nodeDid", reward.getNodeDid());
        body.put("rewardAmount", reward.getRewardAmount());
        body.put("dataSizeBytes", reward.getDataSizeBytes());
        body.put("txHash", reward.getTxHash());
        body.put("status", reward.getStatus());
        body.put("createTime", reward.getCreateTime());
        return body;
    }

    private Map<String, Object> mapUsage(PlatformUsageRecord record) {
        var body = new LinkedHashMap<String, Object>();
        body.put("id", record.getId());
        body.put("transferId", record.getTransferId());
        body.put("contractId", record.getContractId());
        body.put("assetId", record.getAssetId());
        body.put("publisherUserId", record.getPublisherUserId());
        body.put("publisherOrgId", record.getPublisherOrgId());
        body.put("ownerDeptId", record.getOwnerDeptId());
        body.put("requesterUserId", record.getRequesterUserId());
        body.put("requesterOrgId", record.getRequesterOrgId());
        body.put("approvalTicket", record.getApprovalTicket());
        body.put("usagePurpose", record.getUsagePurpose());
        body.put("providerNodeDid", record.getProviderNodeDid());
        body.put("rewardNodeAddress", record.getRewardNodeAddress());
        body.put("rewardNodeDid", record.getRewardNodeDid());
        body.put("dataHash", record.getDataHash());
        body.put("dataSizeBytes", record.getDataSizeBytes());
        body.put("transferStatus", record.getTransferStatus());
        body.put("rewardStatus", record.getRewardStatus());
        body.put("rewardAmount", record.getRewardAmount());
        body.put("rewardTxHash", record.getRewardTxHash());
        body.put("createTime", record.getCreateTime());
        body.put("updateTime", record.getUpdateTime());
        return body;
    }

    private Response unavailable(String message) {
        return failure(message, Response.Status.SERVICE_UNAVAILABLE);
    }

    private Map<String, Object> tokenUnavailableBody(String nodeAddress, boolean includeBalance) {
        var body = new LinkedHashMap<String, Object>();
        body.put("nodeAddress", nodeAddress == null ? "" : nodeAddress);
        body.put("enabled", tokenEnabled);
        body.put("ready", false);
        body.put("service", "IncentiveToken");
        body.put("recentRewards", List.of());
        if (includeBalance || (nodeAddress != null && !nodeAddress.isBlank())) {
            body.put("balance", null);
        }
        body.put("message", tokenEnabled
                ? "TokenRewardService is not registered"
                : "Token incentive is disabled. Set tds.token.enabled=true after IncentiveToken is deployed.");
        return body;
    }

    private Response failure(String message, Response.Status status) {
        return json(status, Map.of("error", message));
    }

    private Response json(Object body) {
        return Response.ok(serialize(body), MediaType.APPLICATION_JSON).build();
    }

    private Response json(Response.Status status, Object body) {
        return Response.status(status).entity(serialize(body)).type(MediaType.APPLICATION_JSON).build();
    }

    private String serialize(Object body) {
        if (typeManager != null) {
            return typeManager.writeValueAsString(body);
        }
        try {
            return new com.fasterxml.jackson.databind.ObjectMapper().findAndRegisterModules().writeValueAsString(body);
        } catch (com.fasterxml.jackson.core.JsonProcessingException exception) {
            return "{\"error\":\"failed to serialize payload\"}";
        }
    }

    private Object buildPolicyDefinitionTemplate(String policyId, String purpose, String region,
            String consumerDid, String validFrom, String validUntil) {
        var baseConstraints = new java.util.ArrayList<Map<String, Object>>();
        addConstraint(baseConstraints, "purpose", purpose, "odrl:eq");
        addConstraint(baseConstraints, "region", region, "odrl:eq");
        addConstraint(baseConstraints, "validFrom", validFrom, "odrl:gteq");
        addConstraint(baseConstraints, "validUntil", validUntil, "odrl:lteq");

        var permissions = new java.util.ArrayList<Map<String, Object>>();
        var consumerDids = parseDelimitedValues(consumerDid);
        if (!consumerDids.isEmpty()) {
            for (var did : consumerDids) {
                var constraints = new java.util.ArrayList<>(baseConstraints);
                addConstraint(constraints, "consumerDid", did, "odrl:eq");
                permissions.add(buildPermission(constraints));
            }
        } else if (!baseConstraints.isEmpty()) {
            permissions.add(buildPermission(baseConstraints));
        }

        var policy = new LinkedHashMap<String, Object>();
        policy.put("@type", "odrl:Set");
        policy.put("odrl:permission", permissions);

        var payload = new LinkedHashMap<String, Object>();
        payload.put("@context", Map.of(
                "edc", "https://w3id.org/edc/v0.0.1/ns/",
                "odrl", "http://www.w3.org/ns/odrl/2/"));
        payload.put("@id", policyId);
        payload.put("policy", policy);
        return payload;
    }

    private Object buildContractDefinitionTemplate(String definitionId, String accessPolicyId,
            String contractPolicyId, String assetId) {
        var assetIds = parseDelimitedValues(assetId);
        if (assetIds.isEmpty()) {
            assetIds = List.of("asset-id-here");
        }

        var payloads = new java.util.ArrayList<Map<String, Object>>();
        for (int index = 0; index < assetIds.size(); index++) {
            var currentAssetId = assetIds.get(index);
            var selector = new LinkedHashMap<String, Object>();
            selector.put("operandLeft", "https://w3id.org/edc/v0.0.1/ns/id");
            selector.put("operator", "=");
            selector.put("operandRight", currentAssetId);

            var payload = new LinkedHashMap<String, Object>();
            payload.put("@context", Map.of("edc", "https://w3id.org/edc/v0.0.1/ns/"));
            payload.put("@id", assetIds.size() > 1 ? definitionId + "-" + sanitizeIdSegment(currentAssetId, index + 1) : definitionId);
            payload.put("accessPolicyId", accessPolicyId);
            payload.put("contractPolicyId", contractPolicyId);
            payload.put("assetsSelector", List.of(selector));
            payloads.add(payload);
        }

        return payloads.size() == 1 ? payloads.get(0) : payloads;
    }

    private Map<String, Object> buildPermission(List<Map<String, Object>> constraints) {
        var permission = new LinkedHashMap<String, Object>();
        permission.put("odrl:action", Map.of("odrl:type", "use"));
        if (!constraints.isEmpty()) {
            permission.put("odrl:constraint", constraints);
        }
        return permission;
    }

    private void addConstraint(List<Map<String, Object>> constraints, String key, String value, String operator) {
        if (value == null || value.isBlank()) {
            return;
        }

        var leftOperand = new LinkedHashMap<String, Object>();
        leftOperand.put("@id", "edc:" + key);

        var rightOperand = new LinkedHashMap<String, Object>();
        rightOperand.put("@value", value);

        var constraint = new LinkedHashMap<String, Object>();
        constraint.put("odrl:leftOperand", leftOperand);
        constraint.put("odrl:operator", Map.of("@id", operator));
        constraint.put("odrl:rightOperand", rightOperand);
        constraints.add(constraint);
    }

    private List<String> parseDelimitedValues(String raw) {
        if (raw == null || raw.isBlank()) {
            return List.of();
        }

        return java.util.Arrays.stream(raw.split("[,\\n]+"))
                .map(String::trim)
                .filter(value -> !value.isBlank())
                .toList();
    }

    private String sanitizeIdSegment(String rawValue, int fallbackIndex) {
        var normalized = rawValue == null ? "" : rawValue.trim().replaceAll("[^A-Za-z0-9._-]+", "-").replaceAll("^-+|-+$", "");
        return normalized.isBlank() ? "asset-" + fallbackIndex : normalized;
    }

    private Map<String, Object> store(String name, String description) {
        return Map.of(
                "name", name,
                "description", description);
    }
}
