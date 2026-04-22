package org.tds.enterprise.app.web.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;
import org.tds.enterprise.foundation.tenant.TenantContextHolder;

/**
 * 应用层 API 访问控制过滤器。
 */
@Component
public class ApiAccessControlFilter extends OncePerRequestFilter {
    private static final AntPathMatcher PATH_MATCHER = new AntPathMatcher();
    private static final String ROLE_PLATFORM_ADMIN = "ROLE_PLATFORM_ADMIN";
    private static final String ROLE_APPROVER = "ROLE_APPROVER";
    private static final String ROLE_PARTNER_ADMIN = "ROLE_PARTNER_ADMIN";
    private static final String ROLE_ASSET_PUBLISHER = "ROLE_ASSET_PUBLISHER";
    private static final String ROLE_TENANT_ADMIN = "ROLE_TENANT_ADMIN";
    private static final String ROLE_DATA_APPLICANT = "ROLE_DATA_APPLICANT";
    private static final String ROLE_GOVERNANCE_MANAGER = "ROLE_GOVERNANCE_MANAGER";
    private static final String ROLE_TRUST_MANAGER = "ROLE_TRUST_MANAGER";
    private static final String ROLE_SUBSCRIPTION_OPERATOR = "ROLE_SUBSCRIPTION_OPERATOR";
    private static final String ROLE_AUDITOR = "ROLE_AUDITOR";
    private static final String ROLE_WALLET_MANAGER = "ROLE_WALLET_MANAGER";
    private static final String ROLE_FINANCE_OPERATOR = "ROLE_FINANCE_OPERATOR";

    private static final List<String> PUBLIC_PATHS = List.of(
            "/actuator/**",
            "/swagger-ui.html",
            "/swagger-ui/**",
            "/v3/api-docs/**",
            "/h2-console/**",
            "/api/functional-checks",
            "/api/enterprise-space/ops/functional-checks",
            "/api/enterprise-space/ops/readiness",
            "/api/enterprise-space/iam/login",
            "/api/enterprise-space/iam/mfa/challenge",
            "/api/enterprise-space/iam/refreshToken",
            "/api/enterprise-space/iam/idp/list",
            "/api/enterprise-space/iam/idp/authorize",
            "/api/enterprise-space/iam/idp/mockCallback",
            "/api/enterprise-space/iam/idp/callback",
            "/api/enterprise-space/partner-invitation/acceptInvite",
            "/api/enterprise-space/identity-source/list");

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        var requestPath = request.getRequestURI();
        if (isPublicPath(requestPath) || "OPTIONS".equalsIgnoreCase(request.getMethod())) {
            filterChain.doFilter(request, response);
            return;
        }

