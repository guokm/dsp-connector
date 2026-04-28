package org.tds.market.app.config;

import java.net.URI;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class MarketProductionReadinessGuard implements ApplicationRunner {
    private final Environment environment;
    private final MarketIntegrationProperties properties;
    private final String serviceToken;
    private final String basicPassword;
    private final boolean demoMode;
    private final String persistenceMode;

    public MarketProductionReadinessGuard(
            Environment environment,
            MarketIntegrationProperties properties,
            @Value("${tds.market.security.service-token:market-dev-service-token}") String serviceToken,
            @Value("${spring.security.user.password:market-dev-password}") String basicPassword,
            @Value("${tds.market.security.demo-mode:true}") boolean demoMode,
            @Value("${tds.market.persistence.mode:memory}") String persistenceMode) {
        this.environment = environment;
        this.properties = properties;
        this.serviceToken = serviceToken;
        this.basicPassword = basicPassword;
        this.demoMode = demoMode;
        this.persistenceMode = persistenceMode;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!productionProfileActive()) {
            return;
        }
        var failures = new ArrayList<String>();
        var trustedSpace = properties.getTrustedSpace();
        require("mysql".equalsIgnoreCase(persistenceMode), failures,
                "生产 profile 必须使用 tds.market.persistence.mode=mysql");
        require(!demoMode, failures,
                "生产 profile 必须关闭 tds.market.security.demo-mode");
        require(!"market-dev-service-token".equals(serviceToken) && serviceToken.length() >= 24, failures,
                "生产 profile 必须配置非默认 MARKET_SERVICE_TOKEN，且长度至少 24 位");
        require(!"market-dev-password".equals(basicPassword) && basicPassword.length() >= 12, failures,
                "生产 profile 必须配置非默认 MARKET_BASIC_PASSWORD，且长度至少 12 位");
        require("real".equalsIgnoreCase(trustedSpace.getMode()), failures,
                "生产 profile 必须配置 tds.market.trusted-space.mode=real");
        require("real".equalsIgnoreCase(properties.getEnterpriseDetail().getMode()), failures,
                "生产 profile 必须配置 tds.market.enterprise-detail.mode=real");
        require("real".equalsIgnoreCase(properties.getConnectorCatalog().getMode()), failures,
                "生产 profile 必须配置 tds.market.connector-catalog.mode=real");
        require("real".equalsIgnoreCase(properties.getConnectorManagement().getMode()), failures,
                "生产 profile 必须配置 tds.market.connector-management.mode=real");
        require("sms".equalsIgnoreCase(properties.getAccountAccess().getVerificationMode()), failures,
                "生产 profile 必须配置 tds.market.account-access.verification-mode=sms");
        require("iam".equalsIgnoreCase(properties.getAccountAccess().getAuthMode()), failures,
                "生产 profile 必须配置 tds.market.account-access.auth-mode=iam");
        require("real".equalsIgnoreCase(properties.getIdentityCredential().getMode()), failures,
                "生产 profile 必须配置 tds.market.identity-credential.mode=real");
        requireProductionUrl(trustedSpace.getBaseUrl(), "tds.market.trusted-space.base-url", failures);
        requireProductionUrl(firstNonBlank(trustedSpace.getIdentityServiceBaseUrl(), trustedSpace.getBaseUrl()),
                "tds.market.trusted-space.identity-service-base-url 或 base-url", failures);
        requireProductionUrl(firstNonBlank(trustedSpace.getWalletServiceBaseUrl(), trustedSpace.getBaseUrl()),
                "tds.market.trusted-space.wallet-service-base-url 或 base-url", failures);
        requireText(trustedSpace.getIdentityStsIssuePath(), "tds.market.trusted-space.identity-sts-issue-path", failures);
        requireText(trustedSpace.getWalletQueryPath(), "tds.market.trusted-space.wallet-query-path", failures);
        requireText(trustedSpace.getTransactionQueryPath(), "tds.market.trusted-space.transaction-query-path", failures);
        requireText(trustedSpace.getSettlementQueryPath(), "tds.market.trusted-space.settlement-query-path", failures);
        requireText(trustedSpace.getAssetCreatePath(), "tds.market.trusted-space.asset-create-path", failures);
        requireText(trustedSpace.getExchangeStartPath(), "tds.market.trusted-space.exchange-start-path", failures);
        requireText(trustedSpace.getAuthToken(), "tds.market.trusted-space.auth-token", failures);
        requireText(properties.getConnectorCatalog().getCatalogPath(), "tds.market.connector-catalog.catalog-path", failures);
        requireText(properties.getConnectorCatalog().getAuthToken(), "tds.market.connector-catalog.auth-token", failures);
        requireProductionUrl(firstNonBlank(properties.getAccountAccess().getBaseUrl(), trustedSpace.getIdentityServiceBaseUrl()),
                "tds.market.account-access.base-url 或 identity-service-base-url", failures);
        requireProductionUrl(firstNonBlank(properties.getIdentityCredential().getBaseUrl(), trustedSpace.getIdentityServiceBaseUrl()),
                "tds.market.identity-credential.base-url 或 identity-service-base-url", failures);
        requireText(properties.getAccountAccess().getSmsVerifyPath(), "tds.market.account-access.sms-verify-path", failures);
        requireText(properties.getAccountAccess().getIamLoginPath(), "tds.market.account-access.iam-login-path", failures);
        requireText(properties.getAccountAccess().getIamRefreshPath(), "tds.market.account-access.iam-refresh-path", failures);
        requireText(properties.getIdentityCredential().getIssuePath(), "tds.market.identity-credential.issue-path", failures);
        requireText(properties.getIdentityCredential().getRevokePath(), "tds.market.identity-credential.revoke-path", failures);
        requireText(properties.getIdentityCredential().getVerifyPath(), "tds.market.identity-credential.verify-path", failures);
        requireText(properties.getConnectorManagement().getHealthPath(), "tds.market.connector-management.health-path", failures);
        requireText(properties.getConnectorManagement().getChallengePath(), "tds.market.connector-management.challenge-path", failures);
        requireText(properties.getConnectorManagement().getVerifyChallengePath(), "tds.market.connector-management.verify-challenge-path", failures);
        requireText(properties.getConnectorManagement().getCredentialIssuePath(), "tds.market.connector-management.credential-issue-path", failures);
        requireText(properties.getConnectorManagement().getCredentialVerifyPath(), "tds.market.connector-management.credential-verify-path", failures);
        requireText(properties.getConnectorManagement().getAuthToken(), "tds.market.connector-management.auth-token", failures);

        if (!failures.isEmpty()) {
            throw new IllegalStateException("Market production readiness check failed: " + String.join("; ", failures));
        }
    }

    private boolean productionProfileActive() {
        return Arrays.stream(environment.getActiveProfiles())
                .map(item -> item.toLowerCase(Locale.ROOT))
                .anyMatch(item -> "prod".equals(item) || "production".equals(item));
    }

    private void requireProductionUrl(String url, String name, ArrayList<String> failures) {
        if (!StringUtils.hasText(url)) {
            failures.add("生产 profile 必须配置 " + name);
            return;
        }
        try {
            var uri = URI.create(url);
            var host = uri.getHost();
            var scheme = uri.getScheme();
            var local = host == null
                    || "localhost".equalsIgnoreCase(host)
                    || "127.0.0.1".equals(host)
                    || "0.0.0.0".equals(host)
                    || "::1".equals(host);
            require("https".equalsIgnoreCase(scheme) && !local, failures,
                    "生产 profile 的 " + name + " 必须是非 localhost 的 https 地址");
        } catch (IllegalArgumentException ex) {
            failures.add("生产 profile 的 " + name + " 不是合法 URL: " + url);
        }
    }

    private void requireText(String value, String name, ArrayList<String> failures) {
        require(StringUtils.hasText(value), failures, "生产 profile 必须配置 " + name);
    }

    private void require(boolean condition, ArrayList<String> failures, String message) {
        if (!condition) {
            failures.add(message);
        }
    }

    private String firstNonBlank(String first, String second) {
        return StringUtils.hasText(first) ? first : second;
    }
}
