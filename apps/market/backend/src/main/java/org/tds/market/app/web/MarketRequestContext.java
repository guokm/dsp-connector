package org.tds.market.app.web;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

@Component
public class MarketRequestContext {
    public String portalAccount(HttpServletRequest request) {
        requireMarketAuthentication();
        return authenticatedAccountId();
    }

    public String authenticatedAccountId() {
        var authentication = requireMarketAuthentication();
        var principal = authentication.getPrincipal();
        if (principal instanceof String text && StringUtils.hasText(text)) {
            return text;
        }
        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "需要登录市场用户");
    }

    public void requireAdmin(HttpServletRequest request) {
        if (!hasAuthority(requireAuthentication(), "ROLE_PLATFORM_ADMIN")) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "需要平台管理员身份");
        }
    }

    public void requireIntegration(HttpServletRequest request) {
        if (!hasAuthority(requireAuthentication(), "ROLE_INTEGRATION")) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "enterprise sync service token invalid");
        }
    }

    public void assertNoPortalImpersonation(HttpServletRequest request, String requestedAccountId) {
        var accountId = portalAccount(request);
        if (StringUtils.hasText(requestedAccountId) && !accountId.equals(requestedAccountId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Portal API 必须使用当前登录账号，禁止 accountId 冒充");
        }
    }

    private Authentication requireAuthentication() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "需要登录市场用户");
        }
        return authentication;
    }

    private Authentication requireMarketAuthentication() {
        var authentication = requireAuthentication();
        if (hasAuthority(authentication, "ROLE_INTEGRATION")) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "企业同步身份不能访问市场用户接口");
        }
        return authentication;
    }

    private boolean hasAuthority(Authentication authentication, String authority) {
        return authentication.getAuthorities().stream().anyMatch(item -> authority.equals(item.getAuthority()));
    }
}
