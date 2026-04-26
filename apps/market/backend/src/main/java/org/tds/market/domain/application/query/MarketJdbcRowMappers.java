package org.tds.market.domain.application.query;

import static org.tds.market.domain.model.MarketModels.AuditRecord;
import static org.tds.market.domain.model.MarketModels.BillingRecord;
import static org.tds.market.domain.model.MarketModels.CredentialSnapshot;
import static org.tds.market.domain.model.MarketModels.ExchangeExecution;
import static org.tds.market.domain.model.MarketModels.IdempotencyRecord;
import static org.tds.market.domain.model.MarketModels.ListingSyncRecord;
import static org.tds.market.domain.model.MarketModels.MarketListing;
import static org.tds.market.domain.model.MarketModels.MarketOrder;
import static org.tds.market.domain.model.MarketModels.OutboxEvent;
import static org.tds.market.domain.model.MarketModels.PlatformAccount;
import static org.tds.market.domain.model.MarketModels.RetryTask;
import static org.tds.market.domain.model.MarketModels.StsGrantSnapshot;
import static org.tds.market.domain.model.MarketModels.SubjectContext;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.util.StringUtils;

final class MarketJdbcRowMappers {
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private MarketJdbcRowMappers() {
    }

    static PlatformAccount account(ResultSet rs, int rowNum) throws SQLException {
        return new PlatformAccount(
                rs.getString("account_id"),
                rs.getString("login_name"),
                rs.getString("phone"),
                rs.getString("email"),
                rs.getString("display_name"),
                rs.getString("account_type"),
                rs.getString("real_name_status"),
                rs.getString("status"));
    }

    static SubjectContext subjectContext(ResultSet rs, int rowNum) throws SQLException {
        return new SubjectContext(
                rs.getString("context_id"),
                rs.getString("subject_type"),
                rs.getString("subject_org_id"),
                rs.getString("display_name"),
                rs.getString("connector_id"),
                stringArray(rs.getString("roles_json")));
    }

    static org.tds.market.domain.model.MarketModels.AuthSession session(ResultSet rs, int rowNum) throws SQLException {
        return new org.tds.market.domain.model.MarketModels.AuthSession(
                rs.getString("session_id"),
                rs.getString("account_id"),
                rs.getString("token_fingerprint"),
                rs.getString("status"),
                localDateTime(rs, "issued_at"),
                localDateTime(rs, "expires_at"));
    }

    static MarketListing listing(ResultSet rs, int rowNum) throws SQLException {
        return new MarketListing(
                rs.getString("listing_id"),
                rs.getString("global_asset_key"),
                rs.getString("provider_org_id"),
                rs.getString("provider_org_name"),
                rs.getString("provider_connector_id"),
                rs.getString("provider_did"),
                rs.getString("asset_id"),
                rs.getString("title"),
                rs.getString("description"),
                rs.getString("theme_domain"),
                stringArray(rs.getString("tags_json")),
                rs.getString("sensitivity_level"),
                rs.getString("sample_summary"),
                fieldSummary(rs.getString("field_summary_json")),
                rs.getString("policy_summary"),
                rs.getString("pricing_mode"),
                rs.getString("apply_mode"),
                rs.getString("visibility"),
                rs.getString("listing_status"),
                localDateTime(rs, "catalog_synced_at"));
    }

    static MarketOrder order(ResultSet rs, int rowNum) throws SQLException {
        return new MarketOrder(
                rs.getString("order_id"),
                rs.getString("listing_id"),
                rs.getString("asset_title"),
                rs.getString("provider_org_id"),
                rs.getString("provider_connector_id"),
                rs.getString("consumer_subject_type"),
                rs.getString("consumer_org_id"),
                rs.getString("consumer_org_name"),
                rs.getString("consumer_connector_id"),
                rs.getString("applicant_account_id"),
                rs.getString("applicant_name"),
                rs.getString("usage_purpose"),
                rs.getString("delivery_mode"),
                rs.getString("approval_status"),
                rs.getString("trust_status"),
                rs.getString("exchange_status"),
                rs.getString("billing_status"),
                rs.getString("sts_grant_id"),
                localDateTime(rs, "created_at"),
                localDateTime(rs, "updated_at"));
    }

    static CredentialSnapshot credential(ResultSet rs, int rowNum) throws SQLException {
        return new CredentialSnapshot(
                rs.getString("subject_type"),
                rs.getString("subject_id"),
                rs.getString("did"),
                rs.getString("credential_id"),
                rs.getString("credential_type"),
                rs.getString("issuer_did"),
                rs.getString("credential_status"),
                rs.getString("verify_status"),
                localDateTime(rs, "issued_at"),
                localDateTime(rs, "expires_at"));
    }

    static StsGrantSnapshot stsGrant(ResultSet rs, int rowNum) throws SQLException {
        return new StsGrantSnapshot(
                rs.getString("grant_id"),
                rs.getString("subject_account_id"),
                rs.getString("subject_org_id"),
                rs.getString("connector_id"),
                rs.getString("asset_id"),
                rs.getString("listing_id"),
                rs.getString("order_id"),
                rs.getString("audience"),
                rs.getString("scope"),
                rs.getString("token_fingerprint"),
                rs.getString("status"),
                localDateTime(rs, "issued_at"),
                localDateTime(rs, "expires_at"));
    }

