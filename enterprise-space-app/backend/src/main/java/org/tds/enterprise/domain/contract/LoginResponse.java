package org.tds.enterprise.domain.contract;

import java.util.List;

public record LoginResponse(
        String accessToken,
        String displayName,
        String identityType,
        String tenantCode,
        String tenantName,
        String providerCode,
        List<String> roles,
        String landingPage,
        String expiresAt
) {
}
