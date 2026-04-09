package org.tds.warehouse;

import org.eclipse.edc.spi.result.Result;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Locale;
import java.util.Map;

public class HttpWarehouseQueryExecutor implements WarehouseQueryExecutor {
    private final HttpClient httpClient;

    public HttpWarehouseQueryExecutor() {
        this.httpClient = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).build();
    }

    @Override
    public boolean canHandle(WarehouseExecutionPlan executionPlan) {
        return executionPlan.mode() == WarehouseQueryMode.HTTP;
    }

    @Override
    public Result<WarehouseQueryResult> execute(WarehouseExecutionPlan executionPlan) {
        try {
            var resolvedEndpoint = renderTemplate(executionPlan.endpoint(), executionPlan.queryParameters(), true);
            var requestBuilder = HttpRequest.newBuilder(URI.create(resolvedEndpoint))
                    .timeout(Duration.ofSeconds(executionPlan.timeoutSeconds()));

            for (Map.Entry<String, String> header : executionPlan.headers().entrySet()) {
                requestBuilder.header(header.getKey(), renderTemplate(header.getValue(), executionPlan.queryParameters(), false));
            }

            var method = executionPlan.httpMethod().toUpperCase(Locale.ROOT);
            var bodyTemplate = executionPlan.bodyTemplate();
            if (bodyTemplate != null && !bodyTemplate.isBlank()) {
                var body = renderTemplate(bodyTemplate, executionPlan.queryParameters(), false);
                requestBuilder.method(method, HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8));
            } else if ("POST".equals(method) || "PUT".equals(method) || "PATCH".equals(method)) {
                requestBuilder.method(method, HttpRequest.BodyPublishers.noBody());
            } else {
                requestBuilder.method(method, HttpRequest.BodyPublishers.noBody());
            }

            HttpResponse<java.io.InputStream> response = httpClient.send(requestBuilder.build(), HttpResponse.BodyHandlers.ofInputStream());
            if (response.statusCode() >= 400) {
                return Result.failure("Warehouse HTTP query failed with status " + response.statusCode() + " for " + resolvedEndpoint);
            }

            var mediaType = response.headers().firstValue("Content-Type").orElse(executionPlan.mediaType());
            return Result.success(new WarehouseQueryResult(response.body(), executionPlan.assetId(), executionPlan.fileName(), mediaType,
                    method + " " + resolvedEndpoint, executionPlan.nodeDid(), executionPlan.transferType(),
                    executionPlan.rewardNodeAddress(), executionPlan.rewardNodeDid(),
                    executionPlan.connectorId(), executionPlan.connectorName(),
                    executionPlan.publisherUserId(), executionPlan.publisherOrgId(), executionPlan.ownerDeptId(), () -> {
                    }));
        } catch (Exception e) {
            return Result.failure("Failed to execute HTTP warehouse query: " + e.getMessage());
        }
    }

    private String renderTemplate(String template, java.util.List<String> parameters, boolean urlEncode) {
        String rendered = template;
        for (int index = 0; index < parameters.size(); index++) {
            String value = parameters.get(index);
            if (urlEncode) {
                value = URLEncoder.encode(value, StandardCharsets.UTF_8);
            }
            rendered = rendered.replace("${" + index + "}", value);
        }
        return rendered;
    }
}
