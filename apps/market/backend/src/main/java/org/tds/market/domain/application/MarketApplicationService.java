package org.tds.market.domain.application;

import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.tds.market.domain.model.MarketModels.AuditRecord;
import org.tds.market.domain.model.MarketModels.AuditArchiveRecord;
import org.tds.market.domain.model.MarketModels.BillingRecord;
import org.tds.market.domain.model.MarketModels.CatalogSnapshot;
import org.tds.market.domain.model.MarketModels.ConnectorHealthRecord;
import org.tds.market.domain.model.MarketModels.CreateConnectorRequest;
import org.tds.market.domain.model.MarketModels.CreateOrderRequest;
import org.tds.market.domain.model.MarketModels.CreateOrganizationRequest;
import org.tds.market.domain.model.MarketModels.CredentialSnapshot;
import org.tds.market.domain.model.MarketModels.ExchangeStatusEvent;
import org.tds.market.domain.model.MarketModels.RetryTask;
import org.tds.market.domain.model.MarketModels.OutboxEvent;
import org.tds.market.domain.model.MarketModels.ListingSyncRecord;
import org.tds.market.domain.model.MarketModels.FunctionalChecks;
import org.tds.market.domain.model.MarketModels.EnterpriseSyncResult;
import org.tds.market.domain.model.MarketModels.EnterpriseMembershipAuthorizedEvent;
import org.tds.market.domain.model.MarketModels.EnterpriseAssetPublishedEvent;
import org.tds.market.domain.model.MarketModels.DeliveryRecord;
import org.tds.market.domain.model.MarketModels.ExchangeExecution;
import org.tds.market.domain.model.MarketModels.InviteMemberRequest;
import org.tds.market.domain.model.MarketModels.IssueStsRequest;
import org.tds.market.domain.model.MarketModels.LoginRequest;
import org.tds.market.domain.model.MarketModels.MarketConnector;
import org.tds.market.domain.model.MarketModels.MarketListing;
import org.tds.market.domain.model.MarketModels.MarketOrder;
import org.tds.market.domain.model.MarketModels.OrderApprovalPolicy;
import org.tds.market.domain.model.MarketModels.Organization;
import org.tds.market.domain.model.MarketModels.OrganizationMembership;
import org.tds.market.domain.model.MarketModels.OrgIssuerAuthorization;
import org.tds.market.domain.model.MarketModels.Overview;
import org.tds.market.domain.model.MarketModels.PageResult;
import org.tds.market.domain.model.MarketModels.PartnerRelation;
import org.tds.market.domain.model.MarketModels.PlatformAccount;
import org.tds.market.domain.model.MarketModels.RegisterAccountRequest;
import org.tds.market.domain.model.MarketModels.SettlementSnapshot;
import org.tds.market.domain.model.MarketModels.StsGrantSnapshot;
import org.tds.market.domain.model.MarketModels.SubjectCredentialBinding;
import org.tds.market.domain.model.MarketModels.SubjectContext;
import org.tds.market.domain.model.MarketModels.WalletSnapshot;
import org.tds.market.domain.model.MarketModels.WalletProjection;

@Service
public class MarketApplicationService {
    private final MarketRepository repository;

    public MarketApplicationService(MarketRepository repository) {
        this.repository = repository;
    }

    public Overview overview() {
        return repository.overview();
    }

    public Map<String, Object> publicOverview() {
        return repository.publicOverview();
    }

    public PlatformAccount currentAccount() {
        return repository.currentAccount();
    }

    public PlatformAccount accountById(String accountId) {
        return repository.accountById(accountId);
    }

    public PlatformAccount registerAccount(RegisterAccountRequest request) {
        return repository.registerAccount(request);
    }

    public Map<String, Object> registerAccountWithSession(RegisterAccountRequest request) {
        return repository.registerAccountWithSession(request);
    }

    public Map<String, Object> registerAdminAccountWithSession(RegisterAccountRequest request) {
        return repository.registerAdminAccountWithSession(request);
    }

    public PlatformAccount login(LoginRequest request) {
        return repository.login(request);
    }

    public Map<String, Object> loginWithSession(LoginRequest request) {
        return repository.loginWithSession(request);
    }

