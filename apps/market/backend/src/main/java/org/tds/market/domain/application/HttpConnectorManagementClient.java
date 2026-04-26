package org.tds.market.domain.application;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.tds.market.app.config.MarketIntegrationProperties;
import org.tds.market.domain.model.MarketModels.MarketConnector;

@Component
@ConditionalOnProperty(name = "tds.market.connector-management.mode", havingValue = "real")
public class HttpConnectorManagementClient implements ConnectorManagementClient {
    private final RestClient restClient = RestClient.create();
    private final MarketIntegrationProperties properties;

    public HttpConnectorManagementClient(MarketIntegrationProperties properties) {
        this.properties = properties;
    }

    @Override
    public ConnectorHealthResult health(MarketConnector connector) {
        var management = properties.getConnectorManagement();
        var started = System.nanoTime();
        var response = MarketHttpSupport.getForMap(restClient,
                MarketHttpSupport.absoluteUrl(connector.managementBaseUrl(), management.getHealthPath()),
                management.getAuthHeader(),
                management.getAuthToken());
        var latency = (System.nanoTime() - started) / 1_000_000L;
        return new ConnectorHealthResult(
                firstText(MarketHttpSupport.text(response, "healthStatus", "status"), "ONLINE"),
                firstText(MarketHttpSupport.text(response, "trustStatus"), connector.trustStatus()),
                latency,
                firstText(MarketHttpSupport.text(response, "message"), "real connector management health checked"),
                MarketHttpSupport.stringItems(response, "capabilities"),
                response);
    }

    @Override
    public ConnectorChallengeResult challenge(MarketConnector connector, String challengeText) {
        return postChallenge(connector, properties.getConnectorManagement().getChallengePath(), challengeText);
    }

    @Override
    public ConnectorChallengeResult verifyChallenge(MarketConnector connector, String challengeText) {
        return postChallenge(connector, properties.getConnectorManagement().getVerifyChallengePath(), challengeText);
    }

    @Override
    public IdentityCredentialClient.CredentialIssueResult issueCredential(MarketConnector connector) {
        var management = properties.getConnectorManagement();
        var response = MarketHttpSupport.postForMap(restClient,
                MarketHttpSupport.absoluteUrl(connector.managementBaseUrl(), management.getCredentialIssuePath()),
                Map.of("connectorId", connector.connectorId(), "connectorDid", connector.connectorDid()),
                management.getAuthHeader(),
                management.getAuthToken());
        var issuedAt = firstDate(response, "issuedAt", LocalDateTime.now());
        return new IdentityCredentialClient.CredentialIssueResult(
                firstText(MarketHttpSupport.text(response, "credentialId", "vcId", "id"), "vc-connector-" + connector.connectorId()),
                firstText(MarketHttpSupport.text(response, "credentialStatus", "status"), "VALID"),
                firstText(MarketHttpSupport.text(response, "verifyStatus"), "VALID"),
                issuedAt,
                firstDate(response, "expiresAt", issuedAt.plusDays(180)),
                MarketHttpSupport.text(response, "traceId"));
    }

    @Override
    public IdentityCredentialClient.CredentialStatusResult verifyCredential(MarketConnector connector, String credentialId) {
        var management = properties.getConnectorManagement();
        var response = MarketHttpSupport.postForMap(restClient,
                MarketHttpSupport.absoluteUrl(connector.managementBaseUrl(), management.getCredentialVerifyPath()),
                Map.of("connectorId", connector.connectorId(), "credentialId", credentialId),
                management.getAuthHeader(),
                management.getAuthToken());
        return new IdentityCredentialClient.CredentialStatusResult(
                credentialId,
                firstText(MarketHttpSupport.text(response, "credentialStatus", "status"), "VALID"),
                firstText(MarketHttpSupport.text(response, "verifyStatus"), "VALID"),
                MarketHttpSupport.text(response, "traceId"));
    }

    @Override
    public String mode() {
        return "real";
    }

    private ConnectorChallengeResult postChallenge(MarketConnector connector, String path, String challengeText) {
        var management = properties.getConnectorManagement();
        var response = MarketHttpSupport.postForMap(restClient,
                MarketHttpSupport.absoluteUrl(connector.managementBaseUrl(), path),
                Map.of("connectorId", connector.connectorId(), "connectorDid", connector.connectorDid(), "challenge", challengeText),
                management.getAuthHeader(),
                management.getAuthToken());
        var verified = "true".equalsIgnoreCase(String.valueOf(response.getOrDefault("verified", response.getOrDefault("success", "false"))))
                || "VALID".equalsIgnoreCase(MarketHttpSupport.text(response, "status"));
        return new ConnectorChallengeResult(
                verified,
                firstText(MarketHttpSupport.text(response, "status"), verified ? "VALID" : "FAILED"),
                MarketHttpSupport.text(response, "traceId"),
                MarketHttpSupport.text(response, "message"));
    }

    private LocalDateTime firstDate(Map<String, Object> response, String key, LocalDateTime fallback) {
        var value = MarketHttpSupport.dateTime(response, key);
        return value == null ? fallback : value;
    }

    private String firstText(String first, String second) {
        return org.springframework.util.StringUtils.hasText(first) ? first : second;
    }
}
