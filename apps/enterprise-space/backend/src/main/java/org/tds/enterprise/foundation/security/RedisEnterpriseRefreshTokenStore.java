package org.tds.enterprise.foundation.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Primary;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * Redis 优先的刷新令牌存储。
 */
@Primary
@Component
public class RedisEnterpriseRefreshTokenStore implements EnterpriseRefreshTokenStore {
    private static final Logger log = LoggerFactory.getLogger(RedisEnterpriseRefreshTokenStore.class);
    private static final String REFRESH_KEY_PREFIX = "enterprise-space:refresh:";
    private static final String ACCESS_INDEX_PREFIX = "enterprise-space:refresh-by-access:";

    private final DbEnterpriseRefreshTokenStore delegate;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public RedisEnterpriseRefreshTokenStore(
            DbEnterpriseRefreshTokenStore delegate,
            StringRedisTemplate redisTemplate,
            ObjectMapper objectMapper) {
        this.delegate = delegate;
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    public RefreshTokenSession create(RefreshTokenSession session) {
        var persisted = delegate.create(session);
        cacheSession(persisted);
        return persisted;
    }

    @Override
    public Optional<RefreshTokenSession> findByRefreshToken(String refreshToken) {
        if (!StringUtils.hasText(refreshToken)) {
            return Optional.empty();
        }
        var cached = findCachedSession(refreshToken);
        if (cached.isPresent()) {
            return cached;
        }
        var session = delegate.findByRefreshToken(refreshToken);
        session.ifPresent(this::cacheSession);
        return session;
    }

    @Override
    public void revoke(String refreshToken) {
        var session = findByRefreshToken(refreshToken).orElse(null);
        deleteRefreshToken(refreshToken);
        if (session != null) {
            removeAccessIndex(session.accessToken(), refreshToken);
        }
        delegate.revoke(refreshToken);
    }

    @Override
    public void revokeByAccessToken(String accessToken) {
        try {
            var refreshTokens = redisTemplate.opsForSet().members(accessIndexKey(accessToken));
            if (refreshTokens != null) {
                for (var refreshToken : refreshTokens) {
                    deleteRefreshToken(refreshToken);
                }
            }
            redisTemplate.delete(accessIndexKey(accessToken));
        } catch (RuntimeException exception) {
            log.warn("redis refresh revoke by access failed accessToken={} error={}", accessToken, exception.getMessage());
        }
        delegate.revokeByAccessToken(accessToken);
    }

    private Optional<RefreshTokenSession> findCachedSession(String refreshToken) {
        try {
            var payload = redisTemplate.opsForValue().get(refreshKey(refreshToken));
            if (!StringUtils.hasText(payload)) {
                return Optional.empty();
            }
            var session = objectMapper.readValue(payload, RefreshTokenSession.class);
            if (session.expireAt() != null && session.expireAt().isBefore(LocalDateTime.now())) {
                deleteRefreshToken(refreshToken);
                delegate.revoke(refreshToken);
                return Optional.empty();
            }
            return Optional.of(session);
        } catch (RuntimeException exception) {
            log.warn("redis refresh read failed token={} error={}", refreshToken, exception.getMessage());
            return Optional.empty();
        } catch (Exception exception) {
            log.warn("redis refresh payload parse failed token={} error={}", refreshToken, exception.getMessage());
            deleteRefreshToken(refreshToken);
            return Optional.empty();
        }
    }

    private void cacheSession(RefreshTokenSession session) {
        try {
            var ttl = ttl(session.expireAt());
            if (ttl.isNegative() || ttl.isZero()) {
                return;
            }
            redisTemplate.opsForValue().set(refreshKey(session.refreshToken()), objectMapper.writeValueAsString(session), ttl);
            redisTemplate.opsForSet().add(accessIndexKey(session.accessToken()), session.refreshToken());
            redisTemplate.expire(accessIndexKey(session.accessToken()), ttl);
        } catch (RuntimeException exception) {
            log.warn("redis refresh cache failed token={} error={}", session.refreshToken(), exception.getMessage());
        } catch (Exception exception) {
            log.warn("redis refresh serialize failed token={} error={}", session.refreshToken(), exception.getMessage());
        }
    }

    private void deleteRefreshToken(String refreshToken) {
        try {
            redisTemplate.delete(refreshKey(refreshToken));
        } catch (RuntimeException exception) {
            log.warn("redis refresh delete failed token={} error={}", refreshToken, exception.getMessage());
        }
    }

    private void removeAccessIndex(String accessToken, String refreshToken) {
        try {
            redisTemplate.opsForSet().remove(accessIndexKey(accessToken), refreshToken);
        } catch (RuntimeException exception) {
            log.warn("redis refresh index remove failed accessToken={} error={}", accessToken, exception.getMessage());
        }
    }

    private Duration ttl(LocalDateTime expireAt) {
        return Duration.between(LocalDateTime.now(), expireAt == null ? LocalDateTime.now().plusDays(1) : expireAt);
    }

    private String refreshKey(String refreshToken) {
        return REFRESH_KEY_PREFIX + refreshToken;
    }

    private String accessIndexKey(String accessToken) {
        return ACCESS_INDEX_PREFIX + accessToken;
    }
}
