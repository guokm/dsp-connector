package org.tds.market.domain.application;

import java.time.LocalDateTime;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "tds.market.identity-credential.mode", havingValue = "local", matchIfMissing = true)
public class LocalIdentityCredentialClient implements IdentityCredentialClient {
    @Override
    public CredentialIssueResult issue(CredentialIssueCommand command) {
        var now = LocalDateTime.now();
        return new CredentialIssueResult(
                "vc-subject-" + command.subjectAccountId().replaceAll("[^a-zA-Z0-9-]", "-") + "-" + java.util.UUID.randomUUID().toString().substring(0, 8),
                "VALID",
                "VALID",
                now,
                now.plusDays(180),
                "local-identity");
    }

    @Override
    public CredentialStatusResult revoke(String credentialId) {
        return new CredentialStatusResult(credentialId, "REVOKED", "REVOKED", "local-identity");
    }

    @Override
    public CredentialStatusResult verify(String accountId, String subjectId, String credentialType) {
        return new CredentialStatusResult("", "VALID", "VALID", "local-identity");
    }

    @Override
    public String mode() {
        return "local";
    }
}
