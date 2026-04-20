package org.tds.enterprise.app.web.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;
import org.tds.enterprise.foundation.tenant.TenantContextHolder;

/**
 * 写请求幂等过滤器。
 *
 * <p>客户端传入 X-Idempotency-Key 时，同一租户同一用户同一 key 在 TTL 内只允许提交一次；
 * Redis 不可用时自动放行，避免基础设施短暂异常影响主链路。</p>
 */
@Component
public class IdempotencyFilter extends OncePerRequestFilter {
    private static final Logger log = LoggerFactory.getLogger(IdempotencyFilter.class);
    private static final Set<String> WRITE_METHODS = Set.of("POST", "PUT", "PATCH", "DELETE");
    private static final String KEY_PREFIX = "enterprise-space:idempotency:";

    private final StringRedisTemplate redisTemplate;
    private final long ttlSeconds;

    public IdempotencyFilter(
            StringRedisTemplate redisTemplate,
            @Value("${enterprise.security.idempotency-ttl-seconds:600}") long ttlSeconds) {
        this.redisTemplate = redisTemplate;
        this.ttlSeconds = ttlSeconds;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        var idempotencyKey = request.getHeader("X-Idempotency-Key");
        if (!WRITE_METHODS.contains(request.getMethod()) || !StringUtils.hasText(idempotencyKey)) {
            filterChain.doFilter(request, response);
            return;
        }
        var redisKey = buildRedisKey(request, idempotencyKey);
        try {
            var acquired = redisTemplate.opsForValue()
                    .setIfAbsent(redisKey, TenantContextHolder.getOrDefault().requestId(), Duration.ofSeconds(ttlSeconds));
            if (Boolean.FALSE.equals(acquired)) {
                writeDuplicate(response);
                return;
            }
        } catch (RuntimeException exception) {
            log.warn("idempotency redis unavailable key={} error={}", redisKey, exception.getMessage());
        }
        filterChain.doFilter(request, response);
    }

    private String buildRedisKey(HttpServletRequest request, String idempotencyKey) {
        var context = TenantContextHolder.getOrDefault();
        return KEY_PREFIX
                + context.tenantId()
                + ":"
                + context.userId()
                + ":"
                + request.getMethod()
                + ":"
                + request.getRequestURI()
                + ":"
                + idempotencyKey;
    }

    private void writeDuplicate(HttpServletResponse response) throws IOException {
        response.setStatus(HttpServletResponse.SC_CONFLICT);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("""
                {"code":"409","message":"重复请求已被幂等保护拦截","data":null,"requestId":"%s"}
                """.formatted(TenantContextHolder.getOrDefault().requestId()));
    }
}
