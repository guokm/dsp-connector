package org.tds.market.domain.application;

import java.time.LocalDateTime;
import java.util.Map;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.tds.market.app.config.MarketIntegrationProperties;
import org.tds.market.domain.model.MarketModels.LoginRequest;

@Component
@ConditionalOnProperty(name = "tds.market.account-access.auth-mode", havingValue = "iam")
public class HttpIdentityAuthClient implements IdentityAuthClient {
    private final RestClient restClient = RestClient.create();
    private final MarketIntegrationProperties properties;

    public HttpIdentityAuthClient(MarketIntegrationProperties properties) {
        this.properties = properties;
    }

    @Override
    public AuthResult authenticate(LoginRequest request) {
        var access = properties.getAccountAccess();
        var payload = new java.util.LinkedHashMap<String, Object>();
        payload.put("loginName", request.loginName());
        payload.put("password", request.password());
        payload.put("verificationCode", request.verificationCode());
        payload.put("loginChannel", request.loginChannel());
        var response = MarketHttpSupport.postForMap(restClient,
                MarketHttpSupport.absoluteUrl(access.getBaseUrl(), access.getIamLoginPath()),
                payload,
                access.getAuthHeader(),
                access.getAuthToken());
        var authenticated = "true".equalsIgnoreCase(String.valueOf(response.getOrDefault("authenticated", response.getOrDefault("success", "false"))))
                || "ACTIVE".equalsIgnoreCase(MarketHttpSupport.text(response, "status"));
        return new AuthResult(
                authenticated,
                firstText(MarketHttpSupport.text(response, "loginName"), request.loginName()),
                MarketHttpSupport.text(response, "accountId", "sub", "subject"),
                MarketHttpSupport.text(response, "accessToken", "token"),
                firstDate(response, "expiresAt"),
                MarketHttpSupport.text(response, "reason", "message"));
    }

    @Override
    public AuthResult refresh(String token) {
        var access = properties.getAccountAccess();
        var response = MarketHttpSupport.postForMap(restClient,
                MarketHttpSupport.absoluteUrl(access.getBaseUrl(), access.getIamRefreshPath()),
                Map.of("token", token),
                access.getAuthHeader(),
                access.getAuthToken());
        return new AuthResult(
                true,
                MarketHttpSupport.text(response, "loginName"),
                MarketHttpSupport.text(response, "accountId", "sub", "subject"),
                MarketHttpSupport.text(response, "accessToken", "token"),
                firstDate(response, "expiresAt"),
                "iam-refresh");
    }

    @Override
    public String mode() {
        return "iam";
    }

    private LocalDateTime firstDate(Map<String, Object> response, String key) {
        var value = MarketHttpSupport.dateTime(response, key);
        return value == null ? LocalDateTime.now().plusHours(8) : value;
    }

    private String firstText(String first, String second) {
        return StringUtils.hasText(first) ? first : second;
    }
}
