package org.tds.enterprise.foundation.integration.client;

import org.springframework.stereotype.Component;
import org.tds.sdk.TdsTypedSpaceClient;

@Component
public class TdsWalletClient {
    private final TdsTypedSpaceClient client;

    public TdsWalletClient(TdsTypedSpaceClient client) {
        this.client = client;
    }

    public TdsTypedSpaceClient.WalletAccountRecord upsertWallet(TdsTypedSpaceClient.WalletAccountRequest request) {
        return client.upsertWallet(request);
    }

    public TdsTypedSpaceClient.WalletAccountRecord getWallet(TdsTypedSpaceClient.WalletLookupRequest request) {
        return client.getWallet(request);
    }

    public TdsTypedSpaceClient.WalletSettlementListResponse listWalletSettlements(
            TdsTypedSpaceClient.WalletSettlementListRequest request) {
        return client.listWalletSettlements(request);
    }

    public TdsTypedSpaceClient.WalletSettlementRecord triggerWalletSettlement(
            TdsTypedSpaceClient.WalletSettlementTriggerRequest request) {
        return client.triggerWalletSettlement(request);
    }
}
