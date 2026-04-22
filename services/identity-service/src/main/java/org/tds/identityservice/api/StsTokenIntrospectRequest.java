package org.tds.identityservice.api;

public record StsTokenIntrospectRequest(
        String token,
        String audience,
        String scope) {
}
