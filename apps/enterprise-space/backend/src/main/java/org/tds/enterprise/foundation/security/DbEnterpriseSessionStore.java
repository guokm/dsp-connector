package org.tds.enterprise.foundation.security;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.tds.enterprise.foundation.security.persistence.entity.UserSessionTokenEntity;
import org.tds.enterprise.foundation.security.persistence.mapper.UserSessionTokenMapper;

/**
 * 基于 MySQL 的会话存储实现。
 */
@Component
public class DbEnterpriseSessionStore implements EnterpriseSessionStore {
    private final UserSessionTokenMapper userSessionTokenMapper;

    public DbEnterpriseSessionStore(UserSessionTokenMapper userSessionTokenMapper) {
        this.userSessionTokenMapper = userSessionTokenMapper;
    }

    @Override
    public EnterpriseSession create(EnterpriseSession session) {
        var entity = new UserSessionTokenEntity();
        entity.setToken(session.token());
        entity.setUserId(session.userId());
        entity.setUsername(session.username());
        entity.setDisplayName(session.displayName());
        entity.setTenantId(session.tenantId());
        entity.setOrgId(session.orgId());
        entity.setUserType(session.userType());
        entity.setRoleCodes(String.join(",", session.roleCodes()));
        entity.setExpireAt(session.expireAt());
        entity.setCreatedAt(LocalDateTime.now());
        userSessionTokenMapper.insert(entity);
        return session;
    }

    @Override
    public Optional<EnterpriseSession> findByToken(String token) {
        var entity = userSessionTokenMapper.selectOne(Wrappers.<UserSessionTokenEntity>lambdaQuery()
                .eq(UserSessionTokenEntity::getToken, token)
                .last("limit 1"));
        if (entity == null) {
            return Optional.empty();
        }
        if (entity.getExpireAt() != null && entity.getExpireAt().isBefore(LocalDateTime.now())) {
            remove(token);
            return Optional.empty();
        }
        return Optional.of(new EnterpriseSession(
                entity.getToken(),
                entity.getUserId(),
                entity.getUsername(),
                entity.getDisplayName(),
                entity.getTenantId(),
                entity.getOrgId(),
                entity.getUserType(),
                splitRoleCodes(entity.getRoleCodes()),
                entity.getExpireAt()));
    }

    @Override
    public void remove(String token) {
        userSessionTokenMapper.delete(Wrappers.<UserSessionTokenEntity>lambdaQuery()
                .eq(UserSessionTokenEntity::getToken, token));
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
