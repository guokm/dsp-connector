package org.tds.enterprise.domain.tenant.infrastructure.persistence.repository;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;
import org.tds.enterprise.domain.identity.infrastructure.persistence.entity.EmployeeUserEntity;
import org.tds.enterprise.domain.identity.infrastructure.persistence.mapper.EmployeeUserMapper;
import org.tds.enterprise.domain.tenant.contract.dto.DepartmentSaveDTO;
import org.tds.enterprise.domain.tenant.contract.dto.EmployeeUserSaveDTO;
import org.tds.enterprise.domain.tenant.contract.dto.IdentitySourceSaveDTO;
import org.tds.enterprise.domain.tenant.contract.dto.RoleSaveDTO;
import org.tds.enterprise.domain.tenant.contract.dto.TenantApplicationSaveDTO;
import org.tds.enterprise.domain.tenant.contract.dto.TenantSaveDTO;
import org.tds.enterprise.domain.tenant.contract.vo.DepartmentVO;
import org.tds.enterprise.domain.tenant.contract.vo.EmployeeUserVO;
import org.tds.enterprise.domain.tenant.contract.vo.IdentitySourceVO;
import org.tds.enterprise.domain.tenant.contract.vo.RoleVO;
import org.tds.enterprise.domain.tenant.contract.vo.TenantApplicationVO;
import org.tds.enterprise.domain.tenant.contract.vo.TenantVO;
import org.tds.enterprise.domain.tenant.infrastructure.persistence.entity.PermissionPointEntity;
import org.tds.enterprise.domain.tenant.infrastructure.persistence.entity.RoleInfoEntity;
import org.tds.enterprise.domain.tenant.infrastructure.persistence.entity.TenantApplicationBindingEntity;
import org.tds.enterprise.domain.tenant.infrastructure.persistence.entity.TenantDepartmentEntity;
import org.tds.enterprise.domain.tenant.infrastructure.persistence.entity.TenantIdpConfigEntity;
import org.tds.enterprise.domain.tenant.infrastructure.persistence.entity.TenantInfoEntity;
import org.tds.enterprise.domain.tenant.infrastructure.persistence.entity.UserRoleRelEntity;
import org.tds.enterprise.domain.tenant.infrastructure.persistence.mapper.PermissionPointMapper;
import org.tds.enterprise.domain.tenant.infrastructure.persistence.mapper.RoleInfoMapper;
import org.tds.enterprise.domain.tenant.infrastructure.persistence.mapper.TenantApplicationBindingMapper;
import org.tds.enterprise.domain.tenant.infrastructure.persistence.mapper.TenantDepartmentMapper;
import org.tds.enterprise.domain.tenant.infrastructure.persistence.mapper.TenantIdpConfigMapper;
import org.tds.enterprise.domain.tenant.infrastructure.persistence.mapper.TenantInfoMapper;
import org.tds.enterprise.domain.tenant.infrastructure.persistence.mapper.UserRoleRelMapper;
import org.tds.enterprise.foundation.api.PageResult;
import org.tds.enterprise.foundation.contract.dto.PageQueryDTO;
import org.tds.enterprise.foundation.security.PasswordSecurityService;
import org.tds.enterprise.foundation.support.CodeListHelper;

/**
 * 租户与组织仓储。
 */
@Repository
public class TenantRepository {
    private final TenantInfoMapper tenantInfoMapper;
    private final TenantDepartmentMapper tenantDepartmentMapper;
    private final EmployeeUserMapper employeeUserMapper;
    private final RoleInfoMapper roleInfoMapper;
    private final PermissionPointMapper permissionPointMapper;
    private final UserRoleRelMapper userRoleRelMapper;
    private final TenantIdpConfigMapper tenantIdpConfigMapper;
    private final TenantApplicationBindingMapper tenantApplicationBindingMapper;
    private final PasswordSecurityService passwordSecurityService;

    public TenantRepository(
            TenantInfoMapper tenantInfoMapper,
            TenantDepartmentMapper tenantDepartmentMapper,
            EmployeeUserMapper employeeUserMapper,
            RoleInfoMapper roleInfoMapper,
            PermissionPointMapper permissionPointMapper,
            UserRoleRelMapper userRoleRelMapper,
            TenantIdpConfigMapper tenantIdpConfigMapper,
            TenantApplicationBindingMapper tenantApplicationBindingMapper,
            PasswordSecurityService passwordSecurityService) {
        this.tenantInfoMapper = tenantInfoMapper;
        this.tenantDepartmentMapper = tenantDepartmentMapper;
        this.employeeUserMapper = employeeUserMapper;
        this.roleInfoMapper = roleInfoMapper;
        this.permissionPointMapper = permissionPointMapper;
        this.userRoleRelMapper = userRoleRelMapper;
        this.tenantIdpConfigMapper = tenantIdpConfigMapper;
        this.tenantApplicationBindingMapper = tenantApplicationBindingMapper;
        this.passwordSecurityService = passwordSecurityService;
    }

