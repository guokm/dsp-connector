package org.tds.identityservice.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Locale;

@Component
public class IdentityProductionReadinessGuard implements ApplicationRunner {
    private final IdentityProperties identityProperties;
    private final Environment environment;

    public IdentityProductionReadinessGuard(IdentityProperties identityProperties, Environment environment) {
        this.identityProperties = identityProperties;
        this.environment = environment;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!identityProperties.isProductionMode()) {
            return;
        }

        var failures = new ArrayList<String>();
        rejectUnsafeSecret("identity.api-key", identityProperties.getApiKey(), failures);
        rejectUnsafeSecret("spring.datasource.password", environment.getProperty("spring.datasource.password"), failures);
        if (isMockMode(identityProperties.getProtocolMode())) {
            failures.add("identity.protocol-mode must use dcp-compatible mode in production");
        }
        if (identityProperties.getChain().isEnabled()) {
            requirePresent("identity.chain.cert-path", identityProperties.getChain().getCertPath(), failures);
            requirePresent("identity.chain.key-store-dir", identityProperties.getChain().getKeyStoreDir(), failures);
            requirePresent("identity.chain.account-file", identityProperties.getChain().getAccountFile(), failures);
            if (identityProperties.getChain().isAnchorOnChain()) {
                requirePresent("identity.chain.did-registry-address", identityProperties.getChain().getDidRegistryAddress(), failures);
            }
        }

        if (!failures.isEmpty()) {
            throw new IllegalStateException("Identity production mode rejected unsafe configuration: "
                    + String.join("; ", failures));
        }
    }

    private boolean isMockMode(String value) {
        return value != null && value.toLowerCase(Locale.ROOT).contains("mock");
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
