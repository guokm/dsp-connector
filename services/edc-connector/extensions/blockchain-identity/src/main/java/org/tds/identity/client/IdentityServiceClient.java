package org.tds.identity.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.eclipse.edc.spi.monitor.Monitor;
import org.eclipse.edc.spi.result.ServiceResult;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

public class IdentityServiceClient {
    private final Monitor monitor;
    private final boolean enabled;
    private final String baseUrl;
    private final String apiKey;
    private final Duration timeout;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public IdentityServiceClient(Monitor monitor, boolean enabled, String baseUrl, String apiKey, long timeoutMs) {
        this.monitor = monitor;
        this.enabled = enabled;
        this.baseUrl = trimTrailingSlash(baseUrl);
        this.apiKey = apiKey;
        this.timeout = Duration.ofMillis(Math.max(1000L, timeoutMs));
        this.httpClient = HttpClient.newBuilder().connectTimeout(this.timeout).build();
        this.objectMapper = new ObjectMapper().findAndRegisterModules();
    }

    public boolean isEnabled() {
        return enabled && baseUrl != null && !baseUrl.isBlank();
    }

    public ServiceResult<IdentityServiceStatus> getStatus() {
        if (!isEnabled()) {
            var status = new IdentityServiceStatus();
            status.setService("TDS Identity Issuer");
            status.setEnabled(false);
            status.setReady(false);
            status.setMessage("Identity service integration is disabled");
            return ServiceResult.success(status);
        }

        var result = proxyGet("/status", Map.of());
        if (result.failed()) {
            return ServiceResult.unexpected(nonBlank(result.getFailureDetail(), "Identity status request failed"));
        }

        var response = result.getContent();
        if (!response.successful()) {
            return ServiceResult.unexpected(extractError(response.body(), response.statusCode()));
        }

        try {
            return ServiceResult.success(objectMapper.readValue(response.body(), IdentityServiceStatus.class));
        } catch (Exception exception) {
            return ServiceResult.unexpected("Failed to parse identity status: " + describeException(exception));
        }
    }

    public ServiceResult<IdentityServiceHttpResponse> proxyGet(String path, Map<String, String> queryParams) {
        return send("GET", path, queryParams, null);
    }

    public ServiceResult<IdentityServiceHttpResponse> proxyPost(String path, Object payload) {
        return send("POST", path, Map.of(), payload);
    }

    public ServiceResult<IdentityProfileRecord> upsertProfile(Object payload) {
        var responseResult = proxyPost("/profiles", payload);
        return mapBody(responseResult, IdentityProfileRecord.class, "identity profile");
    }

    public ServiceResult<IdentityProfileRecord> getProfileByDid(String did) {
        if (did == null || did.isBlank()) {
            return ServiceResult.badRequest("did is required");
        }
        var responseResult = proxyGet("/profiles/by-did/" + encodePathSegment(did), Map.of());
        return mapBody(responseResult, IdentityProfileRecord.class, "identity profile");
    }

    public ServiceResult<IdentityProfileRecord> getProfileByParticipantId(String participantId) {
        if (participantId == null || participantId.isBlank()) {
            return ServiceResult.badRequest("participantId is required");
        }
        var responseResult = proxyGet("/profiles/by-participant/" + encodePathSegment(participantId), Map.of());
        return mapBody(responseResult, IdentityProfileRecord.class, "identity profile");
    }

    public ServiceResult<IdentityCredentialRecord> issueCredential(Object payload) {
        var responseResult = proxyPost("/credentials/issue", payload);
        return mapBody(responseResult, IdentityCredentialRecord.class, "identity credential");
    }

    public ServiceResult<IdentityCredentialRecord> getLatestActiveCredential(String did, String participantId) {
        var responseResult = proxyGet("/credentials/latest-active", Map.of(
                "did", nonBlank(did, ""),
                "participantId", nonBlank(participantId, "")
        ));
        return mapBody(responseResult, IdentityCredentialRecord.class, "identity credential");
    }

