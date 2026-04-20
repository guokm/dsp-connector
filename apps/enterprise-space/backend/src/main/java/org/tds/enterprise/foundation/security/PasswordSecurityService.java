package org.tds.enterprise.foundation.security;

import java.util.regex.Pattern;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.tds.enterprise.foundation.exception.BusinessException;

/**
 * 统一密码安全服务。
 */
@Service
public class PasswordSecurityService {
    private static final Pattern BCRYPT_PATTERN = Pattern.compile("^\\$2[aby]\\$\\d{2}\\$.{53}$");
    private static final String BCRYPT_ALGORITHM = "BCRYPT";
    private static final String LEGACY_PLAIN_ALGORITHM = "LEGACY_PLAIN";

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(12);

    public String encode(String rawPassword) {
        if (!StringUtils.hasText(rawPassword)) {
            throw new BusinessException("密码不能为空");
        }
        return passwordEncoder.encode(rawPassword);
    }

    public StoredPassword normalizeForStorage(String password) {
        if (!StringUtils.hasText(password)) {
            throw new BusinessException("密码不能为空");
        }
        if (isBcryptHash(password)) {
            return new StoredPassword(password, BCRYPT_ALGORITHM);
        }
        return new StoredPassword(encode(password), BCRYPT_ALGORITHM);
    }

    public PasswordVerification verify(String rawPassword, String storedPassword) {
        if (!StringUtils.hasText(rawPassword) || !StringUtils.hasText(storedPassword)) {
            return new PasswordVerification(false, false);
        }
        if (isBcryptHash(storedPassword)) {
            return new PasswordVerification(passwordEncoder.matches(rawPassword, storedPassword), false);
        }
        // 兼容历史演示库明文密码，登录成功后会立即升级为 BCrypt。
        return new PasswordVerification(storedPassword.equals(rawPassword), storedPassword.equals(rawPassword));
    }

    public String resolveAlgorithm(String storedPassword) {
        return isBcryptHash(storedPassword) ? BCRYPT_ALGORITHM : LEGACY_PLAIN_ALGORITHM;
    }

    private boolean isBcryptHash(String password) {
        return StringUtils.hasText(password) && BCRYPT_PATTERN.matcher(password).matches();
    }

    public record PasswordVerification(boolean matched, boolean needsUpgrade) {
    }

    public record StoredPassword(String value, String algorithm) {
    }
}