    public PageResult<TenantVO> pageTenants(PageQueryDTO queryDTO) {
        var result = tenantInfoMapper.selectPage(buildPage(queryDTO), Wrappers.<TenantInfoEntity>lambdaQuery()
                .like(hasKeyword(queryDTO), TenantInfoEntity::getTenantName, queryDTO.keyword())
                .eq(hasStatus(queryDTO), TenantInfoEntity::getStatus, queryDTO.status())
                .orderByDesc(TenantInfoEntity::getUpdatedAt));
        return PageResult.of(result.getRecords().stream().map(this::toTenantVO).toList(), result.getTotal(), result.getCurrent(), result.getSize());
    }

    public Optional<TenantVO> getTenantById(String tenantId) {
        return Optional.ofNullable(tenantInfoMapper.selectOne(Wrappers.<TenantInfoEntity>lambdaQuery()
                        .eq(TenantInfoEntity::getTenantId, tenantId)
                        .last("limit 1")))
                .map(this::toTenantVO);
    }

    public TenantVO saveTenant(TenantSaveDTO command) {
        var entity = new TenantInfoEntity();
        entity.setTenantId(command.tenantId() == null || command.tenantId().isBlank() ? "tenant-" + UUID.randomUUID().toString().substring(0, 8) : command.tenantId());
        entity.setTenantCode(command.tenantCode());
        entity.setTenantName(command.tenantName());
        entity.setStatus("ENABLED");
        entity.setContactName(command.contactName());
        entity.setContactPhone(command.contactPhone());
        entity.setDescription(command.description());
        tenantInfoMapper.insert(entity);
        return toTenantVO(entity);
    }

    public TenantVO updateTenant(TenantSaveDTO command) {
        var entity = tenantInfoMapper.selectOne(Wrappers.<TenantInfoEntity>lambdaQuery()
                .eq(TenantInfoEntity::getTenantId, command.tenantId())
                .last("limit 1"));
        entity.setTenantCode(command.tenantCode());
        entity.setTenantName(command.tenantName());
        entity.setContactName(command.contactName());
        entity.setContactPhone(command.contactPhone());
        entity.setDescription(command.description());
        tenantInfoMapper.updateById(entity);
        return toTenantVO(entity);
    }

    public void deleteTenant(String tenantId) {
        tenantInfoMapper.delete(Wrappers.<TenantInfoEntity>lambdaQuery().eq(TenantInfoEntity::getTenantId, tenantId));
    }

    public void updateTenantStatus(String tenantId, String status) {
        var entity = tenantInfoMapper.selectOne(Wrappers.<TenantInfoEntity>lambdaQuery()
                .eq(TenantInfoEntity::getTenantId, tenantId)
                .last("limit 1"));
        entity.setStatus(status);
        tenantInfoMapper.updateById(entity);
    }

    public PageResult<DepartmentVO> pageDepartments(PageQueryDTO queryDTO) {
        var result = tenantDepartmentMapper.selectPage(buildPage(queryDTO), Wrappers.<TenantDepartmentEntity>lambdaQuery()
                .like(hasKeyword(queryDTO), TenantDepartmentEntity::getDepartmentName, queryDTO.keyword())
                .eq(hasStatus(queryDTO), TenantDepartmentEntity::getStatus, queryDTO.status())
                .orderByDesc(TenantDepartmentEntity::getUpdatedAt));
        return PageResult.of(result.getRecords().stream().map(this::toDepartmentVO).toList(), result.getTotal(), result.getCurrent(), result.getSize());
    }

    public DepartmentVO saveDepartment(DepartmentSaveDTO command) {
        var entity = new TenantDepartmentEntity();
        entity.setDepartmentId(command.departmentId() == null || command.departmentId().isBlank() ? "dept-" + UUID.randomUUID().toString().substring(0, 8) : command.departmentId());
        entity.setTenantId(command.tenantId());
        entity.setOrgId(command.orgId());
        entity.setDepartmentName(command.departmentName());
        entity.setParentId(command.parentId());
        entity.setLeaderName(command.leaderName());
        entity.setStatus("ENABLED");
        tenantDepartmentMapper.insert(entity);
        return toDepartmentVO(entity);
    }

