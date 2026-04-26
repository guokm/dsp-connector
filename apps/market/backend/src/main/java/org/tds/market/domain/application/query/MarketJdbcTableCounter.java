package org.tds.market.domain.application.query;

import java.util.Set;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;

public class MarketJdbcTableCounter {
    private static final Set<String> TABLES = Set.of(
            "market_account",
            "market_listing",
            "market_order",
            "market_sts_grant",
            "market_delivery_record",
            "market_audit_record",
            "market_outbox_event",
            "market_retry_task",
            "market_listing_sync_record");

    private final JdbcTemplate jdbcTemplate;

    public MarketJdbcTableCounter(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public long count(String tableName, long fallback) {
        if (!TABLES.contains(tableName)) {
            return fallback;
        }
        try {
            var count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM " + tableName, Long.class);
            return count == null ? 0L : count;
        } catch (DataAccessException ex) {
            return fallback;
        }
    }
}
