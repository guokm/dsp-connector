package org.tds.enterprise.domain.identity.application;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.tds.enterprise.domain.audit.application.AuditTrailService;
import org.tds.enterprise.domain.identity.contract.dto.LoginDTO;
import org.tds.enterprise.domain.identity.contract.vo.LoginVO;
import org.tds.enterprise.domain.identity.contract.vo.MenuItemVO;
import org.tds.enterprise.domain.identity.contract.vo.MeProfileVO;
import org.tds.enterprise.domain.identity.contract.vo.PermissionPointVO;
import org.tds.enterprise.domain.identity.contract.vo.RefreshTokenVO;
import org.tds.enterprise.domain.identity.infrastructure.persistence.repository.IdentityRepository;
import org.tds.enterprise.domain.partner.infrastructure.persistence.repository.PartnerRepository;
import org.tds.enterprise.domain.tenant.application.TenantManagementService;
import org.tds.enterprise.domain.tenant.infrastructure.persistence.repository.TenantRepository;
import org.tds.enterprise.foundation.exception.BusinessException;
import org.tds.enterprise.foundation.exception.UnauthorizedException;
import org.tds.enterprise.foundation.security.EnterpriseSession;
import org.tds.enterprise.foundation.security.EnterpriseSessionStore;
import org.tds.enterprise.foundation.support.CodeListHelper;
import org.tds.enterprise.foundation.tenant.TenantContextHolder;

/**
 * 身份应用服务。
 */
@Service
public class IdentityApplicationService {
    private final IdentityRepository identityRepository;
    private final TenantRepository tenantRepository;
    private final PartnerRepository partnerRepository;
    private final TenantManagementService tenantManagementService;
    private final AuditTrailService auditTrailService;
    private final EnterpriseSessionStore sessionStore;

    public IdentityApplicationService(
            IdentityRepository identityRepository,
            TenantRepository tenantRepository,
            PartnerRepository partnerRepository,
            TenantManagementService tenantManagementService,
            AuditTrailService auditTrailService,
            EnterpriseSessionStore sessionStore) {
        this.identityRepository = identityRepository;
        this.tenantRepository = tenantRepository;
        this.partnerRepository = partnerRepository;
        this.tenantManagementService = tenantManagementService;
        this.auditTrailService = auditTrailService;
        this.sessionStore = sessionStore;
    }

    public LoginVO login(LoginDTO loginDTO) {
        try {
            if ("PARTNER".equalsIgnoreCase(loginDTO.userType())) {
                var partnerUser = partnerRepository.findByLogin(loginDTO.tenantCode(), loginDTO.username())
                        .orElseThrow(() -> new BusinessException("账号、租户或用户类型不正确"));
                if (!partnerUser.getPassword().equals(loginDTO.password())) {
                    throw new BusinessException("登录密码不正确");
                }
                var token = "esa-" + UUID.randomUUID();
                sessionStore.create(new EnterpriseSession(
                        token,
                        partnerUser.getPartnerUserId(),
                        partnerUser.getUsername(),
                        partnerUser.getDisplayName(),
                        partnerUser.getTenantId(),
                        partnerUser.getPartnerOrgId(),
                        "PARTNER",
                        CodeListHelper.split(partnerUser.getRoleCodes()),
                        LocalDateTime.now().plusHours(8)));
                auditTrailService.recordLogin(loginDTO.tenantCode(), loginDTO.username(), loginDTO.userType(), true, null);
                return new LoginVO(
                        token,
                        partnerUser.getPartnerUserId(),
                        partnerUser.getDisplayName(),
                        partnerUser.getTenantId(),
                        partnerUser.getPartnerOrgId(),
                        "PARTNER",
                        CodeListHelper.split(partnerUser.getRoleCodes()),
                        "/home");
            }

            var user = identityRepository.findByLogin(loginDTO.tenantCode(), loginDTO.username(), loginDTO.userType())
                    .orElseThrow(() -> new BusinessException("账号、租户或用户类型不正确"));
            if (!user.password().equals(loginDTO.password())) {
                throw new BusinessException("登录密码不正确");
            }

            var token = "esa-" + UUID.randomUUID();
            sessionStore.create(new EnterpriseSession(
                    token,
                    user.userId(),
                    user.username(),
                    user.displayName(),
                    user.tenantId(),
                    user.orgId(),
                    user.userType(),
                    user.roleCodes(),
                    LocalDateTime.now().plusHours(8)));
            auditTrailService.recordLogin(loginDTO.tenantCode(), loginDTO.username(), loginDTO.userType(), true, null);
            return new LoginVO(
                    token,
                    user.userId(),
                    user.displayName(),
                    user.tenantId(),
                    user.orgId(),
                    user.userType(),
                    user.roleCodes(),
                    "/home");
        } catch (RuntimeException exception) {
            auditTrailService.recordLogin(loginDTO.tenantCode(), loginDTO.username(), loginDTO.userType(), false, exception.getMessage());
            throw exception;
        }
    }

    public void logout(String token) {
        if (token != null && !token.isBlank()) {
            sessionStore.remove(token);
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

    public RefreshTokenVO refreshToken(String token) {
        if (token == null || token.isBlank()) {
            throw new UnauthorizedException("刷新令牌不能为空");
        }
        var session = sessionStore.findByToken(token)
                .orElseThrow(() -> new UnauthorizedException("当前会话已失效，请重新登录"));
        sessionStore.remove(token);
        var newToken = "esa-" + UUID.randomUUID();
        sessionStore.create(new EnterpriseSession(
                newToken,
                session.userId(),
                session.username(),
                session.displayName(),
                session.tenantId(),
                session.orgId(),
                session.userType(),
                session.roleCodes(),
                LocalDateTime.now().plusHours(8)));
        return new RefreshTokenVO(newToken, session.userId(), session.displayName(), session.tenantId(), session.orgId(), session.userType(), session.roleCodes());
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
}
