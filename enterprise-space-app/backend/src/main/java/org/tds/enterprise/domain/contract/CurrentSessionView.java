package org.tds.enterprise.domain.contract;

import java.util.List;

public record CurrentSessionView(
        String userCode,
        String username,
        String displayName,
        String identityType,
        String providerCode,
        String tenantCode,
        List<String> roles
) {
}
