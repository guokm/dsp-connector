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
 * Redis 优先的会话存储。
 *
 * <p>MySQL 仍作为最终持久化底座；Redis 不可用时登录和鉴权不会中断，只是退化为 DB 查询。</p>
 */
@Primary
@Component
public class RedisEnterpriseSessionStore implements EnterpriseSessionStore {
    private static final Logger log = LoggerFactory.getLogger(RedisEnterpriseSessionStore.class);
    private static final String SESSION_KEY_PREFIX = "enterprise-space:session:";

    private final DbEnterpriseSessionStore delegate;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public RedisEnterpriseSessionStore(
            DbEnterpriseSessionStore delegate,
            StringRedisTemplate redisTemplate,
            ObjectMapper objectMapper) {
        this.delegate = delegate;
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    public EnterpriseSession create(EnterpriseSession session) {
        var persisted = delegate.create(session);
        cacheSession(persisted);
        return persisted;
    }

    @Override
    public Optional<EnterpriseSession> findByToken(String token) {
        if (!StringUtils.hasText(token)) {
            return Optional.empty();
        }
        var cached = findCachedSession(token);
        if (cached.isPresent()) {
            return cached;
        }
        var session = delegate.findByToken(token);
        session.ifPresent(this::cacheSession);
        return session;
    }

    @Override
    public void remove(String token) {
        try {
            redisTemplate.delete(key(token));
        } catch (RuntimeException exception) {
            log.warn("redis session delete failed token={} error={}", token, exception.getMessage());
        }
        delegate.remove(token);
    }

    private Optional<EnterpriseSession> findCachedSession(String token) {
        try {
            var payload = redisTemplate.opsForValue().get(key(token));
            if (!StringUtils.hasText(payload)) {
                return Optional.empty();
            }
            var session = objectMapper.readValue(payload, EnterpriseSession.class);
            if (session.expired()) {
                remove(token);
                return Optional.empty();
            }
            return Optional.of(session);
        } catch (RuntimeException exception) {
            log.warn("redis session read failed token={} error={}", token, exception.getMessage());
            return Optional.empty();
        } catch (Exception exception) {
            log.warn("redis session payload parse failed token={} error={}", token, exception.getMessage());
            remove(token);
            return Optional.empty();
        }
    }

    private void cacheSession(EnterpriseSession session) {
        try {
            var ttl = ttl(session.expireAt());
            if (ttl.isNegative() || ttl.isZero()) {
                return;
            }
            redisTemplate.opsForValue().set(key(session.token()), objectMapper.writeValueAsString(session), ttl);
        } catch (RuntimeException exception) {
            log.warn("redis session cache failed token={} error={}", session.token(), exception.getMessage());
        } catch (Exception exception) {
            log.warn("redis session serialize failed token={} error={}", session.token(), exception.getMessage());
        }
    }

    private Duration ttl(LocalDateTime expireAt) {
        return Duration.between(LocalDateTime.now(), expireAt == null ? LocalDateTime.now().plusHours(1) : expireAt);
    }

    private String key(String token) {
        return SESSION_KEY_PREFIX + token;
    }
}
