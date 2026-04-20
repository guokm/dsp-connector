package org.tds.enterprise.foundation.security;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.tds.enterprise.foundation.security.persistence.entity.UserRefreshTokenEntity;
import org.tds.enterprise.foundation.security.persistence.mapper.UserRefreshTokenMapper;

/**
 * 基于 MySQL 的刷新令牌存储实现。
 */
@Component
public class DbEnterpriseRefreshTokenStore implements EnterpriseRefreshTokenStore {
    private final UserRefreshTokenMapper userRefreshTokenMapper;

    public DbEnterpriseRefreshTokenStore(UserRefreshTokenMapper userRefreshTokenMapper) {
        this.userRefreshTokenMapper = userRefreshTokenMapper;
    }

    @Override
    public RefreshTokenSession create(RefreshTokenSession session) {
        var entity = new UserRefreshTokenEntity();
        entity.setRefreshToken(session.refreshToken());
        entity.setAccessToken(session.accessToken());
        entity.setUserId(session.userId());
        entity.setTenantId(session.tenantId());
        entity.setOrgId(session.orgId());
        entity.setUserType(session.userType());
        entity.setRoleCodes(String.join(",", session.roleCodes()));
        entity.setIdpCode(session.idpCode());
        entity.setExpireAt(session.expireAt());
        entity.setCreatedAt(LocalDateTime.now());
        userRefreshTokenMapper.insert(entity);
        return session;
    }

    @Override
    public Optional<RefreshTokenSession> findByRefreshToken(String refreshToken) {
        var entity = userRefreshTokenMapper.selectOne(Wrappers.<UserRefreshTokenEntity>lambdaQuery()
                .eq(UserRefreshTokenEntity::getRefreshToken, refreshToken)
                .last("limit 1"));
        if (entity == null || entity.getRevokedAt() != null) {
            return Optional.empty();
        }
        if (entity.getExpireAt() != null && entity.getExpireAt().isBefore(LocalDateTime.now())) {
            revoke(refreshToken);
            return Optional.empty();
        }
        return Optional.of(new RefreshTokenSession(
                entity.getRefreshToken(),
                entity.getAccessToken(),
                entity.getUserId(),
                entity.getTenantId(),
                entity.getOrgId(),
                entity.getUserType(),
                splitRoleCodes(entity.getRoleCodes()),
                entity.getIdpCode(),
                entity.getExpireAt()));
    }

    @Override
    public void revoke(String refreshToken) {
        var entity = userRefreshTokenMapper.selectOne(Wrappers.<UserRefreshTokenEntity>lambdaQuery()
                .eq(UserRefreshTokenEntity::getRefreshToken, refreshToken)
                .last("limit 1"));
        if (entity != null && entity.getRevokedAt() == null) {
            entity.setRevokedAt(LocalDateTime.now());
            userRefreshTokenMapper.updateById(entity);
        }
    }

    @Override
    public void revokeByAccessToken(String accessToken) {
        var entities = userRefreshTokenMapper.selectList(Wrappers.<UserRefreshTokenEntity>lambdaQuery()
                .eq(UserRefreshTokenEntity::getAccessToken, accessToken)
                .isNull(UserRefreshTokenEntity::getRevokedAt));
        for (var entity : entities) {
            entity.setRevokedAt(LocalDateTime.now());
            userRefreshTokenMapper.updateById(entity);
        }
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
