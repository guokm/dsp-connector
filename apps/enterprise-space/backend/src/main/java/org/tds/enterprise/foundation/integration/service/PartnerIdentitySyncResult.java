package org.tds.enterprise.foundation.integration.service;

/**
 * 伙伴可信身份同步结果。
 */
public record PartnerIdentitySyncResult(
        String participantId,
        String did,
        String identityStatus,
        String credentialId,
        String issuerDid,
        String errorMessage) {

    public boolean success() {
        return errorMessage == null || errorMessage.isBlank();
    }
}
