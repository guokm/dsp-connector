package org.tds.market.domain.application;

import java.time.LocalDateTime;
import java.util.Map;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.tds.market.app.config.MarketIntegrationProperties;

@Component
@ConditionalOnProperty(name = "tds.market.identity-credential.mode", havingValue = "real")
public class HttpIdentityCredentialClient implements IdentityCredentialClient {
    private final RestClient restClient = RestClient.create();
    private final MarketIntegrationProperties properties;

    public HttpIdentityCredentialClient(MarketIntegrationProperties properties) {
        this.properties = properties;
    }

    @Override
    public CredentialIssueResult issue(CredentialIssueCommand command) {
        var identity = properties.getIdentityCredential();
        var response = MarketHttpSupport.postForMap(restClient,
                MarketHttpSupport.absoluteUrl(identity.getBaseUrl(), identity.getIssuePath()),
                Map.of(
                        "issuerOrgId", command.issuerOrgId(),
                        "issuerDid", command.issuerDid(),
                        "subjectAccountId", command.subjectAccountId(),
                        "subjectOrgId", command.subjectOrgId(),
                        "subjectDid", command.subjectDid(),
                        "credentialType", command.credentialType()),
                identity.getAuthHeader(),
                identity.getAuthToken());
        var issuedAt = firstDate(response, "issuedAt", LocalDateTime.now());
        return new CredentialIssueResult(
                MarketHttpSupport.text(response, "credentialId", "vcId", "id"),
                firstText(MarketHttpSupport.text(response, "credentialStatus", "status"), "VALID"),
                firstText(MarketHttpSupport.text(response, "verifyStatus"), "VALID"),
                issuedAt,
                firstDate(response, "expiresAt", issuedAt.plusDays(180)),
                MarketHttpSupport.text(response, "traceId"));
    }

    @Override
    public CredentialStatusResult revoke(String credentialId) {
        var identity = properties.getIdentityCredential();
        var response = MarketHttpSupport.postForMap(restClient,
                MarketHttpSupport.absoluteUrl(identity.getBaseUrl(), identity.getRevokePath()),
                Map.of("credentialId", credentialId),
                identity.getAuthHeader(),
                identity.getAuthToken());
        return new CredentialStatusResult(
                credentialId,
                firstText(MarketHttpSupport.text(response, "status", "credentialStatus"), "REVOKED"),
                firstText(MarketHttpSupport.text(response, "verifyStatus"), "REVOKED"),
                MarketHttpSupport.text(response, "traceId"));
    }

    @Override
    public CredentialStatusResult verify(String accountId, String subjectId, String credentialType) {
        var identity = properties.getIdentityCredential();
        var response = MarketHttpSupport.postForMap(restClient,
                MarketHttpSupport.absoluteUrl(identity.getBaseUrl(), identity.getVerifyPath()),
                Map.of("accountId", accountId, "subjectId", subjectId, "credentialType", credentialType),
                identity.getAuthHeader(),
                identity.getAuthToken());
        return new CredentialStatusResult(
                MarketHttpSupport.text(response, "credentialId"),
                firstText(MarketHttpSupport.text(response, "status", "credentialStatus"), "UNKNOWN"),
                firstText(MarketHttpSupport.text(response, "verifyStatus"), "UNKNOWN"),
                MarketHttpSupport.text(response, "traceId"));
    }

    @Override
    public String mode() {
        return "real";
    }

    private LocalDateTime firstDate(Map<String, Object> response, String key, LocalDateTime fallback) {
        var value = MarketHttpSupport.dateTime(response, key);
        return value == null ? fallback : value;
    }

    private String firstText(String first, String second) {
        return org.springframework.util.StringUtils.hasText(first) ? first : second;
    }
}