    public Map<String, Object> logout(String token) {
        return repository.logout(token);
    }

    public Map<String, Object> refreshSession(String token) {
        return repository.refreshSession(token);
    }

    public List<SubjectContext> contexts(String accountId) {
        return repository.contexts(accountId);
    }

    public SubjectContext currentContext(String accountId) {
        return repository.currentContext(accountId);
    }

    public SubjectContext switchCurrentContext(String accountId, String contextId) {
        return repository.switchCurrentContext(accountId, contextId);
    }

    public PageResult<Organization> organizations(String keyword) {
        return repository.organizations(keyword);
    }

    public Organization createOrganization(CreateOrganizationRequest request) {
        return repository.createOrganization(request);
    }

    public Organization approveOrganization(String orgId) {
        return repository.updateOrganizationStatus(orgId, "ACTIVE", "ACTIVE", "VALID", "ORG_APPROVE");
    }

    public Organization suspendOrganization(String orgId) {
        return repository.updateOrganizationStatus(orgId, "SUSPENDED", "SUSPENDED", "VALID", "ORG_SUSPEND");
    }

    public List<OrganizationMembership> memberships(String orgId) {
        return repository.memberships(orgId);
    }

    public OrganizationMembership inviteMember(String orgId, InviteMemberRequest request) {
        return repository.inviteMember(orgId, request.accountId(), request.memberType(), request.roles());
    }

    public List<PartnerRelation> partnerRelations() {
        return repository.partnerRelations();
    }

    public PageResult<MarketConnector> connectors(String keyword) {
        return repository.connectors(keyword);
    }

    public MarketConnector connector(String connectorId) {
        return repository.connector(connectorId);
    }

    public MarketConnector createConnector(CreateConnectorRequest request) {
        return repository.createConnector(request);
    }

    public MarketConnector healthCheck(String connectorId) {
        return repository.healthCheck(connectorId);
    }

    public Object connectorChallenge(String connectorId) {
        return repository.connectorChallenge(connectorId);
    }

    public MarketConnector verifyConnectorChallenge(String connectorId) {
        return repository.verifyConnectorChallenge(connectorId);
    }

    public List<ConnectorHealthRecord> connectorHealth(String connectorId) {
        return repository.connectorHealth(connectorId);
    }

    public CredentialSnapshot issueConnectorCredential(String connectorId) {
        return repository.issueConnectorCredential(connectorId);
    }

    public CredentialSnapshot verifyConnectorCredential(String connectorId) {
        return repository.verifyConnectorCredential(connectorId);
    }

    public MarketConnector suspendConnector(String connectorId) {
        return repository.updateConnectorStatus(connectorId, "SUSPENDED", "CONNECTOR_SUSPEND");
    }

    public MarketConnector activateConnector(String connectorId) {
        return repository.updateConnectorStatus(connectorId, "ACTIVE", "CONNECTOR_ACTIVATE");
    }

    public List<MarketConnector> syncNodes() {
        return repository.syncNodes();
    }

    public PageResult<MarketListing> listings(String keyword, String status, String visibility) {
        return repository.listings(keyword, status, visibility);
    }

    public PageResult<MarketListing> publicListings(String keyword) {
        return repository.publicListings(keyword);
    }

    public MarketListing listing(String listingId) {
        return repository.listing(listingId);
    }

    public MarketListing publicListing(String listingId) {
        return repository.publicListing(listingId);
    }

    public Map<String, Object> publicListingDetail(String listingId) {
        return repository.publicListingDetail(listingId);
    }

    public MarketListing freezeListing(String listingId) {
        return repository.updateListingStatus(listingId, "FROZEN", "LISTING_FREEZE");
    }

    public MarketListing offlineListing(String listingId) {
        return repository.updateListingStatus(listingId, "OFFLINE", "LISTING_OFFLINE");
    }

    public MarketListing restoreListing(String listingId) {
        return repository.updateListingStatus(listingId, "ACTIVE", "LISTING_RESTORE");
    }

    public List<MarketListing> syncCatalog(String connectorId) {
        return repository.syncCatalog(connectorId);
    }

