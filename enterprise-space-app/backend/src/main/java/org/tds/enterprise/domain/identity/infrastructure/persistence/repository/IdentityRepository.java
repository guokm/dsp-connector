package org.tds.enterprise.domain.identity.infrastructure.persistence.repository;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;
import org.tds.enterprise.domain.identity.infrastructure.persistence.entity.EmployeeUserEntity;
import org.tds.enterprise.domain.identity.infrastructure.persistence.mapper.EmployeeUserMapper;
import org.tds.enterprise.domain.identity.model.EnterpriseUser;

/**
 * 企业用户仓储。
 */
@Repository
public class IdentityRepository {
    private final EmployeeUserMapper employeeUserMapper;

    public IdentityRepository(EmployeeUserMapper employeeUserMapper) {
        this.employeeUserMapper = employeeUserMapper;
    }

    public Optional<EnterpriseUser> findByLogin(String tenantCode, String username, String userType) {
        var entity = employeeUserMapper.selectOne(Wrappers.<EmployeeUserEntity>lambdaQuery()
                .eq(EmployeeUserEntity::getTenantId, tenantCode)
                .eq(EmployeeUserEntity::getUsername, username)
                .eq(EmployeeUserEntity::getUserType, userType)
                .eq(EmployeeUserEntity::getStatus, "ACTIVE")
                .last("limit 1"));
        return Optional.ofNullable(entity).map(this::toModel);
    }

    public Optional<EnterpriseUser> findByUserId(String userId) {
        var entity = employeeUserMapper.selectOne(Wrappers.<EmployeeUserEntity>lambdaQuery()
                .eq(EmployeeUserEntity::getUserId, userId)
                .eq(EmployeeUserEntity::getStatus, "ACTIVE")
                .last("limit 1"));
        return Optional.ofNullable(entity).map(this::toModel);
    }

    private EnterpriseUser toModel(EmployeeUserEntity entity) {
        return new EnterpriseUser(
                entity.getUserId(),
                entity.getTenantId(),
                entity.getTenantName(),
                entity.getOrgId(),
                entity.getOrgName(),
                entity.getUsername(),
                entity.getPassword(),
                entity.getDisplayName(),
                entity.getUserType(),
                entity.getTitle(),
                splitRoleCodes(entity.getRoleCodes()));
    }

    private List<String> splitRoleCodes(String roleCodes) {
        if (!StringUtils.hasText(roleCodes)) {
            return List.of();
        }
        return Arrays.stream(roleCodes.split(","))
                .map(String::trim)
                .filter(StringUtils::hasText)
                .toList();
    }
}
