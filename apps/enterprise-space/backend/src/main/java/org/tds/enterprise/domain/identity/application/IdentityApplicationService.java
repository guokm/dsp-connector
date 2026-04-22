package org.tds.enterprise.domain.identity.application;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.concurrent.ThreadLocalRandom;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.tds.enterprise.domain.audit.application.AuditTrailService;
import org.tds.enterprise.domain.identity.contract.dto.IdentitySourceAuthorizeDTO;
import org.tds.enterprise.domain.identity.contract.dto.IdentitySourceCallbackDTO;
import org.tds.enterprise.domain.identity.contract.dto.IdentitySourceMockCallbackDTO;
import org.tds.enterprise.domain.identity.contract.dto.LoginDTO;
import org.tds.enterprise.domain.identity.contract.dto.MfaChallengeDTO;
import org.tds.enterprise.domain.identity.contract.dto.RefreshTokenRequestDTO;
import org.tds.enterprise.domain.identity.contract.vo.IdentitySourceAuthorizeVO;
import org.tds.enterprise.domain.identity.contract.vo.LoginVO;
import org.tds.enterprise.domain.identity.contract.vo.MenuItemVO;
import org.tds.enterprise.domain.identity.contract.vo.MfaChallengeVO;
import org.tds.enterprise.domain.identity.contract.vo.MeProfileVO;
import org.tds.enterprise.domain.identity.contract.vo.PermissionPointVO;
import org.tds.enterprise.domain.identity.contract.vo.RefreshTokenVO;
import org.tds.enterprise.domain.identity.integration.ExternalIdentityProfile;
import org.tds.enterprise.domain.identity.integration.LdapIdentityProviderClient;
import org.tds.enterprise.domain.identity.integration.OAuthIdentityProviderClient;
import org.tds.enterprise.domain.identity.infrastructure.persistence.entity.LoginTicketEntity;
import org.tds.enterprise.domain.identity.infrastructure.persistence.entity.EmployeeUserEntity;
import org.tds.enterprise.domain.identity.model.EnterpriseUser;
import org.tds.enterprise.domain.partner.infrastructure.persistence.entity.PartnerUserAccountEntity;
import org.tds.enterprise.domain.identity.infrastructure.persistence.repository.IdentityRepository;
import org.tds.enterprise.domain.partner.infrastructure.persistence.repository.PartnerRepository;
import org.tds.enterprise.domain.tenant.application.TenantManagementService;
import org.tds.enterprise.domain.tenant.contract.dto.EmployeeUserSaveDTO;
import org.tds.enterprise.domain.tenant.contract.vo.IdentitySourceVO;
import org.tds.enterprise.domain.tenant.infrastructure.persistence.repository.TenantRepository;
import org.tds.enterprise.foundation.exception.AccountLoginException;
import org.tds.enterprise.foundation.exception.BusinessException;
import org.tds.enterprise.foundation.exception.UnauthorizedException;
import org.tds.enterprise.foundation.security.EnterpriseRefreshTokenStore;
import org.tds.enterprise.foundation.security.EnterpriseSession;
import org.tds.enterprise.foundation.security.EnterpriseSessionStore;
import org.tds.enterprise.foundation.security.PasswordSecurityService;
import org.tds.enterprise.foundation.security.RefreshTokenSession;
import org.tds.enterprise.foundation.support.CodeListHelper;
import org.tds.enterprise.foundation.tenant.TenantContextHolder;

/**
 * 身份应用服务。
 */
@Service
public class IdentityApplicationService {
    private static final String DEFAULT_REDIRECT_PATH = "/home";
    private static final DateTimeFormatter LOCK_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final IdentityRepository identityRepository;
    private final TenantRepository tenantRepository;
    private final PartnerRepository partnerRepository;
    private final TenantManagementService tenantManagementService;
    private final AuditTrailService auditTrailService;
    private final EnterpriseSessionStore sessionStore;
    private final EnterpriseRefreshTokenStore refreshTokenStore;
    private final OAuthIdentityProviderClient oauthIdentityProviderClient;
    private final LdapIdentityProviderClient ldapIdentityProviderClient;
    private final PasswordSecurityService passwordSecurityService;
    private final JdbcTemplate jdbcTemplate;
    private final int maxFailedLoginAttempts;
    private final int accountLockMinutes;
    private final boolean mfaRequired;

