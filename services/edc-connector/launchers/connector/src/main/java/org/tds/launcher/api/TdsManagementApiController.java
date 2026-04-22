package org.tds.launcher.api;

import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.edc.spi.result.ServiceResult;
import org.eclipse.edc.spi.types.TypeManager;
import org.tds.contract.DataContractOnChainService;
import org.tds.contract.OnChainTransferStatus;
import org.tds.core.bcos.BcosClientService;
import org.tds.directory.NodeDirectoryRecord;
import org.tds.directory.NodeDirectoryService;
import org.tds.exchange.ExchangeEventRecord;
import org.tds.exchange.ExchangeEventService;
import org.tds.identity.DidService;
import org.tds.identity.client.IdentityCredentialRecord;
import org.tds.identity.client.IdentityProfileRecord;
import org.tds.identity.client.IdentityServiceClient;
import org.tds.identity.client.IdentityServiceHttpResponse;
import org.tds.identity.client.IdentityServiceStatus;
import org.tds.identity.model.DidDocument;
import org.tds.notary.TransferAuditService;
import org.tds.notary.audit.AuditLog;
import org.tds.notary.business.BusinessUsageService;
import org.tds.notary.business.PlatformUsageRecord;
import org.tds.token.TokenLedgerRecord;
import org.tds.token.TokenRewardService;
import org.tds.warehouse.WarehouseTemplateRecord;
import org.tds.warehouse.WarehouseTemplateService;
import org.tds.wallet.client.WalletServiceClient;
import org.tds.wallet.client.WalletServiceHttpResponse;
import org.tds.wallet.client.WalletServiceStatus;
import org.tds.wallet.client.WalletSettlementOutcome;
import org.tds.wallet.client.WalletSettlementRequest;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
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
    private final Supplier<NodeDirectoryService> nodeDirectoryServiceSupplier;
    private final Supplier<WarehouseTemplateService> warehouseTemplateServiceSupplier;
    private final Supplier<WalletServiceClient> walletServiceClientSupplier;
    private final Supplier<IdentityServiceClient> identityServiceClientSupplier;
    private final Supplier<ExchangeEventService> exchangeEventServiceSupplier;
    private final boolean tokenEnabled;
    private final String localParticipantId;
    private final String localDid;
    private final String localPublicKeyBase64;
    private final String localServiceEndpoint;
    private final String managementAuthMode;
    private final String managementAuthContext;
    private final String managementAuthJwksUrl;
    private final String managementAuthAudience;
    private final String protocolIdentityMode;
    private final boolean strictIdentityBootstrap;
    private final boolean businessAuthEnabled;
    private final String businessAuthMode;
    private final String businessAuthIssuer;
    private final String businessAuthJwksUrl;
    private final String businessAuthUserHeader;
    private final String businessAuthOrgHeader;
    private final String businessAuthRolesHeader;
    private final String businessAuthConnectorHeader;
    private final String businessAuthApiKeyHeader;
    private final List<String> businessAuthSkipPaths;
    private final boolean productionMode;
    private final boolean strictDidNegotiation;
    private final boolean strictIdentityNegotiation;
    private final boolean warehouseInlineAllowed;
    private final boolean stateSchemaAutocreate;
    private final TypeManager typeManager;

    public TdsManagementApiController(Supplier<BcosClientService> bcosClientServiceSupplier,
            Supplier<DidService> didServiceSupplier,
            Supplier<DataContractOnChainService> contractServiceSupplier,
            Supplier<TransferAuditService> auditServiceSupplier,
            Supplier<BusinessUsageService> businessUsageServiceSupplier,
            Supplier<TokenRewardService> tokenRewardServiceSupplier,
            Supplier<NodeDirectoryService> nodeDirectoryServiceSupplier,
            Supplier<WarehouseTemplateService> warehouseTemplateServiceSupplier,
            Supplier<WalletServiceClient> walletServiceClientSupplier,
            Supplier<IdentityServiceClient> identityServiceClientSupplier,
            Supplier<ExchangeEventService> exchangeEventServiceSupplier,
            boolean tokenEnabled,
            String localParticipantId,
            String localDid,
            String localPublicKeyBase64,
            String localServiceEndpoint,
            String managementAuthMode,
            String managementAuthContext,
            String managementAuthJwksUrl,
            String managementAuthAudience,
            String protocolIdentityMode,
            boolean strictIdentityBootstrap,
            boolean businessAuthEnabled,
            String businessAuthMode,
            String businessAuthIssuer,
            String businessAuthJwksUrl,
            String businessAuthUserHeader,
            String businessAuthOrgHeader,
            String businessAuthRolesHeader,
            String businessAuthConnectorHeader,
            String businessAuthApiKeyHeader,
            List<String> businessAuthSkipPaths,
            boolean productionMode,
            boolean strictDidNegotiation,
            boolean strictIdentityNegotiation,
            boolean warehouseInlineAllowed,
            boolean stateSchemaAutocreate,
            TypeManager typeManager) {
        this.bcosClientServiceSupplier = bcosClientServiceSupplier;
        this.didServiceSupplier = didServiceSupplier;
        this.contractServiceSupplier = contractServiceSupplier;
        this.auditServiceSupplier = auditServiceSupplier;
        this.businessUsageServiceSupplier = businessUsageServiceSupplier;
        this.tokenRewardServiceSupplier = tokenRewardServiceSupplier;
        this.nodeDirectoryServiceSupplier = nodeDirectoryServiceSupplier;
        this.warehouseTemplateServiceSupplier = warehouseTemplateServiceSupplier;
        this.walletServiceClientSupplier = walletServiceClientSupplier;
        this.identityServiceClientSupplier = identityServiceClientSupplier;
        this.exchangeEventServiceSupplier = exchangeEventServiceSupplier;
        this.tokenEnabled = tokenEnabled;
        this.localParticipantId = defaultBlank(localParticipantId);
        this.localDid = localDid;
        this.localPublicKeyBase64 = localPublicKeyBase64 == null ? "" : localPublicKeyBase64;
        this.localServiceEndpoint = localServiceEndpoint == null ? "" : localServiceEndpoint;
        this.managementAuthMode = defaultBlank(managementAuthMode);
        this.managementAuthContext = defaultBlank(managementAuthContext);
        this.managementAuthJwksUrl = defaultBlank(managementAuthJwksUrl);
        this.managementAuthAudience = defaultBlank(managementAuthAudience);
        this.protocolIdentityMode = defaultBlank(protocolIdentityMode);
        this.strictIdentityBootstrap = strictIdentityBootstrap;
        this.businessAuthEnabled = businessAuthEnabled;
        this.businessAuthMode = defaultBlank(businessAuthMode);
        this.businessAuthIssuer = defaultBlank(businessAuthIssuer);
        this.businessAuthJwksUrl = defaultBlank(businessAuthJwksUrl);
        this.businessAuthUserHeader = defaultBlank(businessAuthUserHeader);
        this.businessAuthOrgHeader = defaultBlank(businessAuthOrgHeader);
        this.businessAuthRolesHeader = defaultBlank(businessAuthRolesHeader);
        this.businessAuthConnectorHeader = defaultBlank(businessAuthConnectorHeader);
        this.businessAuthApiKeyHeader = defaultBlank(businessAuthApiKeyHeader);
        this.businessAuthSkipPaths = businessAuthSkipPaths == null ? List.of() : List.copyOf(businessAuthSkipPaths);
        this.productionMode = productionMode;
        this.strictDidNegotiation = strictDidNegotiation;
        this.strictIdentityNegotiation = strictIdentityNegotiation;
        this.warehouseInlineAllowed = warehouseInlineAllowed;
        this.stateSchemaAutocreate = stateSchemaAutocreate;
        this.typeManager = typeManager;
    }

    @GET
    @Path("/status")
    public Response status() {
        var contractService = contractService();
        var auditService = auditService();
        var businessUsageService = businessUsageService();
        var tokenRewardService = tokenRewardService();
        var walletServiceClient = walletServiceClient();
        var identityServiceClient = identityServiceClient();
        var exchangeEventService = exchangeEventService();
        var body = new LinkedHashMap<String, Object>();
        body.put("participantId", localParticipantId);
        body.put("localDid", defaultBlank(localDid));
        body.put("blockchain", blockchainStatus());
        body.put("did", didStatus());
        body.put("contractAnchoring", serviceStatus(contractService != null && contractService.isReady(), "DataContractNotary"));
        body.put("audit", serviceStatus(auditService != null, "TransferAuditService"));
        body.put("businessLedger", serviceStatus(businessUsageService != null && businessUsageService.isEnabled(), "BusinessUsageService"));
        body.put("token", serviceStatus(tokenRewardService != null && tokenRewardService.isChainReady(), "IncentiveToken"));
        body.put("wallet", walletStatus(walletServiceClient));
        body.put("identityIssuer", identityIssuerStatus(identityServiceClient));
        body.put("exchangeEvents", serviceStatus(exchangeEventService != null && exchangeEventService.isEnabled(), "ExchangeEventService"));
        body.put("identity", identityStatus());
        return json(body);
    }

    @GET
    @Path("/production-readiness")
    public Response productionReadiness() {
        var checks = new java.util.ArrayList<Map<String, Object>>();
        checks.add(productionCheck(
                "production-mode",
                "生产模式开关",
                productionMode,
                "tds.production-mode=true",
                "启用 tds.production-mode=true 后，Connector 会在启动时拒绝明显不安全的生产配置。"));
        checks.add(productionCheck(
                "management-auth",
                "管理面认证",
                isProductionManagementAuthConfigured(),
                "managementAuthMode=" + firstNonBlank(managementAuthMode, "none"),
                "生产环境必须使用 EDC tokenbased/delegated 认证，不能继续依赖 legacy x-api-key。"));
        checks.add(productionCheck(
                "protocol-identity",
                "DSP 协议身份",
                !"iam-mock".equalsIgnoreCase(firstNonBlank(protocolIdentityMode, "iam-mock")),
                "protocolIdentityMode=" + firstNonBlank(protocolIdentityMode, "iam-mock"),
                "生产环境必须切到 dcp，并由 identity-service / VC 证明主体身份。"));
        checks.add(productionCheck(
                "identity-strictness",
                "身份严格校验",
                strictDidNegotiation && strictIdentityNegotiation && strictIdentityBootstrap,
                "strictDid=" + strictDidNegotiation + ", strictIdentity=" + strictIdentityNegotiation
                        + ", strictBootstrap=" + strictIdentityBootstrap,
                "生产环境必须同时打开 DID 解析、identity-service 凭证和 bootstrap 严格校验。"));
        checks.add(productionCheck(
                "business-auth",
                "企业业务身份透传",
                businessAuthEnabled && "header".equalsIgnoreCase(firstNonBlank(businessAuthMode, "")),
                "businessAuthEnabled=" + businessAuthEnabled + ", mode=" + firstNonBlank(businessAuthMode, "none"),
                "生产环境应由企业 IAM / 网关完成 JWT 校验，再以受信 header 透传业务主体。"));
        checks.add(productionCheck(
                "warehouse-inline-disabled",
                "数仓 Inline 查询关闭",
                !warehouseInlineAllowed,
                "tds.warehouse.allow.inline=" + warehouseInlineAllowed,
                "生产环境只允许经过治理审批的 queryTemplateId，不允许请求内联 SQL。"));
        checks.add(productionCheck(
                "schema-migration",
                "数据库迁移治理",
                !stateSchemaAutocreate,
                "edc.sql.schema.autocreate=" + stateSchemaAutocreate,
                "生产环境应关闭自动建表，使用经过评审的迁移脚本。"));
        checks.add(productionCheck(
                "local-identity",
                "本节点 DID 身份",
                !isBlank(localDid) && !isBlank(localPublicKeyBase64) && isProductionEndpoint(localServiceEndpoint),
                "localDidPresent=" + !isBlank(localDid) + ", publicKeyPresent=" + !isBlank(localPublicKeyBase64)
                        + ", serviceEndpoint=" + firstNonBlank(localServiceEndpoint, "-"),
                "生产环境需要稳定 DID、公钥和非 localhost 的 DSP 协议入口。"));

        var identityIssuer = identityIssuerStatus(identityServiceClient());
        checks.add(productionCheck(
                "identity-issuer",
                "身份签发服务",
                Boolean.TRUE.equals(identityIssuer.get("ready")),
                "enabled=" + identityIssuer.getOrDefault("enabled", false)
                        + ", ready=" + identityIssuer.getOrDefault("ready", false),
                "生产环境需要 identity-service 可用，并能签发/校验 DID 与 VC。"));

        var body = new LinkedHashMap<String, Object>();
        body.put("overallStatus", summarizeProductionChecks(checks));
        body.put("productionMode", productionMode);
        body.put("checkedAt", java.time.Instant.now().toString());
        body.put("checks", checks);
        return json(body);
    }

    @GET
    @Path("/identity/me")
    public Response currentBusinessIdentity(@Context HttpHeaders headers) {
        var body = new LinkedHashMap<String, Object>();
        body.put("businessAuthEnabled", businessAuthEnabled);
        body.put("businessAuthMode", defaultBlank(businessAuthMode));
        body.put("businessAuthIssuer", defaultBlank(businessAuthIssuer));
        body.put("businessAuthJwksUrl", defaultBlank(businessAuthJwksUrl));
        body.put("scope", "/api/management/tds/*");
        body.put("skipPaths", businessAuthSkipPaths);
        body.put("headers", Map.of(
                "user", defaultBlank(businessAuthUserHeader),
                "org", defaultBlank(businessAuthOrgHeader),
                "roles", defaultBlank(businessAuthRolesHeader),
                "connector", defaultBlank(businessAuthConnectorHeader),
                "apiKey", defaultBlank(businessAuthApiKeyHeader)
        ));
        body.put("userId", resolveHeader(headers, businessAuthUserHeader));
        body.put("orgId", resolveHeader(headers, businessAuthOrgHeader));
        body.put("roles", splitListHeader(resolveHeader(headers, businessAuthRolesHeader)));
        body.put("connectorId", resolveHeader(headers, businessAuthConnectorHeader));
        body.put("apiKeyPresent", !resolveHeader(headers, businessAuthApiKeyHeader).isBlank());
        body.put("message", businessAuthEnabled
                ? "This endpoint reflects the business identity passed by the gateway or enterprise caller."
                : "Business auth is disabled; enable it before exposing /tds/* endpoints to enterprise systems.");
        return json(body);
    }

    @GET
    @Path("/identity/status")
    public Response identityIssuerStatus() {
        var identityServiceClient = identityServiceClient();
        if (identityServiceClient == null || !identityServiceClient.isEnabled()) {
            return unavailable("IdentityServiceClient is not registered");
        }
        var result = identityServiceClient.getStatus();
        if (result.failed()) {
            return failure(result.getFailureDetail(), Response.Status.BAD_GATEWAY);
        }
        return json(mapIdentityServiceStatus(result.getContent()));
    }

    @POST
    @Path("/identity/profiles")
    @Consumes(MediaType.APPLICATION_JSON)
    public Response upsertIdentityProfile(Object request) {
        return proxyIdentityPost("/profiles", request);
    }

    @GET
    @Path("/identity/profiles")
    public Response identityProfiles(@QueryParam("participantId") String participantId,
            @QueryParam("did") String did,
            @QueryParam("identityType") String identityType,
            @QueryParam("status") String status,
            @DefaultValue("0") @QueryParam("offset") int offset,
            @DefaultValue("10") @QueryParam("limit") int limit) {
        return proxyIdentityGet("/profiles", Map.of(
                "participantId", firstNonBlank(participantId),
                "did", firstNonBlank(did),
                "identityType", firstNonBlank(identityType),
                "status", firstNonBlank(status),
                "offset", String.valueOf(Math.max(0, offset)),
                "limit", String.valueOf(Math.max(1, limit))));
    }

    @GET
    @Path("/identity/profiles/{identityId}")
    public Response identityProfile(@PathParam("identityId") String identityId) {
        return proxyIdentityGet("/profiles/" + encodePathSegment(identityId), Map.of());
    }

    @GET
    @Path("/identity/profiles/by-did/{did}")
    public Response identityProfileByDid(@PathParam("did") String did) {
        return proxyIdentityGet("/profiles/by-did/" + encodePathSegment(did), Map.of());
    }

    @GET
    @Path("/identity/profiles/by-participant/{participantId}")
    public Response identityProfileByParticipantId(@PathParam("participantId") String participantId) {
        return proxyIdentityGet("/profiles/by-participant/" + encodePathSegment(participantId), Map.of());
    }

    @POST
    @Path("/identity/credentials/issue")
    @Consumes(MediaType.APPLICATION_JSON)
    public Response issueIdentityCredential(Object request) {
        return proxyIdentityPost("/credentials/issue", request);
    }

    @GET
    @Path("/identity/credentials")
    public Response identityCredentials(@QueryParam("identityId") String identityId,
            @QueryParam("participantId") String participantId,
            @QueryParam("did") String did,
            @QueryParam("credentialStatus") String credentialStatus,
            @DefaultValue("0") @QueryParam("offset") int offset,
            @DefaultValue("10") @QueryParam("limit") int limit) {
        return proxyIdentityGet("/credentials", Map.of(
                "identityId", firstNonBlank(identityId),
                "participantId", firstNonBlank(participantId),
                "did", firstNonBlank(did),
                "credentialStatus", firstNonBlank(credentialStatus),
                "offset", String.valueOf(Math.max(0, offset)),
                "limit", String.valueOf(Math.max(1, limit))));
    }

    @GET
    @Path("/identity/credentials/{credentialId}")
    public Response identityCredential(@PathParam("credentialId") String credentialId) {
        return proxyIdentityGet("/credentials/" + encodePathSegment(credentialId), Map.of());
    }

    @GET
    @Path("/identity/credentials/latest-active")
    public Response latestIdentityCredential(@QueryParam("participantId") String participantId,
            @QueryParam("did") String did) {
        return proxyIdentityGet("/credentials/latest-active", Map.of(
                "participantId", firstNonBlank(participantId),
                "did", firstNonBlank(did)
        ));
    }

    @POST
    @Path("/identity/credentials/{credentialId}/revoke")
    @Consumes(MediaType.APPLICATION_JSON)
    public Response revokeIdentityCredential(@PathParam("credentialId") String credentialId, Object request) {
        return proxyIdentityPost("/credentials/" + encodePathSegment(credentialId) + "/revoke", request);
    }

    @POST
    @Path("/identity/sts/issue")
    @Consumes(MediaType.APPLICATION_JSON)
    public Response issueStsToken(Object request) {
        return proxyIdentityPost("/sts/issue", request);
    }

    @POST
    @Path("/identity/sts/introspect")
    @Consumes(MediaType.APPLICATION_JSON)
    public Response introspectStsToken(Object request) {
        return proxyIdentityPost("/sts/introspect", request);
    }

    @GET
    @Path("/identity/sts")
    public Response stsGrants(@QueryParam("partnerOrgId") String partnerOrgId,
            @QueryParam("credentialId") String credentialId,
            @QueryParam("subjectDid") String subjectDid,
            @QueryParam("status") String status,
            @QueryParam("businessRefId") String businessRefId,
            @DefaultValue("0") @QueryParam("offset") int offset,
            @DefaultValue("10") @QueryParam("limit") int limit) {
        return proxyIdentityGet("/sts", Map.of(
                "partnerOrgId", firstNonBlank(partnerOrgId),
                "credentialId", firstNonBlank(credentialId),
                "subjectDid", firstNonBlank(subjectDid),
                "status", firstNonBlank(status),
                "businessRefId", firstNonBlank(businessRefId),
                "offset", String.valueOf(Math.max(0, offset)),
                "limit", String.valueOf(Math.max(1, limit))));
    }

    @GET
    @Path("/identity/sts/{grantId}")
    public Response stsGrant(@PathParam("grantId") String grantId) {
        return proxyIdentityGet("/sts/" + encodePathSegment(grantId), Map.of());
    }

    @POST
    @Path("/identity/sts/{grantId}/revoke")
    @Consumes(MediaType.APPLICATION_JSON)
    public Response revokeStsToken(@PathParam("grantId") String grantId, Object request) {
        return proxyIdentityPost("/sts/" + encodePathSegment(grantId) + "/revoke", request);
    }

    @POST
    @Path("/identity/sts/revoke")
    @Consumes(MediaType.APPLICATION_JSON)
    public Response revokeStsToken(Object request) {
        return proxyIdentityPost("/sts/revoke", request);
    }

    @POST
    @Path("/dids")
    @Consumes(MediaType.APPLICATION_JSON)
    public Response registerDid(DidRegistrationRequest request) {
        var didService = didService();
        if (didService == null) {
            return unavailable("DidService is not registered");
        }
        if (!didService.isReady()) {
            return unavailable("DidService is not ready");
        }
        if (request == null || isBlank(request.getDid())) {
            return failure("did is required", Response.Status.BAD_REQUEST);
        }

        var document = new DidDocument(
                nullIfBlank(request.getDid()),
                nullIfBlank(request.getPublicKeyBase64()),
                nullIfBlank(request.getServiceEndpoint()),
                nullIfBlank(request.getController()),
                nullIfBlank(request.getIndustry()),
                nullIfBlank(request.getParticipantId()),
                nullIfBlank(request.getDisplayName()),
                nullIfBlank(request.getOrganizationId()),
                nullIfBlank(request.getOrganizationName()),
                nullIfBlank(request.getIdentityType()),
                nullIfBlank(localDid),
                request.getActive() == null || request.getActive() ? "ACTIVE" : "DISABLED",
                "",
                "",
                "",
                "",
                "",
                request.getIdentityFields(),
                nullIfBlank(request.getCreated()),
                nullIfBlank(request.getUpdated()),
                request.getActive() == null || request.getActive());
        var result = didService.register(document);
        if (result.succeeded()) {
            rememberDid(result.getContent());
            var bootstrap = bootstrapIdentityProfile(request, result.getContent());
            var body = new LinkedHashMap<String, Object>();
            body.put("ready", didService.isReady());
            body.put("didRegistered", true);
            body.put("document", mapDid(result.getContent()));
            body.put("identityBootstrap", Map.of(
                    "attempted", bootstrap.attempted(),
                    "profileBootstrapped", bootstrap.profileBootstrapped(),
                    "credentialIssued", bootstrap.credentialIssued(),
                    "strict", strictIdentityBootstrap,
                    "error", defaultBlank(bootstrap.error())
            ));
            if (strictIdentityBootstrap && !bootstrap.success()) {
                body.put("message", "DID registered, but identity bootstrap failed under strict mode.");
                return json(Response.Status.BAD_GATEWAY, body);
            }
            return json(body);
        }
        return failure(result.getFailureDetail(), Response.Status.BAD_REQUEST);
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
            rememberDid(result.getContent());
            return json(Map.of(
                    "ready", didService.isReady(),
                    "document", mapDid(result.getContent())
            ));
        }
        return failure(result.getFailureDetail(), Response.Status.NOT_FOUND);
    }

    @GET
    @Path("/nodes")
    public Response nodes(
            @QueryParam("keyword") String keyword,
            @DefaultValue("false") @QueryParam("includeInactive") boolean includeInactive,
            @DefaultValue("0") @QueryParam("offset") int offset,
            @DefaultValue("10") @QueryParam("limit") int limit,
            @DefaultValue("true") @QueryParam("includeLocal") boolean includeLocal) {
        var normalizedOffset = Math.max(0, offset);
        var normalizedLimit = Math.max(1, limit);
        var items = new java.util.ArrayList<Map<String, Object>>();
        var localNode = includeLocal ? loadLocalNode() : null;
        var includeLocalNode = localNode != null && matchesNodeKeyword(localNode, keyword);
        var localCachedRecord = includeLocalNode && nodeDirectoryService() != null ? nodeDirectoryService().findByDid(localDid) : null;
        var localCachedVisible = localCachedRecord != null && matchesNodeKeyword(localCachedRecord, keyword, includeInactive);
        var localStandalone = includeLocalNode && !localCachedVisible;
        var total = localStandalone ? 1 : 0;

        var nodeDirectoryService = nodeDirectoryService();
        if (nodeDirectoryService != null && nodeDirectoryService.isEnabled()) {
            total += nodeDirectoryService.countNodes(keyword, includeInactive);
        }

        if (localStandalone && normalizedOffset == 0) {
            items.add(mapNode(localNode, true, "LOCAL"));
        }

        if (nodeDirectoryService != null && nodeDirectoryService.isEnabled()) {
            var dbOffset = normalizedOffset;
            if (localStandalone && normalizedOffset > 0) {
                dbOffset = normalizedOffset - 1;
            }
            var dbLimit = normalizedLimit;
            if (localStandalone && normalizedOffset == 0) {
                dbLimit = Math.max(0, normalizedLimit - 1);
            }

            for (var record : dbLimit > 0 ? nodeDirectoryService.findNodes(keyword, includeInactive, dbOffset, dbLimit) : List.<NodeDirectoryRecord>of()) {
                var local = record.getDid() != null && record.getDid().equals(localDid);
                var mapped = mapNode(record, local, local ? "LOCAL_CACHE" : "CACHE");
                items.add(mapped);
            }
        }

        return json(Map.of(
                "localDid", defaultBlank(localDid),
                "offset", normalizedOffset,
                "limit", normalizedLimit,
                "total", total,
                "count", items.size(),
                "items", items
        ));
    }

    @POST
    @Path("/nodes/discover")
    @Consumes(MediaType.APPLICATION_JSON)
    public Response discoverNode(NodeDiscoveryRequest request) {
        var didService = didService();
        if (didService == null) {
            return unavailable("DidService is not registered");
        }
        if (request == null || isBlank(request.getDid())) {
            return failure("did is required", Response.Status.BAD_REQUEST);
        }

        var result = didService.resolve(request.getDid());
        if (result.failed()) {
            return failure(result.getFailureDetail(), Response.Status.NOT_FOUND);
        }

        rememberDid(result.getContent());
        var local = request.getDid().equals(localDid);
        var directoryRecord = nodeDirectoryService() != null ? nodeDirectoryService().findByDid(request.getDid()) : null;
        return json(directoryRecord != null ? mapNode(directoryRecord, local, local ? "LOCAL_CACHE" : "CHAIN_RESOLVE")
                : mapNode(result.getContent(), local, local ? "LOCAL" : "CHAIN_RESOLVE"));
    }

    @POST
    @Path("/nodes/sync")
    @Consumes(MediaType.APPLICATION_JSON)
    public Response syncNodes(NodeSyncRequest request) {
        var didService = didService();
        if (didService == null) {
            return unavailable("DidService is not registered");
        }
        if (!didService.isReady()) {
            return unavailable("DidService is not ready");
        }

        var offset = request != null && request.getOffset() != null ? Math.max(0, request.getOffset()) : 0;
        var limit = request != null && request.getLimit() != null ? Math.max(1, request.getLimit()) : 200;
        var includeInactive = request != null && request.getIncludeInactive() != null && request.getIncludeInactive();

        var result = didService.listDocuments(offset, limit, includeInactive);
        if (result.failed()) {
            return failure(result.getFailureDetail(), Response.Status.SERVICE_UNAVAILABLE);
        }

        var items = new java.util.ArrayList<Map<String, Object>>();
        for (var document : result.getContent()) {
            rememberDid(document);
            var local = document.getDid().equals(localDid);
            var directoryRecord = nodeDirectoryService() != null ? nodeDirectoryService().findByDid(document.getDid()) : null;
            items.add(directoryRecord != null
                    ? mapNode(directoryRecord, local, local ? "LOCAL_CHAIN_SYNC" : "CHAIN_SYNC")
                    : mapNode(document, local, local ? "LOCAL" : "CHAIN_SYNC"));
        }

        return json(Map.of(
                "localDid", defaultBlank(localDid),
                "offset", offset,
                "limit", limit,
                "includeInactive", includeInactive,
                "syncedCount", items.size(),
                "items", items
        ));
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
    public Response transfer(@PathParam("transferId") String transferId,
            @QueryParam("contractId") String contractId,
            @QueryParam("assetId") String assetId) {
        var auditService = auditService();
        if (auditService == null) {
            return unavailable("TransferAuditService is not registered");
        }

        var auditLog = resolveAuditForTransferView(transferId, contractId, assetId);
        if (auditLog == null) {
            return failure("No audit log found for transferId=" + transferId
                    + ", contractId=" + firstNonBlank(contractId)
                    + ", assetId=" + firstNonBlank(assetId), Response.Status.NOT_FOUND);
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
        record.setConnectorId(request.getConnectorId());
        record.setConnectorName(request.getConnectorName());
        record.setPublisherUserId(request.getPublisherUserId());
        record.setPublisherOrgId(request.getPublisherOrgId());
        record.setOwnerDeptId(request.getOwnerDeptId());
        record.setRequesterUserId(request.getRequesterUserId());
        record.setRequesterOrgId(request.getRequesterOrgId());
        record.setApprovalTicket(request.getApprovalTicket());
        record.setUsagePurpose(request.getUsagePurpose());
        record.setProviderNodeDid(request.getProviderNodeDid());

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
    @Path("/exchange-events")
    public Response exchangeEvents(
            @QueryParam("participantId") String participantId,
            @QueryParam("negotiationId") String negotiationId,
            @QueryParam("transferId") String transferId,
            @QueryParam("contractId") String contractId,
            @QueryParam("assetId") String assetId,
            @DefaultValue("0") @QueryParam("offset") int offset,
            @DefaultValue("10") @QueryParam("limit") int limit) {
        var exchangeEventService = exchangeEventService();
        if (exchangeEventService == null || !exchangeEventService.isEnabled()) {
            return unavailable("ExchangeEventService is not registered");
        }

        var scopedParticipantId = firstNonBlank(participantId, localParticipantId);
        var normalizedOffset = Math.max(0, offset);
        var normalizedLimit = Math.max(1, Math.min(limit, 1000));
        var total = exchangeEventService.countEvents(
                scopedParticipantId,
                firstNonBlank(negotiationId),
                firstNonBlank(transferId),
                firstNonBlank(contractId),
                firstNonBlank(assetId));
        var items = exchangeEventService.findEvents(
                scopedParticipantId,
                firstNonBlank(negotiationId),
                firstNonBlank(transferId),
                firstNonBlank(contractId),
                firstNonBlank(assetId),
                normalizedOffset,
                normalizedLimit);

        return json(Map.of(
                "participantId", scopedParticipantId,
                "negotiationId", firstNonBlank(negotiationId),
                "transferId", firstNonBlank(transferId),
                "contractId", firstNonBlank(contractId),
                "assetId", firstNonBlank(assetId),
                "offset", normalizedOffset,
                "limit", normalizedLimit,
                "total", total,
                "count", items.size(),
                "items", items.stream().map(this::mapExchangeEvent).toList()
        ));
    }

    @GET
    @Path("/exchange-events/{eventId}")
    public Response exchangeEvent(@PathParam("eventId") String eventId) {
        var exchangeEventService = exchangeEventService();
        if (exchangeEventService == null || !exchangeEventService.isEnabled()) {
            return unavailable("ExchangeEventService is not registered");
        }

        var record = exchangeEventService.findByEventId(eventId);
        if (record == null) {
            return failure("No exchange event found for eventId=" + eventId, Response.Status.NOT_FOUND);
        }
        return json(mapExchangeEvent(record));
    }

    @POST
    @Path("/wallets")
    @Consumes(MediaType.APPLICATION_JSON)
    public Response upsertWallet(WalletAccountRequest request) {
        var walletServiceClient = walletServiceClient();
        if (walletServiceClient == null || !walletServiceClient.isEnabled()) {
            return unavailable("WalletServiceClient is not registered");
        }
        if (request == null) {
            return failure("wallet request is required", Response.Status.BAD_REQUEST);
        }
        // 对前端仍然保留 /tds/wallets 入口，但运行时实际转发到独立钱包服务。
        return proxyWalletPost("/wallets", request);
    }

    @GET
    @Path("/wallets")
    public Response wallets(
            @QueryParam("walletUserId") String walletUserId,
            @QueryParam("connectorDid") String connectorDid,
            @QueryParam("connectorId") String connectorId,
            @DefaultValue("0") @QueryParam("offset") int offset,
            @DefaultValue("10") @QueryParam("limit") int limit) {
        var walletServiceClient = walletServiceClient();
        if (walletServiceClient == null || !walletServiceClient.isEnabled()) {
            return unavailable("WalletServiceClient is not registered");
        }
        return proxyWalletGet("/wallets", Map.of(
                "walletUserId", firstNonBlank(walletUserId),
                "connectorDid", firstNonBlank(connectorDid),
                "connectorId", firstNonBlank(connectorId),
                "offset", String.valueOf(Math.max(0, offset)),
                "limit", String.valueOf(Math.max(1, limit))));
    }

    @GET
    @Path("/wallets/{walletUserId}")
    public Response wallet(@PathParam("walletUserId") String walletUserId,
            @QueryParam("connectorDid") String connectorDid,
            @QueryParam("connectorId") String connectorId) {
        var walletServiceClient = walletServiceClient();
        if (walletServiceClient == null || !walletServiceClient.isEnabled()) {
            return unavailable("WalletServiceClient is not registered");
        }
        return proxyWalletGet("/wallets/" + encodePathSegment(walletUserId), Map.of(
                "connectorDid", firstNonBlank(connectorDid),
                "connectorId", firstNonBlank(connectorId)));
    }

    @GET
    @Path("/wallet-settlements")
    public Response walletSettlements(
            @QueryParam("walletUserId") String walletUserId,
            @QueryParam("connectorDid") String connectorDid,
            @QueryParam("connectorId") String connectorId,
            @DefaultValue("0") @QueryParam("offset") int offset,
            @DefaultValue("10") @QueryParam("limit") int limit) {
        var walletServiceClient = walletServiceClient();
        if (walletServiceClient == null || !walletServiceClient.isEnabled()) {
            return unavailable("WalletServiceClient is not registered");
        }
        return proxyWalletGet("/wallet-settlements", Map.of(
                "walletUserId", firstNonBlank(walletUserId),
                "connectorDid", firstNonBlank(connectorDid),
                "connectorId", firstNonBlank(connectorId),
                "offset", String.valueOf(Math.max(0, offset)),
                "limit", String.valueOf(Math.max(1, limit))));
    }

    @GET
    @Path("/wallet-settlements/{settlementId}")
    public Response walletSettlement(@PathParam("settlementId") String settlementId) {
        var walletServiceClient = walletServiceClient();
        if (walletServiceClient == null || !walletServiceClient.isEnabled()) {
            return unavailable("WalletServiceClient is not registered");
        }
        return proxyWalletGet("/wallet-settlements/" + encodePathSegment(settlementId), Map.of());
    }

    @POST
    @Path("/wallet-recharges")
    @Consumes(MediaType.APPLICATION_JSON)
    public Response createWalletRecharge(WalletRechargeRequest request) {
        var walletServiceClient = walletServiceClient();
        if (walletServiceClient == null || !walletServiceClient.isEnabled()) {
            return unavailable("WalletServiceClient is not registered");
        }
        if (request == null) {
            return failure("wallet recharge request is required", Response.Status.BAD_REQUEST);
        }
        return proxyWalletPost("/wallet-recharges", request);
    }

    @GET
    @Path("/wallet-recharges")
    public Response walletRecharges(
            @QueryParam("walletUserId") String walletUserId,
            @QueryParam("walletDid") String walletDid,
            @QueryParam("connectorDid") String connectorDid,
            @QueryParam("connectorId") String connectorId,
            @QueryParam("status") String status,
            @DefaultValue("0") @QueryParam("offset") int offset,
            @DefaultValue("10") @QueryParam("limit") int limit) {
        var walletServiceClient = walletServiceClient();
        if (walletServiceClient == null || !walletServiceClient.isEnabled()) {
            return unavailable("WalletServiceClient is not registered");
        }
        return proxyWalletGet("/wallet-recharges", Map.of(
                "walletUserId", firstNonBlank(walletUserId),
                "walletDid", firstNonBlank(walletDid),
                "connectorDid", firstNonBlank(connectorDid),
                "connectorId", firstNonBlank(connectorId),
                "status", firstNonBlank(status),
                "offset", String.valueOf(Math.max(0, offset)),
                "limit", String.valueOf(Math.max(1, limit))));
    }

    @GET
    @Path("/wallet-recharges/{rechargeId}")
    public Response walletRecharge(@PathParam("rechargeId") String rechargeId) {
        var walletServiceClient = walletServiceClient();
        if (walletServiceClient == null || !walletServiceClient.isEnabled()) {
            return unavailable("WalletServiceClient is not registered");
        }
        return proxyWalletGet("/wallet-recharges/" + encodePathSegment(rechargeId), Map.of());
    }

    @POST
    @Path("/wallet-settlements/trigger")
    @Consumes(MediaType.APPLICATION_JSON)
    public Response triggerWalletSettlement(WalletSettlementTriggerRequest request) {
        var walletServiceClient = walletServiceClient();
        var businessUsageService = businessUsageService();
        if (walletServiceClient == null || !walletServiceClient.isEnabled()) {
            return unavailable("WalletServiceClient is not registered");
        }
        if (businessUsageService == null) {
            return unavailable("BusinessUsageService is not registered");
        }
        if (request == null) {
            return failure("wallet settlement trigger request is required", Response.Status.BAD_REQUEST);
        }
        if (isBlank(request.getTransferId()) && isBlank(request.getContractId())) {
            return failure("transferId or contractId is required", Response.Status.BAD_REQUEST);
        }
        if (request.getRewardAmount() == null || request.getRewardAmount() <= 0) {
            return failure("rewardAmount must be greater than 0", Response.Status.BAD_REQUEST);
        }

        var usageRecord = !isBlank(request.getTransferId()) ? businessUsageService.findByTransferId(request.getTransferId()) : null;
        if (usageRecord == null && !isBlank(request.getContractId())) {
            usageRecord = businessUsageService.findLatestByContractId(request.getContractId());
        }
        if (usageRecord != null && (isBlank(usageRecord.getPublisherUserId()) || isBlank(usageRecord.getConnectorId()))) {
            var transferAuditService = auditService();
            var audit = transferAuditService == null ? null
                    : transferAuditService.findLatestAudit(request.getTransferId(), null, request.getContractId());
            if (audit != null) {
                var syncResult = businessUsageService.synchronizeFromAudit(audit);
                if (syncResult.succeeded()) {
                    usageRecord = syncResult.getContent();
                }
            }
        }
        if (usageRecord == null) {
            var transferAuditService = auditService();
            var audit = transferAuditService == null ? null
                    : transferAuditService.findLatestAudit(request.getTransferId(), null, request.getContractId());
            if (audit != null) {
                var syncResult = businessUsageService.synchronizeFromAudit(audit);
                if (syncResult.succeeded()) {
                    usageRecord = syncResult.getContent();
                }
            }
        }
        if (usageRecord == null) {
            return failure("No business usage ledger found for the provided transfer/contract", Response.Status.NOT_FOUND);
        }

        if (isBlank(usageRecord.getAssetId()) && !isBlank(request.getAssetId())) {
            usageRecord.setAssetId(request.getAssetId());
        }

        var settlementRequest = buildWalletSettlementRequest(usageRecord, request);
        var result = walletServiceClient.triggerSettlement(settlementRequest);
        if (result.failed()) {
            recordManualSettlementEvent(usageRecord, null, request,
                    "MANUAL_SETTLEMENT_FAILED", "FAILED", "手工触发钱包分账失败。", result.getFailureDetail());
            return failure(result.getFailureDetail(), Response.Status.BAD_GATEWAY);
        }

        // 手工触发场景下也要同步回写业务台账，保证运营侧查询口径不分自动/补偿。
        syncBusinessWalletOutcome(businessUsageService, usageRecord, result.getContent());
        recordManualSettlementEvent(usageRecord, result.getContent(), request,
                "MANUAL_SETTLEMENT_RECORDED",
                firstNonBlank(result.getContent().getStatus(), "RECORDED"),
                "手工触发钱包分账已记录。",
                "");
        return json(mapWalletSettlement(result.getContent()));
    }

    @GET
    @Path("/tokens")
    public Response tokens(@QueryParam("nodeAddress") String nodeAddress,
            @DefaultValue("0") @QueryParam("offset") int offset,
            @DefaultValue("10") @QueryParam("limit") int limit) {
        var tokenRewardService = tokenRewardService();
        var normalizedOffset = Math.max(0, offset);
        var normalizedLimit = Math.max(1, limit);
        if (tokenRewardService == null) {
            return json(tokenUnavailableBody(nodeAddress, false, normalizedOffset, normalizedLimit));
        }

        var body = new LinkedHashMap<String, Object>();
        body.put("nodeAddress", nodeAddress == null ? "" : nodeAddress);
        body.put("enabled", tokenEnabled);
        body.put("ready", tokenRewardService.isChainReady());
        body.put("offset", normalizedOffset);
        body.put("limit", normalizedLimit);
        body.put("total", tokenRewardService.countRecentRewards(nodeAddress));
        body.put("recentRewards", tokenRewardService.findRecentRewards(nodeAddress, normalizedOffset, normalizedLimit).stream().map(this::mapReward).toList());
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
            return json(tokenUnavailableBody(nodeAddress, true, 0, 10));
        }

        var body = new LinkedHashMap<String, Object>();
        body.put("nodeAddress", nodeAddress);
        body.put("enabled", tokenEnabled);
        body.put("ready", tokenRewardService.isChainReady());
        body.put("balance", tokenRewardService.queryBalance(nodeAddress));
        body.put("offset", 0);
        body.put("limit", 10);
        body.put("total", tokenRewardService.countRecentRewards(nodeAddress));
        body.put("recentRewards", tokenRewardService.findRecentRewards(nodeAddress, 0, 10).stream().map(this::mapReward).toList());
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
                        store("warehouse_query_template", "Warehouse query template whitelist and runtime mapping registry"),
                        store("platform_usage_ledger", "Business publish/use/settlement ledger for platform accounts"))));
        body.put("walletService", Map.of(
                "service", "tds-wallet-service",
                "engine", "Spring Boot 3.4.7",
                "runtime", "JDK 21",
                "database", "tds-mysql",
                "databaseName", "tds_wallet",
                "tables", List.of(
                        store("user_wallet_account", "Digital wallet account registry for publishers"),
                        store("wallet_settlement_ledger", "Connector-to-user settlement ledger"),
                        store("wallet_recharge_ledger", "Manual DID top-up ledger for wallet balances"))));
        body.put("identityService", Map.of(
                "service", "tds-identity-service",
                "engine", "Spring Boot 3.4.7",
                "runtime", "JDK 21",
                "database", "tds-mysql",
                "databaseName", "tds_identity",
                "tables", List.of(
                        store("identity_profile", "Identity registry with participantId/DID/identityFields"),
                        store("identity_credential_record", "Issued VC payloads and revocation ledger"))));
        body.put("blockchain", Map.of(
                "network", "FISCO BCOS",
                "contracts", List.of(
                        store("DIDRegistry", "DID identities and service endpoints"),
                        store("DataContractNotary", "Contract anchoring and transfer state"),
                        store("IncentiveToken", "TDST balance and on-chain reward minting"),
                        store("UserWalletSettlement", "Connector-to-user settlement anchoring"))));
        return json(body);
    }

    @GET
    @Path("/templates/policy")
    public Response policyTemplate(
            @DefaultValue("policy-custom-demo") @QueryParam("policyId") String policyId,
            @QueryParam("purpose") String purpose,
            @QueryParam("region") String region,
            @QueryParam("consumerDid") String consumerDid,
            @QueryParam("identityFieldName") String identityFieldName,
            @QueryParam("identityFieldValue") String identityFieldValue,
            @QueryParam("validFrom") String validFrom,
            @QueryParam("validUntil") String validUntil) {
        return json(buildPolicyDefinitionTemplate(policyId, purpose, region, consumerDid, identityFieldName, identityFieldValue, validFrom, validUntil));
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

    @GET
    @Path("/warehouse-templates")
    public Response warehouseTemplates(
            @QueryParam("keyword") String keyword,
            @DefaultValue("false") @QueryParam("includeDisabled") boolean includeDisabled,
            @DefaultValue("50") @QueryParam("limit") int limit) {
        var warehouseTemplateService = warehouseTemplateService();
        if (warehouseTemplateService == null) {
            return unavailable("WarehouseTemplateService is not registered");
        }

        return json(Map.of(
                "editable", warehouseTemplateService.isWritable(),
                "sourceOfTruth", warehouseTemplateService.isWritable() ? "DATABASE" : "FILE_FALLBACK",
                "items", warehouseTemplateService.listTemplates(keyword, includeDisabled, limit).stream()
                        .map(this::mapWarehouseTemplate)
                        .toList()));
    }

    @GET
    @Path("/warehouse-templates/{templateId}")
    public Response warehouseTemplate(@PathParam("templateId") String templateId) {
        var warehouseTemplateService = warehouseTemplateService();
        if (warehouseTemplateService == null) {
            return unavailable("WarehouseTemplateService is not registered");
        }

        var record = warehouseTemplateService.getTemplate(templateId);
        if (record == null) {
            return failure("No warehouse template found for templateId=" + templateId, Response.Status.NOT_FOUND);
        }
        return json(mapWarehouseTemplate(record));
    }

    @POST
    @Path("/warehouse-templates")
    @Consumes(MediaType.APPLICATION_JSON)
    public Response upsertWarehouseTemplate(WarehouseTemplateRequest request) {
        var warehouseTemplateService = warehouseTemplateService();
        if (warehouseTemplateService == null) {
            return unavailable("WarehouseTemplateService is not registered");
        }

        var result = warehouseTemplateService.upsertTemplate(mapWarehouseTemplateRequest(request));
        if (result.failed()) {
            return failure(result.getFailureDetail(), warehouseTemplateService.isWritable()
                    ? Response.Status.BAD_REQUEST
                    : Response.Status.SERVICE_UNAVAILABLE);
        }
        return json(mapWarehouseTemplate(result.getContent()));
    }

    @POST
    @Path("/warehouse-templates/bootstrap")
    public Response bootstrapWarehouseTemplates() {
        var warehouseTemplateService = warehouseTemplateService();
        if (warehouseTemplateService == null) {
            return unavailable("WarehouseTemplateService is not registered");
        }

        var result = warehouseTemplateService.bootstrapDefaults();
        if (result.failed()) {
            return failure(result.getFailureDetail(), warehouseTemplateService.isWritable()
                    ? Response.Status.BAD_REQUEST
                    : Response.Status.SERVICE_UNAVAILABLE);
        }
        return json(result.getContent());
    }

    @jakarta.ws.rs.DELETE
    @Path("/warehouse-templates/{templateId}")
    public Response deleteWarehouseTemplate(@PathParam("templateId") String templateId) {
        var warehouseTemplateService = warehouseTemplateService();
        if (warehouseTemplateService == null) {
            return unavailable("WarehouseTemplateService is not registered");
        }

        var result = warehouseTemplateService.deleteTemplate(templateId);
        if (result.failed()) {
            return failure(result.getFailureDetail(), warehouseTemplateService.isWritable()
                    ? Response.Status.BAD_REQUEST
                    : Response.Status.SERVICE_UNAVAILABLE);
        }
        return json(Map.of("deleted", true, "templateId", templateId));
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
        body.put("participantId", localParticipantId);
        body.put("localDid", localDid);
        body.put("serviceEndpoint", localServiceEndpoint);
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

    private NodeDirectoryService nodeDirectoryService() {
        return nodeDirectoryServiceSupplier == null ? null : nodeDirectoryServiceSupplier.get();
    }

    private WarehouseTemplateService warehouseTemplateService() {
        return warehouseTemplateServiceSupplier == null ? null : warehouseTemplateServiceSupplier.get();
    }

    private WalletServiceClient walletServiceClient() {
        return walletServiceClientSupplier == null ? null : walletServiceClientSupplier.get();
    }

    private IdentityServiceClient identityServiceClient() {
        return identityServiceClientSupplier == null ? null : identityServiceClientSupplier.get();
    }

    private ExchangeEventService exchangeEventService() {
        return exchangeEventServiceSupplier == null ? null : exchangeEventServiceSupplier.get();
    }

    private Map<String, Object> serviceStatus(boolean ready, String name) {
        var body = new LinkedHashMap<String, Object>();
        body.put("service", name);
        body.put("ready", ready);
        return body;
    }

    private Map<String, Object> walletStatus(WalletServiceClient walletServiceClient) {
        var body = new LinkedHashMap<String, Object>();
        body.put("service", "AllianceChainPersonalWallet");
        body.put("enabled", walletServiceClient != null && walletServiceClient.isEnabled());
        body.put("ready", false);
        body.put("chainReady", false);
        body.put("tokenReady", false);
        if (walletServiceClient == null || !walletServiceClient.isEnabled()) {
            return body;
        }

        ServiceResult<WalletServiceStatus> statusResult;
        try {
            statusResult = walletServiceClient.getStatus();
        } catch (Exception exception) {
            var errorDetail = "Wallet status check failed: " + safeExceptionMessage(exception);
            body.put("message", errorDetail);
            body.put("lastError", errorDetail);
            return body;
        }

        if (statusResult.failed()) {
            var errorDetail = firstNonBlank(statusResult.getFailureDetail(), "Wallet status check failed");
            body.put("message", errorDetail);
            body.put("lastError", errorDetail);
            return body;
        }

        var status = statusResult.getContent();
        body.put("service", firstNonBlank(status.getService(), "AllianceChainPersonalWallet"));
        body.put("enabled", status.isEnabled());
        body.put("ready", status.isReady());
        body.put("chainEnabled", status.isChainEnabled());
        body.put("chainReady", status.isChainReady());
        body.put("tokenReady", status.isTokenReady());
        body.put("peer", status.getPeer());
        body.put("group", status.getGroup());
        body.put("certPath", status.getCertPath());
        body.put("keyStoreDir", status.getKeyStoreDir());
        body.put("smCrypto", status.isSmCrypto());
        body.put("settlementContractAddress", status.getSettlementContractAddress());
        body.put("tokenContractAddress", status.getTokenContractAddress());
        body.put("lastError", status.getLastError());
        return body;
    }

    private Map<String, Object> identityIssuerStatus(IdentityServiceClient identityServiceClient) {
        var body = new LinkedHashMap<String, Object>();
        body.put("service", "TDS Identity Issuer");
        body.put("enabled", identityServiceClient != null && identityServiceClient.isEnabled());
        body.put("ready", false);
        if (identityServiceClient == null || !identityServiceClient.isEnabled()) {
            return body;
        }

        ServiceResult<IdentityServiceStatus> statusResult;
        try {
            statusResult = identityServiceClient.getStatus();
        } catch (Exception exception) {
            body.put("message", "Identity issuer status check failed: " + safeExceptionMessage(exception));
            return body;
        }

        if (statusResult.failed()) {
            body.put("message", firstNonBlank(statusResult.getFailureDetail(), "Identity issuer status check failed"));
            return body;
        }
        return mapIdentityServiceStatus(statusResult.getContent());
    }

    private Map<String, Object> identityStatus() {
        var body = new LinkedHashMap<String, Object>();
        body.put("participantId", localParticipantId);
        body.put("localDid", defaultBlank(localDid));
        body.put("serviceEndpoint", defaultBlank(localServiceEndpoint));
        var normalizedManagementMode = firstNonBlank(managementAuthMode, "none");
        body.put("managementAuthMode", normalizedManagementMode);
        body.put("managementAuthConfigured", !"none".equalsIgnoreCase(normalizedManagementMode));
        body.put("managementAuthContext", defaultBlank(managementAuthContext));
        body.put("managementAuthAudience", defaultBlank(managementAuthAudience));
        body.put("managementAuthJwksUrl", defaultBlank(managementAuthJwksUrl));
        body.put("protocolIdentityMode", firstNonBlank(protocolIdentityMode, "iam-mock"));
        body.put("protocolIdentityModes", List.of("iam-mock", "dcp"));
        body.put("protocolIdentityProvider", "iam-mock".equalsIgnoreCase(protocolIdentityMode)
                ? "org.eclipse.edc.iam.mock.MockIdentityService"
                : "org.eclipse.edc.iam.decentralizedclaims.service.DcpIdentityService");
        body.put("identityIssuerIntegrated", identityServiceClient() != null && identityServiceClient().isEnabled());
        body.put("businessAuthEnabled", businessAuthEnabled);
        body.put("businessAuthMode", defaultBlank(businessAuthMode));
        body.put("businessAuthIssuer", defaultBlank(businessAuthIssuer));
        body.put("businessAuthJwksUrl", defaultBlank(businessAuthJwksUrl));
        body.put("businessAuthScope", "/api/management/tds/*");
        body.put("businessAuthHeaders", Map.of(
                "user", defaultBlank(businessAuthUserHeader),
                "org", defaultBlank(businessAuthOrgHeader),
                "roles", defaultBlank(businessAuthRolesHeader),
                "connector", defaultBlank(businessAuthConnectorHeader),
                "apiKey", defaultBlank(businessAuthApiKeyHeader)
        ));
        body.put("businessAuthSkipPaths", businessAuthSkipPaths);
        body.put("productionMode", productionMode);
        body.put("strictDidNegotiation", strictDidNegotiation);
        body.put("strictIdentityNegotiation", strictIdentityNegotiation);
        body.put("strictIdentityBootstrap", strictIdentityBootstrap);
        body.put("warehouseInlineAllowed", warehouseInlineAllowed);
        body.put("stateSchemaAutocreate", stateSchemaAutocreate);
        body.put("recommendedNextStep", businessAuthEnabled
                ? "Verify gateway headers through /tds/identity/me and then map them into enterprise business permissions."
                : "Keep business auth disabled for local demos; enable header or api-key mode before connecting enterprise systems.");
        return body;
    }

    private Map<String, Object> mapIdentityServiceStatus(IdentityServiceStatus status) {
        var body = new LinkedHashMap<String, Object>();
        body.put("service", firstNonBlank(status.getService(), "TDS Identity Issuer"));
        body.put("enabled", status.isEnabled());
        body.put("ready", status.isReady());
        body.put("issuerDid", firstNonBlank(status.getIssuerDid()));
        body.put("issuerName", firstNonBlank(status.getIssuerName()));
        body.put("protocolMode", firstNonBlank(status.getProtocolMode()));
        body.put("chainEnabled", status.isChainEnabled());
        body.put("chainReady", status.isChainReady());
        body.put("anchorOnChain", status.isAnchorOnChain());
        body.put("chainSourceMode", firstNonBlank(status.getChainSourceMode()));
        body.put("peer", firstNonBlank(status.getPeer()));
        body.put("group", firstNonBlank(status.getGroup()));
        body.put("didRegistryAddress", firstNonBlank(status.getDidRegistryAddress()));
        body.put("lastError", firstNonBlank(status.getLastError()));
        body.put("supportedFormats", status.getSupportedFormats());
        body.put("supportedCredentialTypes", status.getSupportedCredentialTypes());
        body.put("message", firstNonBlank(status.getMessage()));
        return body;
    }

    private String resolveHeader(HttpHeaders headers, String headerName) {
        if (headers == null || headerName == null || headerName.isBlank()) {
            return "";
        }
        var values = headers.getRequestHeader(headerName);
        if (values == null || values.isEmpty()) {
            return "";
        }
        var value = values.getFirst();
        return value == null ? "" : value.trim();
    }

    private List<String> splitListHeader(String value) {
        if (value == null || value.isBlank()) {
            return List.of();
        }
        return List.of(value.split(",")).stream()
                .map(String::trim)
                .filter(item -> !item.isBlank())
                .toList();
    }

    private String safeExceptionMessage(Throwable exception) {
        var message = exception.getMessage();
        if (message != null && !message.isBlank()) {
            return exception.getClass().getSimpleName() + ": " + message;
        }
        return exception.getClass().getSimpleName();
    }

    private Map<String, Object> mapDid(DidDocument document) {
        var body = new LinkedHashMap<String, Object>();
        body.put("did", document.getDid());
        body.put("controller", document.getController());
        body.put("serviceEndpoint", document.getServiceEndpoint());
        body.put("publicKeyBase64", document.getPublicKeyBase64());
        body.put("industry", document.getIndustry());
        body.put("participantId", document.getParticipantId());
        body.put("displayName", document.getDisplayName());
        body.put("organizationId", document.getOrganizationId());
        body.put("organizationName", document.getOrganizationName());
        body.put("identityType", document.getIdentityType());
        body.put("issuerDid", document.getIssuerDid());
        body.put("identityStatus", document.getIdentityStatus());
        body.put("credentialId", document.getCredentialId());
        body.put("credentialType", document.getCredentialType());
        body.put("credentialStatus", document.getCredentialStatus());
        body.put("credentialHash", document.getCredentialHash());
        body.put("credentialIssuedAt", document.getCredentialIssuedAt());
        body.put("identityFields", document.getIdentityFields());
        body.put("created", document.getCreated());
        body.put("updated", document.getUpdated());
        body.put("active", document.isActive());
        return body;
    }

    private IdentityBootstrapOutcome bootstrapIdentityProfile(DidRegistrationRequest request, DidDocument document) {
        var identityServiceClient = identityServiceClient();
        if (identityServiceClient == null || !identityServiceClient.isEnabled() || request == null || document == null) {
            return strictIdentityBootstrap
                    ? IdentityBootstrapOutcome.failed(true, false, false, "IdentityServiceClient is not registered or disabled")
                    : IdentityBootstrapOutcome.skipped();
        }

        var identityFields = new LinkedHashMap<String, Object>();
        if (request.getIdentityFields() != null) {
            identityFields.putAll(request.getIdentityFields());
        }
        if (!isBlank(request.getIndustry())) {
            identityFields.putIfAbsent("industry", request.getIndustry());
        }

        var payload = new LinkedHashMap<String, Object>();
        payload.put("identityId", firstNonBlank(request.getDid(), document.getDid()));
        payload.put("participantId", firstNonBlank(request.getParticipantId()));
        payload.put("did", firstNonBlank(document.getDid()));
        payload.put("displayName", firstNonBlank(request.getDisplayName(), document.getDid()));
        payload.put("organizationId", firstNonBlank(request.getOrganizationId()));
        payload.put("organizationName", firstNonBlank(request.getOrganizationName()));
        payload.put("identityType", firstNonBlank(request.getIdentityType(), "CONNECTOR"));
        payload.put("serviceEndpoint", firstNonBlank(request.getServiceEndpoint(), document.getServiceEndpoint()));
        payload.put("issuerDid", firstNonBlank(localDid));
        payload.put("status", document.isActive() ? "ACTIVE" : "DISABLED");
        payload.put("identityFields", identityFields);
        var upsertResult = identityServiceClient.upsertProfile(payload);
        if (upsertResult.failed()) {
            return IdentityBootstrapOutcome.failed(true, false, false,
                    firstNonBlank(upsertResult.getFailureDetail(), "Failed to bootstrap identity profile"));
        }

        if (request.getIssueCredential() != null && request.getIssueCredential()) {
            var credentialResult = identityServiceClient.issueCredential(Map.of(
                    "identityId", payload.get("identityId"),
                    "participantId", firstNonBlank(request.getParticipantId()),
                    "did", firstNonBlank(document.getDid()),
                    "credentialType", "TdsConnectorIdentityCredential",
                    "vcFormat", "JSON_LD_VC"
            ));
            if (credentialResult.failed()) {
                return IdentityBootstrapOutcome.failed(true, true, false,
                        firstNonBlank(credentialResult.getFailureDetail(), "Failed to issue default identity credential"));
            }
            return IdentityBootstrapOutcome.succeeded(true, true, true);
        }
        return IdentityBootstrapOutcome.succeeded(true, true, false);
    }

    private record IdentityBootstrapOutcome(boolean attempted,
                                            boolean profileBootstrapped,
                                            boolean credentialIssued,
                                            String error) {
        private static IdentityBootstrapOutcome skipped() {
            return new IdentityBootstrapOutcome(false, false, false, "");
        }

        private static IdentityBootstrapOutcome succeeded(boolean attempted, boolean profileBootstrapped, boolean credentialIssued) {
            return new IdentityBootstrapOutcome(attempted, profileBootstrapped, credentialIssued, "");
        }

        private static IdentityBootstrapOutcome failed(boolean attempted, boolean profileBootstrapped, boolean credentialIssued, String error) {
            return new IdentityBootstrapOutcome(attempted, profileBootstrapped, credentialIssued, error == null ? "" : error);
        }

        private boolean success() {
            return error == null || error.isBlank();
        }
    }

    private Map<String, Object> mapNode(DidDocument document, boolean local, String source) {
        var body = new LinkedHashMap<String, Object>(mapDid(document));
        body.put("protocolAddress", defaultBlank(document.getServiceEndpoint()));
        body.put("local", local);
        body.put("source", source);
        body.put("cachedAt", "");
        return body;
    }

    private Map<String, Object> mapNode(NodeDirectoryRecord record, boolean local, String source) {
        var body = new LinkedHashMap<String, Object>();
        body.put("did", record.getDid());
        body.put("controller", record.getController());
        body.put("serviceEndpoint", record.getServiceEndpoint());
        body.put("protocolAddress", defaultBlank(record.getServiceEndpoint()));
        body.put("publicKeyBase64", record.getPublicKeyBase64());
        body.put("industry", record.getIndustry());
        body.put("created", record.getCreated());
        body.put("updated", record.getUpdated());
        body.put("active", record.getActive() == null || record.getActive());
        body.put("local", local);
        body.put("source", source);
        body.put("cachedAt", record.getCachedAt() == null ? "" : record.getCachedAt().toInstant().toString());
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
        body.put("connectorId", auditLog.getConnectorId());
        body.put("connectorName", auditLog.getConnectorName());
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

    private AuditLog resolveAuditForTransferView(String transferId, String contractId, String assetId) {
        var auditService = auditService();
        if (auditService == null) {
            return null;
        }

        var auditLog = auditService.findLatestAudit(transferId, null, firstNonBlank(contractId));
        if (auditLog != null) {
            return auditLog;
        }

        var businessUsageService = businessUsageService();
        if (businessUsageService != null) {
            var usageRecord = !isBlank(transferId) ? businessUsageService.findByTransferId(transferId) : null;
            if (usageRecord == null && !isBlank(contractId)) {
                usageRecord = businessUsageService.findLatestByContractId(contractId);
            }
            if (usageRecord == null && !isBlank(assetId)) {
                usageRecord = businessUsageService.findLatestByAssetId(assetId);
            }
            if (usageRecord != null) {
                auditLog = auditService.findLatestAudit(
                        firstNonBlank(usageRecord.getTransferId()),
                        null,
                        firstNonBlank(usageRecord.getContractId()));
                if (auditLog != null) {
                    return auditLog;
                }
                auditLog = auditService.findLatestAuditByAssetId(firstNonBlank(usageRecord.getAssetId()));
                if (auditLog != null) {
                    return auditLog;
                }
            }
        }

        if (!isBlank(contractId)) {
            auditLog = auditService.findLatestAudit(null, null, contractId);
            if (auditLog != null) {
                return auditLog;
            }
        }

        if (!isBlank(assetId)) {
            auditLog = auditService.findLatestAuditByAssetId(assetId);
        }
        return auditLog;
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

    private Map<String, Object> mapExchangeEvent(ExchangeEventRecord record) {
        var body = new LinkedHashMap<String, Object>();
        body.put("id", record.getId());
        body.put("eventId", record.getEventId());
        body.put("phase", record.getPhase());
        body.put("eventType", record.getEventType());
        body.put("state", record.getState());
        body.put("message", record.getMessage());
        body.put("errorDetail", record.getErrorDetail());
        body.put("protocol", record.getProtocol());
        body.put("negotiationId", record.getNegotiationId());
        body.put("transferId", record.getTransferId());
        body.put("contractId", record.getContractId());
        body.put("assetId", record.getAssetId());
        body.put("localParticipantId", record.getLocalParticipantId());
        body.put("localNodeDid", record.getLocalNodeDid());
        body.put("localConnectorRole", record.getLocalConnectorRole());
        body.put("counterPartyId", record.getCounterPartyId());
        body.put("counterPartyAddress", record.getCounterPartyAddress());
        body.put("callbackAddress", record.getCallbackAddress());
        body.put("connectorId", record.getConnectorId());
        body.put("connectorName", record.getConnectorName());
        body.put("publisherUserId", record.getPublisherUserId());
        body.put("publisherOrgId", record.getPublisherOrgId());
        body.put("ownerDeptId", record.getOwnerDeptId());
        body.put("requesterUserId", record.getRequesterUserId());
        body.put("requesterOrgId", record.getRequesterOrgId());
        body.put("approvalTicket", record.getApprovalTicket());
        body.put("usagePurpose", record.getUsagePurpose());
        body.put("createTime", record.getCreateTime());
        body.put("detailJson", record.getDetailJson());
        body.put("detail", parseStructuredJson(record.getDetailJson()));
        return body;
    }

    private Map<String, Object> mapUsage(PlatformUsageRecord record) {
        var body = new LinkedHashMap<String, Object>();
        body.put("id", record.getId());
        body.put("transferId", record.getTransferId());
        body.put("contractId", record.getContractId());
        body.put("assetId", record.getAssetId());
        body.put("connectorId", record.getConnectorId());
        body.put("connectorName", record.getConnectorName());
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
        body.put("walletUserId", record.getWalletUserId());
        body.put("walletName", record.getWalletName());
        body.put("walletAddress", record.getWalletAddress());
        body.put("walletDid", record.getWalletDid());
        body.put("settlementRatioBps", record.getSettlementRatioBps());
        body.put("settlementStatus", record.getSettlementStatus());
        body.put("settlementAmount", record.getSettlementAmount());
        body.put("settlementTxHash", record.getSettlementTxHash());
        body.put("createTime", record.getCreateTime());
        body.put("updateTime", record.getUpdateTime());
        return body;
    }

    private Map<String, Object> mapWalletSettlement(WalletSettlementOutcome record) {
        var body = new LinkedHashMap<String, Object>();
        body.put("recorded", record.isRecorded());
        body.put("message", record.getMessage());
        body.put("id", record.getId());
        body.put("settlementId", record.getSettlementId());
        body.put("transferId", record.getTransferId());
        body.put("contractId", record.getContractId());
        body.put("assetId", record.getAssetId());
        body.put("connectorId", record.getConnectorId());
        body.put("connectorName", record.getConnectorName());
        body.put("providerNodeDid", record.getProviderNodeDid());
        body.put("publisherUserId", record.getPublisherUserId());
        body.put("publisherOrgId", record.getPublisherOrgId());
        body.put("ownerDeptId", record.getOwnerDeptId());
        body.put("requesterUserId", record.getRequesterUserId());
        body.put("requesterOrgId", record.getRequesterOrgId());
        body.put("walletUserId", record.getWalletUserId());
        body.put("walletName", record.getWalletName());
        body.put("walletAddress", record.getWalletAddress());
        body.put("walletDid", record.getWalletDid());
        body.put("sourceRewardId", record.getSourceRewardId());
        body.put("sourceRewardAmount", record.getSourceRewardAmount());
        body.put("settlementRatioBps", record.getSettlementRatioBps());
        body.put("settlementAmount", record.getSettlementAmount());
        body.put("status", record.getStatus());
        body.put("txHash", record.getTxHash());
        body.put("createTime", record.getCreateTime());
        body.put("updateTime", record.getUpdateTime());
        return body;
    }

    private Map<String, Object> mapIdentityProfile(IdentityProfileRecord record) {
        var body = new LinkedHashMap<String, Object>();
        body.put("id", record.getId());
        body.put("identityId", record.getIdentityId());
        body.put("participantId", record.getParticipantId());
        body.put("did", record.getDid());
        body.put("displayName", record.getDisplayName());
        body.put("organizationId", record.getOrganizationId());
        body.put("organizationName", record.getOrganizationName());
        body.put("identityType", record.getIdentityType());
        body.put("serviceEndpoint", record.getServiceEndpoint());
        body.put("issuerDid", record.getIssuerDid());
        body.put("status", record.getStatus());
        body.put("identityFields", record.getIdentityFields());
        body.put("credentialSubject", record.getCredentialSubject());
        body.put("createTime", record.getCreateTime());
        body.put("updateTime", record.getUpdateTime());
        return body;
    }

    private Map<String, Object> mapIdentityCredential(IdentityCredentialRecord record) {
        var body = new LinkedHashMap<String, Object>();
        body.put("id", record.getId());
        body.put("credentialId", record.getCredentialId());
        body.put("identityId", record.getIdentityId());
        body.put("participantId", record.getParticipantId());
        body.put("did", record.getDid());
        body.put("issuerDid", record.getIssuerDid());
        body.put("issuerName", record.getIssuerName());
        body.put("credentialType", record.getCredentialType());
        body.put("vcFormat", record.getVcFormat());
        body.put("credentialStatus", record.getCredentialStatus());
        body.put("credentialHash", record.getCredentialHash());
        body.put("issuedAt", record.getIssuedAt());
        body.put("expirationDate", record.getExpirationDate());
        body.put("revokedAt", record.getRevokedAt());
        body.put("revocationReason", record.getRevocationReason());
        body.put("identityFields", record.getIdentityFields());
        body.put("subject", record.getSubject());
        body.put("credential", record.getCredential());
        body.put("createTime", record.getCreateTime());
        body.put("updateTime", record.getUpdateTime());
        return body;
    }

    private Map<String, Object> mapWarehouseTemplate(WarehouseTemplateRecord record) {
        var body = new LinkedHashMap<String, Object>();
        body.put("id", record.getId());
        body.put("templateId", record.getTemplateId());
        body.put("name", record.getName());
        body.put("description", record.getDescription());
        body.put("mode", record.getMode());
        body.put("endpoint", record.getEndpoint());
        body.put("sqlText", record.getSqlText());
        body.put("tableName", record.getTableName());
        body.put("httpMethod", record.getHttpMethod());
        body.put("bodyTemplate", record.getBodyTemplate());
        body.put("headersJson", record.getHeadersJson());
        body.put("headers", record.getHeaders());
        body.put("fileName", record.getFileName());
        body.put("mediaType", record.getMediaType());
        body.put("timeoutSeconds", record.getTimeoutSeconds());
        body.put("fetchSize", record.getFetchSize());
        body.put("nodeDid", record.getNodeDid());
        body.put("transferType", record.getTransferType());
        body.put("parameterExample", record.getParameterExample());
        body.put("parameterDescription", record.getParameterDescription());
        body.put("enabled", record.getEnabled());
        body.put("source", record.getSource());
        body.put("editable", record.getEditable());
        body.put("createTime", record.getCreateTime());
        body.put("updateTime", record.getUpdateTime());
        return body;
    }

    private Response proxyWalletGet(String path, Map<String, String> queryParams) {
        var walletServiceClient = walletServiceClient();
        if (walletServiceClient == null || !walletServiceClient.isEnabled()) {
            return unavailable("WalletServiceClient is not registered");
        }

        var result = walletServiceClient.proxyGet(path, queryParams);
        if (result.failed()) {
            return failure(result.getFailureDetail(), Response.Status.BAD_GATEWAY);
        }
        return proxyResponse(result.getContent());
    }

    private Response proxyWalletPost(String path, Object payload) {
        var walletServiceClient = walletServiceClient();
        if (walletServiceClient == null || !walletServiceClient.isEnabled()) {
            return unavailable("WalletServiceClient is not registered");
        }

        var result = walletServiceClient.proxyPost(path, payload);
        if (result.failed()) {
            return failure(result.getFailureDetail(), Response.Status.BAD_GATEWAY);
        }
        return proxyResponse(result.getContent());
    }

    private Response proxyIdentityGet(String path, Map<String, String> queryParams) {
        var identityServiceClient = identityServiceClient();
        if (identityServiceClient == null || !identityServiceClient.isEnabled()) {
            return unavailable("IdentityServiceClient is not registered");
        }
        var result = identityServiceClient.proxyGet(path, queryParams);
        if (result.failed()) {
            return failure(result.getFailureDetail(), Response.Status.BAD_GATEWAY);
        }
        return proxyResponse(result.getContent());
    }

    private Response proxyIdentityPost(String path, Object payload) {
        var identityServiceClient = identityServiceClient();
        if (identityServiceClient == null || !identityServiceClient.isEnabled()) {
            return unavailable("IdentityServiceClient is not registered");
        }
        var result = identityServiceClient.proxyPost(path, payload);
        if (result.failed()) {
            return failure(result.getFailureDetail(), Response.Status.BAD_GATEWAY);
        }
        return proxyResponse(result.getContent());
    }

    private Response proxyResponse(WalletServiceHttpResponse response) {
        return Response.status(response.statusCode()).entity(response.body()).type(MediaType.APPLICATION_JSON).build();
    }

    private Response proxyResponse(IdentityServiceHttpResponse response) {
        return Response.status(response.statusCode()).entity(response.body()).type(MediaType.APPLICATION_JSON).build();
    }

    private Response unavailable(String message) {
        return failure(message, Response.Status.SERVICE_UNAVAILABLE);
    }

    private Map<String, Object> tokenUnavailableBody(String nodeAddress, boolean includeBalance, int offset, int limit) {
        var body = new LinkedHashMap<String, Object>();
        body.put("nodeAddress", nodeAddress == null ? "" : nodeAddress);
        body.put("enabled", tokenEnabled);
        body.put("ready", false);
        body.put("service", "IncentiveToken");
        body.put("offset", Math.max(0, offset));
        body.put("limit", Math.max(1, limit));
        body.put("total", 0);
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

    private Object parseStructuredJson(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            if (typeManager != null) {
                return typeManager.getMapper().readValue(raw, Object.class);
            }
            return new com.fasterxml.jackson.databind.ObjectMapper().findAndRegisterModules().readValue(raw, Object.class);
        } catch (Exception ignored) {
            return raw;
        }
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
            String consumerDid, String identityFieldName, String identityFieldValue, String validFrom, String validUntil) {
        var baseConstraints = new java.util.ArrayList<Map<String, Object>>();
        addConstraint(baseConstraints, "purpose", purpose, "odrl:eq");
        addConstraint(baseConstraints, "region", region, "odrl:eq");
        addIdentityFieldConstraint(baseConstraints, identityFieldName, identityFieldValue);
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

    private void addIdentityFieldConstraint(List<Map<String, Object>> constraints, String fieldName, String fieldValue) {
        if (fieldName == null || fieldName.isBlank() || fieldValue == null || fieldValue.isBlank()) {
            return;
        }
        addConstraint(constraints, "identityField", fieldName.trim() + "=" + fieldValue.trim(), "odrl:eq");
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

    private String buildManualRewardId(PlatformUsageRecord usageRecord) {
        return firstNonBlank(
                usageRecord == null ? null : usageRecord.getTransferId(),
                usageRecord == null ? null : usageRecord.getContractId(),
                "manual-wallet-settlement") + ":manual";
    }

    private void rememberDid(DidDocument document) {
        var nodeDirectoryService = nodeDirectoryService();
        if (nodeDirectoryService != null) {
            nodeDirectoryService.remember(document);
        }
    }

    private DidDocument loadLocalNode() {
        if (isBlank(localDid)) {
            return null;
        }

        var didService = didService();
        if (didService != null) {
            var result = didService.resolve(localDid);
            if (result.succeeded()) {
                rememberDid(result.getContent());
                return result.getContent();
            }
        }

        return new DidDocument(localDid, localPublicKeyBase64, localServiceEndpoint, localDid, "", "", true);
    }

    private boolean matchesNodeKeyword(DidDocument document, String keyword) {
        if (document == null) {
            return false;
        }
        if (isBlank(keyword)) {
            return true;
        }
        var normalized = keyword.trim().toLowerCase();
        return containsIgnoreCase(document.getDid(), normalized)
                || containsIgnoreCase(document.getController(), normalized)
                || containsIgnoreCase(document.getServiceEndpoint(), normalized);
    }

    private boolean matchesNodeKeyword(NodeDirectoryRecord record, String keyword, boolean includeInactive) {
        if (record == null) {
            return false;
        }
        if (!includeInactive && Boolean.FALSE.equals(record.getActive())) {
            return false;
        }
        if (isBlank(keyword)) {
            return true;
        }
        var normalized = keyword.trim().toLowerCase();
        return containsIgnoreCase(record.getDid(), normalized)
                || containsIgnoreCase(record.getController(), normalized)
                || containsIgnoreCase(record.getServiceEndpoint(), normalized);
    }

    private boolean containsIgnoreCase(String value, String keyword) {
        return value != null && value.toLowerCase().contains(keyword);
    }

    private String defaultBlank(String value) {
        return value == null ? "" : value;
    }

    private WalletSettlementRequest buildWalletSettlementRequest(PlatformUsageRecord usageRecord, WalletSettlementTriggerRequest request) {
        var settlementRequest = new WalletSettlementRequest();
        settlementRequest.setTransferId(firstNonBlank(request.getTransferId(), usageRecord.getTransferId()));
        settlementRequest.setContractId(firstNonBlank(request.getContractId(), usageRecord.getContractId()));
        settlementRequest.setAssetId(firstNonBlank(request.getAssetId(), usageRecord.getAssetId()));
        settlementRequest.setConnectorId(firstNonBlank(usageRecord.getConnectorId(), usageRecord.getProviderNodeDid()));
        settlementRequest.setConnectorName(usageRecord.getConnectorName());
        settlementRequest.setProviderNodeDid(usageRecord.getProviderNodeDid());
        settlementRequest.setPublisherUserId(firstNonBlank(usageRecord.getPublisherUserId(), usageRecord.getWalletUserId()));
        settlementRequest.setPublisherOrgId(usageRecord.getPublisherOrgId());
        settlementRequest.setOwnerDeptId(usageRecord.getOwnerDeptId());
        settlementRequest.setRequesterUserId(usageRecord.getRequesterUserId());
        settlementRequest.setRequesterOrgId(usageRecord.getRequesterOrgId());
        settlementRequest.setRewardId(firstNonBlank(request.getRewardId(), buildManualRewardId(usageRecord)));
        settlementRequest.setRewardAmount(request.getRewardAmount());
        settlementRequest.setRewardTxHash(firstNonBlank(request.getRewardTxHash(), "MANUAL_TRIGGER"));
        settlementRequest.setRewardStatus(firstNonBlank(request.getRewardStatus(), "CONFIRMED"));
        return settlementRequest;
    }

    private WarehouseTemplateRecord mapWarehouseTemplateRequest(WarehouseTemplateRequest request) {
        var record = new WarehouseTemplateRecord();
        if (request == null) {
            return record;
        }

        record.setTemplateId(request.getTemplateId());
        record.setName(request.getName());
        record.setDescription(request.getDescription());
        record.setMode(request.getMode());
        record.setEndpoint(request.getEndpoint());
        record.setSqlText(request.getSqlText());
        record.setTableName(request.getTableName());
        record.setHttpMethod(request.getHttpMethod());
        record.setBodyTemplate(request.getBodyTemplate());
        record.setHeadersJson(request.getHeadersJson());
        record.setFileName(request.getFileName());
        record.setMediaType(request.getMediaType());
        record.setTimeoutSeconds(request.getTimeoutSeconds());
        record.setFetchSize(request.getFetchSize());
        record.setNodeDid(request.getNodeDid());
        record.setTransferType(request.getTransferType());
        record.setParameterExample(request.getParameterExample());
        record.setParameterDescription(request.getParameterDescription());
        record.setEnabled(request.getEnabled());
        return record;
    }

    private void syncBusinessWalletOutcome(BusinessUsageService businessUsageService, PlatformUsageRecord usageRecord,
            WalletSettlementOutcome outcome) {
        var result = businessUsageService.updateWalletSettlementOutcome(
                firstNonBlank(usageRecord.getTransferId(), outcome.getTransferId()),
                firstNonBlank(usageRecord.getContractId(), outcome.getContractId()),
                firstNonBlank(usageRecord.getAssetId(), outcome.getAssetId()),
                firstNonBlank(outcome.getConnectorId(), usageRecord.getConnectorId()),
                firstNonBlank(outcome.getConnectorName(), usageRecord.getConnectorName()),
                firstNonBlank(outcome.getWalletUserId()),
                firstNonBlank(outcome.getWalletName()),
                firstNonBlank(outcome.getWalletAddress()),
                firstNonBlank(outcome.getWalletDid()),
                outcome.getSettlementRatioBps(),
                outcome.getSettlementAmount() == null ? 0L : outcome.getSettlementAmount(),
                firstNonBlank(outcome.getTxHash()),
                firstNonBlank(outcome.getStatus(), "NOT_TRIGGERED"));
        if (result.failed()) {
            throw new IllegalStateException("Failed to sync business wallet settlement outcome: " + result.getFailureDetail());
        }
    }

    private void recordManualSettlementEvent(PlatformUsageRecord usageRecord, WalletSettlementOutcome outcome,
            WalletSettlementTriggerRequest request, String eventType, String state, String message, String errorDetail) {
        var exchangeEventService = exchangeEventService();
        if (exchangeEventService == null || !exchangeEventService.isEnabled()) {
            return;
        }

        var record = new ExchangeEventRecord();
        record.setPhase("SETTLEMENT");
        record.setEventType(eventType);
        record.setState(firstNonBlank(state));
        record.setMessage(message);
        record.setErrorDetail(firstNonBlank(errorDetail));
        record.setTransferId(firstNonBlank(
                outcome == null ? null : outcome.getTransferId(),
                request == null ? null : request.getTransferId(),
                usageRecord == null ? null : usageRecord.getTransferId()));
        record.setContractId(firstNonBlank(
                outcome == null ? null : outcome.getContractId(),
                request == null ? null : request.getContractId(),
                usageRecord == null ? null : usageRecord.getContractId()));
        record.setAssetId(firstNonBlank(
                outcome == null ? null : outcome.getAssetId(),
                request == null ? null : request.getAssetId(),
                usageRecord == null ? null : usageRecord.getAssetId()));
        record.setLocalParticipantId(localParticipantId);
        record.setLocalNodeDid(localDid);
        record.setLocalConnectorRole("PROVIDER");
        if (usageRecord != null) {
            record.setConnectorId(firstNonBlank(usageRecord.getConnectorId()));
            record.setConnectorName(firstNonBlank(usageRecord.getConnectorName()));
            record.setPublisherUserId(firstNonBlank(usageRecord.getPublisherUserId()));
            record.setPublisherOrgId(firstNonBlank(usageRecord.getPublisherOrgId()));
            record.setOwnerDeptId(firstNonBlank(usageRecord.getOwnerDeptId()));
            record.setRequesterUserId(firstNonBlank(usageRecord.getRequesterUserId()));
            record.setRequesterOrgId(firstNonBlank(usageRecord.getRequesterOrgId()));
            record.setApprovalTicket(firstNonBlank(usageRecord.getApprovalTicket()));
            record.setUsagePurpose(firstNonBlank(usageRecord.getUsagePurpose()));
        }
        if (outcome != null) {
            record.setDetailJson("{\"walletUserId\":\"" + safeJson(outcome.getWalletUserId())
                    + "\",\"walletDid\":\"" + safeJson(outcome.getWalletDid())
                    + "\",\"settlementAmount\":" + (outcome.getSettlementAmount() == null ? 0L : outcome.getSettlementAmount())
                    + ",\"txHash\":\"" + safeJson(outcome.getTxHash())
                    + "\",\"trigger\":\"manual\"}");
        }
        exchangeEventService.record(record);
    }

    private String encodePathSegment(String value) {
        return URLEncoder.encode(firstNonBlank(value), StandardCharsets.UTF_8);
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private String nullIfBlank(String value) {
        return isBlank(value) ? null : value.trim();
    }

    private String firstNonBlank(String... values) {
        for (var value : values) {
            if (!isBlank(value)) {
                return value;
            }
        }
        return "";
    }

    private Map<String, Object> productionCheck(String code, String name, boolean passed, String detail, String remediation) {
        var body = new LinkedHashMap<String, Object>();
        body.put("code", code);
        body.put("name", name);
        body.put("status", passed ? "PASS" : "FAIL");
        body.put("passed", passed);
        body.put("detail", firstNonBlank(detail, "-"));
        body.put("remediation", firstNonBlank(remediation, "-"));
        return body;
    }

    private String summarizeProductionChecks(List<Map<String, Object>> checks) {
        return checks.stream().allMatch(check -> Boolean.TRUE.equals(check.get("passed"))) ? "PASS" : "FAIL";
    }

    private boolean isProductionManagementAuthConfigured() {
        var normalized = firstNonBlank(managementAuthMode, "none").toLowerCase(java.util.Locale.ROOT);
        return !"none".equals(normalized) && !"legacy-api-key".equals(normalized);
    }

    private boolean isProductionEndpoint(String endpoint) {
        if (endpoint == null || endpoint.isBlank()) {
            return false;
        }
        var value = endpoint.toLowerCase(java.util.Locale.ROOT);
        return !(value.contains("localhost") || value.contains("127.0.0.1") || value.contains("0.0.0.0"));
    }

    private String safeJson(String value) {
        return firstNonBlank(value).replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private Map<String, Object> store(String name, String description) {
        return Map.of(
                "name", name,
                "description", description);
    }
}
