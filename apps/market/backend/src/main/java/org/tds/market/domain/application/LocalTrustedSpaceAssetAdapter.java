package org.tds.market.domain.application;

import java.util.LinkedHashMap;
import org.springframework.stereotype.Component;

@Component
public class LocalTrustedSpaceAssetAdapter implements TrustedSpaceAssetAdapter {
    @Override
    public AssetCreationResult createAsset(CreateAssetCommand command) {
        var metadata = new LinkedHashMap<String, Object>();
        metadata.put("commandKey", command.commandKey());
        metadata.put("listingId", command.listingId());
        metadata.put("providerOrgId", command.providerOrgId());
        metadata.put("providerConnectorId", command.providerConnectorId());
        metadata.put("detailUrl", command.detailUrl());
        metadata.put("mode", "mock");
        return new AssetCreationResult(
                "trusted-asset-" + command.listingId().replace("listing-", ""),
                "CREATED",
                "local trusted-space createAsset adapter created asset",
                metadata);
    }
}