    public MarketListing syncListingFromEnterprise(String listingId) {
        return repository.syncListingFromEnterprise(listingId);
    }

    public PageResult<MarketOrder> orders(String keyword) {
        return repository.orders(keyword);
    }

    public PageResult<MarketOrder> ordersForAccount(String accountId, String keyword) {
        return repository.ordersForAccount(accountId, keyword);
    }

    public List<MarketOrder> deliveriesForAccount(String accountId) {
        return repository.deliveriesForAccount(accountId);
    }

    public MarketOrder order(String orderId) {
        return repository.order(orderId);
    }

    public MarketOrder createOrder(CreateOrderRequest request) {
        return repository.createOrder(request);
    }

    public MarketOrder createOrderForPrincipal(String accountId, CreateOrderRequest request) {
        return repository.createOrderForPrincipal(accountId, request);
    }

    public MarketOrder submitOrder(String orderId) {
        return repository.updateOrderApproval(orderId, "APPROVING", "ORDER_SUBMIT");
    }

    public MarketOrder approveOrder(String orderId) {
        return repository.updateOrderApproval(orderId, "APPROVED", "ORDER_APPROVE");
    }

    public MarketOrder rejectOrder(String orderId) {
        return repository.updateOrderApproval(orderId, "REJECTED", "ORDER_REJECT");
    }

    public StsGrantSnapshot issueStsForOrder(String orderId) {
        return repository.issueStsForOrder(orderId);
    }

    public ExchangeExecution startExchange(String orderId) {
        return repository.startExchange(orderId);
    }

    public ExchangeExecution exchangeStatus(String orderId) {
        return repository.exchangeStatus(orderId);
    }

    public ExchangeExecution retryExchange(String orderId) {
        return repository.startExchange(orderId);
    }

    public ExchangeExecution recordExchangeCallback(String orderId, Map<String, String> payload) {
        return repository.recordExchangeCallback(orderId, payload);
    }

    public List<CredentialSnapshot> credentials() {
        return repository.credentials();
    }

    public List<CredentialSnapshot> credentialsForAccount(String accountId) {
        return repository.credentialsForAccount(accountId);
    }

    public Object trustedIssuers() {
        return repository.trustedIssuers();
    }

    public CredentialSnapshot issueCredential(String subjectType, String subjectId) {
        return repository.issueCredential(subjectType, subjectId);
    }

    public CredentialSnapshot verifyCredential(String subjectType, String subjectId) {
        return repository.issueCredential(subjectType, subjectId);
    }

    public CredentialSnapshot revokeCredential(String credentialId) {
        return repository.revokeCredential(credentialId);
    }

    public StsGrantSnapshot issueSts(IssueStsRequest request) {
        return repository.issueSts(request);
    }

    public StsGrantSnapshot introspectSts(String grantId) {
        return repository.introspectSts(grantId);
    }

    public StsGrantSnapshot revokeSts(String grantId) {
        return repository.revokeSts(grantId);
    }

    public List<StsGrantSnapshot> stsGrants() {
        return repository.stsGrants();
    }

    public List<StsGrantSnapshot> stsGrantsForAccount(String accountId) {
        return repository.stsGrantsForAccount(accountId);
    }

    public PageResult<BillingRecord> billings(String keyword) {
        return repository.billings(keyword);
    }

    public PageResult<BillingRecord> billingsForAccount(String accountId) {
        return repository.billingsForAccount(accountId);
    }

    public List<WalletProjection> walletProjections() {
        return repository.walletProjections();
    }

    public List<WalletProjection> walletProjectionsForAccount(String accountId) {
        return repository.walletProjectionsForAccount(accountId);
    }

    public List<WalletSnapshot> walletSnapshots(String subjectId) {
        return repository.walletSnapshots(subjectId);
    }

    public List<SettlementSnapshot> settlementSnapshots(String orderId) {
        return repository.settlementSnapshots(orderId);
    }

    public List<ExchangeStatusEvent> exchangeStatusEvents(String orderId) {
        return repository.exchangeStatusEvents(orderId);
    }

    public List<CatalogSnapshot> catalogSnapshots(String connectorId) {
        return repository.catalogSnapshots(connectorId);
    }

