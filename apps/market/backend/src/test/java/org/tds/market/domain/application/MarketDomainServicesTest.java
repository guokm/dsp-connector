package org.tds.market.domain.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import org.tds.market.domain.model.MarketModels.CreateOrderRequest;
import org.tds.market.domain.model.MarketModels.MarketOrder;
import org.tds.market.domain.model.MarketModels.RegisterAccountRequest;

class MarketDomainServicesTest {

    @Test
    void boundedServicesExposeDedicatedDomainFacades() {
        var market = new MarketApplicationService(new MarketRepository());

        AccountService accountService = new DefaultAccountService(market);
        OrganizationService organizationService = new DefaultOrganizationService(market);
        ConnectorService connectorService = new DefaultConnectorService(market);
        ListingService listingService = new DefaultListingService(market);
        OrderService orderService = new DefaultOrderService(market);
        IdentityOrchestrationService identityService = new DefaultIdentityOrchestrationService(market);
        ExchangeService exchangeService = new DefaultExchangeService(market);
        WalletBillingService walletBillingService = new DefaultWalletBillingService(market);
        AuditService auditService = new DefaultAuditService(market);

        var payload = accountService.register(new RegisterAccountRequest(
                "bounded-user",
                "13800000991",
                "bounded-user@example.com",
                "边界服务用户",
                "PERSONAL",
                LocalDate.now().format(DateTimeFormatter.ofPattern("yyMMdd"))));
        assertInstanceOf(Map.class, payload);
        assertNotNull(organizationService);
        assertNotNull(connectorService);
        assertFalse(((java.util.List<?>) listingService.policies()).isEmpty());

        var order = (MarketOrder) orderService.create("acct-lisi", new CreateOrderRequest(
                "listing-device-health",
                "PERSONAL",
                "personal-lisi",
                "connector-market-hosted",
                "acct-lisi",
                "验证订单服务边界",
                "MARKET_WORKSPACE"));
        assertEquals("acct-lisi", order.applicantAccountId());
        assertNotNull(identityService);
        assertNotNull(exchangeService);
        assertNotNull(walletBillingService.billings(""));
        assertNotNull(auditService.audits(""));
    }

    @Test
    void currentSubjectContextIsAuthoritativeForOrdersAndExchangeCallbacks() {
        var market = new MarketApplicationService(new MarketRepository());
        assertEquals("personal-lisi", market.currentContext("acct-lisi").subjectOrgId());

        assertThrows(ResponseStatusException.class, () -> market.createOrderForPrincipal("acct-lisi", new CreateOrderRequest(
                "listing-device-health",
                "ENTERPRISE",
                "org-b",
                "connector-b",
                "acct-lisi",
                "前端不能冒充企业主体",
                "OBJECT_STORAGE")));

        var order = market.createOrderForPrincipal("acct-lisi", new CreateOrderRequest(
                "listing-device-health",
                "PERSONAL",
                "personal-lisi",
                "connector-market-hosted",
                "acct-lisi",
                "验证可信空间回调闭环",
                "MARKET_WORKSPACE"));
        market.approveOrder(order.orderId());

        for (int i = 0; i < 3; i++) {
            assertThrows(ResponseStatusException.class, () -> market.recordExchangeCallback(order.orderId(), Map.of(
                    "exchangeStatus", "FAILED",
                    "signature", "INVALID",
                    "traceId", "trace-invalid")));
        }
        assertTrue(market.retryTasks().stream()
                .anyMatch(item -> item.commandKey().equals("exchange:" + order.orderId())
                        && item.retryStatus().equals("DEAD_LETTER")));

        var completed = market.recordExchangeCallback(order.orderId(), Map.of(
                "exchangeStatus", "COMPLETED",
                "signatureVerified", "true",
                "traceId", "trace-completed",
                "transferId", "transfer-completed"));
        assertEquals("COMPLETED", completed.exchangeStatus());
        assertTrue(market.exchangeStatusEvents(order.orderId()).stream()
                .anyMatch(item -> item.signatureVerified().equals("VERIFIED")));
        assertFalse(market.walletSnapshots("personal-lisi").isEmpty());
        assertFalse(market.settlementSnapshots(order.orderId()).isEmpty());
    }
}
