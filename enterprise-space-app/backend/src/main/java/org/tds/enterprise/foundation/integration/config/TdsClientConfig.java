package org.tds.enterprise.foundation.integration.config;

import java.time.Duration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.tds.sdk.TdsTypedSpaceClient;

@Configuration
@EnableConfigurationProperties({
    TdsIntegrationProperties.class,
    IntegrationRetryProperties.class,
    CallbackProperties.class
})
public class TdsClientConfig {

    @Bean
    TdsTypedSpaceClient tdsTypedSpaceClient(TdsIntegrationProperties properties) {
        return TdsTypedSpaceClient.builder()
                .managementBaseUrl(properties.getManagementBaseUrl())
                .apiKey(properties.getApiKey())
                .timeout(Duration.ofSeconds(properties.getTimeoutSeconds()))
                .build();
    }
}
