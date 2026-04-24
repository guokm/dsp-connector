package org.tds.market.domain.listing.infrastructure.persistence;

import java.util.List;
import org.tds.market.domain.model.MarketModels.ListingSyncRecord;
import org.tds.market.domain.model.MarketModels.MarketListing;

public interface MarketListingPersistence {
    MarketListing listingById(String listingId);

    List<MarketListing> listings(String keyword, String status, String visibility);

    void saveListing(MarketListing listing, ListingSource source);

    ListingSyncRecord syncRecordByEventId(String sourceEventId);

    List<ListingSyncRecord> syncRecords();

    int maxAssetVersion(String sourceAssetDraftId);

    String payloadHash(String sourceAssetDraftId, int assetVersion);

    void saveSyncRecord(ListingSyncRecord record);

    record ListingSource(
            String sourceSystem,
            String sourceTenantId,
            String sourceOrgId,
            String sourceAssetDraftId,
            String sourcePublishOrderId,
            Integer assetVersion,
            String payloadHash) {
    }
}