    static BillingRecord billing(ResultSet rs, int rowNum) throws SQLException {
        return new BillingRecord(
                rs.getString("billing_id"),
                rs.getString("order_id"),
                rs.getString("payer_subject_type"),
                rs.getString("payer_org_id"),
                rs.getString("payer_account_id"),
                rs.getString("payee_org_id"),
                rs.getBigDecimal("amount"),
                rs.getString("currency"),
                rs.getString("billing_status"),
                rs.getString("wallet_settlement_id"),
                localDateTime(rs, "created_at"));
    }

    static AuditRecord audit(ResultSet rs, int rowNum) throws SQLException {
        return new AuditRecord(
                rs.getString("audit_id"),
                rs.getString("request_id"),
                rs.getString("account_id"),
                rs.getString("org_id"),
                rs.getString("operation_type"),
                rs.getString("business_type"),
                rs.getString("business_id"),
                rs.getString("result"),
                rs.getString("detail"),
                localDateTime(rs, "created_at"));
    }

    static ListingSyncRecord listingSyncRecord(ResultSet rs, int rowNum) throws SQLException {
        return new ListingSyncRecord(
                rs.getString("sync_record_id"),
                rs.getString("source_event_id"),
                rs.getString("schema_version"),
                rs.getString("source_system"),
                rs.getString("source_tenant_id"),
                rs.getString("source_asset_draft_id"),
                rs.getString("source_publish_order_id"),
                rs.getObject("asset_version", Integer.class),
                rs.getString("listing_id"),
                rs.getString("payload_hash"),
                rs.getString("sync_status"),
                rs.getString("error_message"),
                localDateTime(rs, "received_at"),
                localDateTime(rs, "processed_at"));
    }

    static OutboxEvent outboxEvent(ResultSet rs, int rowNum) throws SQLException {
        return new OutboxEvent(
                rs.getString("event_id"),
                rs.getString("event_type"),
                rs.getString("aggregate_type"),
                rs.getString("aggregate_id"),
                rs.getString("command_key"),
                jsonMap(rs.getString("payload_json")),
                rs.getString("status"),
                rs.getInt("retry_count"),
                localDateTime(rs, "next_retry_at"),
                rs.getString("error_message"),
                localDateTime(rs, "created_at"),
                localDateTime(rs, "updated_at"));
    }

    static RetryTask retryTask(ResultSet rs, int rowNum) throws SQLException {
        return new RetryTask(
                rs.getString("retry_task_id"),
                rs.getString("event_id"),
                rs.getString("command_key"),
                rs.getString("task_type"),
                rs.getString("retry_status"),
                rs.getInt("retry_count"),
                rs.getString("error_message"),
                localDateTime(rs, "created_at"),
                localDateTime(rs, "next_retry_at"));
    }

    static IdempotencyRecord idempotency(ResultSet rs, int rowNum) throws SQLException {
        return new IdempotencyRecord(
                rs.getString("idempotency_key"),
                rs.getString("business_type"),
                rs.getString("business_id"),
                rs.getString("payload_hash"),
                rs.getString("status"),
                localDateTime(rs, "created_at"),
                localDateTime(rs, "updated_at"));
    }

    static ExchangeExecution exchangeExecution(ResultSet rs, int rowNum) throws SQLException {
        return new ExchangeExecution(
                rs.getString("execution_id"),
                rs.getString("order_id"),
                rs.getString("negotiation_id"),
                rs.getString("contract_agreement_id"),
                rs.getString("transfer_id"),
                rs.getString("provider_connector_id"),
                rs.getString("consumer_connector_id"),
                rs.getString("exchange_status"),
                rs.getString("error_message"),
                localDateTime(rs, "started_at"),
                localDateTime(rs, "completed_at"));
    }

    private static LocalDateTime localDateTime(ResultSet rs, String column) throws SQLException {
        var value = rs.getObject(column);
        if (value instanceof LocalDateTime localDateTime) {
            return localDateTime;
        }
        if (value instanceof java.sql.Timestamp timestamp) {
            return timestamp.toLocalDateTime();
        }
        return value == null ? null : LocalDateTime.parse(String.valueOf(value).replace(' ', 'T'));
    }

    private static List<String> stringArray(String json) {
        if (!StringUtils.hasText(json) || "[]".equals(json.trim())) {
            return List.of();
        }
        try {
            return OBJECT_MAPPER.readValue(json, new TypeReference<>() {
            });
        } catch (Exception ex) {
            return List.of();
        }
    }

    private static List<Map<String, String>> fieldSummary(String json) {
        if (!StringUtils.hasText(json) || "[]".equals(json.trim())) {
            return defaultFields();
        }
        try {
            return OBJECT_MAPPER.readValue(json, new TypeReference<>() {
            });
        } catch (Exception ex) {
            return defaultFields();
        }
    }

    private static Map<String, Object> jsonMap(String json) {
        if (!StringUtils.hasText(json)) {
            return new LinkedHashMap<>();
        }
        try {
            return OBJECT_MAPPER.readValue(json, new TypeReference<>() {
            });
        } catch (Exception ex) {
            return new LinkedHashMap<>();
        }
    }

    private static List<Map<String, String>> defaultFields() {
        return List.of(
                new LinkedHashMap<>(Map.of("name", "subjectId", "type", "STRING", "level", "L1", "description", "主体编号")),
                new LinkedHashMap<>(Map.of("name", "score", "type", "DECIMAL", "level", "L2", "description", "评分或指数")),
                new LinkedHashMap<>(Map.of("name", "updatedAt", "type", "DATETIME", "level", "L1", "description", "更新时间")));
    }
}
