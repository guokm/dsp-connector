package org.tds.enterprise.foundation.ops;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.tds.enterprise.foundation.ops.contract.vo.FunctionalChecksVO;
import org.tds.enterprise.foundation.ops.contract.vo.OperationalCheckVO;
import org.tds.sdk.TdsTypedSpaceClient;

/**
 * 运维就绪度聚合检查。
 *
 * <p>标准 Actuator 负责基础健康，当前服务负责把业务依赖也收敛成可读的验收口径。</p>
 */
@Service
public class OperationalReadinessService {
    private static final String PASS = "PASS";
    private static final String WARN = "WARN";
    private static final String FAIL = "FAIL";

    private final JdbcTemplate jdbcTemplate;
    private final StringRedisTemplate redisTemplate;
    private final TdsTypedSpaceClient tdsClient;

    public OperationalReadinessService(
            JdbcTemplate jdbcTemplate,
            StringRedisTemplate redisTemplate,
            TdsTypedSpaceClient tdsClient) {
        this.jdbcTemplate = jdbcTemplate;
        this.redisTemplate = redisTemplate;
        this.tdsClient = tdsClient;
    }

    public FunctionalChecksVO check() {
        var checks = new ArrayList<OperationalCheckVO>();
        var counters = new LinkedHashMap<String, Long>();

        checks.add(checkDatabase(counters));
        checks.add(checkRedis());
        checks.add(checkBusinessSeeds(counters));
        checks.add(checkTdsRuntime());
        checks.add(checkTdsPersistence());

        var overallStatus = summarize(checks);
        return new FunctionalChecksVO(
                overallStatus,
                PASS.equals(overallStatus) || WARN.equals(overallStatus),
                Instant.now(),
                counters,
                checks,
                recommendations(overallStatus, checks));
    }

    private OperationalCheckVO checkDatabase(Map<String, Long> counters) {
        try {
            var value = jdbcTemplate.queryForObject("select 1", Integer.class);
            counters.put("databaseProbe", value == null ? 0L : value.longValue());
            counters.put("tenants", count("tenant_info"));
            counters.put("employees", count("employee_user"));
            counters.put("partners", count("partner_org_info"));
            counters.put("catalogAssets", count("catalog_asset_cache"));
            counters.put("policyContractTemplates", count("catalog_policy_contract_template"));
            counters.put("applicationOrders", count("data_application_order"));
            counters.put("assetPublishOrders", count("asset_publish_order"));
            counters.put("workflowTasks", count("workflow_task"));
            counters.put("subscriptionTasks", count("subscription_task"));
            counters.put("integrationRetryTasks", count("integration_retry_task"));
            counters.put("outboxEvents", countWhere("integration_retry_task", "outbox_event_id is not null"));
            counters.put("deadLetterTasks", countWhere("integration_retry_task", "task_status = 'GAVE_UP' or dead_letter_at is not null"));
            counters.put("qualityCheckedAssets", countWhere("catalog_asset_cache", "quality_status is not null"));
            counters.put("walletSettlementRecords", count("wallet_settlement_record"));
            counters.put("reconciliationExceptions", countWhere("wallet_settlement_record", "reconciliation_status = 'EXCEPTION'"));
            counters.put("dcpBoundGrants", countWhere("sts_access_grant", "dcp_proof_status = 'BOUND'"));
            counters.put("mfaChallenges", count("iam_mfa_challenge"));
            counters.put("failedIntegrationAudits", countWhere("integration_audit_log", "success_flag = 0"));
            counters.put("lockedEmployees", countWhere("employee_user", "locked_until is not null and locked_until > now()"));
            counters.put("lockedPartnerUsers", countWhere("partner_user_account", "locked_until is not null and locked_until > now()"));
            counters.put("legacyPasswordAccounts",
                    countWhere("employee_user", "password_algorithm = 'LEGACY_PLAIN'")
                            + countWhere("partner_user_account", "password_algorithm = 'LEGACY_PLAIN'"));
            return pass("database", "MySQL 业务库", "MySQL 可访问，核心表统计完成", "数据库 escb 已通过 select 1 与核心表计数检查。");
        } catch (DataAccessException exception) {
            return fail("database", "MySQL 业务库", "MySQL 不可访问或核心表缺失", exception.getMessage());
        }
    }

    private OperationalCheckVO checkRedis() {
        try {
            var connectionFactory = redisTemplate.getConnectionFactory();
            if (connectionFactory == null) {
                return warn("redis", "Redis 缓存", "Redis 连接工厂未初始化", "当前服务会回落 MySQL 会话存储。");
            }
            try (var connection = connectionFactory.getConnection()) {
                var ping = connection.ping();
                return pass("redis", "Redis 缓存", "Redis 可访问", "PING 返回：" + ping);
            }
        } catch (RedisConnectionFailureException exception) {
            return warn("redis", "Redis 缓存", "Redis 不可访问，已按设计回落 MySQL", exception.getMessage());
        } catch (RuntimeException exception) {
            return warn("redis", "Redis 缓存", "Redis 检查异常，已按设计回落 MySQL", exception.getMessage());
        }
    }

