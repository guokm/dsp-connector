package org.tds.identityservice.api;

public record StsTokenRevokeRequest(
        String grantId,
        String token,
        String reason) {
}
