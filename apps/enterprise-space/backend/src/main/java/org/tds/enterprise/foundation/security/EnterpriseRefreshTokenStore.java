package org.tds.enterprise.foundation.security;

import java.util.Optional;

/**
 * 刷新令牌存储接口。
 */
public interface EnterpriseRefreshTokenStore {
    RefreshTokenSession create(RefreshTokenSession session);

    Optional<RefreshTokenSession> findByRefreshToken(String refreshToken);

    void revoke(String refreshToken);

    void revokeByAccessToken(String accessToken);
}