    public List<OrderApprovalPolicy> approvalPolicies() {
        return repository.approvalPolicies();
    }

    public OrderApprovalPolicy upsertApprovalPolicy(String listingId, Map<String, String> request) {
        return repository.upsertApprovalPolicy(
                listingId,
                request == null ? null : request.get("approvalMode"),
                request == null ? null : request.get("identityRequirement"),
                request == null ? null : request.get("approverType"));
    }

    public List<OrgIssuerAuthorization> issuerAuthorizations() {
        return repository.issuerAuthorizations();
    }

    public OrgIssuerAuthorization grantIssuerAuthorization(String orgId, Map<String, Object> request) {
        return repository.grantIssuerAuthorization(
                orgId,
                stringList(request == null ? null : request.get("credentialTypes")),
                stringList(request == null ? null : request.get("scopes")));
    }

    public OrgIssuerAuthorization revokeIssuerAuthorization(String authorizationId) {
        return repository.revokeIssuerAuthorization(authorizationId);
    }

    public List<SubjectCredentialBinding> subjectCredentialBindings(String accountId) {
        return repository.subjectCredentialBindings(accountId);
    }

    public SubjectCredentialBinding issueSubjectCredential(Map<String, String> request) {
        return repository.issueSubjectCredential(
                request == null ? null : request.get("issuerOrgId"),
                request == null ? null : request.get("subjectAccountId"),
                request == null ? null : request.get("subjectOrgId"),
                request == null ? null : request.get("credentialType"));
    }

    public SubjectCredentialBinding revokeSubjectCredentialBinding(String bindingId) {
        return repository.revokeSubjectCredentialBinding(bindingId);
    }

    public List<AuditArchiveRecord> auditArchives() {
        return repository.auditArchives();
    }

    public List<AuditArchiveRecord> archiveAuditTrail() {
        return repository.archiveAuditTrail();
    }

    public List<Map<String, Object>> draftsForAccount(String accountId) {
        return repository.draftsForAccount(accountId);
    }

    public Map<String, Object> submitDraft(String accountId, Map<String, String> request) {
        return repository.submitDraft(accountId, request);
    }

    public EnterpriseSyncResult syncEnterpriseAsset(EnterpriseAssetPublishedEvent event) {
        return repository.syncEnterpriseAsset(event);
    }

    public List<Map<String, Object>> publishWorkflows() {
        return repository.publishWorkflows();
    }

    public Map<String, Object> approveListingForMarket(String listingId, Map<String, String> request) {
        return repository.approveListingForMarket(listingId, request);
    }

    public Map<String, Object> rejectListingForMarket(String listingId, Map<String, String> request) {
        return repository.rejectListingForMarket(listingId, request);
    }

    public Map<String, Object> retryCreateAsset(String listingId) {
        return repository.retryCreateAsset(listingId);
    }

    public Map<String, Object> retryDetailSync(String listingId) {
        return repository.retryDetailSync(listingId);
    }

    public EnterpriseSyncResult syncEnterpriseMembership(EnterpriseMembershipAuthorizedEvent event) {
        return repository.syncEnterpriseMembership(event);
    }

    public List<ListingSyncRecord> listingSyncRecords() {
        return repository.listingSyncRecords();
    }

    public List<OutboxEvent> outboxEvents() {
        return repository.outboxEvents();
    }

    public List<RetryTask> retryTasks() {
        return repository.retryTasks();
    }

    public FunctionalChecks functionalChecks() {
        return repository.functionalChecks();
    }

    public Map<String, Object> productionReadiness() {
        return repository.productionReadiness();
    }

    public Map<String, Object> submitDraftForPrincipal(String accountId, Map<String, String> request) {
        return repository.submitDraftForPrincipal(accountId, request);
    }

    public PageResult<AuditRecord> audits(String keyword) {
        return repository.audits(keyword);
    }

    @SuppressWarnings("unchecked")
    private List<String> stringList(Object value) {
        if (value instanceof List<?> list) {
            return list.stream().map(String::valueOf).toList();
        }
        if (value instanceof String text && !text.isBlank()) {
            return List.of(text.split(","));
        }
        return List.of();
    }
}