    public DepartmentVO updateDepartment(DepartmentSaveDTO command) {
        var entity = tenantDepartmentMapper.selectOne(Wrappers.<TenantDepartmentEntity>lambdaQuery()
                .eq(TenantDepartmentEntity::getDepartmentId, command.departmentId())
                .last("limit 1"));
        entity.setTenantId(command.tenantId());
        entity.setOrgId(command.orgId());
        entity.setDepartmentName(command.departmentName());
        entity.setParentId(command.parentId());
        entity.setLeaderName(command.leaderName());
        tenantDepartmentMapper.updateById(entity);
        return toDepartmentVO(entity);
    }

    public void deleteDepartment(String departmentId) {
        tenantDepartmentMapper.delete(Wrappers.<TenantDepartmentEntity>lambdaQuery().eq(TenantDepartmentEntity::getDepartmentId, departmentId));
    }

    public PageResult<EmployeeUserVO> pageEmployees(PageQueryDTO queryDTO) {
        var result = employeeUserMapper.selectPage(buildPage(queryDTO), Wrappers.<EmployeeUserEntity>lambdaQuery()
                .eq(EmployeeUserEntity::getUserType, "INTERNAL")
                .like(hasKeyword(queryDTO), EmployeeUserEntity::getDisplayName, queryDTO.keyword())
                .eq(hasStatus(queryDTO), EmployeeUserEntity::getStatus, queryDTO.status())
                .orderByDesc(EmployeeUserEntity::getUpdatedAt));
        return PageResult.of(result.getRecords().stream().map(this::toEmployeeUserVO).toList(), result.getTotal(), result.getCurrent(), result.getSize());
    }

    public EmployeeUserVO saveEmployee(EmployeeUserSaveDTO command) {
        var entity = new EmployeeUserEntity();
        entity.setUserId(command.userId() == null || command.userId().isBlank() ? "u-" + UUID.randomUUID().toString().substring(0, 8) : command.userId());
        entity.setTenantId(command.tenantId());
        entity.setTenantName(command.tenantName());
        entity.setOrgId(command.orgId());
        entity.setOrgName(command.orgName());
        entity.setUsername(command.username());
        applyPassword(entity, command.password());
        entity.setDisplayName(command.displayName());
        entity.setUserType("INTERNAL");
        entity.setTitle(command.title());
        entity.setRoleCodes(CodeListHelper.join(command.roleCodes()));
        entity.setStatus("ACTIVE");
        employeeUserMapper.insert(entity);
        rebuildUserRoleRelations(entity.getUserId(), command.roleCodes());
        return toEmployeeUserVO(entity);
    }

    public EmployeeUserVO updateEmployee(EmployeeUserSaveDTO command) {
        var entity = employeeUserMapper.selectOne(Wrappers.<EmployeeUserEntity>lambdaQuery()
                .eq(EmployeeUserEntity::getUserId, command.userId())
                .last("limit 1"));
        entity.setTenantId(command.tenantId());
        entity.setTenantName(command.tenantName());
        entity.setOrgId(command.orgId());
        entity.setOrgName(command.orgName());
        entity.setUsername(command.username());
        applyPassword(entity, command.password());
        entity.setDisplayName(command.displayName());
        entity.setTitle(command.title());
        entity.setRoleCodes(CodeListHelper.join(command.roleCodes()));
        employeeUserMapper.updateById(entity);
        rebuildUserRoleRelations(entity.getUserId(), command.roleCodes());
        return toEmployeeUserVO(entity);
    }

    public void deleteEmployee(String userId) {
        employeeUserMapper.delete(Wrappers.<EmployeeUserEntity>lambdaQuery().eq(EmployeeUserEntity::getUserId, userId));
        userRoleRelMapper.delete(Wrappers.<UserRoleRelEntity>lambdaQuery().eq(UserRoleRelEntity::getUserId, userId));
    }

