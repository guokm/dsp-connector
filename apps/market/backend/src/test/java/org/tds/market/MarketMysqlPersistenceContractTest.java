package org.tds.market;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.util.StringUtils;
import org.tds.market.domain.application.MarketApplicationService;
import org.tds.market.domain.application.MarketRepository;
import org.tds.market.domain.model.MarketModels.CreateOrderRequest;
import org.tds.market.domain.model.MarketModels.EnterpriseAssetPublishedEvent;
import org.tds.market.domain.model.MarketModels.EnterpriseMembershipAuthorizedEvent;

class MarketMysqlPersistenceContractTest {
    @Test
    void mysqlProfileUsesJdbcTablesAsReadModelAndSurvivesDirectReload() {
        var url = System.getProperty("market.mysql.test.url", System.getenv("MARKET_MYSQL_TEST_URL"));
        assumeTrue(StringUtils.hasText(url), "Set MARKET_MYSQL_TEST_URL to run MySQL persistence contract");
        var username = System.getProperty("market.mysql.test.user", System.getenv().getOrDefault("MARKET_MYSQL_TEST_USER", "root"));
        var password = System.getProperty("market.mysql.test.password", System.getenv().getOrDefault("MARKET_MYSQL_TEST_PASSWORD", "tds-market-test"));
        var suffix = String.valueOf(System.nanoTime());

        var dataSource = new DriverManagerDataSource(url, username, password);
        awaitMysql(dataSource);
        var populator = new ResourceDatabasePopulator(
                new ClassPathResource("sql/schema.sql"),
                new ClassPathResource("sql/init.sql"));
        populator.setContinueOnError(false);
        populator.execute(dataSource);

        var jdbc = new JdbcTemplate(dataSource);
        var service = service(jdbc);

        assertEquals("mysql-jdbc-source-of-truth", service.functionalChecks().persistenceMode());
        assertTrue(((Number) service.functionalChecks().counts().get("listings")).longValue() > 0);

        var membershipSync = service.syncEnterpriseMembership(new EnterpriseMembershipAuthorizedEvent(
                "market.enterprise.membership-authorized.v1",
                "evt-mysql-membership-" + suffix,
                "2026-04-24T06:00:00Z",
                "tenant-b",
                "org-b",
                "ENTERPRISE_MEMBER",
                "lisi",
                "acct-lisi",
                List.of("DATA_APPLICANT", "DATA_APPROVER"),
                "UPSERT",
                "2026-04-24T06:00:00Z",
                "2027-04-24T06:00:00Z"));
        assertEquals("SYNCED", membershipSync.status());
        assertEquals(1, jdbc.queryForObject(
                "SELECT COUNT(*) FROM market_membership WHERE source_event_id = ?",
                Integer.class,
                "evt-mysql-membership-" + suffix));
        assertEquals(1, jdbc.queryForObject(
                "SELECT COUNT(*) FROM market_subject_context WHERE account_id = 'acct-lisi' AND subject_org_id = 'org-b'",
                Integer.class));
        assertEquals(1, jdbc.queryForObject(
                "SELECT COUNT(*) FROM market_idempotency_record WHERE idempotency_key = ?",
                Integer.class,
                "evt-mysql-membership-" + suffix));

        var syncResult = service.syncEnterpriseAsset(new EnterpriseAssetPublishedEvent(
                "market.enterprise.asset-published.v1",
                "evt-mysql-asset-" + suffix,
                "2026-04-24T06:10:00Z",
                "tenant-a",
                "org-a",
                "asset-mysql-published-" + suffix,
                "publish-mysql-" + suffix,
                1,
                "UPSERT",
                Map.of(
                        "title", "MySQL 闭环资产",
                        "summary", "验证 MySQL JDBC source of truth 的市场资产",
                        "category", "生产契约",
                        "tags", List.of("enterprise-space", "mysql-contract"),
                        "visibility", "PUBLIC",
                        "pricingMode", "DISPLAY_LEDGER_ONLY",
                        "connectorId", "connector-a",
                        "providerDid", "did:tds:connector-a")));
        assertEquals("SYNCED", syncResult.status());

        var order = service.createOrderForPrincipal("acct-lisi", new CreateOrderRequest(
                syncResult.listingId(),
                "PERSONAL",
                "personal-lisi",
                "connector-market-hosted",
                "acct-market-admin",
                "MySQL 持久化契约验证",
                "MARKET_WORKSPACE"));
        assertEquals("acct-lisi", order.applicantAccountId());
        assertEquals(1, jdbc.queryForObject(
                "SELECT COUNT(*) FROM market_order WHERE order_id = ? AND applicant_account_id = 'acct-lisi'",
                Integer.class,
                order.orderId()));

        var approved = service.approveOrder(order.orderId());
        assertEquals("EXCHANGE_INTENT_CREATED", approved.exchangeStatus());
        assertEquals(order.orderId(), jdbc.queryForObject(
                "SELECT JSON_UNQUOTE(JSON_EXTRACT(payload_json, '$.orderId')) FROM market_outbox_event WHERE command_key = ?",
                String.class,
                "exchange:" + order.orderId()));

        var reloadedService = service(jdbc);
        var reloadedOutbox = reloadedService.outboxEvents().stream()
                .filter(item -> ("exchange:" + order.orderId()).equals(item.commandKey()))
                .findFirst()
                .orElseThrow();
        assertFalse(reloadedOutbox.payload().isEmpty());
        assertEquals(order.orderId(), reloadedOutbox.payload().get("orderId"));

        var sts = reloadedService.issueStsForOrder(order.orderId());
        assertEquals("ACTIVE", sts.status());
        var exchange = reloadedService.startExchange(order.orderId());
        assertEquals("COMPLETED", exchange.exchangeStatus());

        var verifiedReload = service(jdbc);
        assertEquals("COMPLETED", verifiedReload.exchangeStatus(order.orderId()).exchangeStatus());
        assertTrue(verifiedReload.deliveriesForAccount("acct-lisi").stream().anyMatch(item -> order.orderId().equals(item.orderId())));
        assertTrue(verifiedReload.billingsForAccount("acct-lisi").records().stream().anyMatch(item -> order.orderId().equals(item.orderId())));
        assertEquals("COMPLETED", verifiedReload.outboxEvents().stream()
                .filter(item -> ("exchange:" + order.orderId()).equals(item.commandKey()))
                .findFirst()
                .orElseThrow()
                .status());
    }

    private MarketApplicationService service(JdbcTemplate jdbc) {
        var repository = new MarketRepository();
        repository.setJdbcTemplate(jdbc);
        return new MarketApplicationService(repository);
    }

    private void awaitMysql(DriverManagerDataSource dataSource) {
        Exception last = null;
        for (int attempt = 1; attempt <= 20; attempt++) {
            try (var connection = dataSource.getConnection()) {
                return;
            } catch (Exception ex) {
                last = ex;
                try {
                    Thread.sleep(1000L);
                } catch (InterruptedException interruptedException) {
                    Thread.currentThread().interrupt();
                    fail("Interrupted while waiting for MySQL", interruptedException);
                }
            }
        }
        fail("MySQL test container was not reachable in time", last);
    }
}
