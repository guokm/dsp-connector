package org.tds.identity.model;

import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * W3C DID Document 的 TDS 精简模型
 * <p>
 * 对应链上 DIDRegistry.sol 中 _didDocumentMap 存储的 JSON 内容。
 * 序列化/反序列化通过 {@link DidDocumentCodec} 完成。
 */
public class DidDocument {

    /** DID 标识符，格式: did:tds:{nodeId}  */
    private final String did;

    /** Base64 编码的 ED25519 或 SM2 公钥 */
    private final String publicKeyBase64;

    /** 本节点对外广告的协议入口地址，例如: https://host:port/api/protocol/2025-1 */
    private final String serviceEndpoint;

    /** 控制者 DID，一般等于自身（自签名节点） */
    private final String controller;

    /** 节点所属行业，例如 finance / logistics / healthcare */
    private final String industry;

    /** 对应的 participantId / DCP participant id */
    private final String participantId;

    /** 身份展示名称 */
    private final String displayName;

    /** 机构 ID */
    private final String organizationId;

    /** 机构名称 */
    private final String organizationName;

    /** 身份类型，例如 CONNECTOR / ENTERPRISE_USER / SERVICE / WALLET */
    private final String identityType;

    /** 身份颁发者 DID */
    private final String issuerDid;

    /** 身份状态，例如 ACTIVE / DISABLED / REVOKED */
    private final String identityStatus;

    /** 最近一张有效凭证 ID */
    private final String credentialId;

    /** 最近一张有效凭证类型 */
    private final String credentialType;

    /** 最近一张凭证状态 */
    private final String credentialStatus;

    /** 最近一张凭证哈希 */
    private final String credentialHash;

    /** 最近一张凭证签发时间 */
    private final String credentialIssuedAt;

    /** 统一身份字段，例如 industry/memberLevel/region */
    private final Map<String, Object> identityFields;

    /** 文档在链上创建的时间（ISO-8601） */
    private final String created;

    /** 文档最后更新时间（ISO-8601） */
    private final String updated;

    /** 是否激活 */
    private final boolean active;

    public DidDocument(String did, String publicKeyBase64, String serviceEndpoint,
                       String controller, String created, String updated, boolean active) {
        this(did, publicKeyBase64, serviceEndpoint, controller, "", "", "",
                "", "", "", "", "", "", "", "", "", "", Map.of(), created, updated, active);
    }

    public DidDocument(String did, String publicKeyBase64, String serviceEndpoint,
                       String controller, String industry, String created, String updated, boolean active) {
        this(did, publicKeyBase64, serviceEndpoint, controller, industry, "", "",
                "", "", "", "", "", "", "", "", "", "", Map.of(), created, updated, active);
    }

    public DidDocument(String did, String publicKeyBase64, String serviceEndpoint,
                       String controller, String industry,
                       String participantId, String displayName,
                       String organizationId, String organizationName,
                       String identityType, String issuerDid, String identityStatus,
                       String credentialId, String credentialType, String credentialStatus,
                       String credentialHash, String credentialIssuedAt,
                       Map<String, Object> identityFields,
                       String created, String updated, boolean active) {
        if (did == null || did.isBlank()) throw new IllegalArgumentException("DID must not be blank");
        this.did = did;
        this.publicKeyBase64 = publicKeyBase64 != null ? publicKeyBase64 : "";
        this.serviceEndpoint = serviceEndpoint != null ? serviceEndpoint : "";
        this.controller = controller != null ? controller : did;
        this.industry = industry != null ? industry : "";
        this.participantId = participantId != null ? participantId : "";
        this.displayName = displayName != null ? displayName : "";
        this.organizationId = organizationId != null ? organizationId : "";
        this.organizationName = organizationName != null ? organizationName : "";
        this.identityType = identityType != null ? identityType : "";
        this.issuerDid = issuerDid != null ? issuerDid : "";
        this.identityStatus = identityStatus != null ? identityStatus : "";
        this.credentialId = credentialId != null ? credentialId : "";
        this.credentialType = credentialType != null ? credentialType : "";
        this.credentialStatus = credentialStatus != null ? credentialStatus : "";
        this.credentialHash = credentialHash != null ? credentialHash : "";
        this.credentialIssuedAt = credentialIssuedAt != null ? credentialIssuedAt : "";
        this.identityFields = identityFields == null ? Map.of() : Collections.unmodifiableMap(new LinkedHashMap<>(identityFields));
        this.created = created != null ? created : Instant.now().toString();
        this.updated = updated != null ? updated : this.created;
        this.active = active;
    }

