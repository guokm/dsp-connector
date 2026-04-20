package org.tds.enterprise.foundation.integration.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 业务回调发送配置。
 */
@ConfigurationProperties(prefix = "enterprise.callback")
public class CallbackProperties {
    private long retryDelaySeconds = 300L;
    private int maxRetryCount = 3;
    private boolean simulateExampleEndpoint = true;
    private long connectTimeoutSeconds = 3L;

    public long getRetryDelaySeconds() {
        return retryDelaySeconds;
    }

    public void setRetryDelaySeconds(long retryDelaySeconds) {
        this.retryDelaySeconds = retryDelaySeconds;
    }

    public int getMaxRetryCount() {
        return maxRetryCount;
    }

    public void setMaxRetryCount(int maxRetryCount) {
        this.maxRetryCount = maxRetryCount;
    }

    public boolean isSimulateExampleEndpoint() {
        return simulateExampleEndpoint;
    }

    public void setSimulateExampleEndpoint(boolean simulateExampleEndpoint) {
        this.simulateExampleEndpoint = simulateExampleEndpoint;
    }

    public long getConnectTimeoutSeconds() {
        return connectTimeoutSeconds;
    }

    public void setConnectTimeoutSeconds(long connectTimeoutSeconds) {
        this.connectTimeoutSeconds = connectTimeoutSeconds;
    }
}
