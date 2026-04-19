package org.tds.enterprise.domain.contract;

public record IdentityProviderSummary(
        String providerCode,
        String providerName,
        String protocolType,
        String tenantCode,
        String issuerUri,
        String clientId,
        String authorizePath,
        String userMappingRule,
        String status
) {
}