        var context = TenantContextHolder.getOrDefault();
        if (!context.authenticated()) {
            writeError(response, HttpServletResponse.SC_UNAUTHORIZED, "401", "当前会话已失效，请重新登录");
            return;
        }
        if (!hasAccess(requestPath, context.roleCodes())) {
            writeError(response, HttpServletResponse.SC_FORBIDDEN, "403", "暂无权限访问该接口");
            return;
        }
        filterChain.doFilter(request, response);
    }

    private boolean isPublicPath(String requestPath) {
        return PUBLIC_PATHS.stream().anyMatch(pattern -> PATH_MATCHER.match(pattern, requestPath));
    }

    /**
     * 当前先用轻量级路径-角色映射做服务端收口，后续可继续下沉到按钮和数据范围权限。
     */
    private boolean hasAccess(String requestPath, List<String> roleCodes) {
        if (hasAnyRole(roleCodes, ROLE_PLATFORM_ADMIN)) {
            return true;
        }
        if (match(requestPath, "/api/enterprise-space/approvals/**") || match(requestPath, "/api/enterprise-space/workflow-instance/**")) {
            return hasAnyRole(roleCodes, ROLE_APPROVER);
        }
        if (match(requestPath, "/api/enterprise-space/asset-draft/**") || match(requestPath, "/api/enterprise-space/assets/publish/**")) {
            return hasAnyRole(roleCodes, ROLE_PARTNER_ADMIN, ROLE_ASSET_PUBLISHER, ROLE_GOVERNANCE_MANAGER);
        }
        if (match(requestPath, "/api/enterprise-space/applications/**")
                || match(requestPath, "/api/enterprise-space/application-form/**")) {
            return hasAnyRole(roleCodes, ROLE_DATA_APPLICANT, ROLE_PARTNER_ADMIN, ROLE_APPROVER);
        }
        if (match(requestPath, "/api/enterprise-space/partner-user/**")
                || match(requestPath, "/api/enterprise-space/partner-invitation/**")
                || match(requestPath, "/api/enterprise-space/partner-organization/**")) {
            return hasAnyRole(roleCodes, ROLE_PARTNER_ADMIN, ROLE_TRUST_MANAGER, ROLE_WALLET_MANAGER, ROLE_FINANCE_OPERATOR, ROLE_APPROVER);
        }
        if (match(requestPath, "/api/enterprise-space/tenant/**")
                || match(requestPath, "/api/enterprise-space/department/**")
                || match(requestPath, "/api/enterprise-space/employee-user/**")
                || match(requestPath, "/api/enterprise-space/role/**")
                || match(requestPath, "/api/enterprise-space/tenant-application/**")
                || match(requestPath, "/api/enterprise-space/identity-source/**")) {
            return hasAnyRole(roleCodes, ROLE_TENANT_ADMIN);
        }
        if (match(requestPath, "/api/enterprise-space/catalog-governance/**")
                || match(requestPath, "/api/enterprise-space/integration-retry/**")
                || match(requestPath, "/api/enterprise-space/wallet-settlement/**")) {
            return hasAnyRole(roleCodes, ROLE_GOVERNANCE_MANAGER, ROLE_WALLET_MANAGER, ROLE_FINANCE_OPERATOR, ROLE_AUDITOR);
        }
        if (match(requestPath, "/api/enterprise-space/trust/**")) {
            return hasAnyRole(roleCodes, ROLE_TRUST_MANAGER, ROLE_AUDITOR);
        }
        if (match(requestPath, "/api/enterprise-space/subscription-task/**")
                || match(requestPath, "/api/enterprise-space/subscription-endpoint/**")
                || match(requestPath, "/api/enterprise-space/callback-log/**")
                || match(requestPath, "/api/enterprise-space/usage-record/**")) {
            return hasAnyRole(roleCodes, ROLE_SUBSCRIPTION_OPERATOR, ROLE_PARTNER_ADMIN, ROLE_AUDITOR);
        }
        if (match(requestPath, "/api/enterprise-space/audit/**")) {
            return hasAnyRole(
                    roleCodes,
                    ROLE_AUDITOR,
                    ROLE_APPROVER,
                    ROLE_TENANT_ADMIN,
                    ROLE_GOVERNANCE_MANAGER,
                    ROLE_TRUST_MANAGER,
                    ROLE_SUBSCRIPTION_OPERATOR,
                    ROLE_WALLET_MANAGER,
                    ROLE_FINANCE_OPERATOR);
        }
        return true;
    }

    private boolean hasAnyRole(List<String> roleCodes, String... expectedRoles) {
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

    private boolean match(String requestPath, String pattern) {
        return PATH_MATCHER.match(pattern, requestPath);
    }

    private void writeError(HttpServletResponse response, int httpStatus, String code, String message) throws IOException {
        response.setStatus(httpStatus);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType("application/json;charset=UTF-8");
        var requestId = TenantContextHolder.getOrDefault().requestId();
        var normalizedMessage = StringUtils.hasText(message) ? message : "请求失败";
        response.getWriter().write("""
                {"code":"%s","message":"%s","data":null,"requestId":"%s"}
                """.formatted(code, normalizedMessage, requestId));
    }
}
