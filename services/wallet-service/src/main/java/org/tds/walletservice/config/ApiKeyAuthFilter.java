package org.tds.walletservice.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Map;

@Component
public class ApiKeyAuthFilter extends OncePerRequestFilter {
    private final WalletProperties walletProperties;
    private final ObjectMapper objectMapper;

    public ApiKeyAuthFilter(WalletProperties walletProperties, ObjectMapper objectMapper) {
        this.walletProperties = walletProperties;
        this.objectMapper = objectMapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        var path = request.getRequestURI();
        return path == null || !path.startsWith("/api/wallet/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        var expected = walletProperties.getApiKey();
        if (expected == null || expected.isBlank()) {
            filterChain.doFilter(request, response);
            return;
        }

        var actual = request.getHeader("x-api-key");
        if (expected.equals(actual)) {
            filterChain.doFilter(request, response);
            return;
        }

        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getWriter(), Map.of(
                "error", "Invalid x-api-key",
                "requestId", response.getHeader(RequestTraceFilter.REQUEST_ID_HEADER)));
    }
}
