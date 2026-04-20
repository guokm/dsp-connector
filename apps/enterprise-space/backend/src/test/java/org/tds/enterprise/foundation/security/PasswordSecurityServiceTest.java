package org.tds.enterprise.foundation.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * 密码安全服务单测。
 *
 * <p>覆盖生产口径里的两个关键点：新密码必须 BCrypt 存储，历史明文密码登录成功后需要提示升级。</p>
 */
class PasswordSecurityServiceTest {
    private final PasswordSecurityService passwordSecurityService = new PasswordSecurityService();

    @Test
    void shouldEncodeAndVerifyBcryptPassword() {
        var encoded = passwordSecurityService.encode("rootroot");

        var verification = passwordSecurityService.verify("rootroot", encoded);

        assertTrue(verification.matched());
        assertFalse(verification.needsUpgrade());
        assertEquals("BCRYPT", passwordSecurityService.resolveAlgorithm(encoded));
    }

    @Test
    void shouldMarkLegacyPlainPasswordForUpgrade() {
        var verification = passwordSecurityService.verify("123456", "123456");

        assertTrue(verification.matched());
        assertTrue(verification.needsUpgrade());
        assertEquals("LEGACY_PLAIN", passwordSecurityService.resolveAlgorithm("123456"));
    }
}
