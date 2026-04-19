package org.tds.enterprise.foundation.api;

import java.util.UUID;

public record ApiResponse<T>(String code, String message, T data, String requestId) {

    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>("0", "success", data, UUID.randomUUID().toString());
    }
}
