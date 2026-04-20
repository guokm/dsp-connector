package org.tds.identity.model;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 极简 JSON 序列化/反序列化工具，避免引入额外依赖。
 * 格式固定为 TDS DID Document JSON Schema，与 DIDRegistry.sol 约定一致。
 */
public final class DidDocumentCodec {
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper().findAndRegisterModules();

    private DidDocumentCodec() {}

    /**
     * 将 DidDocument 序列化为 JSON 字符串，供写入链上。
     */
    public static String toJson(DidDocument doc) {
        try {
            var body = new LinkedHashMap<String, Object>();
            body.put("did", doc.getDid());
            body.put("publicKeyBase64", doc.getPublicKeyBase64());
            body.put("serviceEndpoint", doc.getServiceEndpoint());
            body.put("controller", doc.getController());
            body.put("industry", doc.getIndustry());
            body.put("participantId", doc.getParticipantId());
            body.put("displayName", doc.getDisplayName());
            body.put("organizationId", doc.getOrganizationId());
            body.put("organizationName", doc.getOrganizationName());
            body.put("identityType", doc.getIdentityType());
            body.put("issuerDid", doc.getIssuerDid());
            body.put("identityStatus", doc.getIdentityStatus());
            body.put("credentialId", doc.getCredentialId());
            body.put("credentialType", doc.getCredentialType());
            body.put("credentialStatus", doc.getCredentialStatus());
            body.put("credentialHash", doc.getCredentialHash());
            body.put("credentialIssuedAt", doc.getCredentialIssuedAt());
            body.put("identityFields", doc.getIdentityFields());
            body.put("created", doc.getCreated());
            body.put("updated", doc.getUpdated());
            body.put("active", doc.isActive());
            return OBJECT_MAPPER.writeValueAsString(body);
        } catch (Exception exception) {
            throw new IllegalStateException("Failed to serialize DID document", exception);
        }
    }

    /**
     * 从链上 JSON 字符串反序列化为 DidDocument。
     * <p>
     * 注意：此解析器为手写实现，只支持扁平 JSON，字段值不含嵌套结构或换行符。
     */
    public static DidDocument fromJson(String json) {
        if (json == null || json.isBlank()) {
            throw new IllegalArgumentException("DID document JSON is empty");
        }
        try {
            var body = OBJECT_MAPPER.readValue(json, new TypeReference<LinkedHashMap<String, Object>>() {
            });
            return new DidDocument(
                    stringValue(body.get("did")),
                    stringValue(body.get("publicKeyBase64")),
                    stringValue(body.get("serviceEndpoint")),
                    stringValue(body.get("controller")),
                    stringValue(body.get("industry")),
                    stringValue(body.get("participantId")),
                    stringValue(body.get("displayName")),
                    stringValue(body.get("organizationId")),
                    stringValue(body.get("organizationName")),
                    stringValue(body.get("identityType")),
                    stringValue(body.get("issuerDid")),
                    stringValue(body.get("identityStatus")),
                    stringValue(body.get("credentialId")),
                    stringValue(body.get("credentialType")),
                    stringValue(body.get("credentialStatus")),
                    stringValue(body.get("credentialHash")),
                    stringValue(body.get("credentialIssuedAt")),
                    objectMap(body.get("identityFields")),
                    stringValue(body.get("created")),
                    stringValue(body.get("updated")),
                    booleanValue(body.get("active")));
        } catch (Exception exception) {
            throw new IllegalArgumentException("Failed to parse DID document JSON", exception);
        }
    }

    private static String stringValue(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> objectMap(Object value) {
        if (value instanceof Map<?, ?> map) {
            var result = new LinkedHashMap<String, Object>();
            map.forEach((key, item) -> {
                if (key != null) {
                    result.put(String.valueOf(key), item);
                }
            });
            return result;
        }
        return Map.of();
    }

    private static boolean booleanValue(Object value) {
        if (value instanceof Boolean booleanValue) {
            return booleanValue;
        }
        if (value instanceof Number number) {
            return number.intValue() != 0;
        }
        return value != null && Boolean.parseBoolean(String.valueOf(value));
    }
}
