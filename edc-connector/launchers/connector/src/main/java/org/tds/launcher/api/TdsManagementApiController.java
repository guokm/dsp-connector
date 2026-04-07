package org.tds.launcher.api;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.tds.contract.DataContractOnChainService;
import org.tds.contract.OnChainTransferStatus;
import org.tds.core.bcos.BcosClientService;
import org.tds.identity.DidService;
import org.tds.identity.model.DidDocument;
import org.tds.notary.TransferAuditService;
import org.tds.notary.audit.AuditLog;
import org.tds.token.TokenLedgerRecord;
import org.tds.token.TokenRewardService;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Path("/tds")
@Produces(MediaType.APPLICATION_JSON)
public class TdsManagementApiController {
    private final BcosClientService bcosClientService;
    private final DidService didService;
    private final DataContractOnChainService contractService;
    private final TransferAuditService auditService;
    private final TokenRewardService tokenRewardService;
    private final String localDid;

    public TdsManagementApiController(BcosClientService bcosClientService, DidService didService,
            DataContractOnChainService contractService, TransferAuditService auditService,
            TokenRewardService tokenRewardService, String localDid) {
        this.bcosClientService = bcosClientService;
        this.didService = didService;
        this.contractService = contractService;
        this.auditService = auditService;
        this.tokenRewardService = tokenRewardService;
        this.localDid = localDid;
    }

    @GET
    @Path("/status")
    public Response status() {
        var body = new LinkedHashMap<String, Object>();
        body.put("blockchain", blockchainStatus());
        body.put("did", didStatus());
        body.put("contractAnchoring", serviceStatus(contractService != null && contractService.isReady(), "DataContractNotary"));
        body.put("audit", serviceStatus(auditService != null, "TransferAuditService"));
        body.put("token", serviceStatus(tokenRewardService != null && tokenRewardService.isChainReady(), "IncentiveToken"));
        return Response.ok(body).build();
    }

    @GET
    @Path("/dids/{did}")
    public Response resolveDid(@PathParam("did") String did) {
        if (didService == null) {
            return unavailable("DidService is not registered");
        }

        var result = didService.resolve(did);
        if (result.succeeded()) {
            return Response.ok(Map.of(
                    "ready", didService.isReady(),
                    "document", mapDid(result.getContent())
            )).build();
        }
        return failure(result.getFailureDetail(), Response.Status.NOT_FOUND);
    }

    @GET
    @Path("/contracts/{contractId}")
    public Response contract(@PathParam("contractId") String contractId) {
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
        return Response.ok(body).build();
    }

    @GET
    @Path("/transfers/{transferId}")
    public Response transfer(@PathParam("transferId") String transferId) {
        if (auditService == null) {
            return unavailable("TransferAuditService is not registered");
        }

        var auditLog = auditService.findLatestAudit(transferId, null, null);
        if (auditLog == null) {
            return failure("No audit log found for transferId=" + transferId, Response.Status.NOT_FOUND);
        }
        return Response.ok(mapAudit(auditLog)).build();
    }

    @GET
    @Path("/tokens")
    public Response tokens(@QueryParam("nodeAddress") String nodeAddress,
            @DefaultValue("20") @QueryParam("limit") int limit) {
        if (tokenRewardService == null) {
            return unavailable("TokenRewardService is not registered");
        }

        var body = new LinkedHashMap<String, Object>();
        body.put("nodeAddress", nodeAddress == null ? "" : nodeAddress);
        body.put("recentRewards", tokenRewardService.findRecentRewards(nodeAddress, limit).stream().map(this::mapReward).toList());
        if (nodeAddress != null && !nodeAddress.isBlank()) {
            body.put("balance", tokenRewardService.queryBalance(nodeAddress));
        }
        return Response.ok(body).build();
    }

    @GET
    @Path("/tokens/{nodeAddress}")
    public Response token(@PathParam("nodeAddress") String nodeAddress) {
        if (tokenRewardService == null) {
            return unavailable("TokenRewardService is not registered");
        }

        var body = new LinkedHashMap<String, Object>();
        body.put("nodeAddress", nodeAddress);
        body.put("balance", tokenRewardService.queryBalance(nodeAddress));
        body.put("recentRewards", tokenRewardService.findRecentRewards(nodeAddress, 20).stream().map(this::mapReward).toList());
        return Response.ok(body).build();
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
        return Response.ok(buildPolicyDefinitionTemplate(policyId, purpose, region, consumerDid, validFrom, validUntil)).build();
    }

