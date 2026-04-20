package org.tds.sdk;

public class TdsSdkException extends RuntimeException {
    private final int statusCode;
    private final String responseBody;

    public TdsSdkException(String message) {
        this(message, 0, "");
    }

    public TdsSdkException(String message, Throwable cause) {
        super(message, cause);
        this.statusCode = 0;
        this.responseBody = "";
    }

    public TdsSdkException(String message, int statusCode, String responseBody) {
        super(message);
        this.statusCode = statusCode;
        this.responseBody = responseBody == null ? "" : responseBody;
    }

    public int getStatusCode() {
        return statusCode;
    }

    public String getResponseBody() {
        return responseBody;
    }
}
