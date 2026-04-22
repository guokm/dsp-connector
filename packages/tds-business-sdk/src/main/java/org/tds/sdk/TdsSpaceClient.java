package org.tds.sdk;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 业务系统对接 TDS 的轻量 Java SDK。
 * <p>
 * 推荐业务方优先使用少量高阶接口完成完整流程：
 * <ul>
 *   <li>{@link #registerDid(Object)}</li>
 *   <li>{@link #discoverNode(String)}</li>
 *   <li>{@link #publishDataOffering(Object)}</li>
 *   <li>{@link #listAssets(int, int)}</li>
 *   <li>{@link #startDataExchange(Object)}</li>
 *   <li>{@link #getExchangeStatus(Object)}</li>
 * </ul>
 * 同时保留原子接口，便于运维、联调或高级场景按步骤控制。
 */
public class TdsSpaceClient {
    private static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(15);
    private static final Duration DEFAULT_NEGOTIATION_WAIT = Duration.ofSeconds(60);
    private static final Duration DEFAULT_POLL_INTERVAL = Duration.ofSeconds(1);

    private static final String MANAGEMENT_CONTEXT = "https://w3id.org/edc/connector/management/v2";
    private static final String EDC_CONTEXT = "https://w3id.org/edc/v0.0.1/ns/";
    private static final String DSP_PROTOCOL = "dataspace-protocol-http:2025-1";
    private static final String DEFAULT_PROVIDER_PARTICIPANT_ID = "tds-provider-participant";

    private static final Set<String> NEGOTIATION_FAILURE_STATES = Set.of("TERMINATED", "DECLINED", "ERROR", "FAILED");
    private static final Set<String> TRANSFER_COMPLETED_STATES = Set.of("COMPLETED");

    private final String managementBaseUrl;
    private final String apiKey;
    private final Duration timeout;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    private TdsSpaceClient(Builder builder) {
        this.managementBaseUrl = normalizeBaseUrl(builder.managementBaseUrl);
        if (this.managementBaseUrl.isBlank()) {
            throw new IllegalArgumentException("managementBaseUrl is required");
        }
        this.apiKey = builder.apiKey == null ? "" : builder.apiKey.trim();
        this.timeout = builder.timeout == null ? DEFAULT_TIMEOUT : builder.timeout;
        this.httpClient = HttpClient.newBuilder().connectTimeout(this.timeout).build();
        this.objectMapper = new ObjectMapper().findAndRegisterModules();
    }

    public static Builder builder() {
        return new Builder();
    }

    /**
     * 直接发起 GET 请求并解析 JSON。
     * <p>
     * 适用于 SDK 尚未封装的新接口或排障场景。
     *
     * @param path 管理接口路径，例如 {@code /tds/status}
     * @return 服务返回的 JSON；空响应时返回空对象
     */
    public JsonNode getJson(String path) {
        return getJson(path, Map.of());
    }

    /**
     * 直接发起带查询参数的 GET 请求并解析 JSON。
     *
     * @param path 管理接口路径
     * @param queryParams 查询参数，null 和空字符串会被自动忽略
     * @return 服务返回的 JSON；空响应时返回空对象
     */
    public JsonNode getJson(String path, Map<String, ?> queryParams) {
        return parseJson(send("GET", path, queryParams, null));
    }

    /**
     * 直接发起 POST 请求并解析 JSON。
     * <p>
     * 入参允许为 {@code String JSON}、{@code Map}、POJO 或 {@code JsonNode}。
     *
     * @param path 管理接口路径
     * @param payload 请求 JSON
     * @return 服务返回的 JSON；空响应时返回空对象
     */
    public JsonNode postJson(String path, Object payload) {
        return parseJson(send("POST", path, Map.of(), payload));
    }

    /**
     * 直接发起 POST 请求，适合已拼好的原始 JSON 字符串。
     *
     * @param path 管理接口路径
     * @param jsonPayload 原始 JSON 字符串
     * @return 服务返回的 JSON；空响应时返回空对象
     */
    public JsonNode postJson(String path, String jsonPayload) {
        return parseJson(send("POST", path, Map.of(), jsonPayload));
    }

    /**
     * 直接发起 GET 请求并返回原始响应字符串。
     *
     * @param path 管理接口路径
     * @param queryParams 查询参数
     * @return 原始响应体
     */
    public String getRawJson(String path, Map<String, ?> queryParams) {
        return send("GET", path, queryParams, null);
    }

    /**
     * 直接发起 POST 请求并返回原始响应字符串。
     *
     * @param path 管理接口路径
     * @param payload 请求 JSON
     * @return 原始响应体
     */
    public String postRawJson(String path, Object payload) {
        return send("POST", path, Map.of(), payload);
    }

    /**
     * 直接发起 DELETE 请求并解析 JSON。
     *
     * @param path 管理接口路径
     * @return 服务返回的 JSON；空响应时返回空对象
     */
    public JsonNode deleteJson(String path) {
        return parseJson(send("DELETE", path, Map.of(), null));
    }

    /**
     * 查询当前节点的区块链、DID、钱包、Token 等运行状态。
     *
     * @return 响应包含 {@code blockchain}、{@code did}、{@code wallet}、{@code token} 等字段
     */
    public JsonNode getStatus() {
        return getJson("/tds/status");
    }

    /**
     * 查询独立身份颁发服务状态。
     *
     * @return 响应包含签发者 DID、支持的 VC 类型、支持格式和当前协议模式
     */
    public JsonNode getIdentityIssuerStatus() {
        return getJson("/tds/identity/status");
    }

    /**
     * 查询当前部署的持久化落点。
     *
     * @return 响应包含控制面 Postgres、审计 MySQL、钱包服务和链上合约的落点说明
     */
    public JsonNode getPersistence() {
        return getJson("/tds/persistence");
    }

    /**
     * 注册或更新链上 DID 文档。
     * <p>
     * 入参 JSON 字段：
     * {@code did} 必填；
     * {@code participantId}、{@code displayName}、{@code organizationId}、{@code organizationName}、
     * {@code identityType}、{@code identityFields}、{@code issueCredential} 用于把 DID 注册和身份主档初始化打通；
     * {@code publicKeyBase64}、{@code serviceEndpoint} 常用；
     * {@code controller}、{@code created}、{@code updated}、{@code active} 可选。
     * <p>
     * 返回 JSON 字段：
     * {@code ready} 表示 DID 服务是否可用；
     * {@code document} 为链上确认后的 DID 文档。若同时配置了 identity-service，请求成功后还会自动同步身份主档，
     * 并可按 {@code issueCredential=true} 自动签发首张身份凭证。
     */
    public JsonNode registerDid(Object payload) {
        return postJson("/tds/dids", payload);
    }

    /**
     * 创建或更新身份主档。
     * <p>
     * 常用入参字段：
     * {@code identityId}、{@code participantId}、{@code did}、{@code displayName}、{@code organizationId}、
     * {@code organizationName}、{@code identityType}、{@code serviceEndpoint}、{@code identityFields}。
     *
     * @param payload 身份主档 JSON
     * @return 身份主档 JSON
     */
    public JsonNode upsertIdentityProfile(Object payload) {
        return postJson("/tds/identity/profiles", payload);
    }

    /**
     * 查询身份主档列表。
     *
     * @param queryParams 支持 {@code participantId}、{@code did}、{@code identityType}、{@code status}、
     *                    {@code offset}、{@code limit}
     * @return 身份主档分页 JSON
     */
    public JsonNode listIdentityProfiles(Map<String, ?> queryParams) {
        return getJson("/tds/identity/profiles", queryParams);
    }

    /**
     * 查询单个身份主档。
     *
     * @param identityId 身份主档 ID
     * @return 身份主档 JSON
     */
    public JsonNode getIdentityProfile(String identityId) {
        return getJson("/tds/identity/profiles/" + encodePathSegment(requireNonBlank(identityId, "identityId is required")));
    }

    /**
     * 按 DID 查询身份主档。
     *
     * @param did 身份 DID
     * @return 身份主档 JSON
     */
    public JsonNode getIdentityProfileByDid(String did) {
        return getJson("/tds/identity/profiles/by-did/" + encodePathSegment(requireNonBlank(did, "did is required")));
    }

    /**
     * 按 participantId 查询身份主档。
     *
     * @param participantId EDC / DCP participantId
     * @return 身份主档 JSON
     */
    public JsonNode getIdentityProfileByParticipantId(String participantId) {
        return getJson("/tds/identity/profiles/by-participant/" + encodePathSegment(requireNonBlank(participantId, "participantId is required")));
    }

    /**
     * 为某个身份签发 VC。
     * <p>
     * 常用入参字段：
     * {@code identityId} 或 {@code did} 或 {@code participantId} 至少一项；
     * {@code credentialType}、{@code vcFormat}、{@code expirationDate}、{@code additionalClaims} 可选。
     *
     * @param payload 身份凭证签发请求 JSON
     * @return 身份凭证 JSON
     */
    public JsonNode issueIdentityCredential(Object payload) {
        return postJson("/tds/identity/credentials/issue", payload);
    }

    /**
     * 查询身份凭证列表。
     *
     * @param queryParams 支持 {@code identityId}、{@code participantId}、{@code did}、
     *                    {@code credentialStatus}、{@code offset}、{@code limit}
     * @return 身份凭证分页 JSON
     */
    public JsonNode listIdentityCredentials(Map<String, ?> queryParams) {
        return getJson("/tds/identity/credentials", queryParams);
    }

    /**
     * 查询单张身份凭证。
     *
     * @param credentialId 凭证 ID
     * @return 身份凭证 JSON
     */
    public JsonNode getIdentityCredential(String credentialId) {
        return getJson("/tds/identity/credentials/" + encodePathSegment(requireNonBlank(credentialId, "credentialId is required")));
    }

    /**
     * 查询某个 DID 或 participantId 最新有效的身份凭证。
     *
     * @param queryParams 支持 {@code did}、{@code participantId}
     * @return 身份凭证 JSON
     */
    public JsonNode getLatestActiveIdentityCredential(Map<String, ?> queryParams) {
        return getJson("/tds/identity/credentials/latest-active", queryParams);
    }

    /**
     * 撤销一张身份凭证。
     *
     * @param credentialId 凭证 ID
     * @param payload 撤销请求 JSON，支持 {@code reason}
     * @return 更新后的身份凭证 JSON
     */
    public JsonNode revokeIdentityCredential(String credentialId, Object payload) {
        return postJson("/tds/identity/credentials/" + encodePathSegment(requireNonBlank(credentialId, "credentialId is required")) + "/revoke", payload);
    }

    /**
     * 基于 VC 凭证签发 STS 临时访问令牌。
     *
     * @param payload STS 签发请求，支持 {@code credentialId}、{@code audience}、{@code scope}、{@code ttlMinutes}
     * @return 签发结果；明文 accessToken 只在该响应中返回
     */
    public JsonNode issueStsToken(Object payload) {
        return postJson("/tds/identity/sts/issue", payload);
    }

    /**
     * 校验 STS 临时访问令牌。
     *
     * @param payload 支持 {@code token}、{@code audience}、{@code scope}
     * @return introspection 结果
     */
    public JsonNode introspectStsToken(Object payload) {
        return postJson("/tds/identity/sts/introspect", payload);
    }

    /**
     * 查询 STS 授权台账。
     *
     * @param queryParams 支持 {@code partnerOrgId}、{@code credentialId}、{@code subjectDid}、{@code status}、
     *                    {@code businessRefId}、{@code offset}、{@code limit}
     * @return STS 授权分页 JSON
     */
    public JsonNode listStsGrants(Map<String, ?> queryParams) {
        return getJson("/tds/identity/sts", queryParams);
    }

    /**
     * 查询单个 STS 授权。
     *
     * @param grantId 授权 ID
     * @return 授权详情 JSON
     */
    public JsonNode getStsGrant(String grantId) {
        return getJson("/tds/identity/sts/" + encodePathSegment(requireNonBlank(grantId, "grantId is required")));
    }

    /**
     * 撤销 STS 临时访问令牌。
     *
     * @param grantId 授权 ID
     * @param payload 支持 {@code reason}
     * @return 撤销后的授权详情 JSON
     */
    public JsonNode revokeStsToken(String grantId, Object payload) {
        return postJson("/tds/identity/sts/" + encodePathSegment(requireNonBlank(grantId, "grantId is required")) + "/revoke", payload);
    }

    /**
     * 按令牌或授权 ID 撤销 STS。
     *
     * @param payload 支持 {@code grantId}、{@code token}、{@code reason}
     * @return 撤销后的授权详情 JSON
     */
    public JsonNode revokeStsToken(Object payload) {
        return postJson("/tds/identity/sts/revoke", payload);
    }

    /**
     * 解析链上的 DID 文档。
     *
     * @param did DID 字符串，例如 {@code did:tds:warehouse-node}
     * @return 响应包含 {@code ready} 和 {@code document}
     */
    public JsonNode resolveDid(String did) {
        return getJson("/tds/dids/" + encodePathSegment(requireNonBlank(did, "did is required")));
    }

    /**
     * 查询本地节点目录缓存。
     * <p>
     * 支持查询参数：
     * {@code keyword} 关键字模糊搜索；
     * {@code includeInactive} 是否包含失活节点；
     * {@code includeLocal} 是否附带本节点；
     * {@code limit} 返回条数。
     * <p>
     * 返回 JSON 字段：
     * {@code localDid} 当前节点 DID；
     * {@code items} 节点列表，每项包含
     * {@code did}、{@code serviceEndpoint}、{@code protocolAddress}、{@code controller}、
     * {@code active}、{@code local}、{@code source}、{@code cachedAt}。
     */
    public JsonNode listNodes(Map<String, ?> queryParams) {
        return getJson("/tds/nodes", queryParams);
    }

    /**
     * 按 DID 发现一个节点，并把结果写入 Connector 本地节点目录缓存。
     * <p>
     * 入参 JSON 字段：
     * {@code did} 必填。
     * <p>
     * 返回 JSON 字段：
     * {@code did}、{@code serviceEndpoint}、{@code protocolAddress}、{@code controller}、
     * {@code active}、{@code local}、{@code source}、{@code cachedAt}。
     */
    public JsonNode discoverNode(Object payload) {
        return postJson("/tds/nodes/discover", payload);
    }

    /**
     * 按 DID 发现一个节点。
     *
     * @param did 节点 DID，例如 {@code did:tds:provider-node-001}
     * @return 节点目录 JSON
     */
    public JsonNode discoverNode(String did) {
        var payload = objectMapper.createObjectNode();
        payload.put("did", requireNonBlank(did, "did is required"));
        return discoverNode(payload);
    }

    /**
     * 从链上分页同步节点目录到本地缓存。
     * <p>
     * 入参 JSON 字段：
     * {@code offset} 起始偏移，默认 0；
     * {@code limit} 返回条数，默认 200；
     * {@code includeInactive} 是否包含失活 DID。
     * <p>
     * 返回 JSON 字段：
     * {@code syncedCount} 本次同步条数；
     * {@code items} 已同步到本地目录的节点列表。
     */
    public JsonNode syncNodes(Object payload) {
        return postJson("/tds/nodes/sync", payload);
    }

    /**
     * 从链上同步节点目录到本地缓存。
     *
     * @param limit 返回条数
     * @param includeInactive 是否包含失活 DID
     * @return 节点目录同步结果
     */
    public JsonNode syncNodes(int limit, boolean includeInactive) {
        var payload = objectMapper.createObjectNode();
        payload.put("offset", 0);
        payload.put("limit", Math.max(1, limit));
        payload.put("includeInactive", includeInactive);
        return syncNodes(payload);
    }

    /**
     * 按 DID 解析节点的 DSP 协议地址。
     *
     * @param did 节点 DID
     * @return 节点的 {@code protocolAddress/serviceEndpoint}
     */
    public String resolveNodeAddressByDid(String did) {
        return resolveNodeAddress(requireNonBlank(did, "did is required"));
    }

    /**
     * 创建或更新钱包主档。
     * <p>
     * 常用入参字段：
     * {@code walletUserId}、{@code walletDid}、{@code walletAddress}、{@code connectorDid}、
     * {@code connectorId}、{@code settlementRatioBps}。
     *
     * @param payload 钱包主档 JSON
     * @return 钱包服务返回的钱包主档 JSON
     */
    public JsonNode upsertWallet(Object payload) {
        return postJson("/tds/wallets", payload);
    }

    /**
     * 查询钱包主档列表。
     *
     * @param queryParams 支持 {@code walletUserId}、{@code connectorDid}、{@code connectorId}、{@code limit}
     * @return 钱包服务返回的列表 JSON，通常包含 {@code items}
     */
    public JsonNode listWallets(Map<String, ?> queryParams) {
        return getJson("/tds/wallets", queryParams);
    }

    /**
     * 查询单个钱包主档。
     *
     * @param walletUserId 钱包用户 ID
     * @param queryParams 支持 {@code connectorDid}、{@code connectorId}
     * @return 钱包主档 JSON
     */
    public JsonNode getWallet(String walletUserId, Map<String, ?> queryParams) {
        return getJson("/tds/wallets/" + encodePathSegment(requireNonBlank(walletUserId, "walletUserId is required")), queryParams);
    }

    /**
     * 给钱包 DID 充值。
     * <p>
     * 常用入参字段：
     * {@code walletUserId} 或 {@code walletDid} 至少一项，
     * {@code amount} 必填，
     * {@code operatorId}、{@code operatorName}、{@code reason} 建议填写。
     *
     * @param payload 充值请求 JSON
     * @return 充值流水 JSON，关键字段包含 {@code status}、{@code txHash}、{@code amount}
     */
    public JsonNode rechargeDid(Object payload) {
        return postJson("/tds/wallet-recharges", payload);
    }

    /**
     * 查询钱包充值流水。
     *
     * @param queryParams 支持 {@code walletUserId}、{@code walletDid}、{@code status}、{@code limit}
     * @return 充值流水列表 JSON
     */
    public JsonNode listWalletRecharges(Map<String, ?> queryParams) {
        return getJson("/tds/wallet-recharges", queryParams);
    }

    /**
     * 查询单笔钱包充值流水。
     *
     * @param rechargeId 充值流水 ID
     * @return 充值流水 JSON
     */
    public JsonNode getWalletRecharge(String rechargeId) {
        return getJson("/tds/wallet-recharges/" + encodePathSegment(requireNonBlank(rechargeId, "rechargeId is required")));
    }

    /**
     * 触发平台到用户钱包的分账补偿。
     *
     * @param payload 分账触发 JSON；至少需要 {@code transferId} 或 {@code contractId}，以及 {@code rewardAmount}
     * @return 分账结果 JSON，关键字段包含 {@code status}、{@code settlementAmount}、{@code txHash}
     */
    public JsonNode triggerWalletSettlement(Object payload) {
        return postJson("/tds/wallet-settlements/trigger", payload);
    }

    /**
     * 查询钱包分账流水。
     *
     * @param queryParams 支持 {@code walletUserId}、{@code connectorDid}、{@code connectorId}、{@code limit}
     * @return 钱包分账流水列表 JSON
     */
    public JsonNode listWalletSettlements(Map<String, ?> queryParams) {
        return getJson("/tds/wallet-settlements", queryParams);
    }

    /**
     * 查询单笔钱包分账流水。
     *
     * @param settlementId 分账流水 ID
     * @return 分账流水 JSON
     */
    public JsonNode getWalletSettlement(String settlementId) {
        return getJson("/tds/wallet-settlements/" + encodePathSegment(requireNonBlank(settlementId, "settlementId is required")));
    }

    /**
     * 回写业务侧传输上下文。
     *
     * @param payload 业务补录 JSON，常用字段为 {@code transferId}、{@code contractId}、{@code assetId}、申请人/发布人信息
     * @return 平台业务台账记录 JSON
     */
    public JsonNode recordBusinessTransfer(Object payload) {
        return postJson("/tds/business/transfers", payload);
    }

    /**
     * 查询资产列表，默认返回标准化后的数组。
     *
     * @return 资产数组
     */
    public ArrayNode listAssets() {
        return listAssets(0, 50);
    }

    /**
     * 查询资产列表，默认返回标准化后的数组。
     *
     * @param offset 起始偏移
     * @param limit 返回条数
     * @return 资产数组，每个元素通常带有 {@code @id}、{@code properties}、{@code dataAddress}
     */
    public ArrayNode listAssets(int offset, int limit) {
        return requestCollection("/v3/assets/request", offset, limit);
    }

    /**
     * 查询单个资产详情。
     *
     * @param assetId 资产 ID
     * @return 资产详情 JSON
     */
    public JsonNode getAsset(String assetId) {
        return getJson("/v3/assets/" + encodePathSegment(requireNonBlank(assetId, "assetId is required")));
    }

    /**
     * 创建资产。
     *
     * @param payload 资产 JSON，常见字段为 {@code @id}、{@code properties}、{@code dataAddress}
     * @return 创建响应 JSON
     */
    public JsonNode createAsset(Object payload) {
        return postJson("/v3/assets", payload);
    }

    /**
     * 查询策略定义列表，默认返回标准化后的数组。
     *
     * @return 策略定义数组
     */
    public ArrayNode listPolicyDefinitions() {
        return listPolicyDefinitions(0, 50);
    }

    /**
     * 查询策略定义列表，默认返回标准化后的数组。
     *
     * @param offset 起始偏移
     * @param limit 返回条数
     * @return 策略定义数组
     */
    public ArrayNode listPolicyDefinitions(int offset, int limit) {
        return requestCollection("/v3/policydefinitions/request", offset, limit);
    }

    /**
     * 创建策略定义。
     *
     * @param payload 策略定义 JSON，通常包含 {@code @id} 和 {@code policy}
     * @return 创建响应 JSON
     */
    public JsonNode createPolicyDefinition(Object payload) {
        return postJson("/v3/policydefinitions", payload);
    }

    /**
     * 查询策略模板。
     *
     * @param queryParams 支持 {@code policyId}、{@code purpose}、{@code region}、{@code consumerDid}、
     *                    {@code identityFieldName}、{@code identityFieldValue} 等参数
     * @return 预填好的策略定义 JSON 模板
     */
    public JsonNode getPolicyTemplate(Map<String, ?> queryParams) {
        return getJson("/tds/templates/policy", queryParams);
    }

    /**
     * 查询合同定义列表，默认返回标准化后的数组。
     *
     * @return 合同定义数组
     */
    public ArrayNode listContractDefinitions() {
        return listContractDefinitions(0, 50);
    }

    /**
     * 查询合同定义列表，默认返回标准化后的数组。
     *
     * @param offset 起始偏移
     * @param limit 返回条数
     * @return 合同定义数组
     */
    public ArrayNode listContractDefinitions(int offset, int limit) {
        return requestCollection("/v3/contractdefinitions/request", offset, limit);
    }

    /**
     * 创建合同定义。
     *
     * @param payload 合同定义 JSON，通常包含 {@code @id}、{@code accessPolicyId}、{@code contractPolicyId}、{@code assetsSelector}
     * @return 创建响应 JSON
     */
    public JsonNode createContractDefinition(Object payload) {
        return postJson("/v3/contractdefinitions", payload);
    }

    /**
     * 查询合同定义模板。
     *
     * @param queryParams 支持 {@code definitionId}、{@code accessPolicyId}、{@code contractPolicyId}、{@code assetId}
     * @return 预填好的合同定义 JSON 模板
     */
    public JsonNode getContractDefinitionTemplate(Map<String, ?> queryParams) {
        return getJson("/tds/templates/contract-definition", queryParams);
    }

    /**
     * 一次性发布“资产 + 策略 + 合同定义”。
     * <p>
     * 入参 JSON 结构：
     * {@code {"asset": {...}, "policyDefinition": {...}, "contractDefinition": {...}|[...]}}。
     * <p>
     * 返回 JSON 字段：
     * {@code assetId}、{@code policyId}、{@code contractDefinitionIds}，
     * 以及每一步的原始响应 {@code asset}、{@code policyDefinition}、{@code contractDefinitions}。
     */
    public JsonNode publishDataOffering(Object payload) {
        var request = toObjectNode(payload, "publishDataOffering payload must be a JSON object");
        var assetPayload = requireNode(request, "asset", "publishDataOffering requires 'asset'");
        var policyPayload = requireNode(request, "policyDefinition", "publishDataOffering requires 'policyDefinition'");
        var contractPayload = requireNode(request, "contractDefinition", "publishDataOffering requires 'contractDefinition'");

        var assetResult = createOrReuse("asset", assetPayload, () -> createAsset(assetPayload));
        var policyResult = createOrReuse("policyDefinition", policyPayload, () -> createPolicyDefinition(policyPayload));

        var contractResults = objectMapper.createArrayNode();
        if (contractPayload.isArray()) {
            for (var item : contractPayload) {
                contractResults.add(createOrReuse("contractDefinition", item, () -> createContractDefinition(item)));
            }
        } else {
            contractResults.add(createOrReuse("contractDefinition", contractPayload, () -> createContractDefinition(contractPayload)));
        }

        var response = objectMapper.createObjectNode();
        response.set("asset", assetResult);
        response.set("policyDefinition", policyResult);
        response.set("contractDefinitions", contractResults);
        putIfNotBlank(response, "assetId", firstNonBlank(extractId(assetResult), extractId(assetPayload)));
        putIfNotBlank(response, "policyId", firstNonBlank(extractId(policyResult), extractId(policyPayload)));

        var contractIds = objectMapper.createArrayNode();
        for (int index = 0; index < contractResults.size(); index++) {
            var created = contractResults.get(index);
            var source = contractPayload.isArray() ? contractPayload.get(index) : contractPayload;
            var contractId = firstNonBlank(extractId(created), extractId(source));
            if (!contractId.isBlank()) {
                contractIds.add(contractId);
            }
        }
        response.set("contractDefinitionIds", contractIds);
        return response;
    }

    private JsonNode createOrReuse(String resourceType, JsonNode payload, java.util.function.Supplier<JsonNode> creator) {
        try {
            return creator.get();
        } catch (TdsSdkException exception) {
            if (!isObjectConflict(exception)) {
                throw exception;
            }
            // EDC 创建接口是幂等业务场景的常见交界面：对象已存在时继续后续资源发布，
            // 避免“资产已建成但策略/合同未建成”的半成功状态卡住补偿链路。
            var reused = objectMapper.createObjectNode();
            putIfNotBlank(reused, "@id", extractId(payload));
            putIfNotBlank(reused, "resourceType", resourceType);
            reused.put("reused", true);
            reused.put("message", "Object already exists, reused by publishDataOffering");
            return reused;
        }
    }

    /**
     * 拉取目录。
     * <p>
     * 原子模式下可直接传完整 {@code CatalogRequest} JSON。
     *
     * @param payload 目录请求 JSON
     * @return 原始目录响应 JSON
     */
    public JsonNode requestCatalog(Object payload) {
        return postJson("/v3/catalog/request", payload);
    }

    /**
     * 按常用业务参数拉取目录。
     *
     * @param counterPartyAddress Provider DSP 地址
     * @param counterPartyId Provider 参与方 ID 或 Provider DID，可为空
     * @param querySpec 自定义 QuerySpec，可为空
     * @return 原始目录响应 JSON
     */
    public JsonNode requestCatalog(String counterPartyAddress, String counterPartyId, Map<String, ?> querySpec) {
        var payload = objectMapper.createObjectNode();
        payload.put("counterPartyAddress", requireNonBlank(counterPartyAddress, "counterPartyAddress is required"));
        if (!isBlank(counterPartyId)) {
            payload.put("counterPartyId", counterPartyId);
        }
        if (querySpec != null && !querySpec.isEmpty()) {
            payload.set("querySpec", objectMapper.valueToTree(querySpec));
        }
        return requestCatalog(prepareCatalogRequest(payload));
    }

    /**
     * 查询合同谈判列表，默认返回标准化后的数组。
     *
     * @return 谈判数组
     */
    public ArrayNode listNegotiations() {
        return listNegotiations(0, 50);
    }

    /**
     * 查询合同谈判列表，默认返回标准化后的数组。
     *
     * @param offset 起始偏移
     * @param limit 返回条数
     * @return 谈判数组
     */
    public ArrayNode listNegotiations(int offset, int limit) {
        return requestCollection("/v3/contractnegotiations/request", offset, limit);
    }

    /**
     * 查询单个合同谈判状态。
     *
     * @param negotiationId 谈判 ID
     * @return 谈判详情 JSON，关键字段通常为 {@code state}、{@code contractAgreementId}
     */
    public JsonNode getNegotiation(String negotiationId) {
        return getJson("/v3/contractnegotiations/" + encodePathSegment(requireNonBlank(negotiationId, "negotiationId is required")));
    }

    /**
     * 发起合同谈判。
     * <p>
     * 支持两种入参：
     * 1. 完整 {@code ContractRequest} JSON；
     * 2. 简化 JSON：{@code counterPartyAddress|counterPartyDid|providerDid + offerId + assetId + permissions + callbackUrl}。
     * <p>
     * 若只提供 DID，SDK 会先调用节点发现接口解析 `counterPartyAddress`；
     * 若未显式传 `providerId`，会优先使用 `providerDid/counterPartyDid` 作为参与方标识。
     *
     * @param payload 谈判请求 JSON
     * @return 谈判创建响应 JSON，通常包含 {@code @id}
     */
    public JsonNode startNegotiation(Object payload) {
        return postJson("/v3/contractnegotiations", prepareNegotiationRequest(toJsonNode(payload)));
    }

    /**
     * 同 {@link #startNegotiation(Object)}，保留兼容旧调用方。
     */
    public JsonNode initiateNegotiation(Object payload) {
        return startNegotiation(payload);
    }

    /**
     * 查询传输流程列表，默认返回标准化后的数组。
     *
     * @return 传输流程数组
     */
    public ArrayNode listTransfers() {
        return listTransfers(0, 50);
    }

    /**
     * 查询传输流程列表，默认返回标准化后的数组。
     *
     * @param offset 起始偏移
     * @param limit 返回条数
     * @return 传输流程数组
     */
    public ArrayNode listTransfers(int offset, int limit) {
        return requestCollection("/v3/transferprocesses/request", offset, limit);
    }

    /**
     * 查询单个传输流程状态。
     *
     * @param transferId 传输流程 ID
     * @return 传输详情 JSON，关键字段通常为 {@code state}、{@code contractId}
     */
    public JsonNode getTransfer(String transferId) {
        return getJson("/v3/transferprocesses/" + encodePathSegment(requireNonBlank(transferId, "transferId is required")));
    }

    /**
     * 发起数据传输。
     * <p>
     * 支持两种入参：
     * 1. 完整 {@code TransferRequest} JSON；
     * 2. 简化 JSON：{@code assetId + contractId + connectorAddress|connectorDid + destinationUrl}，
     * 可附带 {@code requesterUserId}、{@code requesterOrgId}、{@code approvalTicket}、{@code usagePurpose}。
     * <p>
     * 若只提供 `connectorDid/providerDid/counterPartyDid`，SDK 会自动解析 Provider DSP 地址。
     *
     * @param payload 传输请求 JSON
     * @return 传输创建响应 JSON，通常包含 {@code @id}
     */
    public JsonNode startTransfer(Object payload) {
        return postJson("/v3/transferprocesses", prepareTransferRequest(toJsonNode(payload), ""));
    }

    /**
     * 同 {@link #startTransfer(Object)}，保留兼容旧调用方。
     */
    public JsonNode initiateTransfer(Object payload) {
        return startTransfer(payload);
    }

    /**
     * 查询链上合同 / 本地审计复合状态。
     *
     * @param contractId 合同协议 ID
     * @return 响应包含 {@code onChain} 与 {@code localAudit}
     */
    public JsonNode getContract(String contractId) {
        return getJson("/tds/contracts/" + encodePathSegment(requireNonBlank(contractId, "contractId is required")));
    }

    /**
     * 查询传输审计缓存。
     *
     * @param transferId 传输流程 ID
     * @return 审计记录 JSON
     */
    public JsonNode getTransferAudit(String transferId) {
        return getJson("/tds/transfers/" + encodePathSegment(requireNonBlank(transferId, "transferId is required")));
    }

    /**
     * 查询业务补录台账。
     *
     * @param transferId 传输流程 ID
     * @return 平台业务台账 JSON
     */
    public JsonNode getBusinessTransfer(String transferId) {
        return getJson("/tds/business/transfers/" + encodePathSegment(requireNonBlank(transferId, "transferId is required")));
    }

    /**
     * 查询业务分账台账。
     *
     * @param queryParams 支持 {@code publisherUserId}、{@code requesterUserId}、{@code limit}
     * @return 分账台账列表 JSON
     */
    public JsonNode listBusinessSettlements(Map<String, ?> queryParams) {
        return getJson("/tds/business/settlements", queryParams);
    }

    /**
     * 查询 Token 激励概览。
     *
     * @param queryParams 支持 {@code nodeAddress}、{@code limit}
     * @return Token 激励状态 JSON
     */
    public JsonNode getTokens(Map<String, ?> queryParams) {
        return getJson("/tds/tokens", queryParams);
    }

    /**
     * 查询指定节点地址的 Token 余额与最近奖励。
     *
     * @param nodeAddress 节点链上地址
     * @return Token 详情 JSON
     */
    public JsonNode getToken(String nodeAddress) {
        return getJson("/tds/tokens/" + encodePathSegment(requireNonBlank(nodeAddress, "nodeAddress is required")));
    }

    /**
     * 查询数仓查询模板列表。
     *
     * @param queryParams 支持 {@code keyword}、{@code includeDisabled}、{@code limit}
     * @return 模板列表 JSON
     */
    public JsonNode listWarehouseTemplates(Map<String, ?> queryParams) {
        return getJson("/tds/warehouse-templates", queryParams);
    }

    /**
     * 查询单个数仓查询模板。
     *
     * @param templateId 模板 ID
     * @return 模板 JSON
     */
    public JsonNode getWarehouseTemplate(String templateId) {
        return getJson("/tds/warehouse-templates/" + encodePathSegment(requireNonBlank(templateId, "templateId is required")));
    }

    /**
     * 创建或更新数仓查询模板。
     *
     * @param payload 模板 JSON
     * @return 模板 JSON
     */
    public JsonNode upsertWarehouseTemplate(Object payload) {
        return postJson("/tds/warehouse-templates", payload);
    }

    /**
     * 把默认 properties 模板导入数据库模板表。
     *
     * @return 导入结果 JSON
     */
    public JsonNode bootstrapWarehouseTemplates() {
        return postJson("/tds/warehouse-templates/bootstrap", Map.of());
    }

    /**
     * 删除数仓查询模板。
     *
     * @param templateId 模板 ID
     * @return 删除结果 JSON
     */
    public JsonNode deleteWarehouseTemplate(String templateId) {
        return deleteJson("/tds/warehouse-templates/" + encodePathSegment(requireNonBlank(templateId, "templateId is required")));
    }

    /**
     * 用一份 JSON 跑完整交换流程。
     * <p>
     * 入参 JSON 结构：
     * {@code {
     *   "catalogRequest": {...},
     *   "negotiationRequest": {...},
     *   "transferRequest": {...},
     *   "businessTransfer": {...},
     *   "waitForNegotiation": true,
     *   "waitForNegotiationSeconds": 60,
     *   "pollIntervalMillis": 1000
     * }}。
     * <p>
     * 其中：
     * {@code catalogRequest} 可选，可传 {@code counterPartyAddress} 或 {@code counterPartyDid}；
     * {@code negotiationRequest} 必填，可传 {@code counterPartyAddress} 或 {@code providerDid/counterPartyDid}；
     * {@code transferRequest} 必填，可传 {@code connectorAddress} 或 {@code connectorDid/providerDid}；
     * 若 {@code transferRequest.contractId} 为空，SDK 会自动使用谈判完成后的 {@code contractAgreementId} 回填。
     * <p>
     * 返回 JSON 字段：
     * {@code catalog}、{@code negotiation.submitted}、{@code negotiation.final}、
     * {@code contractAgreementId}、{@code transfer}、{@code transferId}、{@code businessTransfer}。
     */
    public JsonNode startDataExchange(Object payload) {
        var request = toObjectNode(payload, "startDataExchange payload must be a JSON object");
        var response = objectMapper.createObjectNode();

        if (hasObject(request, "catalogRequest")) {
            response.set("catalog", requestCatalog(prepareCatalogRequest(request.get("catalogRequest"))));
        }

        var negotiationRequest = requireNode(request, "negotiationRequest", "startDataExchange requires 'negotiationRequest'");
        var negotiationSubmitted = startNegotiation(negotiationRequest);
        var negotiationId = firstNonBlank(extractId(negotiationSubmitted), text(negotiationSubmitted, "negotiationId"));

        var negotiationBody = objectMapper.createObjectNode();
        negotiationBody.set("submitted", negotiationSubmitted);
        putIfNotBlank(negotiationBody, "negotiationId", negotiationId);

        var waitForNegotiation = booleanValue(request, "waitForNegotiation", true);
        var finalNegotiation = negotiationSubmitted;
        if (waitForNegotiation) {
            finalNegotiation = waitForNegotiationFinalization(
                    negotiationId,
                    Duration.ofSeconds(longValue(request, "waitForNegotiationSeconds", DEFAULT_NEGOTIATION_WAIT.getSeconds())),
                    Duration.ofMillis(longValue(request, "pollIntervalMillis", DEFAULT_POLL_INTERVAL.toMillis())));
            negotiationBody.set("final", finalNegotiation);
        }
        response.set("negotiation", negotiationBody);

        var contractAgreementId = firstNonBlank(
                extractContractAgreementId(finalNegotiation),
                extractContractAgreementId(negotiationSubmitted));
        putIfNotBlank(response, "contractAgreementId", contractAgreementId);
        putIfNotBlank(response, "negotiationId", negotiationId);

        var transferRequest = requireNode(request, "transferRequest", "startDataExchange requires 'transferRequest'");
        var transferResult = postJson("/v3/transferprocesses", prepareTransferRequest(transferRequest, contractAgreementId));
        response.set("transfer", transferResult);
        var transferId = firstNonBlank(extractId(transferResult), text(transferResult, "transferId"));
        putIfNotBlank(response, "transferId", transferId);

        if (hasObject(request, "businessTransfer")) {
            var businessPayload = copyObject(request.get("businessTransfer"));
            putIfMissing(businessPayload, "transferId", transferId);
            putIfMissing(businessPayload, "contractId", contractAgreementId);
            putIfMissing(businessPayload, "assetId", firstNonBlank(text(transferRequest, "assetId"), text(finalNegotiation, "assetId")));
            response.set("businessTransfer", recordBusinessTransfer(businessPayload));
        }
        return response;
    }

    /**
     * 以传输 ID 查询交换状态。
     *
     * @param transferId 传输流程 ID
     * @return 包含传输详情、审计缓存、业务台账和状态摘要的复合 JSON
     */
    public JsonNode getExchangeStatus(String transferId) {
        var request = objectMapper.createObjectNode();
        request.put("transferId", requireNonBlank(transferId, "transferId is required"));
        return getExchangeStatus(request);
    }

    /**
     * 以传输 ID + 合同 ID 查询交换状态。
     *
     * @param transferId 传输流程 ID
     * @param contractId 合同协议 ID
     * @return 包含传输详情、链上合同、本地审计、业务台账和状态摘要的复合 JSON
     */
    public JsonNode getExchangeStatus(String transferId, String contractId) {
        var request = objectMapper.createObjectNode();
        if (!isBlank(transferId)) {
            request.put("transferId", transferId);
        }
        if (!isBlank(contractId)) {
            request.put("contractId", contractId);
        }
        return getExchangeStatus(request);
    }

    /**
     * 查询完整交换状态。
     * <p>
     * 入参 JSON 支持：
     * {@code negotiationId}、{@code transferId}、{@code contractId}，
     * 三者至少提供一项。
     * <p>
     * 返回 JSON 字段：
     * {@code negotiation}、{@code transfer}、{@code transferAudit}、{@code businessTransfer}、{@code contract}、
     * {@code statusSummary}。
     */
    public JsonNode getExchangeStatus(Object payload) {
        var request = toObjectNode(payload, "getExchangeStatus payload must be a JSON object");
        var negotiationId = text(request, "negotiationId");
        var transferId = text(request, "transferId");
        var contractId = text(request, "contractId");

        if (negotiationId.isBlank() && transferId.isBlank() && contractId.isBlank()) {
            throw new TdsSdkException("getExchangeStatus requires at least one of negotiationId, transferId, contractId");
        }

        var response = objectMapper.createObjectNode();
        putIfNotBlank(response, "negotiationId", negotiationId);
        putIfNotBlank(response, "transferId", transferId);
        putIfNotBlank(response, "contractId", contractId);

        JsonNode negotiation = null;
        JsonNode transfer = null;
        JsonNode transferAudit = null;
        JsonNode businessTransfer = null;
        JsonNode contract = null;

        if (!negotiationId.isBlank()) {
            negotiation = getNegotiation(negotiationId);
            response.set("negotiation", negotiation);
            contractId = firstNonBlank(contractId, extractContractAgreementId(negotiation));
        }

        if (!transferId.isBlank()) {
            transfer = getTransfer(transferId);
            response.set("transfer", transfer);
            contractId = firstNonBlank(contractId, text(transfer, "contractId"), text(transfer, "contractAgreementId"));
            transferAudit = tryGetJson("/tds/transfers/" + encodePathSegment(transferId));
            if (isPresent(transferAudit)) {
                response.set("transferAudit", transferAudit);
            }
            businessTransfer = tryGetJson("/tds/business/transfers/" + encodePathSegment(transferId));
            if (isPresent(businessTransfer)) {
                response.set("businessTransfer", businessTransfer);
            }
        }

        if (!contractId.isBlank()) {
            contract = tryGetJson("/tds/contracts/" + encodePathSegment(contractId));
            if (isPresent(contract)) {
                response.set("contract", contract);
            }
            response.put("contractId", contractId);
        }

        var summary = response.putObject("statusSummary");
        putIfNotBlank(summary, "negotiationState", upper(text(negotiation, "state")));
        putIfNotBlank(summary, "transferState", upper(text(transfer, "state")));
        putIfNotBlank(summary, "auditStatus", upper(text(transferAudit, "status")));
        putIfNotBlank(summary, "onChainStatus", upper(readPathText(contract, "onChain", "status")));
        putIfNotBlank(summary, "settlementStatus", upper(text(businessTransfer, "settlementStatus")));

        var completed = TRANSFER_COMPLETED_STATES.contains(upper(text(transfer, "state")));
        summary.put("completed", completed);
        return response;
    }

    private String send(String method, String path, Map<String, ?> queryParams, Object payload) {
        try {
            var requestBuilder = HttpRequest.newBuilder()
                    .uri(buildUri(path, queryParams))
                    .timeout(timeout)
                    .header("Accept", "application/json");

            if (!apiKey.isBlank()) {
                requestBuilder.header("x-api-key", apiKey);
            }

            if ("POST".equalsIgnoreCase(method)) {
                requestBuilder.header("Content-Type", "application/json");
                requestBuilder.POST(HttpRequest.BodyPublishers.ofString(toJson(payload)));
            } else if ("DELETE".equalsIgnoreCase(method)) {
                requestBuilder.DELETE();
            } else {
                requestBuilder.GET();
            }

            var response = httpClient.send(requestBuilder.build(), HttpResponse.BodyHandlers.ofString());
            var body = response.body() == null ? "" : response.body();
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                return body;
            }
            throw new TdsSdkException(extractError(body, response.statusCode()), response.statusCode(), body);
        } catch (TdsSdkException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new TdsSdkException("TDS SDK request failed: " + exception.getMessage(), exception);
        }
    }

    private JsonNode parseJson(String body) {
        try {
            if (body == null || body.isBlank()) {
                return objectMapper.createObjectNode();
            }
            return objectMapper.readTree(body);
        } catch (Exception exception) {
            throw new TdsSdkException("Failed to parse JSON response: " + exception.getMessage(), exception);
        }
    }

    private URI buildUri(String path, Map<String, ?> queryParams) {
        var builder = new StringBuilder(managementBaseUrl);
        var resolvedPath = path == null ? "" : path.trim();
        if (!resolvedPath.startsWith("/")) {
            builder.append('/');
        }
        builder.append(resolvedPath);

        var params = new LinkedHashMap<String, String>();
        if (queryParams != null) {
            for (var entry : queryParams.entrySet()) {
                if (entry.getValue() == null) {
                    continue;
                }
                var value = String.valueOf(entry.getValue()).trim();
                if (!value.isEmpty()) {
                    params.put(entry.getKey(), value);
                }
            }
        }

        if (!params.isEmpty()) {
            builder.append('?');
            var first = true;
            for (var entry : params.entrySet()) {
                if (!first) {
                    builder.append('&');
                }
                first = false;
                builder.append(URLEncoder.encode(entry.getKey(), StandardCharsets.UTF_8));
                builder.append('=');
                builder.append(URLEncoder.encode(entry.getValue(), StandardCharsets.UTF_8));
            }
        }

        return URI.create(builder.toString());
    }

    private String toJson(Object payload) {
        try {
            if (payload == null) {
                return "{}";
            }
            if (payload instanceof String rawJson) {
                return rawJson;
            }
            return objectMapper.writeValueAsString(payload);
        } catch (Exception exception) {
            throw new TdsSdkException("Failed to serialize JSON payload: " + exception.getMessage(), exception);
        }
    }

    private String extractError(String body, int statusCode) {
        if (body != null && !body.isBlank()) {
            try {
                var root = objectMapper.readTree(body);
                if (root.hasNonNull("error")) {
                    return root.get("error").asText();
                }
                if (root.hasNonNull("message")) {
                    return root.get("message").asText();
                }
            } catch (Exception ignored) {
                // Keep raw body fallback below.
            }
            return "TDS Management API returned " + statusCode + ": " + body;
        }
        return "TDS Management API returned " + statusCode;
    }

    private String normalizeBaseUrl(String baseUrl) {
        var value = baseUrl == null ? "" : baseUrl.trim();
        while (value.endsWith("/")) {
            value = value.substring(0, value.length() - 1);
        }
        return value;
    }

    private ArrayNode requestCollection(String path, int offset, int limit) {
        return normalizeCollection(postJson(path, buildCollectionRequest(offset, limit)));
    }

    private ObjectNode buildCollectionRequest(int offset, int limit) {
        var payload = objectMapper.createObjectNode();
        var context = payload.putObject("@context");
        context.put("edc", EDC_CONTEXT);
        payload.put("offset", Math.max(offset, 0));
        payload.put("limit", Math.max(limit, 1));
        return payload;
    }

    private ArrayNode normalizeCollection(JsonNode data) {
        if (data == null || data.isNull() || data.isMissingNode()) {
            return objectMapper.createArrayNode();
        }
        if (data instanceof ArrayNode arrayNode) {
            return arrayNode.deepCopy();
        }

        for (var field : List.of("content", "items", "results", "@graph", "dcat:dataset",
                "policyDefinitions", "contractDefinitions", "negotiations", "transfers")) {
            var candidate = data.get(field);
            if (candidate instanceof ArrayNode arrayNode) {
                return arrayNode.deepCopy();
            }
        }
        return objectMapper.createArrayNode();
    }

    private ObjectNode prepareCatalogRequest(JsonNode input) {
        var payload = copyObject(input);
        setManagementContext(payload);
        var counterPartyDid = firstNonBlank(text(payload, "counterPartyDid"), text(payload, "providerDid"), text(payload, "connectorDid"));
        var counterPartyAddress = firstNonBlank(text(payload, "counterPartyAddress"), resolveNodeAddress(counterPartyDid));
        payload.put("counterPartyAddress", requireNonBlank(counterPartyAddress,
                "catalogRequest.counterPartyAddress is required, or provide counterPartyDid/providerDid"));
        payload.put("counterPartyId", firstNonBlank(text(payload, "counterPartyId"), counterPartyDid, DEFAULT_PROVIDER_PARTICIPANT_ID));
        putIfMissing(payload, "@type", "CatalogRequest");
        putIfMissing(payload, "protocol", DSP_PROTOCOL);
        payload.remove("counterPartyDid");
        payload.remove("providerDid");
        payload.remove("connectorDid");

        if (!payload.has("querySpec") || !payload.get("querySpec").isObject()) {
            var querySpec = payload.putObject("querySpec");
            querySpec.put("@type", "QuerySpec");
            querySpec.put("offset", 0);
            querySpec.put("limit", 50);
        } else {
            var querySpec = (ObjectNode) payload.get("querySpec");
            putIfMissing(querySpec, "@type", "QuerySpec");
            if (!querySpec.has("offset")) {
                querySpec.put("offset", 0);
            }
            if (!querySpec.has("limit")) {
                querySpec.put("limit", 50);
            }
        }
        return payload;
    }

    private ObjectNode prepareNegotiationRequest(JsonNode input) {
        var request = copyObject(input);
        var payload = objectMapper.createObjectNode();
        var providerDid = firstNonBlank(text(request, "providerDid"), text(request, "counterPartyDid"));
        var providerId = firstNonBlank(text(request, "providerId"), providerDid, DEFAULT_PROVIDER_PARTICIPANT_ID);
        var counterPartyAddress = firstNonBlank(text(request, "counterPartyAddress"), resolveNodeAddress(providerDid));
        setManagementContext(payload);
        payload.put("@type", "ContractRequest");
        payload.put("counterPartyAddress", requireNonBlank(counterPartyAddress,
                "negotiationRequest.counterPartyAddress is required, or provide providerDid/counterPartyDid"));
        payload.put("providerId", providerId);
        payload.put("protocol", firstNonBlank(text(request, "protocol"), DSP_PROTOCOL));

        if (request.has("policy") && request.get("policy").isObject()) {
            var policy = ((ObjectNode) request.get("policy")).deepCopy();
            putIfMissing(policy, "assigner", providerId);
            payload.set("policy", policy);
        } else {
            var policy = objectMapper.createObjectNode();
            policy.put("@id", requireField(request, "offerId", "negotiationRequest.offerId is required"));
            policy.put("@type", "Offer");
            policy.put("assigner", providerId);
            if (!isBlank(text(request, "assetId"))) {
                policy.put("target", text(request, "assetId"));
            }
            policy.set("permission", copyArray(request.get("permissions")));
            policy.set("prohibition", copyArray(request.get("prohibition")));
            policy.set("obligation", copyArray(request.get("obligation")));
            payload.set("policy", policy);
        }

        if (request.has("callbackAddresses") && request.get("callbackAddresses").isArray()) {
            payload.set("callbackAddresses", request.get("callbackAddresses").deepCopy());
        } else {
            var callbackAddresses = objectMapper.createArrayNode();
            if (!isBlank(text(request, "callbackUrl"))) {
                callbackAddresses.add(buildCallbackAddress(text(request, "callbackUrl")));
            }
            payload.set("callbackAddresses", callbackAddresses);
        }
        return payload;
    }

    private ObjectNode prepareTransferRequest(JsonNode input, String resolvedContractId) {
        var request = copyObject(input);
        var payload = objectMapper.createObjectNode();
        var assetId = requireField(request, "assetId", "transferRequest.assetId is required");
        var contractId = firstNonBlank(text(request, "contractId"), resolvedContractId);
        if (contractId.isBlank()) {
            throw new TdsSdkException("transferRequest.contractId is required, or startDataExchange must wait until negotiation returns contractAgreementId");
        }

        var connectorDid = firstNonBlank(text(request, "connectorDid"), text(request, "providerDid"), text(request, "counterPartyDid"));
        var connectorAddress = firstNonBlank(text(request, "connectorAddress"), resolveNodeAddress(connectorDid));
        connectorAddress = requireNonBlank(connectorAddress,
                "transferRequest.connectorAddress is required, or provide connectorDid/providerDid");
        payload.put("@type", "TransferRequest");
        var context = payload.putObject("@context");
        context.put("edc", EDC_CONTEXT);
        payload.put("assetId", assetId);
        payload.put("contractId", contractId);
        payload.put("connectorAddress", connectorAddress);
        payload.put("protocol", firstNonBlank(text(request, "protocol"), DSP_PROTOCOL));
        payload.put("transferType", firstNonBlank(text(request, "transferType"), "HttpData-PUSH"));

        if (request.has("dataDestination") && request.get("dataDestination").isObject()) {
            payload.set("dataDestination", request.get("dataDestination").deepCopy());
        } else {
            var destinationUrl = requireField(request, "destinationUrl", "transferRequest.destinationUrl is required when dataDestination is absent");
            var dataDestination = payload.putObject("dataDestination");
            dataDestination.put("type", "HttpData");
            dataDestination.put("baseUrl", destinationUrl);
        }

        if (request.has("privateProperties") && request.get("privateProperties").isObject()) {
            payload.set("privateProperties", request.get("privateProperties").deepCopy());
        } else {
            var privateProperties = objectMapper.createObjectNode();
            putIfNotBlank(privateProperties, "tds.business.requesterUserId", text(request, "requesterUserId"));
            putIfNotBlank(privateProperties, "tds.business.requesterOrgId", text(request, "requesterOrgId"));
            putIfNotBlank(privateProperties, "tds.business.approvalTicket", text(request, "approvalTicket"));
            putIfNotBlank(privateProperties, "tds.business.usagePurpose", text(request, "usagePurpose"));
            payload.set("privateProperties", privateProperties);
        }
        return payload;
    }

    private ObjectNode buildCallbackAddress(String callbackUrl) {
        var callback = objectMapper.createObjectNode();
        callback.put("@type", "CallbackAddress");
        callback.put("transactional", true);
        callback.put("uri", callbackUrl);
        callback.set("events", objectMapper.createArrayNode());
        return callback;
    }

    private JsonNode waitForNegotiationFinalization(String negotiationId, Duration waitTimeout, Duration pollInterval) {
        if (isBlank(negotiationId)) {
            throw new TdsSdkException("Negotiation id is missing; cannot wait for contract agreement");
        }

        var safeTimeout = waitTimeout == null || waitTimeout.isNegative() || waitTimeout.isZero()
                ? DEFAULT_NEGOTIATION_WAIT
                : waitTimeout;
        var safeInterval = pollInterval == null || pollInterval.isNegative() || pollInterval.isZero()
                ? DEFAULT_POLL_INTERVAL
                : pollInterval;
        var deadline = System.nanoTime() + safeTimeout.toNanos();

        while (true) {
            var current = getNegotiation(negotiationId);
            var state = upper(text(current, "state"));
            var contractAgreementId = extractContractAgreementId(current);
            if (!contractAgreementId.isBlank()) {
                return current;
            }
            if (NEGOTIATION_FAILURE_STATES.contains(state)) {
                throw new TdsSdkException("Negotiation failed with state=" + state + " for negotiationId=" + negotiationId);
            }
            if (System.nanoTime() >= deadline) {
                throw new TdsSdkException("Negotiation did not return contractAgreementId within " + safeTimeout.getSeconds() + " seconds");
            }
            sleep(safeInterval);
        }
    }

    private void sleep(Duration pollInterval) {
        try {
            Thread.sleep(pollInterval.toMillis());
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new TdsSdkException("Interrupted while waiting for negotiation finalization", exception);
        }
    }

    private JsonNode tryGetJson(String path) {
        try {
            return getJson(path);
        } catch (TdsSdkException exception) {
            if (exception.getStatusCode() == 404) {
                return null;
            }
            throw exception;
        }
    }

    private String resolveNodeAddress(String did) {
        if (isBlank(did)) {
            return "";
        }

        var node = discoverNode(did);
        var address = firstNonBlank(
                text(node, "protocolAddress"),
                text(node, "serviceEndpoint"),
                readPathText(node, "document", "serviceEndpoint"));
        if (address.isBlank()) {
            throw new TdsSdkException("Node discovery succeeded but serviceEndpoint is blank for did=" + did);
        }
        return address;
    }

    private JsonNode requireNode(ObjectNode request, String field, String message) {
        var value = request.get(field);
        if (value == null || value.isNull() || value.isMissingNode()) {
            throw new TdsSdkException(message);
        }
        return value;
    }

    private JsonNode toJsonNode(Object payload) {
        try {
            if (payload == null) {
                return objectMapper.createObjectNode();
            }
            if (payload instanceof JsonNode jsonNode) {
                return jsonNode;
            }
            if (payload instanceof String rawJson) {
                if (rawJson.isBlank()) {
                    return objectMapper.createObjectNode();
                }
                return objectMapper.readTree(rawJson);
            }
            return objectMapper.valueToTree(payload);
        } catch (Exception exception) {
            throw new TdsSdkException("Failed to parse JSON payload: " + exception.getMessage(), exception);
        }
    }

    private ObjectNode toObjectNode(Object payload, String errorMessage) {
        var jsonNode = toJsonNode(payload);
        if (!jsonNode.isObject()) {
            throw new TdsSdkException(errorMessage);
        }
        return ((ObjectNode) jsonNode).deepCopy();
    }

    private ObjectNode copyObject(JsonNode node) {
        if (node instanceof ObjectNode objectNode) {
            return objectNode.deepCopy();
        }
        return objectMapper.createObjectNode();
    }

    private ArrayNode copyArray(JsonNode node) {
        if (node instanceof ArrayNode arrayNode) {
            return arrayNode.deepCopy();
        }
        return objectMapper.createArrayNode();
    }

    private void setManagementContext(ObjectNode payload) {
        if (!payload.has("@context")) {
            var contexts = payload.putArray("@context");
            contexts.add(MANAGEMENT_CONTEXT);
            return;
        }

        var context = payload.get("@context");
        if (context instanceof ArrayNode arrayNode) {
            if (!containsText(arrayNode, MANAGEMENT_CONTEXT)) {
                arrayNode.add(MANAGEMENT_CONTEXT);
            }
            return;
        }

        if (context.isTextual()) {
            var contexts = objectMapper.createArrayNode();
            contexts.add(context.asText());
            if (!MANAGEMENT_CONTEXT.equals(context.asText())) {
                contexts.add(MANAGEMENT_CONTEXT);
            }
            payload.set("@context", contexts);
        }
    }

    private boolean containsText(ArrayNode arrayNode, String value) {
        for (var item : arrayNode) {
            if (item.isTextual() && value.equals(item.asText())) {
                return true;
            }
        }
        return false;
    }

    private String requireField(ObjectNode payload, String field, String message) {
        var value = text(payload, field);
        if (value.isBlank()) {
            throw new TdsSdkException(message);
        }
        return value;
    }

    private String extractId(JsonNode node) {
        return firstNonBlank(text(node, "@id"), text(node, "id"));
    }

    private String extractContractAgreementId(JsonNode node) {
        return firstNonBlank(text(node, "contractAgreementId"), text(node, "contractId"));
    }

    private String text(JsonNode node, String... fieldNames) {
        if (node == null || node.isNull() || node.isMissingNode()) {
            return "";
        }
        for (var fieldName : fieldNames) {
            var candidate = node.get(fieldName);
            if (candidate != null && !candidate.isNull() && !candidate.isMissingNode()) {
                if (candidate.isTextual()) {
                    var value = candidate.asText().trim();
                    if (!value.isEmpty()) {
                        return value;
                    }
                } else if (candidate.isNumber() || candidate.isBoolean()) {
                    return candidate.asText();
                }
            }
        }
        return "";
    }

    private String readPathText(JsonNode node, String... path) {
        if (node == null || node.isNull() || node.isMissingNode()) {
            return "";
        }
        var current = node;
        for (var item : path) {
            current = current.path(item);
        }
        return current.isMissingNode() || current.isNull() ? "" : current.asText("");
    }

    private boolean booleanValue(JsonNode node, String field, boolean defaultValue) {
        if (node == null || !node.has(field) || node.get(field).isNull()) {
            return defaultValue;
        }
        return node.get(field).asBoolean(defaultValue);
    }

    private long longValue(JsonNode node, String field, long defaultValue) {
        if (node == null || !node.has(field) || node.get(field).isNull()) {
            return defaultValue;
        }
        return node.get(field).asLong(defaultValue);
    }

    private boolean hasObject(ObjectNode node, String field) {
        return node.has(field) && node.get(field).isObject();
    }

    private boolean isPresent(JsonNode node) {
        return node != null && !node.isNull() && !node.isMissingNode();
    }

    private void putIfNotBlank(ObjectNode node, String field, String value) {
        if (!isBlank(value)) {
            node.put(field, value);
        }
    }

    private void putIfMissing(ObjectNode node, String field, String value) {
        if (!node.hasNonNull(field) && !isBlank(value)) {
            node.put(field, value);
        }
    }

    private void putIfMissing(ObjectNode node, String field, String value, String fallback) {
        putIfMissing(node, field, firstNonBlank(value, fallback));
    }

    private boolean isObjectConflict(TdsSdkException exception) {
        if (exception == null) {
            return false;
        }
        var message = firstNonBlank(exception.getMessage(), exception.getResponseBody());
        return exception.getStatusCode() == 409
                || message.contains("ObjectConflict")
                || message.contains("already exists");
    }

    private String upper(String value) {
        return value == null ? "" : value.trim().toUpperCase();
    }

    private String encodePathSegment(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private String requireNonBlank(String value, String message) {
        if (isBlank(value)) {
            throw new TdsSdkException(message);
        }
        return value.trim();
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private String firstNonBlank(String... values) {
        for (var value : values) {
            if (!isBlank(value)) {
                return value.trim();
            }
        }
        return "";
    }

    public static final class Builder {
        private String managementBaseUrl;
        private String apiKey = "password";
        private Duration timeout = DEFAULT_TIMEOUT;

        private Builder() {
        }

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

        public TdsSpaceClient build() {
            return new TdsSpaceClient(this);
        }
    }
}
