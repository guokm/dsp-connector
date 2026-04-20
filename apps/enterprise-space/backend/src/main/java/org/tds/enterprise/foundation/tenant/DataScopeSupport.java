package org.tds.enterprise.foundation.tenant;

import java.util.List;
import org.springframework.util.StringUtils;

/**
 * 数据范围判断工具。
 */
public final class DataScopeSupport {
    private DataScopeSupport() {
    }

    public static boolean isPlatformAdmin(TenantContext context) {
        return hasAnyRole(context == null ? null : context.roleCodes(), "ROLE_PLATFORM_ADMIN");
    }

    public static boolean shouldFilterByTenant(TenantContext context) {
        return context != null && StringUtils.hasText(context.tenantId()) && !isPlatformAdmin(context);
    }

    public static boolean shouldFilterByOrg(TenantContext context) {
        return context != null
                && StringUtils.hasText(context.orgId())
                && !isPlatformAdmin(context)
                && hasAnyRole(context.roleCodes(), "ROLE_APPROVER", "ROLE_PARTNER_ADMIN");
    }

    public static boolean shouldFilterBySelf(TenantContext context) {
        return context != null
                && StringUtils.hasText(context.displayName())
                && !isPlatformAdmin(context)
                && !shouldFilterByOrg(context)
                && hasAnyRole(context.roleCodes(), "ROLE_ASSET_PUBLISHER");
    }

    private static boolean hasAnyRole(List<String> roleCodes, String... expectedRoles) {
        if (roleCodes == null || roleCodes.isEmpty()) {
            return false;
        }
        for (var expectedRole : expectedRoles) {
            if (roleCodes.contains(expectedRole)) {
                return true;
            }
        }
        return false;
    }
}
