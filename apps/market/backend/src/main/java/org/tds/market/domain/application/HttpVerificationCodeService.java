package org.tds.market.domain.application;

import java.util.Map;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.tds.market.app.config.MarketIntegrationProperties;

@Component
@ConditionalOnProperty(name = "tds.market.account-access.verification-mode", havingValue = "sms")
public class HttpVerificationCodeService implements VerificationCodeService {
    private final RestClient restClient = RestClient.create();
    private final MarketIntegrationProperties properties;

    public HttpVerificationCodeService(MarketIntegrationProperties properties) {
        this.properties = properties;
    }

    @Override
    public boolean verify(String phone, String loginName, String code) {
        var access = properties.getAccountAccess();
        var response = MarketHttpSupport.postForMap(restClient,
                MarketHttpSupport.absoluteUrl(access.getBaseUrl(), access.getSmsVerifyPath()),
                Map.of("phone", phone, "loginName", loginName, "code", code),
                access.getAuthHeader(),
                access.getAuthToken());
        return "true".equalsIgnoreCase(String.valueOf(response.getOrDefault("valid", response.getOrDefault("success", "false"))))
                || "VALID".equalsIgnoreCase(MarketHttpSupport.text(response, "status"));
    }

    @Override
    public String mode() {
        return "sms";
    }
}
