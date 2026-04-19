package org.tds.enterprise.app.web.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.tds.enterprise.foundation.security.EnterpriseSessionStore;
import org.tds.enterprise.foundation.tenant.TenantContext;
import org.tds.enterprise.foundation.tenant.TenantContextHolder;

/**
 * 在每次请求进入时装配 requestId、租户和登录上下文。
 */
@Component("enterpriseRequestContextFilter")
public class RequestContextFilter extends OncePerRequestFilter {
    private final EnterpriseSessionStore sessionStore;

    public RequestContextFilter(EnterpriseSessionStore sessionStore) {
        this.sessionStore = sessionStore;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        var requestId = request.getHeader("X-Request-Id");
        if (requestId == null || requestId.isBlank()) {
            requestId = UUID.randomUUID().toString();
        }

        var context = buildContext(request, requestId);
        TenantContextHolder.set(context);
        response.setHeader("X-Request-Id", requestId);
        try {
            filterChain.doFilter(request, response);
        } finally {
            TenantContextHolder.clear();
        }
    }

    private TenantContext buildContext(HttpServletRequest request, String requestId) {
        var authorization = request.getHeader("Authorization");
        if (authorization != null && authorization.startsWith("Bearer ")) {
            var token = authorization.substring("Bearer ".length()).trim();
            var session = sessionStore.findByToken(token);
            if (session.isPresent()) {
                var value = session.get();
                return new TenantContext(
                        requestId,
                        value.tenantId(),
                        value.orgId(),
                        value.userId(),
                        value.roleCodes(),
                        value.userType(),
                        value.username(),
                        value.displayName(),
                        true);
            }
        }
        return new TenantContext(
                requestId,
                "tenant-public",
                "org-public",
                "anonymous",
                List.of("ROLE_GUEST"),
                "ANONYMOUS",
                "anonymous",
                "游客",
                false);
    }
}
