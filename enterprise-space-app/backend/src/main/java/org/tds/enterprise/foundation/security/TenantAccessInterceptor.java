package org.tds.enterprise.foundation.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.tds.enterprise.domain.identity.IdentityApplicationService;

@Component
public class TenantAccessInterceptor implements HandlerInterceptor {

    private static final String TENANT_HEADER = "X-Tenant-Code";
    private static final String AUTHORIZATION_HEADER = "Authorization";
    private static final String TOKEN_HEADER = "X-Portal-Token";

    private final IdentityApplicationService identityApplicationService;

    public TenantAccessInterceptor(IdentityApplicationService identityApplicationService) {
        this.identityApplicationService = identityApplicationService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        var path = request.getRequestURI();
        if (!path.startsWith("/api") || path.startsWith("/api/auth") || path.startsWith("/api/overview")) {
            return true;
        }

        var tenantCode = request.getHeader(TENANT_HEADER);
        if (tenantCode == null || tenantCode.isBlank()) {
            tenantCode = request.getParameter("tenantCode");
        }
        if (tenantCode == null || tenantCode.isBlank()) {
            tenantCode = "tenant-hq";
        }

        var token = resolveToken(request);
        var principal = identityApplicationService.resolveSession(token, tenantCode);
        TenantContextHolder.setTenantCode(tenantCode);
        PortalSessionContextHolder.set(principal);
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        TenantContextHolder.clear();
        PortalSessionContextHolder.clear();
    }

    private String resolveToken(HttpServletRequest request) {
        var authorization = request.getHeader(AUTHORIZATION_HEADER);
        if (authorization != null && authorization.startsWith("Bearer ")) {
            return authorization.substring(7);
        }
        var token = request.getHeader(TOKEN_HEADER);
        if (token == null || token.isBlank()) {
            throw new SecurityException("missing portal session token");
        }
        return token;
    }
}
