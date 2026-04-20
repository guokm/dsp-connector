package org.tds.enterprise.foundation.integration.context;

import org.springframework.stereotype.Component;
import org.tds.enterprise.foundation.tenant.TenantContext;
import org.tds.enterprise.foundation.tenant.TenantContextHolder;

@Component
public class TdsRequestContextBuilder {

    public TdsRequestContext buildCurrent() {
        return build(TenantContextHolder.getOrDefault());
    }

    public TdsRequestContext build(TenantContext tenantContext) {
        return new TdsRequestContext(
                tenantContext.requestId(),
                tenantContext.tenantId(),
                tenantContext.orgId(),
                tenantContext.userId(),
                tenantContext.roleCodes(),
                tenantContext.userType(),
                "enterprise-space-app");
    }
}