    @GET
    @Path("/templates/contract-definition")
    public Response contractDefinitionTemplate(
            @DefaultValue("contractdef-custom-demo") @QueryParam("definitionId") String definitionId,
            @DefaultValue("policy-custom-demo") @QueryParam("accessPolicyId") String accessPolicyId,
            @DefaultValue("policy-custom-demo") @QueryParam("contractPolicyId") String contractPolicyId,
            @QueryParam("assetId") String assetId) {
        return Response.ok(buildContractDefinitionTemplate(definitionId, accessPolicyId, contractPolicyId, assetId)).build();
    }

    private Map<String, Object> blockchainStatus() {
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
        var body = new LinkedHashMap<String, Object>();
        body.put("ready", didService != null && didService.isReady());
        body.put("localDid", localDid);
        return body;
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
        body.put("transferType", auditLog.getTransferType());
        body.put("nodeDid", auditLog.getNodeDid());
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

    private Response unavailable(String message) {
        return failure(message, Response.Status.SERVICE_UNAVAILABLE);
    }

    private Response failure(String message, Response.Status status) {
        return Response.status(status).entity(Map.of("error", message)).build();
    }

    private Map<String, Object> buildPolicyDefinitionTemplate(String policyId, String purpose, String region,
            String consumerDid, String validFrom, String validUntil) {
        var constraints = new java.util.ArrayList<Map<String, Object>>();
        addConstraint(constraints, "purpose", purpose);
        addConstraint(constraints, "region", region);
        addConstraint(constraints, "consumerDid", consumerDid);
        addConstraint(constraints, "validFrom", validFrom);
        addConstraint(constraints, "validUntil", validUntil);

        var permission = new LinkedHashMap<String, Object>();
        permission.put("odrl:action", Map.of("odrl:type", "use"));
        if (!constraints.isEmpty()) {
            permission.put("odrl:constraint", constraints);
        }

        var policy = new LinkedHashMap<String, Object>();
        policy.put("@type", "odrl:Set");
        policy.put("odrl:permission", List.of(permission));

        var payload = new LinkedHashMap<String, Object>();
        payload.put("@context", Map.of(
                "edc", "https://w3id.org/edc/v0.0.1/ns/",
                "odrl", "http://www.w3.org/ns/odrl/2/"));
        payload.put("@id", policyId);
        payload.put("policy", policy);
        return payload;
    }

    private Map<String, Object> buildContractDefinitionTemplate(String definitionId, String accessPolicyId,
            String contractPolicyId, String assetId) {
        var selector = new LinkedHashMap<String, Object>();
        selector.put("operandLeft", "https://w3id.org/edc/v0.0.1/ns/id");
        selector.put("operator", "=");
        selector.put("operandRight", assetId == null || assetId.isBlank() ? "asset-id-here" : assetId);

        var payload = new LinkedHashMap<String, Object>();
        payload.put("@context", Map.of("edc", "https://w3id.org/edc/v0.0.1/ns/"));
        payload.put("@id", definitionId);
        payload.put("accessPolicyId", accessPolicyId);
        payload.put("contractPolicyId", contractPolicyId);
        payload.put("assetsSelector", List.of(selector));
        return payload;
    }

    private void addConstraint(List<Map<String, Object>> constraints, String key, String value) {
        if (value == null || value.isBlank()) {
            return;
        }

        var leftOperand = new LinkedHashMap<String, Object>();
        leftOperand.put("@id", "edc:" + key);

        var rightOperand = new LinkedHashMap<String, Object>();
        rightOperand.put("@value", value);

        var constraint = new LinkedHashMap<String, Object>();
        constraint.put("odrl:leftOperand", leftOperand);
        constraint.put("odrl:operator", Map.of("@id", "odrl:eq"));
        constraint.put("odrl:rightOperand", rightOperand);
        constraints.add(constraint);
    }
}
