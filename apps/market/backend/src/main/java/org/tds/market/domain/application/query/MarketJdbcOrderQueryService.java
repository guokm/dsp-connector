package org.tds.market.domain.application.query;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.util.StringUtils;
import org.tds.market.domain.model.MarketModels.MarketOrder;
import org.tds.market.domain.model.MarketModels.OutboxEvent;
import org.tds.market.domain.model.MarketModels.PageResult;

public class MarketJdbcOrderQueryService {
    private final JdbcTemplate jdbcTemplate;

    public MarketJdbcOrderQueryService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public PageResult<MarketOrder> orders(String keyword) {
        var items = jdbcTemplate.query("""
                SELECT * FROM market_order
                WHERE (? IS NULL OR LOWER(order_id) LIKE LOWER(CONCAT('%', ?, '%'))
                    OR LOWER(asset_title) LIKE LOWER(CONCAT('%', ?, '%'))
                    OR LOWER(consumer_org_name) LIKE LOWER(CONCAT('%', ?, '%'))
                    OR LOWER(applicant_name) LIKE LOWER(CONCAT('%', ?, '%')))
                ORDER BY updated_at DESC
                """, MarketJdbcRowMappers::order, nullIfBlank(keyword), nullIfBlank(keyword), nullIfBlank(keyword), nullIfBlank(keyword), nullIfBlank(keyword));
        return new PageResult<>(items, items.size());
    }

    public PageResult<MarketOrder> ordersForAccount(String accountId, Collection<String> contextOrgIds, String keyword) {
        var orgIds = sqlInValues(contextOrgIds);
        var args = new ArrayList<Object>();
        args.add(accountId);
        args.addAll(orgIds);
        for (int i = 0; i < 5; i++) {
            args.add(nullIfBlank(keyword));
        }
        var items = jdbcTemplate.query("""
                SELECT * FROM market_order
                WHERE (applicant_account_id = ? OR consumer_org_id IN (%s))
                  AND (? IS NULL OR LOWER(order_id) LIKE LOWER(CONCAT('%', ?, '%'))
                    OR LOWER(asset_title) LIKE LOWER(CONCAT('%', ?, '%'))
                    OR LOWER(consumer_org_name) LIKE LOWER(CONCAT('%', ?, '%'))
                    OR LOWER(applicant_name) LIKE LOWER(CONCAT('%', ?, '%')))
                ORDER BY updated_at DESC
                """.formatted(placeholders(orgIds)), MarketJdbcRowMappers::order, args.toArray());
        return new PageResult<>(items, items.size());
    }

    public List<MarketOrder> deliveredOrdersForAccount(String accountId, Collection<String> contextOrgIds) {
        var orgIds = sqlInValues(contextOrgIds);
        var args = new ArrayList<Object>();
        args.add(accountId);
        args.addAll(orgIds);
        return jdbcTemplate.query("""
                SELECT o.*
                FROM market_delivery_record d
                JOIN market_order o ON o.order_id = d.order_id
                WHERE o.applicant_account_id = ? OR o.consumer_org_id IN (%s)
                ORDER BY d.created_at DESC
                """.formatted(placeholders(orgIds)), MarketJdbcRowMappers::order, args.toArray());
    }

    public MarketOrder orderById(String orderId) {
        var items = jdbcTemplate.query("SELECT * FROM market_order WHERE order_id = ?",
                MarketJdbcRowMappers::order, orderId);
        return items.isEmpty() ? null : items.getFirst();
    }

    public List<OutboxEvent> outboxEvents() {
        return jdbcTemplate.query("SELECT * FROM market_outbox_event ORDER BY created_at DESC",
                MarketJdbcRowMappers::outboxEvent);
    }

    public boolean outboxExists(String commandKey) {
        var count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM market_outbox_event WHERE command_key = ?",
                Integer.class,
                commandKey);
        return count != null && count > 0;
    }

    public OutboxEvent outboxByCommandKey(String commandKey) {
        var events = jdbcTemplate.query(
                "SELECT * FROM market_outbox_event WHERE command_key = ?",
                MarketJdbcRowMappers::outboxEvent,
                commandKey);
        return events.isEmpty() ? null : events.getFirst();
    }

    private List<String> sqlInValues(Collection<String> values) {
        if (values == null || values.isEmpty()) {
            return List.of("__none__");
        }
        return new ArrayList<>(values);
    }

    private String placeholders(Collection<?> values) {
        return values.stream().map(ignored -> "?").collect(Collectors.joining(","));
    }

    private String nullIfBlank(String value) {
        return StringUtils.hasText(value) ? value : null;
    }
}