    public IdentityApplicationService(
            IdentityRepository identityRepository,
            TenantRepository tenantRepository,
            PartnerRepository partnerRepository,
            TenantManagementService tenantManagementService,
            AuditTrailService auditTrailService,
            EnterpriseSessionStore sessionStore,
            EnterpriseRefreshTokenStore refreshTokenStore,
            OAuthIdentityProviderClient oauthIdentityProviderClient,
            LdapIdentityProviderClient ldapIdentityProviderClient,
            PasswordSecurityService passwordSecurityService,
            JdbcTemplate jdbcTemplate,
            @Value("${enterprise.security.max-failed-login-attempts:5}") int maxFailedLoginAttempts,
            @Value("${enterprise.security.account-lock-minutes:15}") int accountLockMinutes,
            @Value("${enterprise.security.mfa-required:false}") boolean mfaRequired) {
        this.identityRepository = identityRepository;
        this.tenantRepository = tenantRepository;
        this.partnerRepository = partnerRepository;
        this.tenantManagementService = tenantManagementService;
        this.auditTrailService = auditTrailService;
        this.sessionStore = sessionStore;
        this.refreshTokenStore = refreshTokenStore;
        this.oauthIdentityProviderClient = oauthIdentityProviderClient;
        this.ldapIdentityProviderClient = ldapIdentityProviderClient;
        this.passwordSecurityService = passwordSecurityService;
        this.jdbcTemplate = jdbcTemplate;
        this.maxFailedLoginAttempts = maxFailedLoginAttempts;
        this.accountLockMinutes = accountLockMinutes;
        this.mfaRequired = mfaRequired;
    }

    public LoginVO login(LoginDTO loginDTO) {
        try {
            var identitySource = resolveIdentitySource(loginDTO.tenantCode(), loginDTO.idpCode());
            if (identitySource != null && "REDIRECT".equalsIgnoreCase(identitySource.loginMode())) {
                throw new BusinessException("当前身份源采用跳转登录，请使用身份源登录入口");
            }
            if (ldapIdentityProviderClient.supports(identitySource)) {
                var profile = ldapIdentityProviderClient.authenticate(identitySource, loginDTO.username(), loginDTO.password());
                var session = issueSessionFromExternalPasswordLogin(loginDTO, identitySource, profile);
                auditTrailService.recordLogin(loginDTO.tenantCode(), loginDTO.username(), loginDTO.userType(), true, null);
                recordIdentitySourceAudit(session.displayName(), session.userId(), session.idpCode(), "LDAP 目录账号登录");
                return session;
            }

            if ("PARTNER".equalsIgnoreCase(loginDTO.userType())) {
                var partnerUser = partnerRepository.findByLogin(loginDTO.tenantCode(), loginDTO.username())
                        .orElseThrow(() -> new AccountLoginException("账号、租户或用户类型不正确", "BAD_CREDENTIALS", null));
                validatePartnerPassword(partnerUser, loginDTO.password());
                validateMfaIfRequired(loginDTO);
                auditTrailService.recordLogin(loginDTO.tenantCode(), loginDTO.username(), loginDTO.userType(), true, null);
                var session = issuePartnerSession(
                        partnerUser.getPartnerUserId(),
                        partnerUser.getUsername(),
                        partnerUser.getDisplayName(),
                        partnerUser.getTenantId(),
                        partnerUser.getPartnerOrgId(),
                        CodeListHelper.split(partnerUser.getRoleCodes()),
                        identitySource == null ? null : identitySource.idpCode(),
                        DEFAULT_REDIRECT_PATH);
                recordIdentitySourceAudit(session.displayName(), session.userId(), session.idpCode(), "伙伴账号登录");
                return session;
            }

            var userEntity = identityRepository.findLoginEntity(loginDTO.tenantCode(), loginDTO.username(), loginDTO.userType())
                    .orElseThrow(() -> new AccountLoginException("账号、租户或用户类型不正确", "BAD_CREDENTIALS", null));
            validateInternalPassword(userEntity, loginDTO.password());
            validateMfaIfRequired(loginDTO);
            auditTrailService.recordLogin(loginDTO.tenantCode(), loginDTO.username(), loginDTO.userType(), true, null);
            var user = identityRepository.toModel(userEntity);
            var session = issueInternalSession(user, identitySource == null ? null : identitySource.idpCode(), DEFAULT_REDIRECT_PATH);
            recordIdentitySourceAudit(session.displayName(), session.userId(), session.idpCode(), "企业账号登录");
            return session;
        } catch (RuntimeException exception) {
            auditTrailService.recordLogin(
                    loginDTO.tenantCode(),
                    loginDTO.username(),
                    loginDTO.userType(),
                    false,
                    resolveFailureReason(exception),
                    exception.getMessage(),
                    resolveLockedUntil(exception));
            throw exception;
        }
    }

