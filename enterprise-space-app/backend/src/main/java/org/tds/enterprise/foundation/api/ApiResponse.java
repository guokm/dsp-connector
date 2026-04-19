package org.tds.enterprise.foundation.api;

import java.util.UUID;
import org.tds.enterprise.foundation.tenant.TenantContextHolder;

/**
 * 统一接口返回体。
 */
public record ApiResponse<T>(String code, String message, T data, String requestId) {

    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>("0", "success", data, resolveRequestId());
    }

    public static <T> ApiResponse<T> failure(String code, String message) {
        return new ApiResponse<>(code, message, null, resolveRequestId());
    }

    private static String resolveRequestId() {
        var context = TenantContextHolder.getOrDefault();
        if (context.requestId() != null && !context.requestId().isBlank()) {
            return context.requestId();
        }
        return UUID.randomUUID().toString();
    }
}
