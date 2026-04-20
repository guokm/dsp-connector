package org.tds.wallet.client;

public record WalletServiceHttpResponse(int statusCode, String body) {
    public boolean successful() {
        return statusCode >= 200 && statusCode < 300;
    }
}
