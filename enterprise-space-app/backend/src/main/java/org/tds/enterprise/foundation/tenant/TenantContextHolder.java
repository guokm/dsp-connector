package org.tds.enterprise.foundation.tenant;

import java.util.List;
import java.util.UUID;

public final class TenantContextHolder {
    private static final ThreadLocal<TenantContext> HOLDER = new ThreadLocal<>();

    private TenantContextHolder() {
    }

    public static TenantContext getOrDefault() {
        var context = HOLDER.get();
        if (context != null) {
            return context;
        }
        return new TenantContext(
                UUID.randomUUID().toString(),
                "default-tenant",
                "default-org",
                "anonymous",
                List.of("ROLE_PLATFORM_ADMIN"),
                "INTERNAL");
    }

    public static void set(TenantContext context) {
        HOLDER.set(context);
    }

    public static void clear() {
        HOLDER.remove();
    }
}