    /** 构建一个当前时间创建、处于激活状态的新 DID 文档 */
    public static DidDocument newActive(String did, String publicKeyBase64, String serviceEndpoint) {
        return newActive(did, publicKeyBase64, serviceEndpoint, "");
    }

    /** 构建一个带行业属性的激活 DID 文档 */
    public static DidDocument newActive(String did, String publicKeyBase64, String serviceEndpoint, String industry) {
        String now = Instant.now().toString();
        return new DidDocument(did, publicKeyBase64, serviceEndpoint, did, industry, now, now, true);
    }

    /** 基于当前 DID 文档叠加身份主档与凭证快照。 */
    public DidDocument withIdentitySnapshot(String participantId, String displayName,
                                            String organizationId, String organizationName,
                                            String identityType, String issuerDid, String identityStatus,
                                            String credentialId, String credentialType, String credentialStatus,
                                            String credentialHash, String credentialIssuedAt,
                                            Map<String, Object> identityFields,
                                            String updated) {
        var mergedFields = new LinkedHashMap<String, Object>();
        mergedFields.putAll(this.identityFields);
        if (identityFields != null) {
            mergedFields.putAll(identityFields);
        }
        return new DidDocument(
                did,
                publicKeyBase64,
                serviceEndpoint,
                controller,
                mergedIndustry(mergedFields),
                firstNonBlank(participantId, this.participantId),
                firstNonBlank(displayName, this.displayName),
                firstNonBlank(organizationId, this.organizationId),
                firstNonBlank(organizationName, this.organizationName),
                firstNonBlank(identityType, this.identityType),
                firstNonBlank(issuerDid, this.issuerDid),
                firstNonBlank(identityStatus, this.identityStatus),
                firstNonBlank(credentialId, this.credentialId),
                firstNonBlank(credentialType, this.credentialType),
                firstNonBlank(credentialStatus, this.credentialStatus),
                firstNonBlank(credentialHash, this.credentialHash),
                firstNonBlank(credentialIssuedAt, this.credentialIssuedAt),
                mergedFields,
                created,
                firstNonBlank(updated, Instant.now().toString()),
                active);
    }

    public String getDid()              { return did; }
    public String getPublicKeyBase64()  { return publicKeyBase64; }
    public String getServiceEndpoint()  { return serviceEndpoint; }
    public String getController()       { return controller; }
    public String getIndustry()         { return industry; }
    public String getParticipantId()    { return participantId; }
    public String getDisplayName()      { return displayName; }
    public String getOrganizationId()   { return organizationId; }
    public String getOrganizationName() { return organizationName; }
    public String getIdentityType()     { return identityType; }
    public String getIssuerDid()        { return issuerDid; }
    public String getIdentityStatus()   { return identityStatus; }
    public String getCredentialId()     { return credentialId; }
    public String getCredentialType()   { return credentialType; }
    public String getCredentialStatus() { return credentialStatus; }
    public String getCredentialHash()   { return credentialHash; }
    public String getCredentialIssuedAt() { return credentialIssuedAt; }
    public Map<String, Object> getIdentityFields() { return identityFields; }
    public String getCreated()          { return created; }
    public String getUpdated()          { return updated; }
    public boolean isActive()           { return active; }

    @Override
    public String toString() {
        return "DidDocument{did='" + did
                + "', endpoint='" + serviceEndpoint
                + "', identityType='" + identityType
                + "', credentialStatus='" + credentialStatus
                + "', active=" + active + "}";
    }

    private String firstNonBlank(String... values) {
        if (values == null) {
            return "";
        }
        for (var value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return "";
    }

    private String mergedIndustry(Map<String, Object> identityFields) {
        if (identityFields != null) {
            var value = identityFields.get("industry");
            if (value != null && !String.valueOf(value).isBlank()) {
                return String.valueOf(value);
            }
        }
        return industry;
    }
}