    private <T> ServiceResult<T> mapBody(ServiceResult<IdentityServiceHttpResponse> responseResult, Class<T> type, String label) {
        if (responseResult.failed()) {
            return ServiceResult.unexpected(nonBlank(responseResult.getFailureDetail(), "Identity " + label + " request failed"));
        }

        var response = responseResult.getContent();
        if (!response.successful()) {
            return ServiceResult.unexpected(extractError(response.body(), response.statusCode()));
        }

        try {
            return ServiceResult.success(objectMapper.readValue(response.body(), type));
        } catch (Exception exception) {
            return ServiceResult.unexpected("Failed to parse " + label + ": " + describeException(exception));
        }
    }

    private ServiceResult<IdentityServiceHttpResponse> send(String method, String path, Map<String, String> queryParams, Object payload) {
        if (!isEnabled()) {
            return ServiceResult.unexpected("Identity service integration is disabled");
        }

        try {
            var requestBuilder = HttpRequest.newBuilder()
                    .uri(buildUri(path, queryParams))
                    .timeout(timeout)
                    .header("Accept", "application/json");

            if (apiKey != null && !apiKey.isBlank()) {
                requestBuilder.header("x-api-key", apiKey);
            }

            if ("POST".equalsIgnoreCase(method)) {
                var requestBody = payload == null ? "" : objectMapper.writeValueAsString(payload);
                requestBuilder.header("Content-Type", "application/json");
                requestBuilder.POST(HttpRequest.BodyPublishers.ofString(requestBody));
            } else {
                requestBuilder.GET();
            }

            var response = httpClient.send(requestBuilder.build(), HttpResponse.BodyHandlers.ofString());
            return ServiceResult.success(new IdentityServiceHttpResponse(response.statusCode(), response.body()));
        } catch (Exception exception) {
            var errorDetail = "Identity service call failed for " + method + " " + nonBlank(path, "/")
                    + ": " + describeException(exception);
            monitor.warning("[IdentityService] " + errorDetail);
            return ServiceResult.unexpected(errorDetail);
        }
    }

    private URI buildUri(String path, Map<String, String> queryParams) {
        var resolvedPath = path == null ? "" : path;
        var builder = new StringBuilder(baseUrl);
        if (!resolvedPath.startsWith("/")) {
            builder.append('/');
        }
        builder.append(resolvedPath);

        var params = new LinkedHashMap<String, String>();
        if (queryParams != null) {
            for (var entry : queryParams.entrySet()) {
                if (entry.getValue() != null && !entry.getValue().isBlank()) {
                    params.put(entry.getKey(), entry.getValue());
                }
            }
        }

        if (!params.isEmpty()) {
            builder.append('?');
            boolean first = true;
            for (var entry : params.entrySet()) {
                if (!first) {
                    builder.append('&');
                }
                first = false;
                builder.append(URLEncoder.encode(entry.getKey(), StandardCharsets.UTF_8));
                builder.append('=');
                builder.append(URLEncoder.encode(entry.getValue(), StandardCharsets.UTF_8));
            }
        }
        return URI.create(builder.toString());
    }

    private String extractError(String body, int statusCode) {
        if (body != null && !body.isBlank()) {
            try {
                JsonNode root = objectMapper.readTree(body);
                if (root.hasNonNull("error")) {
                    return root.get("error").asText();
                }
                if (root.hasNonNull("message")) {
                    return root.get("message").asText();
                }
            } catch (Exception ignored) {
                // Keep raw body below.
            }
            return "Identity service returned " + statusCode + ": " + body;
        }
        return "Identity service returned " + statusCode;
    }

    private String trimTrailingSlash(String value) {
        if (value == null) {
            return "";
        }
        var result = value.trim();
        while (result.endsWith("/")) {
            result = result.substring(0, result.length() - 1);
        }
        return result;
    }

    private String describeException(Throwable exception) {
        var message = exception.getMessage();
        if (message != null && !message.isBlank()) {
            return exception.getClass().getSimpleName() + ": " + message;
        }
        var cause = exception.getCause();
        if (cause != null && cause.getMessage() != null && !cause.getMessage().isBlank()) {
            return exception.getClass().getSimpleName() + " (" + cause.getClass().getSimpleName() + "): " + cause.getMessage();
        }
        return exception.getClass().getSimpleName();
    }

    private String encodePathSegment(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private String nonBlank(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }
}
