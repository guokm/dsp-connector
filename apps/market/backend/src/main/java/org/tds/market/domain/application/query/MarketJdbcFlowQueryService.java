package org.tds.market.domain.application.query;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.util.StringUtils;
import org.tds.market.domain.model.MarketModels.AuditRecord;
import org.tds.market.domain.model.MarketModels.BillingRecord;
import org.tds.market.domain.model.MarketModels.ExchangeExecution;
import org.tds.market.domain.model.MarketModels.IdempotencyRecord;
import org.tds.market.domain.model.MarketModels.PageResult;
import org.tds.market.domain.model.MarketModels.RetryTask;
import org.tds.market.domain.model.MarketModels.StsGrantSnapshot;

public class MarketJdbcFlowQueryService {
    private final JdbcTemplate jdbcTemplate;

    public MarketJdbcFlowQueryService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<RetryTask> retryTasks() {
        return jdbcTemplate.query("SELECT * FROM market_retry_task ORDER BY created_at DESC",
                MarketJdbcRowMappers::retryTask);
    }

    public IdempotencyRecord idempotencyByKey(String key) {
        var records = jdbcTemplate.query("""
                SELECT idempotency_key, business_type, business_id, payload_hash, status, created_at, updated_at
                FROM market_idempotency_record
                WHERE idempotency_key = ?
                """, MarketJdbcRowMappers::idempotency, key);
        return records.isEmpty() ? null : records.getFirst();
    }

    public StsGrantSnapshot stsGrantById(String grantId) {
        var grants = jdbcTemplate.query("SELECT * FROM market_sts_grant WHERE grant_id = ?",
                MarketJdbcRowMappers::stsGrant, grantId);
        return grants.isEmpty() ? null : grants.getFirst();
    }

    public StsGrantSnapshot activeGrantByOrderId(String orderId) {
        var grants = jdbcTemplate.query(
                "SELECT * FROM market_sts_grant WHERE order_id = ? AND status = 'ACTIVE' ORDER BY issued_at DESC",
                MarketJdbcRowMappers::stsGrant,
                orderId);
        return grants.isEmpty() ? null : grants.getFirst();
    }

    public List<StsGrantSnapshot> stsGrants() {
        return jdbcTemplate.query("SELECT * FROM market_sts_grant ORDER BY issued_at DESC",
                MarketJdbcRowMappers::stsGrant);
    }

    public List<StsGrantSnapshot> stsGrantsForAccount(String accountId, Collection<String> contextOrgIds) {
        var orgIds = sqlInValues(contextOrgIds);
        var args = new ArrayList<Object>();
        args.add(accountId);
        args.addAll(orgIds);
        return jdbcTemplate.query("SELECT * FROM market_sts_grant WHERE subject_account_id = ? OR subject_org_id IN (%s) ORDER BY issued_at DESC"
                .formatted(placeholders(orgIds)), MarketJdbcRowMappers::stsGrant, args.toArray());
    }

    public ExchangeExecution exchangeByOrderId(String orderId) {
        var executions = jdbcTemplate.query(
                """
                        SELECT execution_id, order_id, negotiation_id, contract_agreement_id, transfer_id,
                               provider_connector_id, consumer_connector_id, exchange_status, error_message,
                               started_at, completed_at
                        FROM market_exchange_execution
                        WHERE order_id = ?
                        """,
                MarketJdbcRowMappers::exchangeExecution,
                orderId);
        return executions.isEmpty() ? null : executions.getFirst();
    }

    public boolean billingExists(String orderId) {
        var count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM market_billing_record WHERE order_id = ?",
                Integer.class,
                orderId);
        return count != null && count > 0;
    }

    public PageResult<BillingRecord> billings(String keyword) {
        var items = jdbcTemplate.query("""
                SELECT * FROM market_billing_record
                WHERE (? IS NULL OR LOWER(billing_id) LIKE LOWER(CONCAT('%', ?, '%'))
                    OR LOWER(order_id) LIKE LOWER(CONCAT('%', ?, '%'))
                    OR LOWER(payer_org_id) LIKE LOWER(CONCAT('%', ?, '%'))
                    OR LOWER(payee_org_id) LIKE LOWER(CONCAT('%', ?, '%')))
                ORDER BY created_at DESC
                """, MarketJdbcRowMappers::billing, nullIfBlank(keyword), nullIfBlank(keyword), nullIfBlank(keyword), nullIfBlank(keyword), nullIfBlank(keyword));
        return new PageResult<>(items, items.size());
    }

    public PageResult<BillingRecord> billingsForAccount(String accountId, Collection<String> contextOrgIds) {
        var orgIds = sqlInValues(contextOrgIds);
        var args = new ArrayList<Object>();
        args.add(accountId);
        args.addAll(orgIds);
        var items = jdbcTemplate.query("SELECT * FROM market_billing_record WHERE payer_account_id = ? OR payer_org_id IN (%s) ORDER BY created_at DESC"
                .formatted(placeholders(orgIds)), MarketJdbcRowMappers::billing, args.toArray());
        return new PageResult<>(items, items.size());
    }

    public boolean deliveryExists(String orderId) {
        var count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM market_delivery_record WHERE order_id = ?",
                Integer.class,
                orderId);
        return count != null && count > 0;
    }

    public PageResult<AuditRecord> audits(String keyword) {
        var items = jdbcTemplate.query("""
                SELECT * FROM market_audit_record
                WHERE (? IS NULL OR LOWER(operation_type) LIKE LOWER(CONCAT('%', ?, '%'))
                    OR LOWER(business_type) LIKE LOWER(CONCAT('%', ?, '%'))
                    OR LOWER(business_id) LIKE LOWER(CONCAT('%', ?, '%'))
                    OR LOWER(detail) LIKE LOWER(CONCAT('%', ?, '%')))
                ORDER BY created_at DESC
                """, MarketJdbcRowMappers::audit, nullIfBlank(keyword), nullIfBlank(keyword), nullIfBlank(keyword), nullIfBlank(keyword), nullIfBlank(keyword));
        return new PageResult<>(items, items.size());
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
