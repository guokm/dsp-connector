package org.tds.enterprise.foundation.api;

import jakarta.servlet.http.HttpServletRequest;

public final class ApiResponses {

    private ApiResponses() {
    }

    public static <T> ApiResponse<T> success(T data, HttpServletRequest request) {
        return new ApiResponse<>("SUCCESS", "OK", data, RequestIdFilter.requestId(request));
    }

    public static <T> ApiResponse<T> failure(String code, String message, T data, HttpServletRequest request) {
        return new ApiResponse<>(code, message, data, RequestIdFilter.requestId(request));
    }
}
