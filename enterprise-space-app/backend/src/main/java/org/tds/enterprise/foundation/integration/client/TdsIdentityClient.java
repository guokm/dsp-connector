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

    public TdsTypedSpaceClient.IdentityIssuerStatusResponse getIssuerStatus() {
        return client.getIdentityIssuerStatus();
    }

    public TdsTypedSpaceClient.DidRegistrationResponse resolveDid(String did) {
        return client.resolveDid(did);
    }

    public TdsTypedSpaceClient.IdentityProfileRecord upsertIdentityProfile(
            TdsTypedSpaceClient.IdentityProfileRequest request) {
        return client.upsertIdentityProfile(request);
    }

    public TdsTypedSpaceClient.IdentityCredentialRecord issueCredential(
            TdsTypedSpaceClient.IdentityCredentialIssueRequest request) {
        return client.issueIdentityCredential(request);
    }

    public TdsTypedSpaceClient.IdentityCredentialRecord getCredential(String credentialId) {
        return client.getIdentityCredential(credentialId);
    }

    public TdsTypedSpaceClient.IdentityCredentialRecord revokeCredential(
            String credentialId,
            TdsTypedSpaceClient.IdentityCredentialRevokeRequest request) {
        return client.revokeIdentityCredential(credentialId, request);
    }
}