    private OperationalCheckVO checkBusinessSeeds(Map<String, Long> counters) {
        var missing = new ArrayList<String>();
        requirePositive(counters, missing, "tenants", "租户");
        requirePositive(counters, missing, "employees", "员工");
        requirePositive(counters, missing, "catalogAssets", "目录资产");
        requirePositive(counters, missing, "policyContractTemplates", "策略合同模板");
        if (missing.isEmpty()) {
            return pass("business-seeds", "业务初始化数据", "核心业务种子数据已就绪", "租户、员工、目录资产、策略合同模板均有数据。");
        }
        return fail("business-seeds", "业务初始化数据", "核心业务种子数据缺失", "缺失：" + String.join("、", missing));
    }

    private OperationalCheckVO checkTdsRuntime() {
        try {
            var status = tdsClient.getStatus();
            var missing = new ArrayList<String>();
            requireReady(status.blockchain() == null ? null : status.blockchain().ready(), missing, "blockchain");
            requireReady(status.did() == null ? null : status.did().ready(), missing, "did");
            requireReady(status.contractAnchoring() == null ? null : status.contractAnchoring().ready(), missing, "contractAnchoring");
            requireReady(status.audit() == null ? null : status.audit().ready(), missing, "audit");
            requireReady(status.businessLedger() == null ? null : status.businessLedger().ready(), missing, "businessLedger");
            requireReady(status.token() == null ? null : status.token().ready(), missing, "token");
            requireReady(status.wallet() == null ? null : status.wallet().ready(), missing, "wallet");
            requireReady(status.identityIssuer() == null ? null : status.identityIssuer().ready(), missing, "identityIssuer");
            if (missing.isEmpty()) {
                return pass("tds-runtime", "可信数据空间运行时", "TDS 底座关键能力全部 ready", "区块链、DID、合约锚定、审计、Token、钱包和身份签发均 ready。");
            }
            return fail("tds-runtime", "可信数据空间运行时", "TDS 底座存在未就绪能力", "未就绪：" + String.join("、", missing));
        } catch (RuntimeException exception) {
            return fail("tds-runtime", "可信数据空间运行时", "无法访问 TDS 底座状态接口", exception.getMessage());
        }
    }

    private OperationalCheckVO checkTdsPersistence() {
        try {
            var persistence = tdsClient.getPersistence();
            var domains = new ArrayList<String>();
            if (persistence.controlPlane() != null) {
                domains.add("controlPlane=" + firstNonBlank(persistence.controlPlane().database(), persistence.controlPlane().service()));
            }
            if (persistence.auditAndRewards() != null) {
                domains.add("auditAndRewards=" + firstNonBlank(persistence.auditAndRewards().database(), persistence.auditAndRewards().service()));
            }
            if (persistence.walletService() != null) {
                domains.add("walletService=" + firstNonBlank(persistence.walletService().database(), persistence.walletService().service()));
            }
            if (persistence.identityService() != null) {
                domains.add("identityService=" + firstNonBlank(persistence.identityService().database(), persistence.identityService().service()));
            }
            return pass("tds-persistence", "底座持久化拓扑", "TDS 持久化拓扑可读取", String.join("；", domains));
        } catch (RuntimeException exception) {
            return warn("tds-persistence", "底座持久化拓扑", "TDS 持久化拓扑读取失败", exception.getMessage());
        }
    }

    private long count(String tableName) {
        var value = jdbcTemplate.queryForObject("select count(1) from " + tableName, Long.class);
        return value == null ? 0L : value;
    }

    private long countWhere(String tableName, String predicate) {
        var value = jdbcTemplate.queryForObject("select count(1) from " + tableName + " where " + predicate, Long.class);
        return value == null ? 0L : value;
    }

    private void requirePositive(Map<String, Long> counters, List<String> missing, String key, String label) {
        if (counters.getOrDefault(key, 0L) <= 0) {
            missing.add(label);
        }
    }

    private void requireReady(Boolean ready, List<String> missing, String label) {
        if (!Boolean.TRUE.equals(ready)) {
            missing.add(label);
        }
    }

    private String summarize(List<OperationalCheckVO> checks) {
        if (checks.stream().anyMatch(check -> FAIL.equals(check.status()))) {
            return FAIL;
        }
        if (checks.stream().anyMatch(check -> WARN.equals(check.status()))) {
            return WARN;
        }
        return PASS;
    }

    private List<String> recommendations(String overallStatus, List<OperationalCheckVO> checks) {
        if (PASS.equals(overallStatus)) {
            return List.of("当前企业应用与可信数据空间底座已满足本地联调就绪口径。");
        }
        return checks.stream()
                .filter(check -> !PASS.equals(check.status()))
                .map(check -> check.name() + "：" + check.summary())
                .toList();
    }

    private OperationalCheckVO pass(String code, String name, String summary, String detail) {
        return new OperationalCheckVO(code, name, PASS, summary, firstNonBlank(detail, "-"));
    }

    private OperationalCheckVO warn(String code, String name, String summary, String detail) {
        return new OperationalCheckVO(code, name, WARN, summary, firstNonBlank(detail, "-"));
    }

    private OperationalCheckVO fail(String code, String name, String summary, String detail) {
        return new OperationalCheckVO(code, name, FAIL, summary, firstNonBlank(detail, "-"));
    }

    private String firstNonBlank(String first, String second) {
        if (first != null && !first.isBlank()) {
            return first;
        }
        if (second != null && !second.isBlank()) {
            return second;
        }
        return "-";
    }
}
