package org.tds.enterprise.foundation.tenant;

import java.util.List;

public record TenantContext(
        String requestId,
        String tenantId,
        String orgId,
        String userId,
        List<String> roleCodes,
        String userType) {
}
