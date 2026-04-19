package org.tds.enterprise.foundation.integration.context;

import java.util.List;

public record TdsRequestContext(
        String requestId,
        String tenantId,
        String orgId,
        String userId,
        List<String> roleCodes,
        String userType,
        String sourceSystem) {
}
