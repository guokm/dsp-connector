package org.tds.enterprise.domain.identity.application;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.tds.enterprise.domain.audit.application.AuditTrailService;
import org.tds.enterprise.domain.identity.contract.dto.IdentitySourceAuthorizeDTO;
import org.tds.enterprise.domain.identity.contract.dto.IdentitySourceMockCallbackDTO;
import org.tds.enterprise.domain.identity.contract.dto.LoginDTO;
import org.tds.enterprise.domain.identity.contract.dto.RefreshTokenRequestDTO;
import org.tds.enterprise.domain.identity.contract.vo.IdentitySourceAuthorizeVO;
import org.tds.enterprise.domain.identity.contract.vo.LoginVO;
import org.tds.enterprise.domain.identity.contract.vo.MenuItemVO;
import org.tds.enterprise.domain.identity.contract.vo.MeProfileVO;
import org.tds.enterprise.domain.identity.contract.vo.PermissionPointVO;
import org.tds.enterprise.domain.identity.contract.vo.RefreshTokenVO;
import org.tds.enterprise.domain.identity.infrastructure.persistence.entity.LoginTicketEntity;
import org.tds.enterprise.domain.identity.model.EnterpriseUser;
import org.tds.enterprise.domain.identity.infrastructure.persistence.repository.IdentityRepository;
import org.tds.enterprise.domain.partner.infrastructure.persistence.repository.PartnerRepository;
import org.tds.enterprise.domain.tenant.application.TenantManagementService;
import org.tds.enterprise.domain.tenant.infrastructure.persistence.repository.TenantRepository;
import org.tds.enterprise.foundation.exception.BusinessException;
import org.tds.enterprise.foundation.exception.UnauthorizedException;
import org.tds.enterprise.foundation.security.EnterpriseRefreshTokenStore;
import org.tds.enterprise.foundation.security.EnterpriseSession;
import org.tds.enterprise.foundation.security.EnterpriseSessionStore;
import org.tds.enterprise.foundation.security.RefreshTokenSession;
import org.tds.enterprise.foundation.support.CodeListHelper;
import org.tds.enterprise.foundation.tenant.TenantContextHolder;

/**
 * 身份应用服务。
 */
@Service
public class IdentityApplicationService {
    private static final String DEFAULT_REDIRECT_PATH = "/home";

    private final IdentityRepository identityRepository;
    private final TenantRepository tenantRepository;
    private final PartnerRepository partnerRepository;
    private final TenantManagementService tenantManagementService;
    private final AuditTrailService auditTrailService;
    private final EnterpriseSessionStore sessionStore;
    private final EnterpriseRefreshTokenStore refreshTokenStore;

    public IdentityApplicationService(
            IdentityRepository identityRepository,
            TenantRepository tenantRepository,
            PartnerRepository partnerRepository,
            TenantManagementService tenantManagementService,
            AuditTrailService auditTrailService,
            EnterpriseSessionStore sessionStore,
            EnterpriseRefreshTokenStore refreshTokenStore) {
        this.identityRepository = identityRepository;
        this.tenantRepository = tenantRepository;
        this.partnerRepository = partnerRepository;
        this.tenantManagementService = tenantManagementService;
        this.auditTrailService = auditTrailService;
        this.sessionStore = sessionStore;
        this.refreshTokenStore = refreshTokenStore;
    }

    public LoginVO login(LoginDTO loginDTO) {
        try {
            var identitySource = resolveIdentitySource(loginDTO.tenantCode(), loginDTO.idpCode());
            if (identitySource != null && "REDIRECT".equalsIgnoreCase(identitySource.loginMode())) {
                throw new BusinessException("当前身份源采用跳转登录，请使用身份源登录入口");
            }

            if ("PARTNER".equalsIgnoreCase(loginDTO.userType())) {
                var partnerUser = partnerRepository.findByLogin(loginDTO.tenantCode(), loginDTO.username())
                        .orElseThrow(() -> new BusinessException("账号、租户或用户类型不正确"));
                if (!partnerUser.getPassword().equals(loginDTO.password())) {
                    throw new BusinessException("登录密码不正确");
                }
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

            var user = identityRepository.findByLogin(loginDTO.tenantCode(), loginDTO.username(), loginDTO.userType())
                    .orElseThrow(() -> new BusinessException("账号、租户或用户类型不正确"));
            if (!user.password().equals(loginDTO.password())) {
                throw new BusinessException("登录密码不正确");
            }
            auditTrailService.recordLogin(loginDTO.tenantCode(), loginDTO.username(), loginDTO.userType(), true, null);
            var session = issueInternalSession(user, identitySource == null ? null : identitySource.idpCode(), DEFAULT_REDIRECT_PATH);
            recordIdentitySourceAudit(session.displayName(), session.userId(), session.idpCode(), "企业账号登录");
            return session;
        } catch (RuntimeException exception) {
            auditTrailService.recordLogin(loginDTO.tenantCode(), loginDTO.username(), loginDTO.userType(), false, exception.getMessage());
            throw exception;
        }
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
                ticket.getExpireAt());
    }

    public LoginVO completeIdentitySourceMockCallback(IdentitySourceMockCallbackDTO command) {
        var ticket = identityRepository.findLoginTicket(command.ticketNo())
                .orElseThrow(() -> new BusinessException("登录票据不存在"));
        validateTicket(ticket);
        ticket.setExternalUserCode(normalizeExternalUserCode(command.externalUserCode(), ticket));
        ticket.setDisplayName(command.displayName());
        ticket.setUsedAt(LocalDateTime.now());
        ticket.setStatus("USED");
        identityRepository.saveLoginTicket(ticket);

        if ("PARTNER".equalsIgnoreCase(ticket.getUserType())) {
            var partnerUser = partnerRepository.findByLogin(ticket.getTenantId(), ticket.getExternalUserCode())
                    .or(() -> partnerRepository.findFirstByTenant(ticket.getTenantId()))
                    .orElseThrow(() -> new BusinessException("当前租户下未找到可登录的伙伴账号"));
            var session = issuePartnerSession(
                    partnerUser.getPartnerUserId(),
                    partnerUser.getUsername(),
                    partnerUser.getDisplayName(),
                    partnerUser.getTenantId(),
                    partnerUser.getPartnerOrgId(),
                    CodeListHelper.split(partnerUser.getRoleCodes()),
                    ticket.getIdpCode(),
                    normalizeRedirectPath(ticket.getRedirectUri()));
            recordIdentitySourceAudit(session.displayName(), session.userId(), session.idpCode(), "身份源回调登录");
            return session;
        }

        var user = identityRepository.findByLogin(ticket.getTenantId(), ticket.getExternalUserCode(), ticket.getUserType())
                .or(() -> identityRepository.findFirstByTenantAndType(ticket.getTenantId(), ticket.getUserType()))
                .orElseThrow(() -> new BusinessException("当前租户下未找到可登录的企业账号"));
        var session = issueInternalSession(user, ticket.getIdpCode(), normalizeRedirectPath(ticket.getRedirectUri()));
        recordIdentitySourceAudit(session.displayName(), session.userId(), session.idpCode(), "身份源回调登录");
        return session;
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

    private org.tds.enterprise.domain.tenant.contract.vo.IdentitySourceVO resolveIdentitySource(String tenantCodeOrId, String idpCode) {
        if (idpCode == null || idpCode.isBlank()) {
            return null;
        }
        return (org.tds.enterprise.domain.tenant.contract.vo.IdentitySourceVO) tenantManagementService.getIdentitySource(tenantCodeOrId, idpCode);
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