    public MfaChallengeVO createMfaChallenge(MfaChallengeDTO command) {
        var challengeId = "mfa-" + UUID.randomUUID().toString().substring(0, 8);
        var code = "%06d".formatted(ThreadLocalRandom.current().nextInt(0, 1_000_000));
        var expireAt = LocalDateTime.now().plusMinutes(5);
        jdbcTemplate.update("""
                insert into iam_mfa_challenge (
                    challenge_id, tenant_id, username, user_type, delivery_channel, masked_target, verification_code, challenge_status, expire_at, created_at
                ) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                challengeId,
                command.tenantCode(),
                command.username(),
                command.userType(),
                "DEMO_CODE",
                maskUsername(command.username()),
                code,
                "CREATED",
                expireAt,
                LocalDateTime.now());
        return new MfaChallengeVO(challengeId, "DEMO_CODE", maskUsername(command.username()), code, expireAt.toString());
    }

    private void validateMfaIfRequired(LoginDTO loginDTO) {
        if (!mfaRequired) {
            return;
        }
        if (!StringUtils.hasText(loginDTO.mfaChallengeId()) || !StringUtils.hasText(loginDTO.mfaCode())) {
            var challenge = createMfaChallenge(new MfaChallengeDTO(loginDTO.tenantCode(), loginDTO.username(), loginDTO.userType()));
            throw new BusinessException("需要完成 MFA 校验，挑战编号：" + challenge.challengeId());
        }
        var updated = jdbcTemplate.update("""
                update iam_mfa_challenge
                set challenge_status = 'VERIFIED', verified_at = ?
                where challenge_id = ?
                  and tenant_id = ?
                  and username = ?
                  and user_type = ?
                  and verification_code = ?
                  and challenge_status = 'CREATED'
                  and expire_at > ?
                """,
                LocalDateTime.now(),
                loginDTO.mfaChallengeId(),
                loginDTO.tenantCode(),
                loginDTO.username(),
                loginDTO.userType(),
                loginDTO.mfaCode(),
                LocalDateTime.now());
        if (updated <= 0) {
            throw new AccountLoginException("MFA 验证码无效或已过期", "MFA_FAILED", null);
        }
    }

    private String maskUsername(String username) {
        if (!StringUtils.hasText(username) || username.length() <= 2) {
            return "***";
        }
        return username.charAt(0) + "***" + username.charAt(username.length() - 1);
    }

    private void validateInternalPassword(EmployeeUserEntity user, String rawPassword) {
        assertAccountNotLocked(user.getLockedUntil());
        var verification = passwordSecurityService.verify(rawPassword, user.getPassword());
        if (!verification.matched()) {
            var lockedUntil = identityRepository.recordLoginFailure(user, maxFailedLoginAttempts, accountLockMinutes);
            throw badCredentials(lockedUntil);
        }
        var upgradedPasswordHash = verification.needsUpgrade() ? passwordSecurityService.encode(rawPassword) : null;
        identityRepository.recordLoginSuccess(user, upgradedPasswordHash);
    }

    private void validatePartnerPassword(PartnerUserAccountEntity user, String rawPassword) {
        assertAccountNotLocked(user.getLockedUntil());
        var verification = passwordSecurityService.verify(rawPassword, user.getPassword());
        if (!verification.matched()) {
            var lockedUntil = partnerRepository.recordPartnerLoginFailure(user, maxFailedLoginAttempts, accountLockMinutes);
            throw badCredentials(lockedUntil);
        }
        var upgradedPasswordHash = verification.needsUpgrade() ? passwordSecurityService.encode(rawPassword) : null;
        partnerRepository.recordPartnerLoginSuccess(user, upgradedPasswordHash);
    }

    private void assertAccountNotLocked(LocalDateTime lockedUntil) {
        if (lockedUntil != null && lockedUntil.isAfter(LocalDateTime.now())) {
            throw new AccountLoginException("账号已锁定，请于 %s 后再试".formatted(lockedUntil.format(LOCK_TIME_FORMATTER)), "ACCOUNT_LOCKED", lockedUntil);
        }
    }

    private AccountLoginException badCredentials(LocalDateTime lockedUntil) {
        if (lockedUntil != null && lockedUntil.isAfter(LocalDateTime.now())) {
            return new AccountLoginException("登录失败次数过多，账号已锁定至 %s".formatted(lockedUntil.format(LOCK_TIME_FORMATTER)), "ACCOUNT_LOCKED", lockedUntil);
        }
        return new AccountLoginException("登录密码不正确", "BAD_CREDENTIALS", null);
    }

    private String resolveFailureReason(RuntimeException exception) {
        return exception instanceof AccountLoginException loginException ? loginException.reasonCode() : "LOGIN_ERROR";
    }

    private LocalDateTime resolveLockedUntil(RuntimeException exception) {
        return exception instanceof AccountLoginException loginException ? loginException.lockedUntil() : null;
    }

    public void logout(String token) {
        if (token != null && !token.isBlank()) {
            sessionStore.remove(token);
            refreshTokenStore.revokeByAccessToken(token);
        }
    }

    public MeProfileVO currentProfile() {
        var context = TenantContextHolder.getOrDefault();
        if (!context.authenticated()) {
            throw new UnauthorizedException("当前会话已失效，请重新登录");
        }
        if ("PARTNER".equalsIgnoreCase(context.userType())) {
            var partnerUser = partnerRepository.findByUserId(context.userId())
                    .orElseThrow(() -> new UnauthorizedException("未找到当前登录伙伴用户"));
            var org = partnerRepository.findOrganization(partnerUser.getPartnerOrgId()).orElse(null);
            return new MeProfileVO(
                    partnerUser.getPartnerUserId(),
                    partnerUser.getUsername(),
                    partnerUser.getDisplayName(),
                    partnerUser.getTenantId(),
                    org == null ? partnerUser.getTenantId() : org.getName(),
                    partnerUser.getPartnerOrgId(),
                    org == null ? partnerUser.getPartnerOrgId() : org.getName(),
                    "PARTNER",
                    "伙伴用户",
                    CodeListHelper.split(partnerUser.getRoleCodes()));
        }
        var user = identityRepository.findByUserId(context.userId())
                .orElseThrow(() -> new UnauthorizedException("未找到当前登录用户"));
        return new MeProfileVO(
                user.userId(),
                user.username(),
                user.displayName(),
                user.tenantId(),
                user.tenantName(),
                user.orgId(),
                user.orgName(),
                user.userType(),
                user.title(),
                user.roleCodes());
    }

    public RefreshTokenVO refreshToken(RefreshTokenRequestDTO requestDTO) {
        if (requestDTO == null || requestDTO.refreshToken() == null || requestDTO.refreshToken().isBlank()) {
            throw new UnauthorizedException("刷新令牌不能为空");
        }
        var session = refreshTokenStore.findByRefreshToken(requestDTO.refreshToken())
                .orElseThrow(() -> new UnauthorizedException("刷新令牌已失效，请重新登录"));
        refreshTokenStore.revoke(requestDTO.refreshToken());
        sessionStore.remove(session.accessToken());

        if ("PARTNER".equalsIgnoreCase(session.userType())) {
            var partnerUser = partnerRepository.findByUserId(session.userId())
                    .orElseThrow(() -> new UnauthorizedException("当前伙伴账号不存在或已失效"));
            return toRefreshVO(issuePartnerSession(
                    partnerUser.getPartnerUserId(),
                    partnerUser.getUsername(),
                    partnerUser.getDisplayName(),
                    partnerUser.getTenantId(),
                    partnerUser.getPartnerOrgId(),
                    CodeListHelper.split(partnerUser.getRoleCodes()),
                    session.idpCode(),
                    DEFAULT_REDIRECT_PATH));
        }

        var user = identityRepository.findByUserId(session.userId())
                .orElseThrow(() -> new UnauthorizedException("当前账号不存在或已失效"));
        return toRefreshVO(issueInternalSession(user, session.idpCode(), DEFAULT_REDIRECT_PATH));
    }

    public IdentitySourceAuthorizeVO authorizeIdentitySource(IdentitySourceAuthorizeDTO command) {
        var identitySource = resolveIdentitySource(command.tenantCode(), command.idpCode());
        if (identitySource == null || !Boolean.TRUE.equals(identitySource.enabledFlag())) {
            throw new BusinessException("未找到可用的身份源配置");
        }
        if (!"REDIRECT".equalsIgnoreCase(identitySource.loginMode())) {
            throw new BusinessException("当前身份源不需要跳转授权，请直接输入账号密码");
        }
        var tenantId = tenantManagementService.resolveTenantId(command.tenantCode());
        if (tenantId == null) {
            throw new BusinessException("未找到目标租户");
        }

        var ticket = new LoginTicketEntity();
        ticket.setTicketNo("ticket-" + UUID.randomUUID().toString().substring(0, 8));
        ticket.setTenantId(tenantId);
        ticket.setTenantCode(tenantManagementService.resolveTenantCode(tenantId));
        ticket.setIdpCode(identitySource.idpCode());
        ticket.setIdpType(identitySource.idpType());
        ticket.setUserType(command.userType());
        ticket.setRedirectUri(command.redirectUri());
        ticket.setStatus("CREATED");
        ticket.setExpireAt(LocalDateTime.now().plusMinutes(10));
        ticket.setCreatedAt(LocalDateTime.now());
        identityRepository.saveLoginTicket(ticket);
        auditTrailService.recordOperation(
                "IDENTITY_SOURCE",
                ticket.getTicketNo(),
                "发起身份源授权",
                TenantContextHolder.getOrDefault().displayName(),
                "SUCCESS",
                "身份源 %s 已创建登录票据".formatted(identitySource.displayName()));

        var mockUserCode = resolveMockExternalUserCode(command.userType());
        var mockDisplayName = resolveMockDisplayName(identitySource.displayName(), command.userType());
        var authorizationUrl = oauthIdentityProviderClient.supports(identitySource)
                ? oauthIdentityProviderClient.buildAuthorizationUrl(identitySource, ticket)
                : null;
        return new IdentitySourceAuthorizeVO(
                ticket.getTicketNo(),
                ticket.getTenantId(),
                identitySource.idpCode(),
                identitySource.idpType(),
                identitySource.loginMode(),
                identitySource.displayName(),
                "/login/callback",
                mockUserCode,
                mockDisplayName,
                authorizationUrl,
                ticket.getExpireAt());
    }

    public LoginVO completeIdentitySourceMockCallback(IdentitySourceMockCallbackDTO command) {
        var ticket = identityRepository.findLoginTicket(command.ticketNo())
                .orElseThrow(() -> new BusinessException("登录票据不存在"));
        validateTicket(ticket);
        return completeIdentitySourceTicket(
                ticket,
                normalizeExternalUserCode(command.externalUserCode(), ticket),
                command.displayName(),
                "身份源模拟回调登录",
                true);
    }

    public LoginVO completeIdentitySourceCallback(IdentitySourceCallbackDTO command) {
        if (command.error() != null && !command.error().isBlank()) {
            throw new BusinessException("身份源授权失败：" + command.error() + " " + (command.errorDescription() == null ? "" : command.errorDescription()));
        }
        var ticket = identityRepository.findLoginTicket(command.state())
                .orElseThrow(() -> new BusinessException("登录票据不存在"));
        validateTicket(ticket);
        var identitySource = resolveIdentitySource(ticket.getTenantId(), ticket.getIdpCode());
        if (identitySource == null || !Boolean.TRUE.equals(identitySource.enabledFlag())) {
            throw new BusinessException("未找到可用的身份源配置");
        }
        if (!oauthIdentityProviderClient.supports(identitySource)) {
            throw new BusinessException("当前真实回调仅支持 OIDC / OAuth2 身份源");
        }
        var profile = oauthIdentityProviderClient.exchangeCodeForProfile(identitySource, ticket, command.code());
        return completeIdentitySourceTicket(
                ticket,
                profile.externalUserCode(),
                profile.displayName(),
                "身份源真实回调登录",
                false);
    }

    public Object listIdentitySources(String tenantId) {
        return tenantManagementService.listIdentitySourcesByTenant(tenantId);
    }

    public Object currentMenus() {
        var context = TenantContextHolder.getOrDefault();
        if (!context.authenticated()) {
            throw new UnauthorizedException("当前会话已失效，请重新登录");
        }
        return tenantRepository.listRolesByCodes(context.roleCodes()).stream()
                .flatMap(role -> CodeListHelper.split(role.getPermissionCodes()).stream())
                .distinct()
                .map(permissionCode -> tenantRepository.listPermissionPoints().stream()
                        .filter(item -> permissionCode.equals(item.getPermissionCode()))
                        .findFirst()
                        .orElse(null))
                .filter(item -> item != null && "MENU".equals(item.getPermissionType()) && item.getRoutePath() != null)
                .sorted(Comparator.comparing(item -> item.getSortOrder() == null ? 0 : item.getSortOrder()))
                .map(item -> new MenuItemVO(item.getPermissionCode(), item.getPermissionName(), item.getRoutePath(), item.getParentCode(), item.getSortOrder()))
                .toList();
    }

    public Object currentPermissions() {
        var context = TenantContextHolder.getOrDefault();
        if (!context.authenticated()) {
            throw new UnauthorizedException("当前会话已失效，请重新登录");
        }
        return tenantRepository.listRolesByCodes(context.roleCodes()).stream()
                .flatMap(role -> CodeListHelper.split(role.getPermissionCodes()).stream())
                .distinct()
                .map(permissionCode -> tenantRepository.listPermissionPoints().stream()
                        .filter(item -> permissionCode.equals(item.getPermissionCode()))
                        .findFirst()
                        .orElse(null))
                .filter(item -> item != null)
                .map(item -> new PermissionPointVO(item.getPermissionCode(), item.getPermissionName(), item.getPermissionType()))
                .toList();
    }

    private LoginVO issueSessionFromExternalPasswordLogin(LoginDTO loginDTO, IdentitySourceVO identitySource, ExternalIdentityProfile profile) {
        var resolvedTenantId = tenantManagementService.resolveTenantId(loginDTO.tenantCode());
        var tenantId = resolvedTenantId == null || resolvedTenantId.isBlank() ? loginDTO.tenantCode() : resolvedTenantId;
        var profileUserCode = profile.externalUserCode();
        var externalUserCode = profileUserCode == null || profileUserCode.isBlank() ? loginDTO.username() : profileUserCode;
        if ("PARTNER".equalsIgnoreCase(loginDTO.userType())) {
            var partnerUser = partnerRepository.findByLogin(tenantId, externalUserCode)
                    .or(() -> partnerRepository.findByLogin(tenantId, loginDTO.username()))
                    .orElseGet(() -> partnerRepository.createJitPartnerUser(
                            tenantId,
                            externalUserCode,
                            StringUtils.hasText(profile.displayName()) ? profile.displayName() : loginDTO.username()));
            return issuePartnerSession(
                    partnerUser.getPartnerUserId(),
                    partnerUser.getUsername(),
                    partnerUser.getDisplayName(),
                    partnerUser.getTenantId(),
                    partnerUser.getPartnerOrgId(),
                    CodeListHelper.split(partnerUser.getRoleCodes()),
                    identitySource.idpCode(),
                    DEFAULT_REDIRECT_PATH);
        }
        var user = identityRepository.findByLogin(tenantId, externalUserCode, loginDTO.userType())
                .or(() -> identityRepository.findByLogin(tenantId, loginDTO.username(), loginDTO.userType()))
                .orElseGet(() -> createJitInternalUser(
                        tenantId,
                        loginDTO.userType(),
                        externalUserCode,
                        StringUtils.hasText(profile.displayName()) ? profile.displayName() : loginDTO.username()));
        return issueInternalSession(user, identitySource.idpCode(), DEFAULT_REDIRECT_PATH);
    }

    private LoginVO completeIdentitySourceTicket(
            LoginTicketEntity ticket,
            String externalUserCode,
            String displayName,
            String auditActionName,
            boolean allowTenantFallback) {
        if (externalUserCode == null || externalUserCode.isBlank()) {
            throw new BusinessException("身份源未返回可识别的外部账号");
        }
        ticket.setExternalUserCode(externalUserCode);
        ticket.setDisplayName(displayName);
        ticket.setUsedAt(LocalDateTime.now());
        ticket.setStatus("USED");
        identityRepository.saveLoginTicket(ticket);

        if ("PARTNER".equalsIgnoreCase(ticket.getUserType())) {
            var partnerUserOptional = partnerRepository.findByLogin(ticket.getTenantId(), ticket.getExternalUserCode());
            if (allowTenantFallback) {
                partnerUserOptional = partnerUserOptional.or(() -> partnerRepository.findFirstByTenant(ticket.getTenantId()));
            }
            var partnerUser = partnerUserOptional
                    .orElseGet(() -> partnerRepository.createJitPartnerUser(
                            ticket.getTenantId(),
                            ticket.getExternalUserCode(),
                            displayName));
            var session = issuePartnerSession(
                    partnerUser.getPartnerUserId(),
                    partnerUser.getUsername(),
                    partnerUser.getDisplayName(),
                    partnerUser.getTenantId(),
                    partnerUser.getPartnerOrgId(),
                    CodeListHelper.split(partnerUser.getRoleCodes()),
                    ticket.getIdpCode(),
                    normalizeRedirectPath(ticket.getRedirectUri()));
            recordIdentitySourceAudit(session.displayName(), session.userId(), session.idpCode(), auditActionName);
            return session;
        }

        var userOptional = identityRepository.findByLogin(ticket.getTenantId(), ticket.getExternalUserCode(), ticket.getUserType());
        if (allowTenantFallback) {
            userOptional = userOptional.or(() -> identityRepository.findFirstByTenantAndType(ticket.getTenantId(), ticket.getUserType()));
        }
        var user = userOptional.orElseGet(() -> createJitInternalUser(
                ticket.getTenantId(),
                ticket.getUserType(),
                ticket.getExternalUserCode(),
                displayName));
        var session = issueInternalSession(user, ticket.getIdpCode(), normalizeRedirectPath(ticket.getRedirectUri()));
        recordIdentitySourceAudit(session.displayName(), session.userId(), session.idpCode(), auditActionName);
        return session;
    }

    private EnterpriseUser createJitInternalUser(
            String tenantId,
            String userType,
            String username,
            String displayName) {
        var template = identityRepository.findFirstByTenantAndType(tenantId, userType)
                .orElseThrow(() -> new BusinessException("身份源已认证，但当前租户没有可承接 JIT 的企业账号模板"));
        tenantRepository.saveEmployee(new EmployeeUserSaveDTO(
                "u-" + UUID.randomUUID().toString().substring(0, 8),
                tenantId,
                template.tenantName(),
                template.orgId(),
                template.orgName(),
                username,
                UUID.randomUUID().toString(),
                StringUtils.hasText(displayName) ? displayName : username,
                StringUtils.hasText(template.title()) ? template.title() : "身份源用户",
                template.roleCodes()));
        return identityRepository.findByLogin(tenantId, username, userType)
                .orElseThrow(() -> new BusinessException("身份源 JIT 企业账号创建失败"));
    }

    private IdentitySourceVO resolveIdentitySource(String tenantCodeOrId, String idpCode) {
        if (idpCode == null || idpCode.isBlank()) {
            return null;
        }
        return (IdentitySourceVO) tenantManagementService.getIdentitySource(tenantCodeOrId, idpCode);
    }

    private LoginVO issueInternalSession(EnterpriseUser user, String idpCode, String redirectPath) {
        return issueSessionBundle(
                user.userId(),
                user.username(),
                user.displayName(),
                user.tenantId(),
                user.orgId(),
                user.userType(),
                user.roleCodes(),
                idpCode,
                redirectPath);
    }

    private LoginVO issuePartnerSession(
            String userId,
            String username,
            String displayName,
            String tenantId,
            String orgId,
            java.util.List<String> roleCodes,
            String idpCode,
            String redirectPath) {
        return issueSessionBundle(userId, username, displayName, tenantId, orgId, "PARTNER", roleCodes, idpCode, redirectPath);
    }

    private LoginVO issueSessionBundle(
            String userId,
            String username,
            String displayName,
            String tenantId,
            String orgId,
            String userType,
            java.util.List<String> roleCodes,
            String idpCode,
            String redirectPath) {
        var accessToken = "esa-" + UUID.randomUUID();
        var refreshToken = "esr-" + UUID.randomUUID();
        sessionStore.create(new EnterpriseSession(
                accessToken,
                userId,
                username,
                displayName,
                tenantId,
                orgId,
                userType,
                roleCodes,
                LocalDateTime.now().plusHours(8)));
        refreshTokenStore.create(new RefreshTokenSession(
                refreshToken,
                accessToken,
                userId,
                tenantId,
                orgId,
                userType,
                roleCodes,
                idpCode,
                LocalDateTime.now().plusDays(7)));
        return new LoginVO(accessToken, refreshToken, userId, displayName, tenantId, orgId, userType, roleCodes, idpCode, normalizeRedirectPath(redirectPath));
    }

    private RefreshTokenVO toRefreshVO(LoginVO loginVO) {
        return new RefreshTokenVO(
                loginVO.accessToken(),
                loginVO.refreshToken(),
                loginVO.userId(),
                loginVO.displayName(),
                loginVO.tenantId(),
                loginVO.orgId(),
                loginVO.userType(),
                loginVO.roleCodes(),
                loginVO.idpCode(),
                loginVO.redirectPath());
    }

    private void validateTicket(LoginTicketEntity ticket) {
        if (ticket.getUsedAt() != null || "USED".equalsIgnoreCase(ticket.getStatus())) {
            throw new BusinessException("登录票据已被使用，请重新发起身份源登录");
        }
        if (ticket.getExpireAt() != null && ticket.getExpireAt().isBefore(LocalDateTime.now())) {
            ticket.setStatus("EXPIRED");
            identityRepository.saveLoginTicket(ticket);
            throw new BusinessException("登录票据已过期，请重新发起身份源登录");
        }
    }

    private String normalizeExternalUserCode(String externalUserCode, LoginTicketEntity ticket) {
        if (externalUserCode != null && !externalUserCode.isBlank()) {
            return externalUserCode;
        }
        return resolveMockExternalUserCode(ticket.getUserType());
    }

    private String resolveMockExternalUserCode(String userType) {
        return "PARTNER".equalsIgnoreCase(userType) ? "partner.admin" : "admin";
    }

    private String resolveMockDisplayName(String identitySourceName, String userType) {
        var suffix = "PARTNER".equalsIgnoreCase(userType) ? "伙伴用户" : "企业用户";
        return identitySourceName + " " + suffix;
    }

    private String normalizeRedirectPath(String redirectPath) {
        if (redirectPath == null || redirectPath.isBlank()) {
            return DEFAULT_REDIRECT_PATH;
        }
        return redirectPath.startsWith("/") ? redirectPath : DEFAULT_REDIRECT_PATH;
    }

    private void recordIdentitySourceAudit(String operatorName, String businessId, String idpCode, String actionName) {
        if (idpCode == null || idpCode.isBlank()) {
            return;
        }
        auditTrailService.recordOperation(
                "IDENTITY_SOURCE",
                businessId,
                actionName,
                operatorName,
                "SUCCESS",
                "当前会话使用身份源 " + idpCode);
    }
}
