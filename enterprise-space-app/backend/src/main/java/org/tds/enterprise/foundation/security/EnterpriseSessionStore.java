package org.tds.enterprise.foundation.security;

import java.util.Optional;

/**
 * 会话存储接口。
 */
public interface EnterpriseSessionStore {

    EnterpriseSession create(EnterpriseSession session);

    Optional<EnterpriseSession> findByToken(String token);

    void remove(String token);
}
