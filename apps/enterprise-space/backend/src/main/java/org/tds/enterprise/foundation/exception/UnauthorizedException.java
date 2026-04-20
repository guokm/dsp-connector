package org.tds.enterprise.foundation.exception;

/**
 * 未登录或会话失效异常。
 */
public class UnauthorizedException extends RuntimeException {
    public UnauthorizedException(String message) {
        super(message);
    }
}
