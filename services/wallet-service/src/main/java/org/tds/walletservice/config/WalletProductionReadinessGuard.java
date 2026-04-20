package org.tds.walletservice.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Locale;

@Component
public class WalletProductionReadinessGuard implements ApplicationRunner {
    private final WalletProperties walletProperties;
    private final Environment environment;

    public WalletProductionReadinessGuard(WalletProperties walletProperties, Environment environment) {
        this.walletProperties = walletProperties;
        this.environment = environment;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!walletProperties.isProductionMode()) {
            return;
        }

        var failures = new ArrayList<String>();
        rejectUnsafeSecret("wallet.api-key", walletProperties.getApiKey(), failures);
        rejectUnsafeSecret("spring.datasource.password", environment.getProperty("spring.datasource.password"), failures);
        if (walletProperties.getChain().isEnabled()) {
            requirePresent("wallet.chain.cert-path", walletProperties.getChain().getCertPath(), failures);
            requirePresent("wallet.chain.key-store-dir", walletProperties.getChain().getKeyStoreDir(), failures);
            requirePresent("wallet.chain.account-file", walletProperties.getChain().getAccountFile(), failures);
            requirePresent("wallet.chain.settlement-contract-address", walletProperties.getChain().getSettlementContractAddress(), failures);
            requirePresent("wallet.chain.token-contract-address", walletProperties.getChain().getTokenContractAddress(), failures);
        }

        if (!failures.isEmpty()) {
            throw new IllegalStateException("Wallet production mode rejected unsafe configuration: "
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
