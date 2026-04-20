package org.tds.enterprise.domain.identity.infrastructure.persistence.repository;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;
import org.tds.enterprise.domain.identity.infrastructure.persistence.entity.EmployeeUserEntity;
import org.tds.enterprise.domain.identity.infrastructure.persistence.entity.LoginTicketEntity;
import org.tds.enterprise.domain.identity.infrastructure.persistence.mapper.EmployeeUserMapper;
import org.tds.enterprise.domain.identity.infrastructure.persistence.mapper.LoginTicketMapper;
import org.tds.enterprise.domain.identity.model.EnterpriseUser;

/**
 * 企业用户仓储。
 */
@Repository
public class IdentityRepository {
    private static final DateTimeFormatter SQL_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final EmployeeUserMapper employeeUserMapper;
    private final LoginTicketMapper loginTicketMapper;

    public IdentityRepository(EmployeeUserMapper employeeUserMapper, LoginTicketMapper loginTicketMapper) {
        this.employeeUserMapper = employeeUserMapper;
        this.loginTicketMapper = loginTicketMapper;
    }

    public Optional<EnterpriseUser> findByLogin(String tenantCode, String username, String userType) {
        return findLoginEntity(tenantCode, username, userType).map(this::toModel);
    }

    public Optional<EmployeeUserEntity> findLoginEntity(String tenantCode, String username, String userType) {
        var entity = employeeUserMapper.selectOne(Wrappers.<EmployeeUserEntity>lambdaQuery()
                .eq(EmployeeUserEntity::getTenantId, tenantCode)
                .eq(EmployeeUserEntity::getUsername, username)
                .eq(EmployeeUserEntity::getUserType, userType)
                .eq(EmployeeUserEntity::getStatus, "ACTIVE")
                .last("limit 1"));
        return Optional.ofNullable(entity);
    }

    public Optional<EnterpriseUser> findByUserId(String userId) {
        var entity = employeeUserMapper.selectOne(Wrappers.<EmployeeUserEntity>lambdaQuery()
                .eq(EmployeeUserEntity::getUserId, userId)
                .eq(EmployeeUserEntity::getStatus, "ACTIVE")
                .last("limit 1"));
        return Optional.ofNullable(entity).map(this::toModel);
    }

    public Optional<EnterpriseUser> findFirstByTenantAndType(String tenantId, String userType) {
        var entity = employeeUserMapper.selectOne(Wrappers.<EmployeeUserEntity>lambdaQuery()
                .eq(EmployeeUserEntity::getTenantId, tenantId)
                .eq(EmployeeUserEntity::getUserType, userType)
                .eq(EmployeeUserEntity::getStatus, "ACTIVE")
                .orderByAsc(EmployeeUserEntity::getId)
                .last("limit 1"));
        return Optional.ofNullable(entity).map(this::toModel);
    }

    public LoginTicketEntity saveLoginTicket(LoginTicketEntity entity) {
        if (entity.getId() == null) {
            loginTicketMapper.insert(entity);
        } else {
            loginTicketMapper.updateById(entity);
        }
        return entity;
    }

    public Optional<LoginTicketEntity> findLoginTicket(String ticketNo) {
        return Optional.ofNullable(loginTicketMapper.selectOne(Wrappers.<LoginTicketEntity>lambdaQuery()
                .eq(LoginTicketEntity::getTicketNo, ticketNo)
                .last("limit 1")));
    }

    public void recordLoginSuccess(EmployeeUserEntity entity, String upgradedPasswordHash) {
        var now = LocalDateTime.now();
        if (StringUtils.hasText(upgradedPasswordHash)) {
            entity.setPassword(upgradedPasswordHash);
            entity.setPasswordAlgorithm("BCRYPT");
            entity.setPasswordUpdatedAt(now);
        }
        entity.setFailedLoginCount(0);
        entity.setLockedUntil(null);
        entity.setUpdatedAt(now);
        employeeUserMapper.updateById(entity);
    }

    public LocalDateTime recordLoginFailure(EmployeeUserEntity entity, int maxFailedAttempts, int lockMinutes) {
        var lockUntil = LocalDateTime.now().plusMinutes(lockMinutes);
        // 失败次数用数据库原子自增，避免并发登录失败时丢计数。
        employeeUserMapper.update(null, Wrappers.<EmployeeUserEntity>lambdaUpdate()
                .setSql("locked_until = case when ifnull(failed_login_count, 0) + 1 >= %d then '%s' else locked_until end"
                        .formatted(maxFailedAttempts, lockUntil.format(SQL_TIME_FORMATTER)))
                .setSql("failed_login_count = ifnull(failed_login_count, 0) + 1")
                .set(EmployeeUserEntity::getUpdatedAt, LocalDateTime.now())
                .eq(EmployeeUserEntity::getId, entity.getId()));
        var refreshed = employeeUserMapper.selectById(entity.getId());
        return refreshed == null ? null : refreshed.getLockedUntil();
    }

    public EnterpriseUser toModel(EmployeeUserEntity entity) {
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
