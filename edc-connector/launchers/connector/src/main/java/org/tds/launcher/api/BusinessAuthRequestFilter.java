package org.tds.launcher.api;

import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.util.LinkedHashMap;

/**
 * Business-facing auth is intentionally isolated from the EDC management auth layer:
 * management auth protects the management context, while this filter adds an extra
 * business subject check for the custom /tds/* endpoints when enterprise systems integrate.
 */
public class BusinessAuthRequestFilter implements ContainerRequestFilter {
    public static final String USER_ID_PROPERTY = "tds.businessAuth.userId";
    public static final String ORG_ID_PROPERTY = "tds.businessAuth.orgId";
    public static final String ROLES_PROPERTY = "tds.businessAuth.roles";
    public static final String CONNECTOR_ID_PROPERTY = "tds.businessAuth.connectorId";

    private final BusinessAuthConfiguration configuration;

    public BusinessAuthRequestFilter(BusinessAuthConfiguration configuration) {
        this.configuration = configuration;
    }

    @Override
    public void filter(ContainerRequestContext requestContext) {
        if (!configuration.isActive()) {
            return;
        }

        var requestPath = normalizePath(requestContext.getUriInfo().getPath());
        if (configuration.shouldSkip(requestPath)) {
            return;
        }

        switch (configuration.normalizedMode()) {
            case "header" -> validateHeaderMode(requestContext, requestPath);
            case "api-key" -> validateApiKeyMode(requestContext, requestPath);
            default -> abort(requestContext, Response.Status.INTERNAL_SERVER_ERROR,
                    "Unsupported business auth mode: " + configuration.mode());
        }
    }

    private void validateHeaderMode(ContainerRequestContext requestContext, String requestPath) {
        var userId = header(requestContext, configuration.userHeader());
        if (userId.isBlank()) {
            abort(requestContext, Response.Status.UNAUTHORIZED,
                    "Missing trusted business identity header: " + configuration.userHeader());
            return;
        }

        requestContext.setProperty(USER_ID_PROPERTY, userId);
        requestContext.setProperty(ORG_ID_PROPERTY, header(requestContext, configuration.orgHeader()));
        requestContext.setProperty(ROLES_PROPERTY, header(requestContext, configuration.rolesHeader()));
        requestContext.setProperty(CONNECTOR_ID_PROPERTY, header(requestContext, configuration.connectorHeader()));
        requestContext.setProperty("tds.businessAuth.path", requestPath);
    }

    private void validateApiKeyMode(ContainerRequestContext requestContext, String requestPath) {
        var configuredKey = configuration.apiKey();
        if (configuredKey.isBlank()) {
            abort(requestContext, Response.Status.INTERNAL_SERVER_ERROR,
                    "Business auth api-key mode is enabled but no api key is configured");
            return;
        }

        var incomingKey = header(requestContext, configuration.apiKeyHeader());
        if (!configuredKey.equals(incomingKey)) {
            abort(requestContext, Response.Status.UNAUTHORIZED,
                    "Invalid business api key header: " + configuration.apiKeyHeader());
            return;
        }

        requestContext.setProperty(USER_ID_PROPERTY, "api-key-client");
        requestContext.setProperty("tds.businessAuth.path", requestPath);
    }

    private void abort(ContainerRequestContext requestContext, Response.Status status, String message) {
        var body = new LinkedHashMap<String, Object>();
        body.put("message", message);
        body.put("type", "BusinessAuth");
        body.put("path", normalizePath(requestContext.getUriInfo().getPath()));
        body.put("mode", configuration.normalizedMode());
        requestContext.abortWith(Response.status(status)
                .type(MediaType.APPLICATION_JSON_TYPE)
                .entity(body)
                .build());
    }

    private String header(ContainerRequestContext requestContext, String name) {
        var value = requestContext.getHeaderString(name);
        return value == null ? "" : value.trim();
    }

    private String normalizePath(String value) {
        if (value == null || value.isBlank()) {
            return "/";
        }
        return value.startsWith("/") ? value : "/" + value;
    }
}
