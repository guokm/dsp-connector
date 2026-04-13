package org.tds.identity.model;

import java.time.Instant;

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

    /** 文档在链上创建的时间（ISO-8601） */
    private final String created;

    /** 文档最后更新时间（ISO-8601） */
    private final String updated;

    /** 是否激活 */
    private final boolean active;

    public DidDocument(String did, String publicKeyBase64, String serviceEndpoint,
                       String controller, String created, String updated, boolean active) {
        if (did == null || did.isBlank()) throw new IllegalArgumentException("DID must not be blank");
        this.did = did;
        this.publicKeyBase64 = publicKeyBase64 != null ? publicKeyBase64 : "";
        this.serviceEndpoint = serviceEndpoint != null ? serviceEndpoint : "";
        this.controller = controller != null ? controller : did;
        this.created = created != null ? created : Instant.now().toString();
        this.updated = updated != null ? updated : this.created;
        this.active = active;
    }

    /** 构建一个当前时间创建、处于激活状态的新 DID 文档 */
    public static DidDocument newActive(String did, String publicKeyBase64, String serviceEndpoint) {
        String now = Instant.now().toString();
        return new DidDocument(did, publicKeyBase64, serviceEndpoint, did, now, now, true);
    }

    public String getDid()              { return did; }
    public String getPublicKeyBase64()  { return publicKeyBase64; }
    public String getServiceEndpoint()  { return serviceEndpoint; }
    public String getController()       { return controller; }
    public String getCreated()          { return created; }
    public String getUpdated()          { return updated; }
    public boolean isActive()           { return active; }

    @Override
    public String toString() {
        return "DidDocument{did='" + did + "', endpoint='" + serviceEndpoint + "', active=" + active + "}";
    }
}
