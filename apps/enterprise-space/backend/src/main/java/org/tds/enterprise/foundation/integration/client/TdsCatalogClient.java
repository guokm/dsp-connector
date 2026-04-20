package org.tds.enterprise.foundation.integration.client;

import org.springframework.stereotype.Component;
import org.tds.sdk.TdsTypedSpaceClient;

@Component
public class TdsCatalogClient {
    private final TdsTypedSpaceClient client;

    public TdsCatalogClient(TdsTypedSpaceClient client) {
        this.client = client;
    }

    public TdsTypedSpaceClient.CatalogResponse requestCatalog(TdsTypedSpaceClient.CatalogRequest request) {
        return client.requestCatalog(request);
    }

    public TdsTypedSpaceClient.NodeSyncResponse syncNodes(TdsTypedSpaceClient.NodeSyncRequest request) {
        return client.syncNodes(request);
    }
}
