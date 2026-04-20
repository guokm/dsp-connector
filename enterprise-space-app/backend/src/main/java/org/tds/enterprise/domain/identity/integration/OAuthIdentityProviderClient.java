package org.tds.enterprise.domain.identity.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.tds.enterprise.domain.identity.infrastructure.persistence.entity.LoginTicketEntity;
import org.tds.enterprise.domain.tenant.contract.vo.IdentitySourceVO;
import org.tds.enterprise.foundation.exception.BusinessException;

/**
 * OIDC / OAuth2 身份源客户端。
 */
@Component
public class OAuthIdentityProviderClient {
    private static final String DEFAULT_SCOPE = "openid profile email";

    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public OAuthIdentityProviderClient(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
    }

    public boolean supports(IdentitySourceVO identitySource) {
        return identitySource != null
                && ("OIDC".equalsIgnoreCase(identitySource.idpType()) || "OAUTH2".equalsIgnoreCase(identitySource.idpType()));
    }

    public String buildAuthorizationUrl(
            IdentitySourceVO identitySource,
            LoginTicketEntity ticket) {
        var config = IdentitySourceConfig.parse(identitySource.configurationSummary());
        if (config.mockMode()) {
            return null;
        }
        var authorizeUrl = config.require("authorizeUrl", "authorizeUrl");
        var params = new LinkedHashMap<String, String>();
        params.put("response_type", config.getOrDefault("responseType", "code"));
        params.put("client_id", config.require("clientId", "clientId"));
        params.put("redirect_uri", config.require("redirectUri", "redirectUri"));
        params.put("scope", config.getOrDefault("scope", DEFAULT_SCOPE));
        // state 直接使用一次性登录票据号，回调时可以完成 CSRF 防护和票据幂等校验。
        params.put("state", ticket.getTicketNo());
        putIfPresent(params, "audience", config.get("audience"));
        putIfPresent(params, "prompt", config.get("prompt"));
        return authorizeUrl + (authorizeUrl.contains("?") ? "&" : "?") + formEncode(params);
    }

    public ExternalIdentityProfile exchangeCodeForProfile(IdentitySourceVO identitySource, LoginTicketEntity ticket, String code) {
        if (!StringUtils.hasText(code)) {
            throw new BusinessException("身份源回调缺少授权码 code");
        }
        var config = IdentitySourceConfig.parse(identitySource.configurationSummary());
        var tokenJson = requestToken(config, code);
        var accessToken = text(tokenJson, "access_token");
        var idToken = text(tokenJson, "id_token");
        JsonNode profileJson = null;
        if (StringUtils.hasText(config.get("userInfoUrl")) && StringUtils.hasText(accessToken)) {
            profileJson = requestUserInfo(config.get("userInfoUrl"), accessToken);
        }
        if ((profileJson == null || profileJson.isMissingNode() || profileJson.isNull()) && StringUtils.hasText(idToken)) {
            profileJson = parseJwtPayload(idToken);
        }
        if (profileJson == null || profileJson.isMissingNode() || profileJson.isNull()) {
            throw new BusinessException("身份源未返回可识别的用户信息");
        }
        var externalUserCode = firstText(profileJson, "preferred_username", "username", "email", "sub");
        if (!StringUtils.hasText(externalUserCode)) {
            throw new BusinessException("身份源用户信息缺少 preferred_username/email/sub");
        }
        var displayName = firstText(profileJson, "name", "display_name", "nickname", "email", "sub");
        return new ExternalIdentityProfile(externalUserCode, displayName, text(profileJson, "email"), profileJson.toString());
    }

    private JsonNode requestToken(IdentitySourceConfig config, String code) {
        var params = new LinkedHashMap<String, String>();
        params.put("grant_type", "authorization_code");
        params.put("code", code);
        params.put("client_id", config.require("clientId", "clientId"));
        putIfPresent(params, "client_secret", config.get("clientSecret"));
        params.put("redirect_uri", config.require("redirectUri", "redirectUri"));
        var request = HttpRequest.newBuilder()
                .uri(URI.create(config.require("tokenUrl", "tokenUrl")))
                .timeout(Duration.ofSeconds(8))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(formEncode(params)))
                .build();
        return sendJsonRequest(request, "身份源令牌交换失败");
    }

    private JsonNode requestUserInfo(String userInfoUrl, String accessToken) {
        var request = HttpRequest.newBuilder()
                .uri(URI.create(userInfoUrl))
                .timeout(Duration.ofSeconds(8))
                .header("Authorization", "Bearer " + accessToken)
                .GET()
                .build();
        return sendJsonRequest(request, "身份源用户信息获取失败");
    }

    private JsonNode sendJsonRequest(HttpRequest request, String errorPrefix) {
        try {
            var response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new BusinessException(errorPrefix + "，HTTP " + response.statusCode() + "：" + shorten(response.body()));
            }
            return objectMapper.readTree(response.body());
        } catch (BusinessException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new BusinessException(errorPrefix + "：" + shorten(exception.getMessage()));
        }
    }

    private JsonNode parseJwtPayload(String jwtToken) {
        try {
            var parts = jwtToken.split("\\.");
            if (parts.length < 2) {
                return null;
            }
            var jsonBytes = Base64.getUrlDecoder().decode(parts[1]);
            return objectMapper.readTree(jsonBytes);
        } catch (Exception exception) {
            throw new BusinessException("身份源 id_token 解析失败：" + shorten(exception.getMessage()));
        }
    }

    private void putIfPresent(Map<String, String> params, String key, String value) {
        if (StringUtils.hasText(value)) {
            params.put(key, value);
        }
    }

    private String formEncode(Map<String, String> params) {
        var builder = new StringBuilder();
        for (var entry : params.entrySet()) {
            if (builder.length() > 0) {
                builder.append('&');
            }
            builder.append(URLEncoder.encode(entry.getKey(), StandardCharsets.UTF_8));
            builder.append('=');
            builder.append(URLEncoder.encode(entry.getValue(), StandardCharsets.UTF_8));
        }
        return builder.toString();
    }

    private String firstText(JsonNode jsonNode, String... fields) {
        for (var field : fields) {
            var value = text(jsonNode, field);
            if (StringUtils.hasText(value)) {
                return value;
            }
        }
        return null;
    }

    private String text(JsonNode jsonNode, String field) {
        if (jsonNode == null || !jsonNode.hasNonNull(field)) {
            return null;
        }
        var value = jsonNode.get(field).asText();
        return StringUtils.hasText(value) ? value : null;
    }

    private String shorten(String message) {
        if (!StringUtils.hasText(message)) {
            return "未知错误";
        }
        return message.length() > 240 ? message.substring(0, 240) : message;
    }
}
