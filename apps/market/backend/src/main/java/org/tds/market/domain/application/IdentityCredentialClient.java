package org.tds.market.domain.application;

import java.time.LocalDateTime;

public interface IdentityCredentialClient {
    CredentialIssueResult issue(CredentialIssueCommand command);

    CredentialStatusResult revoke(String credentialId);

    CredentialStatusResult verify(String accountId, String subjectId, String credentialType);

    String mode();

    record CredentialIssueCommand(
            String issuerOrgId,
            String issuerDid,
            String subjectAccountId,
            String subjectOrgId,
            String subjectDid,
            String credentialType) {
    }

    record CredentialIssueResult(
            String credentialId,
            String credentialStatus,
            String verifyStatus,
            LocalDateTime issuedAt,
            LocalDateTime expiresAt,
            String traceId) {
    }

    record CredentialStatusResult(
            String credentialId,
            String status,
            String verifyStatus,
            String traceId) {
    }
}
