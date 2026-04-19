package org.tds.enterprise.foundation.security;

import java.util.List;

public record SessionPrincipal(
        String sessionToken,
        String userCode,
        String username,
        String displayName,
        String tenantCode,
        String identityType,
        String providerCode,
        List<String> roles
) {

    public boolean hasAnyRole(String... expectedRoles) {
        for (var expectedRole : expectedRoles) {
            if (roles.contains(expectedRole)) {
                return true;
            }
        }
        return false;
    }
}
