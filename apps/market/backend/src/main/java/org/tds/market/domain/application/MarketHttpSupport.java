package org.tds.market.domain.application;

import java.net.URI;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

final class MarketHttpSupport {
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final ParameterizedTypeReference<Map<String, Object>> MAP_TYPE = new ParameterizedTypeReference<>() {
    };

    private MarketHttpSupport() {
    }

    static Map<String, Object> getForMap(RestClient restClient, String url, String authHeader, String authToken) {
        var body = restClient.get()
                .uri(url)
                .headers(headers -> applyAuth(headers, authHeader, authToken))
                .retrieve()
                .body(MAP_TYPE);
        return body == null ? Map.of() : body;
    }

    static Map<String, Object> postForMap(RestClient restClient, String url, Object payload, String authHeader, String authToken) {
        var body = restClient.post()
                .uri(url)
                .headers(headers -> applyAuth(headers, authHeader, authToken))
                .body(payload)
                .retrieve()
                .body(MAP_TYPE);
        return body == null ? Map.of() : body;
    }

    static String absoluteUrl(String baseUrl, String path) {
        if (!StringUtils.hasText(path)) {
            throw new IllegalStateException("HTTP integration path is required");
        }
        if (path.startsWith("http://") || path.startsWith("https://")) {
            return path;
        }
        if (!StringUtils.hasText(baseUrl)) {
            throw new IllegalStateException("HTTP integration baseUrl is required for path " + path);
        }
        var normalizedBase = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        var normalizedPath = path.startsWith("/") ? path : "/" + path;
        return normalizedBase + normalizedPath;
    }

    static String text(Map<String, Object> source, String... keys) {
        for (String key : keys) {
            var value = source.get(key);
            if (value != null && StringUtils.hasText(String.valueOf(value))) {
                return String.valueOf(value);
            }
        }
        return "";
    }

    static String json(Object source) {
        try {
            return OBJECT_MAPPER.writeValueAsString(source == null ? Map.of() : source);
        } catch (Exception ex) {
            return "{}";
        }
    }

    static List<String> stringItems(Map<String, Object> response, String key) {
        var value = response.get(key);
        if (value instanceof List<?> list) {
            return list.stream().map(String::valueOf).filter(StringUtils::hasText).toList();
        }
        if (value instanceof String text && StringUtils.hasText(text)) {
            return List.of(text.split(",")).stream().map(String::trim).filter(StringUtils::hasText).toList();
        }
        return List.of();
    }

    @SuppressWarnings("unchecked")
    static List<Map<String, Object>> items(Map<String, Object> response) {
        for (String key : List.of("items", "assets", "datasets", "dcat:dataset")) {
            var value = response.get(key);
            if (value instanceof List<?> list) {
                var items = new ArrayList<Map<String, Object>>();
                for (Object item : list) {
                    if (item instanceof Map<?, ?> map) {
                        items.add((Map<String, Object>) map);
                    }
                }
                return items;
            }
            if (value instanceof Map<?, ?> map) {
                return List.of((Map<String, Object>) map);
            }
        }
        return List.of(response);
    }

    static LocalDateTime dateTime(Map<String, Object> source, String key) {
        var value = text(source, key);
        if (!StringUtils.hasText(value)) {
            return null;
        }
        try {
            return LocalDateTime.parse(value);
        } catch (RuntimeException ignored) {
            try {
                return OffsetDateTime.parse(value).toLocalDateTime();
            } catch (RuntimeException ignoredAgain) {
                return Instant.parse(value).atZone(ZoneId.systemDefault()).toLocalDateTime();
            }
        }
    }

    static URI uriWithQuery(String url, Map<String, String> query) {
        var builder = org.springframework.web.util.UriComponentsBuilder.fromUriString(url);
        query.forEach((key, value) -> {
            if (StringUtils.hasText(value)) {
                builder.queryParam(key, value);
            }
        });
        return builder.build(true).toUri();
    }

    private static void applyAuth(HttpHeaders headers, String authHeader, String authToken) {
        if (!StringUtils.hasText(authHeader) || !StringUtils.hasText(authToken)) {
            return;
        }
        if ("Authorization".equalsIgnoreCase(authHeader) && !authToken.startsWith("Bearer ")) {
            headers.setBearerAuth(authToken);
            return;
        }
        headers.set(authHeader, authToken);
    }
}
