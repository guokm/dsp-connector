package org.tds.market.domain.application;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.tds.market.domain.model.MarketModels.MarketConnector;

@Component
@ConditionalOnProperty(name = "tds.market.connector-management.mode", havingValue = "local", matchIfMissing = true)
public class LocalConnectorManagementClient implements ConnectorManagementClient {
    @Override
    public ConnectorHealthResult health(MarketConnector connector) {
        return new ConnectorHealthResult("ONLINE", connector.trustStatus(), 42L,
                "管理面、协议面和 Catalog 探测均可达", connector.capabilities(), Map.of("version", "local"));
    }

    @Override
    public ConnectorChallengeResult challenge(MarketConnector connector, String challengeText) {
        return new ConnectorChallengeResult(true, "CHALLENGE_CREATED", "local-connector", "challenge created");
    }

    @Override
    public ConnectorChallengeResult verifyChallenge(MarketConnector connector, String challengeText) {
        return new ConnectorChallengeResult(true, "VALID", "local-connector", "DID / endpoint control verified");
    }

    @Override
    public IdentityCredentialClient.CredentialIssueResult issueCredential(MarketConnector connector) {
        var now = LocalDateTime.now();
        return new IdentityCredentialClient.CredentialIssueResult(
                "vc-connector-" + connector.connectorId(),
                "VALID",
                "VALID",
                now,
                now.plusDays(180),
                "local-connector");
    }

    @Override
    public IdentityCredentialClient.CredentialStatusResult verifyCredential(MarketConnector connector, String credentialId) {
        return new IdentityCredentialClient.CredentialStatusResult(credentialId, "VALID", "VALID", "local-connector");
    }

    @Override
    public String mode() {
        return "local";
    }
}
