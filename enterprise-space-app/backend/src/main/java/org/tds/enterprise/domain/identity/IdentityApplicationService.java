package org.tds.enterprise.domain.identity;

import org.springframework.stereotype.Service;
import org.tds.enterprise.domain.contract.CurrentSessionView;
import org.tds.enterprise.domain.contract.IdentityProviderSaveRequest;
import org.tds.enterprise.domain.contract.IdentityProviderSummary;
import org.tds.enterprise.domain.contract.IdentityStatusResponse;
import org.tds.enterprise.domain.contract.LoginRequest;
import org.tds.enterprise.domain.contract.LoginResponse;
import org.tds.enterprise.domain.contract.TenantContextSummary;
import org.tds.enterprise.foundation.security.PortalSessionContextHolder;
import org.tds.enterprise.foundation.security.SessionPrincipal;
import org.tds.enterprise.foundation.security.TenantContextHolder;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

@Service
public class IdentityApplicationService {

    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final IdentityRepository identityRepository;

    public IdentityApplicationService(IdentityRepository identityRepository) {
        this.identityRepository = identityRepository;
    }

    public LoginResponse login(LoginRequest request) {
        var tenantCode = blankToDefault(request.tenantCode(), "tenant-hq");
        if (!identityRepository.tenantExists(tenantCode)) {
            throw new IllegalArgumentException("unknown tenantCode: " + tenantCode);
        }

        var user = identityRepository.findUserByUsername(request.username().trim().toLowerCase());
        if (user == null || !"ACTIVE".equals(user.status())) {
            throw new IllegalArgumentException("unknown or inactive user: " + request.username());
        }
        if (!user.password().equals(request.password())) {
            throw new IllegalArgumentException("password mismatch");
        }

        if (!identityRepository.hasMembership(user.userCode(), tenantCode)) {
            throw new SecurityException("user is not bound to tenant: " + tenantCode);
        }

        var providerCode = blankToDefault(request.providerCode(), blankToDefault(user.defaultProviderCode(), tenantCode + "-default"));
        var provider = identityRepository.findProvider(providerCode);
        if (provider == null) {
            provider = identityRepository.findDefaultProviderForTenant(tenantCode);
        }
        if (provider == null || !"ACTIVE".equals(provider.status())) {
            throw new IllegalArgumentException("identity provider is not active for tenant: " + tenantCode);
        }

        var roles = identityRepository.listRoles(user.userCode(), tenantCode);
        var token = "pst-" + UUID.randomUUID().toString().replace("-", "");
        var expiresAt = LocalDateTime.now().plusHours(8);
        identityRepository.saveSession(token, user, tenantCode, provider.providerCode(), roles, expiresAt);

        return new LoginResponse(
                token,
                user.displayName(),
                user.identityType(),
                tenantCode,
                identityRepository.findTenantName(tenantCode),
                provider.providerCode(),
                roles,
                roles.contains("PARTNER_PUBLISHER") ? "/publish-center" : "/dashboard",
                TIME_FORMATTER.format(expiresAt)
        );
    }

    public List<IdentityProviderSummary> listProviders() {
        return identityRepository.listProviders();
    }

    public IdentityProviderSummary saveProvider(IdentityProviderSaveRequest request) {
        identityRepository.saveProvider(request);
        return identityRepository.findProvider(request.providerCode());
    }

    public IdentityStatusResponse getIdentityStatus() {
        var currentTenant = TenantContextHolder.getTenantCode() == null
                ? null
                : new TenantContextSummary(
                        TenantContextHolder.getTenantCode(),
                        identityRepository.findTenantName(TenantContextHolder.getTenantCode()),
                        "",
                        ""
                );
        return new IdentityStatusResponse(
                List.of("SSO", "OAuth2", "OIDC", "LDAP", "Local Account"),
                identityRepository.listProviders().size(),
                identityRepository.countActiveSessions(),
                currentTenant == null ? null : identityRepository.findDefaultProviderForTenant(currentTenant.tenantCode()),
                currentTenant,
                currentSession()
        );
    }

    public SessionPrincipal resolveSession(String token, String tenantCode) {
        var session = identityRepository.findSession(token);
        if (session == null) {
            throw new SecurityException("session token is invalid");
        }
        if (session.expiresAt().isBefore(LocalDateTime.now())) {
            throw new SecurityException("session token has expired");
        }
        if (!identityRepository.tenantExists(tenantCode)) {
            throw new IllegalArgumentException("unknown tenantCode: " + tenantCode);
        }
        if (!session.tenantCode().equals(tenantCode) && !session.roles().contains("PLATFORM_OPERATOR")) {
            throw new SecurityException("cross-tenant access is not allowed");
        }
        return new SessionPrincipal(
                session.sessionToken(),
                session.userCode(),
                session.username(),
                session.displayName(),
                tenantCode,
                session.identityType(),
                session.providerCode(),
                session.roles()
        );
    }

    public CurrentSessionView currentSession() {
        try {
            var principal = PortalSessionContextHolder.getRequired();
            return new CurrentSessionView(
                    principal.userCode(),
                    principal.username(),
                    principal.displayName(),
                    principal.identityType(),
                    principal.providerCode(),
                    principal.tenantCode(),
                    principal.roles()
            );
        } catch (SecurityException exception) {
            return null;
        }
    }

    private String blankToDefault(String value, String defaultValue) {
        return value == null || value.isBlank() ? defaultValue : value;
    }
}
