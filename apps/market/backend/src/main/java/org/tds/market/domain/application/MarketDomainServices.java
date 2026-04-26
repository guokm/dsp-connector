package org.tds.market.domain.application;

import java.util.Map;
import org.springframework.stereotype.Service;
import org.tds.market.domain.model.MarketModels.CreateConnectorRequest;
import org.tds.market.domain.model.MarketModels.CreateOrderRequest;
import org.tds.market.domain.model.MarketModels.CreateOrganizationRequest;
import org.tds.market.domain.model.MarketModels.IssueStsRequest;
import org.tds.market.domain.model.MarketModels.LoginRequest;
import org.tds.market.domain.model.MarketModels.RegisterAccountRequest;

interface AccountService {
    Object register(RegisterAccountRequest request);
    Object login(LoginRequest request);
    Object refresh(String token);
}

interface OrganizationService {
    Object create(CreateOrganizationRequest request);
    Object approve(String orgId);
}

interface ConnectorService {
    Object create(CreateConnectorRequest request);
    Object health(String connectorId);
    Object syncCatalog(String connectorId);
}

interface ListingService {
    Object policies();
    Object updatePolicy(String listingId, Map<String, String> request);
}

interface OrderService {
    Object create(String accountId, CreateOrderRequest request);
    Object approve(String orderId);
}

interface IdentityOrchestrationService {
    Object issueSts(IssueStsRequest request);
    Object issueSubjectCredential(Map<String, String> request);
}

interface ExchangeService {
    Object start(String orderId);
    Object callback(String orderId, Map<String, String> payload);
}

interface WalletBillingService {
    Object billings(String keyword);
    Object walletSnapshots(String subjectId);
}

interface AuditService {
    Object audits(String keyword);
    Object archive();
}

@Service
class DefaultAccountService implements AccountService {
    private final MarketApplicationService market;
    DefaultAccountService(MarketApplicationService market) { this.market = market; }
    public Object register(RegisterAccountRequest request) { return market.registerAccountWithSession(request); }
    public Object login(LoginRequest request) { return market.loginWithSession(request); }
    public Object refresh(String token) { return market.refreshSession(token); }
}

@Service
class DefaultOrganizationService implements OrganizationService {
    private final MarketApplicationService market;
    DefaultOrganizationService(MarketApplicationService market) { this.market = market; }
    public Object create(CreateOrganizationRequest request) { return market.createOrganization(request); }
    public Object approve(String orgId) { return market.approveOrganization(orgId); }
}

@Service
class DefaultConnectorService implements ConnectorService {
    private final MarketApplicationService market;
    DefaultConnectorService(MarketApplicationService market) { this.market = market; }
    public Object create(CreateConnectorRequest request) { return market.createConnector(request); }
    public Object health(String connectorId) { return market.healthCheck(connectorId); }
    public Object syncCatalog(String connectorId) { return market.syncCatalog(connectorId); }
}

@Service
class DefaultListingService implements ListingService {
    private final MarketApplicationService market;
    DefaultListingService(MarketApplicationService market) { this.market = market; }
    public Object policies() { return market.approvalPolicies(); }
    public Object updatePolicy(String listingId, Map<String, String> request) { return market.upsertApprovalPolicy(listingId, request); }
}

@Service
class DefaultOrderService implements OrderService {
    private final MarketApplicationService market;
    DefaultOrderService(MarketApplicationService market) { this.market = market; }
    public Object create(String accountId, CreateOrderRequest request) { return market.createOrderForPrincipal(accountId, request); }
    public Object approve(String orderId) { return market.approveOrder(orderId); }
}

@Service
class DefaultIdentityOrchestrationService implements IdentityOrchestrationService {
    private final MarketApplicationService market;
    DefaultIdentityOrchestrationService(MarketApplicationService market) { this.market = market; }
    public Object issueSts(IssueStsRequest request) { return market.issueSts(request); }
    public Object issueSubjectCredential(Map<String, String> request) { return market.issueSubjectCredential(request); }
}

@Service
class DefaultExchangeService implements ExchangeService {
    private final MarketApplicationService market;
    DefaultExchangeService(MarketApplicationService market) { this.market = market; }
    public Object start(String orderId) { return market.startExchange(orderId); }
    public Object callback(String orderId, Map<String, String> payload) { return market.recordExchangeCallback(orderId, payload); }
}

@Service
class DefaultWalletBillingService implements WalletBillingService {
    private final MarketApplicationService market;
    DefaultWalletBillingService(MarketApplicationService market) { this.market = market; }
    public Object billings(String keyword) { return market.billings(keyword); }
    public Object walletSnapshots(String subjectId) { return market.walletSnapshots(subjectId); }
}

@Service
class DefaultAuditService implements AuditService {
    private final MarketApplicationService market;
    DefaultAuditService(MarketApplicationService market) { this.market = market; }
    public Object audits(String keyword) { return market.audits(keyword); }
    public Object archive() { return market.archiveAuditTrail(); }
}
