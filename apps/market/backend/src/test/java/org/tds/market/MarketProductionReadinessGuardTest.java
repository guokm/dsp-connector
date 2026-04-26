package org.tds.market;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.mock.env.MockEnvironment;
import org.tds.market.app.config.MarketIntegrationProperties;
import org.tds.market.app.config.MarketProductionReadinessGuard;

class MarketProductionReadinessGuardTest {
    @Test
    void prodProfileRejectsDefaultMockAndLocalConfiguration() {
        var environment = new MockEnvironment().withProperty("spring.profiles.active", "prod");
        environment.setActiveProfiles("prod");
        var properties = new MarketIntegrationProperties();

        var guard = new MarketProductionReadinessGuard(
                environment,
                properties,
                "market-dev-service-token",
                "market-dev-password",
                true,
                "memory");

        assertThrows(IllegalStateException.class, () -> guard.run(new DefaultApplicationArguments()));
    }

    @Test
    void prodProfileAllowsRealTrustedSpaceConfiguration() {
        var environment = new MockEnvironment().withProperty("spring.profiles.active", "prod");
        environment.setActiveProfiles("prod");
        var properties = new MarketIntegrationProperties();
        properties.getTrustedSpace().setMode("real");
        properties.getTrustedSpace().setBaseUrl("https://trusted-space.example.com");
        properties.getTrustedSpace().setIdentityServiceBaseUrl("https://identity.example.com");
        properties.getTrustedSpace().setWalletServiceBaseUrl("https://wallet.example.com");
        properties.getTrustedSpace().setAssetCreatePath("/api/assets");
        properties.getTrustedSpace().setExchangeStartPath("/api/exchanges");
        properties.getTrustedSpace().setAuthToken("prod-service-token-0123456789");
        properties.getEnterpriseDetail().setMode("real");
        properties.getConnectorCatalog().setMode("real");
        properties.getConnectorCatalog().setAuthToken("prod-service-token-0123456789");
        properties.getConnectorManagement().setMode("real");
        properties.getConnectorManagement().setAuthToken("prod-service-token-0123456789");
        properties.getAccountAccess().setVerificationMode("sms");
        properties.getAccountAccess().setAuthMode("iam");
        properties.getAccountAccess().setBaseUrl("https://iam.example.com");
        properties.getIdentityCredential().setMode("real");
        properties.getIdentityCredential().setBaseUrl("https://identity.example.com");

        var guard = new MarketProductionReadinessGuard(
                environment,
                properties,
                "prod-market-service-token-012345",
                "prod-market-password",
                false,
                "mysql");

        assertDoesNotThrow(() -> guard.run(new DefaultApplicationArguments()));
    }
}
