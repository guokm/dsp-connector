package org.tds.market.domain.application;

import java.util.Map;

public interface TrustedSpaceAssetAdapter {
    AssetCreationResult createAsset(CreateAssetCommand command);

    record CreateAssetCommand(
            String commandKey,
            String listingId,
            String title,
            String providerOrgId,
            String providerConnectorId,
            String detailUrl,
            Map<String, Object> metadata) {
    }

    record AssetCreationResult(
            String assetId,
            String status,
            String message,
            Map<String, Object> metadata) {
    }
}
