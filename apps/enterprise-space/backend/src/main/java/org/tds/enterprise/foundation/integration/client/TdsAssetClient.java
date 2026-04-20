package org.tds.enterprise.foundation.integration.client;

import org.springframework.stereotype.Component;
import org.tds.sdk.TdsTypedSpaceClient;

@Component
public class TdsAssetClient {
    private final TdsTypedSpaceClient client;

    public TdsAssetClient(TdsTypedSpaceClient client) {
        this.client = client;
    }

    public TdsTypedSpaceClient.PublishDataOfferingResponse publishDataOffering(
            TdsTypedSpaceClient.PublishDataOfferingRequest request) {
        return client.publishDataOffering(request);
    }
}
