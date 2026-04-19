package org.tds.enterprise.app.web.controller;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.tds.enterprise.foundation.api.ApiResponse;
import org.tds.enterprise.foundation.integration.context.TdsRequestContextBuilder;
import org.tds.enterprise.foundation.tenant.TenantContext;
import org.tds.enterprise.foundation.tenant.TenantContextHolder;

@RestController
@RequestMapping("/api/enterprise-space/integration")
public class IntegrationDemoController {
    private final TdsRequestContextBuilder contextBuilder;

    public IntegrationDemoController(TdsRequestContextBuilder contextBuilder) {
        this.contextBuilder = contextBuilder;
    }

    @GetMapping("/context")
    public ApiResponse<?> currentContext() {
        TenantContextHolder.set(new TenantContext(
                "demo-request-id",
                "tenant-demo",
                "org-demo",
                "user-demo",
                List.of("ROLE_PLATFORM_ADMIN"),
                "INTERNAL"));
        try {
            return ApiResponse.success(contextBuilder.buildCurrent());
        } finally {
            TenantContextHolder.clear();
        }
    }
}