    public PageResult<RoleVO> pageRoles(PageQueryDTO queryDTO) {
        var result = roleInfoMapper.selectPage(buildPage(queryDTO), Wrappers.<RoleInfoEntity>lambdaQuery()
                .like(hasKeyword(queryDTO), RoleInfoEntity::getRoleName, queryDTO.keyword())
                .eq(hasStatus(queryDTO), RoleInfoEntity::getStatus, queryDTO.status())
                .orderByDesc(RoleInfoEntity::getUpdatedAt));
        return PageResult.of(result.getRecords().stream().map(this::toRoleVO).toList(), result.getTotal(), result.getCurrent(), result.getSize());
    }

    public RoleVO saveRole(RoleSaveDTO command) {
        var entity = new RoleInfoEntity();
        entity.setRoleId(command.roleId() == null || command.roleId().isBlank() ? "role-" + UUID.randomUUID().toString().substring(0, 8) : command.roleId());
        entity.setTenantId(command.tenantId());
        entity.setRoleCode(command.roleCode());
        entity.setRoleName(command.roleName());
        entity.setDataScope(command.dataScope());
        entity.setPermissionCodes(CodeListHelper.join(command.permissionCodes()));
        entity.setStatus("ENABLED");
        roleInfoMapper.insert(entity);
        return toRoleVO(entity);
    }

    public RoleVO updateRole(RoleSaveDTO command) {
        var entity = roleInfoMapper.selectOne(Wrappers.<RoleInfoEntity>lambdaQuery()
                .eq(RoleInfoEntity::getRoleId, command.roleId())
                .last("limit 1"));
        entity.setTenantId(command.tenantId());
        entity.setRoleCode(command.roleCode());
        entity.setRoleName(command.roleName());
        entity.setDataScope(command.dataScope());
        entity.setPermissionCodes(CodeListHelper.join(command.permissionCodes()));
        roleInfoMapper.updateById(entity);
        return toRoleVO(entity);
    }

    public void deleteRole(String roleId) {
        var entity = roleInfoMapper.selectOne(Wrappers.<RoleInfoEntity>lambdaQuery().eq(RoleInfoEntity::getRoleId, roleId).last("limit 1"));
        if (entity != null) {
            userRoleRelMapper.delete(Wrappers.<UserRoleRelEntity>lambdaQuery().eq(UserRoleRelEntity::getRoleCode, entity.getRoleCode()));
            roleInfoMapper.deleteById(entity.getId());
        }
    }

    public List<PermissionPointEntity> listPermissionPoints() {
        return permissionPointMapper.selectList(Wrappers.<PermissionPointEntity>lambdaQuery()
                .eq(PermissionPointEntity::getStatus, "ENABLED")
                .orderByAsc(PermissionPointEntity::getSortOrder));
    }

    public PageResult<IdentitySourceVO> pageIdentitySources(PageQueryDTO queryDTO) {
        var result = tenantIdpConfigMapper.selectPage(buildPage(queryDTO), Wrappers.<TenantIdpConfigEntity>lambdaQuery()
                .like(hasKeyword(queryDTO), TenantIdpConfigEntity::getDisplayName, queryDTO.keyword())
                .orderByAsc(TenantIdpConfigEntity::getTenantId));
        return PageResult.of(result.getRecords().stream().map(this::toIdentitySourceVO).toList(), result.getTotal(), result.getCurrent(), result.getSize());
    }

    public List<IdentitySourceVO> listIdentitySourcesByTenant(String tenantId) {
        return tenantIdpConfigMapper.selectList(Wrappers.<TenantIdpConfigEntity>lambdaQuery()
                        .eq(TenantIdpConfigEntity::getTenantId, tenantId)
                        .eq(TenantIdpConfigEntity::getEnabledFlag, Boolean.TRUE)
                        .orderByAsc(TenantIdpConfigEntity::getDisplayName))
                .stream()
                .map(this::toIdentitySourceVO)
                .toList();
    }

    public Optional<String> findTenantIdByCodeOrId(String tenantCodeOrId) {
        if (!StringUtils.hasText(tenantCodeOrId)) {
            return Optional.empty();
        }
        var entity = tenantInfoMapper.selectOne(Wrappers.<TenantInfoEntity>lambdaQuery()
                .and(wrapper -> wrapper.eq(TenantInfoEntity::getTenantId, tenantCodeOrId)
                        .or()
                        .eq(TenantInfoEntity::getTenantCode, tenantCodeOrId))
                .last("limit 1"));
        return Optional.ofNullable(entity).map(TenantInfoEntity::getTenantId);
    }

