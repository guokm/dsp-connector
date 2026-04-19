package org.tds.enterprise.foundation.integration.client;

import org.springframework.stereotype.Component;
import org.tds.sdk.TdsTypedSpaceClient;

@Component
public class TdsIdentityClient {
    private final TdsTypedSpaceClient client;

    public TdsIdentityClient(TdsTypedSpaceClient client) {
        this.client = client;
    }

    public TdsTypedSpaceClient.DidRegistrationResponse registerDid(TdsTypedSpaceClient.DidRegistrationRequest request) {
        return client.registerDid(request);
    }

    public TdsTypedSpaceClient.IdentityProfileRecord upsertIdentityProfile(
            TdsTypedSpaceClient.IdentityProfileRequest request) {
        return client.upsertIdentityProfile(request);
    }
}
