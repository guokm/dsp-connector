package org.tds.enterprise.foundation.ops;

import java.util.ArrayList;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import org.tds.enterprise.foundation.integration.config.CallbackProperties;
import org.tds.enterprise.foundation.integration.config.TdsIntegrationProperties;

@Component
public class EnterpriseProductionReadinessGuard implements ApplicationRunner {
    private final boolean productionMode;
    private final boolean requireAuthentication;
    private final boolean mfaRequired;
    private final TdsIntegrationProperties tdsIntegrationProperties;
    private final CallbackProperties callbackProperties;
    private final Environment environment;

    public EnterpriseProductionReadinessGuard(
            @Value("${enterprise.production-mode:false}") boolean productionMode,
            @Value("${enterprise.security.require-authentication:true}") boolean requireAuthentication,
            @Value("${enterprise.security.mfa-required:false}") boolean mfaRequired,
            TdsIntegrationProperties tdsIntegrationProperties,
            CallbackProperties callbackProperties,
            Environment environment) {
        this.productionMode = productionMode;
        this.requireAuthentication = requireAuthentication;
        this.mfaRequired = mfaRequired;
        this.tdsIntegrationProperties = tdsIntegrationProperties;
        this.callbackProperties = callbackProperties;
        this.environment = environment;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!productionMode) {
            return;
        }

        var failures = new ArrayList<String>();
        if (!requireAuthentication) {
            failures.add("enterprise.security.require-authentication must be true");
        }
        if (!mfaRequired) {
            failures.add("enterprise.security.mfa-required must be true");
        }
        if (callbackProperties.isSimulateExampleEndpoint()) {
            failures.add("enterprise.callback.simulate-example-endpoint must be false");
        }
        rejectUnsafeSecret("spring.datasource.password", environment.getProperty("spring.datasource.password"), failures);
        rejectUnsafeSecret("enterprise.integration.tds.api-key", tdsIntegrationProperties.getApiKey(), failures);
        requirePresent("enterprise.integration.tds.management-base-url", tdsIntegrationProperties.getManagementBaseUrl(), failures);
        requirePresent("enterprise.integration.tds.connector-address", tdsIntegrationProperties.getConnectorAddress(), failures);

        if (!failures.isEmpty()) {
            throw new IllegalStateException("Enterprise production mode rejected unsafe configuration: "
                    + String.join("; ", failures));
        }
    }

    private void requirePresent(String key, String value, ArrayList<String> failures) {
        if (value == null || value.isBlank()) {
            failures.add(key + " must be configured");
        }
    }

    private void rejectUnsafeSecret(String key, String value, ArrayList<String> failures) {
        if (value == null || value.isBlank()) {
            failures.add(key + " must be configured");
            return;
        }
        var normalized = value.trim().toLowerCase(Locale.ROOT);
        if ("password".equals(normalized)
                || "rootroot".equals(normalized)
                || "change_me_before_deploy".equals(normalized)
                || normalized.contains("change_me")) {
            failures.add(key + " must not use a default/demo value");
        }
    }
}
