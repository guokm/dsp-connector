package org.tds.enterprise.domain.contract;

import java.util.List;

public record IdentityStatusResponse(
        List<String> supportedProtocols,
        int providerCount,
        int activeSessionCount,
        IdentityProviderSummary defaultProvider,
        TenantContextSummary currentTenant,
        CurrentSessionView currentSession
) {
}
