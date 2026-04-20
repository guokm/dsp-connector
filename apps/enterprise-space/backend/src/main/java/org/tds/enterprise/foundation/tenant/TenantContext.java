package org.tds.enterprise.foundation.tenant;

import java.util.List;

/**
 * 线程内租户上下文。
 */
public record TenantContext(
        String requestId,
        String tenantId,
        String orgId,
        String userId,
        List<String> roleCodes,
        String userType,
        String username,
        String displayName,
        boolean authenticated) {
}
