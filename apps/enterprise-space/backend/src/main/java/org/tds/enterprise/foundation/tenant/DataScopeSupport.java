package org.tds.enterprise.foundation.tenant;

import java.util.List;
import org.springframework.util.StringUtils;

/**
 * 数据范围判断工具。
 */
public final class DataScopeSupport {
    private static final String ROLE_PLATFORM_ADMIN = "ROLE_PLATFORM_ADMIN";
    private static final String ROLE_APPROVER = "ROLE_APPROVER";
    private static final String ROLE_PARTNER_ADMIN = "ROLE_PARTNER_ADMIN";
    private static final String ROLE_ASSET_PUBLISHER = "ROLE_ASSET_PUBLISHER";
    private static final String ROLE_DATA_APPLICANT = "ROLE_DATA_APPLICANT";
    private static final String ROLE_SUBSCRIPTION_OPERATOR = "ROLE_SUBSCRIPTION_OPERATOR";
    private static final String ROLE_WALLET_MANAGER = "ROLE_WALLET_MANAGER";
    private static final String ROLE_FINANCE_OPERATOR = "ROLE_FINANCE_OPERATOR";

    private DataScopeSupport() {
    }

    public static boolean isPlatformAdmin(TenantContext context) {
        return hasAnyRole(context == null ? null : context.roleCodes(), ROLE_PLATFORM_ADMIN);
    }

    public static boolean shouldFilterByTenant(TenantContext context) {
        return context != null && StringUtils.hasText(context.tenantId()) && !isPlatformAdmin(context);
    }

    public static boolean shouldFilterByOrg(TenantContext context) {
        return context != null
                && StringUtils.hasText(context.orgId())
                && !isPlatformAdmin(context)
                && hasAnyRole(context.roleCodes(), ROLE_APPROVER, ROLE_PARTNER_ADMIN, ROLE_SUBSCRIPTION_OPERATOR, ROLE_WALLET_MANAGER, ROLE_FINANCE_OPERATOR);
    }

    public static boolean shouldFilterBySelf(TenantContext context) {
        return context != null
                && StringUtils.hasText(context.displayName())
                && !isPlatformAdmin(context)
                && !shouldFilterByOrg(context)
                && hasAnyRole(context.roleCodes(), ROLE_ASSET_PUBLISHER, ROLE_DATA_APPLICANT);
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
