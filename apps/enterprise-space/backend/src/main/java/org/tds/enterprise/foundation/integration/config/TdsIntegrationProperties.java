package org.tds.enterprise.foundation.integration.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "enterprise.integration.tds")
public class TdsIntegrationProperties {
    private String managementBaseUrl;
    private String apiKey;
    private long timeoutSeconds = 10L;
    /**
     * 默认直接指向本地 Provider 的 DSP 2025 协议口。
     */
    private String connectorAddress = "http://localhost:8183/api/protocol/2025-1";

    /**
     * 当前本地底座的默认 Provider DID。
     */
    private String providerDid = "did:tds:provider-node";

    /**
     * Provider 参与方标识，允许按环境替换，避免交换链路硬编码本地单测值。
     */
    private String providerParticipantId = "tds-provider-participant";

    /**
     * 当前双节点演示约定的默认 Consumer DID。
     */
    private String consumerDid = "did:tds:consumer-node";

    /**
     * 在单节点联调场景下默认沿用 Provider 节点 DID。
     */
    private String connectorDid = "did:tds:provider-node";

    /**
     * PUSH 传输默认投递地址；资产交付配置存在 callbackUrl 时会优先使用配置值。
     */
    private String transferPushUrl = "http://receiver:9000/push";

    /**
     * 统一使用 DSP 2025 协议标识。
     */
    private String protocol = "dataspace-protocol-http:2025-1";

    public String getManagementBaseUrl() {
        return managementBaseUrl;
    }

    public void setManagementBaseUrl(String managementBaseUrl) {
        this.managementBaseUrl = managementBaseUrl;
    }

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    public long getTimeoutSeconds() {
        return timeoutSeconds;
    }

    public void setTimeoutSeconds(long timeoutSeconds) {
        this.timeoutSeconds = timeoutSeconds;
    }

    public String getConnectorAddress() {
        return connectorAddress;
    }

    public void setConnectorAddress(String connectorAddress) {
        this.connectorAddress = connectorAddress;
    }

    public String getProviderDid() {
        return providerDid;
    }

    public void setProviderDid(String providerDid) {
        this.providerDid = providerDid;
    }

    public String getProviderParticipantId() {
        return providerParticipantId;
    }

    public void setProviderParticipantId(String providerParticipantId) {
        this.providerParticipantId = providerParticipantId;
    }

    public String getConsumerDid() {
        return consumerDid;
    }

    public void setConsumerDid(String consumerDid) {
        this.consumerDid = consumerDid;
    }

    public String getConnectorDid() {
        return connectorDid;
    }

    public void setConnectorDid(String connectorDid) {
        this.connectorDid = connectorDid;
    }

    public String getTransferPushUrl() {
        return transferPushUrl;
    }

    public void setTransferPushUrl(String transferPushUrl) {
        this.transferPushUrl = transferPushUrl;
    }

    public String getProtocol() {
        return protocol;
    }

    public void setProtocol(String protocol) {
        this.protocol = protocol;
    }
}
