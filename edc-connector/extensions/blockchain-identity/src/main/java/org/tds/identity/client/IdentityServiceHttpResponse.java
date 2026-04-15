package org.tds.identity.client;

public record IdentityServiceHttpResponse(int statusCode, String body) {
    public boolean successful() {
        return statusCode >= 200 && statusCode < 300;
    }
}
