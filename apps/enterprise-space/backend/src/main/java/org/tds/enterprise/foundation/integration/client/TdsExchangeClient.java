package org.tds.enterprise.foundation.integration.client;

import org.springframework.stereotype.Component;
import org.tds.sdk.TdsTypedSpaceClient;

@Component
public class TdsExchangeClient {
    private final TdsTypedSpaceClient client;

    public TdsExchangeClient(TdsTypedSpaceClient client) {
        this.client = client;
    }

    public TdsTypedSpaceClient.DataExchangeStartResponse startDataExchange(
            TdsTypedSpaceClient.DataExchangeStartRequest request) {
        return client.startDataExchange(request);
    }

    public TdsTypedSpaceClient.DataExchangeStatusResponse getExchangeStatus(
            TdsTypedSpaceClient.ExchangeStatusRequest request) {
        return client.getExchangeStatus(request);
    }
}