    public Optional<String> findTenantCodeById(String tenantId) {
        if (!StringUtils.hasText(tenantId)) {
            return Optional.empty();
        }
        var entity = tenantInfoMapper.selectOne(Wrappers.<TenantInfoEntity>lambdaQuery()
                .eq(TenantInfoEntity::getTenantId, tenantId)
                .last("limit 1"));
        return Optional.ofNullable(entity).map(TenantInfoEntity::getTenantCode);
    }

    public Optional<IdentitySourceVO> findIdentitySourceByCode(String tenantCodeOrId, String idpCode) {
        var tenantId = findTenantIdByCodeOrId(tenantCodeOrId).orElse(null);
        if (!StringUtils.hasText(tenantId) || !StringUtils.hasText(idpCode)) {
            return Optional.empty();
        }
        return Optional.ofNullable(tenantIdpConfigMapper.selectOne(Wrappers.<TenantIdpConfigEntity>lambdaQuery()
                        .eq(TenantIdpConfigEntity::getTenantId, tenantId)
                        .eq(TenantIdpConfigEntity::getIdpCode, idpCode)
                        .last("limit 1")))
                .map(this::toIdentitySourceVO);
    }

    public IdentitySourceVO saveIdentitySource(IdentitySourceSaveDTO command) {
        var entity = new TenantIdpConfigEntity();
        entity.setIdpCode(command.idpCode() == null || command.idpCode().isBlank() ? "idp-" + UUID.randomUUID().toString().substring(0, 8) : command.idpCode());
        entity.setTenantId(command.tenantId());
        entity.setDisplayName(command.displayName());
        entity.setIdpType(command.idpType());
        entity.setLoginMode(command.loginMode());
        entity.setEnabledFlag(command.enabledFlag() == null ? Boolean.TRUE : command.enabledFlag());
        entity.setConfigurationSummary(command.configurationSummary());
        tenantIdpConfigMapper.insert(entity);
        return toIdentitySourceVO(entity);
    }

    public IdentitySourceVO updateIdentitySource(IdentitySourceSaveDTO command) {
        var entity = tenantIdpConfigMapper.selectOne(Wrappers.<TenantIdpConfigEntity>lambdaQuery()
                .eq(TenantIdpConfigEntity::getIdpCode, command.idpCode())
                .last("limit 1"));
        entity.setTenantId(command.tenantId());
        entity.setDisplayName(command.displayName());
        entity.setIdpType(command.idpType());
        entity.setLoginMode(command.loginMode());
        entity.setEnabledFlag(command.enabledFlag());
        entity.setConfigurationSummary(command.configurationSummary());
        tenantIdpConfigMapper.updateById(entity);
        return toIdentitySourceVO(entity);
    }

    public PageResult<TenantApplicationVO> pageTenantApplications(PageQueryDTO queryDTO) {
        var result = tenantApplicationBindingMapper.selectPage(buildPage(queryDTO), Wrappers.<TenantApplicationBindingEntity>lambdaQuery()
                .like(hasKeyword(queryDTO), TenantApplicationBindingEntity::getAppName, queryDTO.keyword())
                .orderByAsc(TenantApplicationBindingEntity::getTenantId));
        return PageResult.of(result.getRecords().stream().map(this::toTenantApplicationVO).toList(), result.getTotal(), result.getCurrent(), result.getSize());
    }

    public List<TenantApplicationVO> listTenantApplicationsByTenant(String tenantId) {
        return tenantApplicationBindingMapper.selectList(Wrappers.<TenantApplicationBindingEntity>lambdaQuery()
                        .eq(TenantApplicationBindingEntity::getTenantId, tenantId)
                        .eq(TenantApplicationBindingEntity::getEnabledFlag, Boolean.TRUE))
                .stream()
                .map(this::toTenantApplicationVO)
                .toList();
    }

    public TenantApplicationVO saveTenantApplication(TenantApplicationSaveDTO command) {
        var entity = new TenantApplicationBindingEntity();
        entity.setBindingId(command.bindingId() == null || command.bindingId().isBlank() ? "bind-" + UUID.randomUUID().toString().substring(0, 8) : command.bindingId());
        entity.setTenantId(command.tenantId());
        entity.setAppCode(command.appCode());
        entity.setAppName(command.appName());
        entity.setEnabledFlag(command.enabledFlag() == null ? Boolean.TRUE : command.enabledFlag());
        tenantApplicationBindingMapper.insert(entity);
        return toTenantApplicationVO(entity);
    }

