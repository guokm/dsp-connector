package org.tds.market.domain.application.query;

import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.util.StringUtils;
import org.tds.market.domain.model.MarketModels.ListingSyncRecord;
import org.tds.market.domain.model.MarketModels.MarketListing;
import org.tds.market.domain.model.MarketModels.PageResult;

public class MarketJdbcListingQueryService {
    private final JdbcTemplate jdbcTemplate;

    public MarketJdbcListingQueryService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public PageResult<MarketListing> listings(String keyword, String status, String visibility) {
        var items = jdbcTemplate.query("""
                SELECT * FROM market_listing
                WHERE (? IS NULL OR LOWER(title) LIKE LOWER(CONCAT('%', ?, '%'))
                    OR LOWER(description) LIKE LOWER(CONCAT('%', ?, '%'))
                    OR LOWER(provider_org_name) LIKE LOWER(CONCAT('%', ?, '%'))
                    OR LOWER(asset_id) LIKE LOWER(CONCAT('%', ?, '%')))
                  AND (? IS NULL OR UPPER(listing_status) = UPPER(?))
                  AND (? IS NULL OR UPPER(visibility) = UPPER(?))
                ORDER BY catalog_synced_at DESC
                """, MarketJdbcRowMappers::listing, nullIfBlank(keyword), nullIfBlank(keyword), nullIfBlank(keyword), nullIfBlank(keyword), nullIfBlank(keyword),
                nullIfBlank(status), nullIfBlank(status), nullIfBlank(visibility), nullIfBlank(visibility));
        return new PageResult<>(items, items.size());
    }

    public MarketListing listingById(String listingId) {
        var items = jdbcTemplate.query("SELECT * FROM market_listing WHERE listing_id = ?",
                MarketJdbcRowMappers::listing, listingId);
        return items.isEmpty() ? null : items.getFirst();
    }

    public List<ListingSyncRecord> syncRecords() {
        return jdbcTemplate.query("SELECT * FROM market_listing_sync_record ORDER BY received_at DESC",
                MarketJdbcRowMappers::listingSyncRecord);
    }

    public ListingSyncRecord syncRecordByEventId(String sourceEventId) {
        var records = jdbcTemplate.query("SELECT * FROM market_listing_sync_record WHERE source_event_id = ?",
                MarketJdbcRowMappers::listingSyncRecord, sourceEventId);
        return records.isEmpty() ? null : records.getFirst();
    }

    public int maxAssetVersion(String sourceAssetDraftId) {
        var version = jdbcTemplate.queryForObject(
                "SELECT COALESCE(MAX(asset_version), 0) FROM market_listing_sync_record WHERE source_asset_draft_id = ?",
                Integer.class,
                sourceAssetDraftId);
        return version == null ? 0 : version;
    }

    public String payloadHash(String sourceAssetDraftId, int version) {
        var hashes = jdbcTemplate.query(
                "SELECT payload_hash FROM market_listing_sync_record WHERE source_asset_draft_id = ? AND asset_version = ? ORDER BY received_at DESC LIMIT 1",
                (rs, rowNum) -> rs.getString("payload_hash"),
                sourceAssetDraftId,
                version);
        return hashes.isEmpty() ? null : hashes.getFirst();
    }

    private String nullIfBlank(String value) {
        return StringUtils.hasText(value) ? value : null;
    }
}
