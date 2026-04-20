package org.tds.enterprise.foundation.integration.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 集成补偿任务配置。
 */
@ConfigurationProperties(prefix = "enterprise.integration.retry")
public class IntegrationRetryProperties {
    private boolean enabled = true;
    private long retryDelaySeconds = 120L;
    private int maxRetryCount = 5;
    private int batchSize = 10;

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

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

    public int getBatchSize() {
        return batchSize;
    }

    public void setBatchSize(int batchSize) {
        this.batchSize = batchSize;
    }
}
