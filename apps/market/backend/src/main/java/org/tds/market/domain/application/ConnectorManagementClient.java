package org.tds.market.domain.application;

import java.util.List;
import java.util.Map;
import org.tds.market.domain.model.MarketModels.MarketConnector;

public interface ConnectorManagementClient {
    ConnectorHealthResult health(MarketConnector connector);

    ConnectorChallengeResult challenge(MarketConnector connector, String challengeText);

    ConnectorChallengeResult verifyChallenge(MarketConnector connector, String challengeText);

    IdentityCredentialClient.CredentialIssueResult issueCredential(MarketConnector connector);

    IdentityCredentialClient.CredentialStatusResult verifyCredential(MarketConnector connector, String credentialId);

    String mode();

    record ConnectorHealthResult(
            String healthStatus,
            String trustStatus,
            long latencyMs,
            String message,
            List<String> capabilities,
            Map<String, Object> metadata) {
    }

    record ConnectorChallengeResult(
            boolean verified,
            String status,
            String traceId,
            String message) {
    }
}
