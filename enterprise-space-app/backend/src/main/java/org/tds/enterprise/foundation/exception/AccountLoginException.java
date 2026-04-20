package org.tds.enterprise.foundation.exception;

import java.time.LocalDateTime;

/**
 * 登录失败异常，携带可审计的失败原因和锁定时间。
 */
public class AccountLoginException extends BusinessException {
    private final String reasonCode;
    private final LocalDateTime lockedUntil;

    public AccountLoginException(String message, String reasonCode, LocalDateTime lockedUntil) {
        super(message);
        this.reasonCode = reasonCode;
        this.lockedUntil = lockedUntil;
    }

    public String reasonCode() {
        return reasonCode;
    }

    public LocalDateTime lockedUntil() {
        return lockedUntil;
    }
}
