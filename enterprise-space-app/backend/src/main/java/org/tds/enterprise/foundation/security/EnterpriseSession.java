package org.tds.enterprise.foundation.security;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 应用层登录会话。
 */
public record EnterpriseSession(
        String token,
        String userId,
        String username,
        String displayName,
        String tenantId,
        String orgId,
        String userType,
        List<String> roleCodes,
        LocalDateTime expireAt) {

    public boolean expired() {
        return expireAt.isBefore(LocalDateTime.now());
    }
}
