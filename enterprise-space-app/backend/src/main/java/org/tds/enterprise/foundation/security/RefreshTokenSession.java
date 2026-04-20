package org.tds.enterprise.foundation.security;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 刷新令牌会话对象。
 */
public record RefreshTokenSession(
        String refreshToken,
        String accessToken,
        String userId,
        String tenantId,
        String orgId,
        String userType,
        List<String> roleCodes,
        String idpCode,
        LocalDateTime expireAt) {
}
