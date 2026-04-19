package org.tds.enterprise.foundation.integration.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "enterprise.integration.tds")
public class TdsIntegrationProperties {
    private String managementBaseUrl;
    private String apiKey;
    private long timeoutSeconds = 10L;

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
}