    public TenantApplicationVO updateTenantApplication(TenantApplicationSaveDTO command) {
        var entity = tenantApplicationBindingMapper.selectOne(Wrappers.<TenantApplicationBindingEntity>lambdaQuery()
                .eq(TenantApplicationBindingEntity::getBindingId, command.bindingId())
                .last("limit 1"));
        entity.setTenantId(command.tenantId());
        entity.setAppCode(command.appCode());
        entity.setAppName(command.appName());
        entity.setEnabledFlag(command.enabledFlag());
        tenantApplicationBindingMapper.updateById(entity);
        return toTenantApplicationVO(entity);
    }

    public List<RoleInfoEntity> listRolesByCodes(List<String> roleCodes) {
        if (roleCodes == null || roleCodes.isEmpty()) {
            return List.of();
        }
        return roleInfoMapper.selectList(Wrappers.<RoleInfoEntity>lambdaQuery().in(RoleInfoEntity::getRoleCode, roleCodes));
    }

    private void rebuildUserRoleRelations(String userId, List<String> roleCodes) {
        userRoleRelMapper.delete(Wrappers.<UserRoleRelEntity>lambdaQuery().eq(UserRoleRelEntity::getUserId, userId));
        for (String roleCode : CodeListHelper.split(CodeListHelper.join(roleCodes))) {
            var relation = new UserRoleRelEntity();
            relation.setUserId(userId);
            relation.setRoleCode(roleCode);
            userRoleRelMapper.insert(relation);
        }
    }

    private <T> Page<T> buildPage(PageQueryDTO queryDTO) {
        var pageNo = queryDTO == null || queryDTO.pageNo() == null || queryDTO.pageNo() <= 0 ? 1 : queryDTO.pageNo();
        var pageSize = queryDTO == null || queryDTO.pageSize() == null || queryDTO.pageSize() <= 0 ? 10 : queryDTO.pageSize();
        return new Page<>(pageNo, pageSize);
    }

    private boolean hasKeyword(PageQueryDTO queryDTO) {
        return queryDTO != null && StringUtils.hasText(queryDTO.keyword());
    }

    private boolean hasStatus(PageQueryDTO queryDTO) {
        return queryDTO != null && StringUtils.hasText(queryDTO.status());
    }

    private void applyPassword(EmployeeUserEntity entity, String password) {
        var storedPassword = passwordSecurityService.normalizeForStorage(password);
        entity.setPassword(storedPassword.value());
        entity.setPasswordAlgorithm(storedPassword.algorithm());
        entity.setPasswordUpdatedAt(LocalDateTime.now());
        entity.setFailedLoginCount(0);
        entity.setLockedUntil(null);
    }

    private TenantVO toTenantVO(TenantInfoEntity entity) {
        return new TenantVO(entity.getTenantId(), entity.getTenantCode(), entity.getTenantName(), entity.getStatus(), entity.getContactName(), entity.getContactPhone(), entity.getDescription());
    }

    private DepartmentVO toDepartmentVO(TenantDepartmentEntity entity) {
        return new DepartmentVO(entity.getDepartmentId(), entity.getTenantId(), entity.getOrgId(), entity.getDepartmentName(), entity.getParentId(), entity.getLeaderName(), entity.getStatus());
    }

    private EmployeeUserVO toEmployeeUserVO(EmployeeUserEntity entity) {
        return new EmployeeUserVO(entity.getUserId(), entity.getTenantId(), entity.getTenantName(), entity.getOrgId(), entity.getOrgName(), entity.getUsername(), entity.getDisplayName(), entity.getTitle(), CodeListHelper.split(entity.getRoleCodes()), entity.getStatus());
    }

    private RoleVO toRoleVO(RoleInfoEntity entity) {
        return new RoleVO(entity.getRoleId(), entity.getTenantId(), entity.getRoleCode(), entity.getRoleName(), entity.getDataScope(), CodeListHelper.split(entity.getPermissionCodes()), entity.getStatus());
    }

    private IdentitySourceVO toIdentitySourceVO(TenantIdpConfigEntity entity) {
        return new IdentitySourceVO(entity.getIdpCode(), entity.getTenantId(), entity.getDisplayName(), entity.getIdpType(), entity.getLoginMode(), entity.getEnabledFlag(), entity.getConfigurationSummary());
    }

    private TenantApplicationVO toTenantApplicationVO(TenantApplicationBindingEntity entity) {
        return new TenantApplicationVO(entity.getBindingId(), entity.getTenantId(), entity.getAppCode(), entity.getAppName(), entity.getEnabledFlag());
    }
}
