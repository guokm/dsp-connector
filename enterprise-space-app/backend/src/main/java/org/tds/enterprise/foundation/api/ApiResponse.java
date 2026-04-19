package org.tds.enterprise.foundation.api;

public record ApiResponse<T>(
        String code,
        String message,
        T data,
        String requestId
) {
}
