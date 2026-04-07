package org.tds.identity.model;

/**
 * 极简 JSON 序列化/反序列化工具，避免引入额外依赖。
 * 格式固定为 TDS DID Document JSON Schema，与 DIDRegistry.sol 约定一致。
 */
public final class DidDocumentCodec {

    private DidDocumentCodec() {}

    /**
     * 将 DidDocument 序列化为 JSON 字符串，供写入链上。
     */
    public static String toJson(DidDocument doc) {
        return "{"
                + "\"did\":\"" + escape(doc.getDid()) + "\","
                + "\"publicKeyBase64\":\"" + escape(doc.getPublicKeyBase64()) + "\","
                + "\"serviceEndpoint\":\"" + escape(doc.getServiceEndpoint()) + "\","
                + "\"controller\":\"" + escape(doc.getController()) + "\","
                + "\"created\":\"" + escape(doc.getCreated()) + "\","
                + "\"updated\":\"" + escape(doc.getUpdated()) + "\","
                + "\"active\":" + doc.isActive()
                + "}";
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
        String did              = extractStringField(json, "did");
        String publicKeyBase64  = extractStringField(json, "publicKeyBase64");
        String serviceEndpoint  = extractStringField(json, "serviceEndpoint");
        String controller       = extractStringField(json, "controller");
        String created          = extractStringField(json, "created");
        String updated          = extractStringField(json, "updated");
        boolean active          = extractBooleanField(json, "active");
        return new DidDocument(did, publicKeyBase64, serviceEndpoint, controller, created, updated, active);
    }

    // ---------- private helpers ----------

    private static String extractStringField(String json, String field) {
        String key = "\"" + field + "\":\"";
        int start = json.indexOf(key);
        if (start < 0) return "";
        start += key.length();
        int end = json.indexOf('"', start);
        if (end < 0) return "";
        return unescape(json.substring(start, end));
    }

    private static boolean extractBooleanField(String json, String field) {
        String key = "\"" + field + "\":";
        int start = json.indexOf(key);
        if (start < 0) return false;
        start += key.length();
        // skip whitespace
        while (start < json.length() && json.charAt(start) == ' ') start++;
        return json.startsWith("true", start);
    }

    private static String escape(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private static String unescape(String s) {
        if (s == null) return "";
        return s.replace("\\\"", "\"").replace("\\\\", "\\");
    }
}
