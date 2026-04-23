package org.tds.market.domain.application;

import static org.tds.market.domain.model.MarketModels.AuditRecord;
import static org.tds.market.domain.model.MarketModels.BillingRecord;
import static org.tds.market.domain.model.MarketModels.ConnectorHealthRecord;
import static org.tds.market.domain.model.MarketModels.CredentialSnapshot;
import static org.tds.market.domain.model.MarketModels.ExchangeExecution;
import static org.tds.market.domain.model.MarketModels.MarketConnector;
import static org.tds.market.domain.model.MarketModels.MarketListing;
import static org.tds.market.domain.model.MarketModels.MarketOrder;
import static org.tds.market.domain.model.MarketModels.MetricCard;
import static org.tds.market.domain.model.MarketModels.Organization;
import static org.tds.market.domain.model.MarketModels.OrganizationMembership;
import static org.tds.market.domain.model.MarketModels.Overview;
import static org.tds.market.domain.model.MarketModels.PageResult;
import static org.tds.market.domain.model.MarketModels.PartnerRelation;
import static org.tds.market.domain.model.MarketModels.PlatformAccount;
import static org.tds.market.domain.model.MarketModels.StsGrantSnapshot;
import static org.tds.market.domain.model.MarketModels.SubjectContext;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;
import org.tds.market.domain.model.MarketModels.CreateConnectorRequest;
import org.tds.market.domain.model.MarketModels.CreateOrderRequest;
import org.tds.market.domain.model.MarketModels.CreateOrganizationRequest;
import org.tds.market.domain.model.MarketModels.IssueStsRequest;
import org.tds.market.domain.model.MarketModels.LoginRequest;
import org.tds.market.domain.model.MarketModels.RegisterAccountRequest;

@Repository
public class MarketRepository {
    private final Map<String, PlatformAccount> accounts = new ConcurrentHashMap<>();
    private final Map<String, List<SubjectContext>> contexts = new ConcurrentHashMap<>();
    private final Map<String, Organization> organizations = new ConcurrentHashMap<>();
    private final List<OrganizationMembership> memberships = new ArrayList<>();
    private final List<PartnerRelation> partnerRelations = new ArrayList<>();
    private final Map<String, MarketConnector> connectors = new ConcurrentHashMap<>();
    private final List<ConnectorHealthRecord> healthRecords = new ArrayList<>();
    private final Map<String, MarketListing> listings = new ConcurrentHashMap<>();
    private final Map<String, MarketOrder> orders = new ConcurrentHashMap<>();
    private final Map<String, ExchangeExecution> executions = new ConcurrentHashMap<>();
    private final List<CredentialSnapshot> credentials = new ArrayList<>();
    private final Map<String, StsGrantSnapshot> stsGrants = new ConcurrentHashMap<>();
    private final List<BillingRecord> billings = new ArrayList<>();
    private final List<AuditRecord> audits = new ArrayList<>();

    public MarketRepository() {
        seed();
    }

    public Overview overview() {
        return new Overview(
                List.of(
                        new MetricCard("入驻企业", String.valueOf(countOrganizations("ENTERPRISE")), "+3 本周", "ACTIVE"),
                        new MetricCard("ACTIVE Connector", String.valueOf(countConnectors("ACTIVE")), "4/4 在线", "ONLINE"),
                        new MetricCard("市场资产", String.valueOf(listings.size()), "跨 3 家企业", "SYNCED"),
                        new MetricCard("进行中订单", String.valueOf(orders.values().stream()
                                .filter(order -> !"COMPLETED".equals(order.exchangeStatus())).count()), "待交换复核", "WATCH")),
                listings.values().stream()
                        .sorted(Comparator.comparing(MarketListing::catalogSyncedAt).reversed())
                        .limit(5)
                        .toList(),
                orders.values().stream()
                        .sorted(Comparator.comparing(MarketOrder::updatedAt).reversed())
                        .limit(6)
                        .toList(),
                connectors.values().stream()
                        .sorted(Comparator.comparing(MarketConnector::connectorId))
                        .toList(),
                audits.stream()
                        .sorted(Comparator.comparing(AuditRecord::createdAt).reversed())
                        .limit(8)
                        .toList());
    }

    public PlatformAccount currentAccount() {
        return accounts.get("acct-market-admin");
    }

    public PlatformAccount accountById(String accountId) {
        return account(accountId);
    }

    public PlatformAccount registerAccount(RegisterAccountRequest request) {
        requireText(request.loginName(), "loginName is required");
        var accountId = "acct-" + normalize(request.loginName());
        var account = new PlatformAccount(
                accountId,
                request.loginName(),
                firstText(request.phone(), ""),
                firstText(request.email(), request.loginName() + "@example.com"),
                firstText(request.displayName(), request.loginName()),
                firstText(request.accountType(), "PERSONAL"),
                "UNVERIFIED",
                "ACTIVE");
        accounts.put(accountId, account);
        var personalOrgId = "personal-" + normalize(request.loginName());
        organizations.putIfAbsent(personalOrgId, new Organization(
                personalOrgId,
                account.displayName() + "个人主体",
                "PERSONAL",
                "did:tds:" + personalOrgId,
                "PENDING",
                "NONE",
                "ACTIVE",
                "ACTIVE",
                LocalDateTime.now()));
        memberships.add(new OrganizationMembership(accountId, personalOrgId, "OWNER", "SELF_PERSONAL", "ACTIVE", LocalDateTime.now()));
        contexts.put(accountId, new ArrayList<>(List.of(new SubjectContext(
                "ctx-" + personalOrgId,
                "PERSONAL",
                personalOrgId,
                account.displayName() + "个人",
                "connector-market-hosted",
                List.of("PERSONAL_DATA_CONSUMER")))));
        audit(accountId, personalOrgId, "ACCOUNT_REGISTER", "ACCOUNT", accountId, "SUCCESS", "平台注册账号：" + account.displayName());
        return account;
    }

    public PlatformAccount login(LoginRequest request) {
        requireText(request.loginName(), "loginName is required");
        var account = accounts.values().stream()
                .filter(item -> item.loginName().equalsIgnoreCase(request.loginName()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("账号不存在：" + request.loginName()));
        audit(account.accountId(), "", "ACCOUNT_LOGIN", "ACCOUNT", account.accountId(), "SUCCESS", "登录数据市场平台");
        return account;
    }

    public List<SubjectContext> contexts(String accountId) {
        return contexts.getOrDefault(accountId, List.of());
    }

    public PageResult<Organization> organizations(String keyword) {
        var items = organizations.values().stream()
                .filter(item -> matches(keyword, item.orgName(), item.orgId(), item.did()))
                .sorted(Comparator.comparing(Organization::createdAt).reversed())
                .toList();
        return new PageResult<>(items, items.size());
    }

    public Organization createOrganization(CreateOrganizationRequest request) {
        requireText(request.orgName(), "orgName is required");
        var orgId = "org-" + normalize(request.orgName());
        var organization = new Organization(
                orgId,
                request.orgName(),
                firstText(request.orgType(), "ENTERPRISE"),
                "did:tds:" + orgId,
                "PENDING",
                "NONE",
                "REVIEWING",
                "ACTIVE",
                LocalDateTime.now());
        organizations.put(orgId, organization);
        audit(request.applicantAccountId(), orgId, "ORG_ONBOARDING", "ORGANIZATION", orgId, "SUCCESS",
                "提交入驻申请：" + request.orgName());
        return organization;
    }

    public Organization updateOrganizationStatus(String orgId, String onboardingStatus, String identityStatus, String vcStatus, String operation) {
        var current = organization(orgId);
        var next = new Organization(
                current.orgId(),
                current.orgName(),
                current.orgType(),
                current.did(),
                firstText(identityStatus, current.identityStatus()),
                firstText(vcStatus, current.vcStatus()),
                firstText(onboardingStatus, current.onboardingStatus()),
                current.status(),
                current.createdAt());
        organizations.put(orgId, next);
        audit("acct-market-admin", orgId, operation, "ORGANIZATION", orgId, "SUCCESS",
                "组织状态更新为 " + next.onboardingStatus() + " / " + next.identityStatus());
        return next;
    }

    public List<OrganizationMembership> memberships(String orgId) {
        return memberships.stream()
                .filter(item -> item.orgId().equals(orgId))
                .toList();
    }

    public OrganizationMembership inviteMember(String orgId, String accountId, String memberType, List<String> roles) {
        organization(orgId);
        var account = accounts.getOrDefault(accountId, new PlatformAccount(
                accountId,
                accountId,
                "",
                accountId + "@example.com",
                accountId,
                "ENTERPRISE_LINKED",
                "UNVERIFIED",
                "ACTIVE"));
        accounts.putIfAbsent(accountId, account);
        var membership = new OrganizationMembership(
                accountId,
                orgId,
                firstText(memberType, "EMPLOYEE"),
                "INVITE",
                "ACTIVE",
                LocalDateTime.now());
        memberships.add(membership);
        var org = organization(orgId);
        contexts.computeIfAbsent(accountId, ignored -> new ArrayList<>()).add(new SubjectContext(
                "ctx-" + orgId + "-" + accountId,
                "ENTERPRISE",
                orgId,
                org.orgName(),
                findConnectorByOwner(orgId),
                roles == null || roles.isEmpty() ? List.of("DATA_APPLICANT") : roles));
        audit("acct-market-admin", orgId, "MEMBER_INVITE", "MEMBERSHIP", accountId, "SUCCESS",
                "邀请成员 " + accountId + " 加入 " + org.orgName());
        return membership;
    }

    public List<PartnerRelation> partnerRelations() {
        return List.copyOf(partnerRelations);
    }

    public PageResult<MarketConnector> connectors(String keyword) {
        var items = connectors.values().stream()
                .filter(item -> matches(keyword, item.connectorName(), item.connectorId(), item.connectorDid(), item.ownerOrgName()))
                .sorted(Comparator.comparing(MarketConnector::connectorId))
                .toList();
        return new PageResult<>(items, items.size());
    }

    public MarketConnector connector(String connectorId) {
        var connector = connectors.get(connectorId);
        if (connector == null) {
            throw new IllegalArgumentException("Connector 不存在：" + connectorId);
        }
        return connector;
    }

    public MarketConnector createConnector(CreateConnectorRequest request) {
        requireText(request.connectorId(), "connectorId is required");
        requireText(request.ownerOrgId(), "ownerOrgId is required");
        var owner = organization(request.ownerOrgId());
        var now = LocalDateTime.now();
        var connector = new MarketConnector(
                request.connectorId(),
                firstText(request.connectorName(), request.connectorId()),
                owner.orgId(),
                owner.orgName(),
                firstText(request.participantId(), request.connectorId() + "-participant"),
                firstText(request.connectorDid(), "did:tds:" + request.connectorId()),
                firstText(request.protocolAddress(), "https://" + request.connectorId() + ".example.com/api/protocol/2025-1"),
                firstText(request.managementBaseUrl(), "https://" + request.connectorId() + ".internal/api/management"),
                firstText(request.deploymentMode(), "FULL"),
                request.capabilities() == null || request.capabilities().isEmpty()
                        ? List.of("CATALOG", "NEGOTIATION", "TRANSFER")
                        : List.copyOf(request.capabilities()),
                "UNKNOWN",
                "UNVERIFIED",
                "PENDING",
                now,
                null);
        connectors.put(connector.connectorId(), connector);
        audit("acct-market-admin", owner.orgId(), "CONNECTOR_REGISTER", "CONNECTOR", connector.connectorId(), "SUCCESS",
                "Connector 入驻待校验：" + connector.connectorName());
        return connector;
    }

    public MarketConnector healthCheck(String connectorId) {
        var current = connector(connectorId);
        var next = copyConnector(current, "ONLINE", current.trustStatus(), current.status(), LocalDateTime.now(), current.lastCatalogSyncedAt());
        connectors.put(connectorId, next);
        healthRecords.add(new ConnectorHealthRecord(
                connectorId,
                "STATUS",
                "SUCCESS",
                42L,
                "管理面、协议面和 Catalog 探测均可达",
                LocalDateTime.now()));
        audit("acct-market-admin", current.ownerOrgId(), "CONNECTOR_HEALTH_CHECK", "CONNECTOR", connectorId, "SUCCESS",
                "Connector 健康检查通过");
        return next;
    }

    public Map<String, Object> connectorChallenge(String connectorId) {
        var connector = connector(connectorId);
        var challengeId = "challenge-" + shortId();
        var challengeText = "TDS-MARKET:" + connector.connectorDid() + ":" + challengeId;
        audit("acct-market-admin", connector.ownerOrgId(), "CONNECTOR_CHALLENGE_CREATE", "CONNECTOR", connectorId, "SUCCESS",
                "生成 Connector 入驻握手 challenge");
        return Map.of(
                "connectorId", connectorId,
                "challengeId", challengeId,
                "challengeText", challengeText,
                "expiresAt", LocalDateTime.now().plusMinutes(10).toString());
    }

    public MarketConnector verifyConnectorChallenge(String connectorId) {
        var connector = connector(connectorId);
        var next = copyConnector(connector, connector.healthStatus(), "VALID", "ACTIVE", LocalDateTime.now(), connector.lastCatalogSyncedAt());
        connectors.put(connectorId, next);
        audit("acct-market-admin", connector.ownerOrgId(), "CONNECTOR_CHALLENGE_VERIFY", "CONNECTOR", connectorId, "SUCCESS",
                "Connector DID / endpoint 控制权握手通过");
        return next;
    }

    public List<ConnectorHealthRecord> connectorHealth(String connectorId) {
        connector(connectorId);
        return healthRecords.stream()
                .filter(item -> item.connectorId().equals(connectorId))
                .sorted(Comparator.comparing(ConnectorHealthRecord::checkedAt).reversed())
                .toList();
    }

    public CredentialSnapshot issueConnectorCredential(String connectorId) {
        var current = connector(connectorId);
        var credential = new CredentialSnapshot(
                "CONNECTOR",
                connectorId,
                current.connectorDid(),
                "vc-connector-" + connectorId,
                "TdsConnectorIdentityCredential",
                "did:tds:market-issuer",
                "VALID",
                "VALID",
                LocalDateTime.now(),
                LocalDateTime.now().plusDays(180));
        credentials.removeIf(item -> item.subjectType().equals("CONNECTOR") && item.subjectId().equals(connectorId));
        credentials.add(credential);
        var status = "ONLINE".equals(current.healthStatus()) ? "ACTIVE" : current.status();
        var next = copyConnector(current, current.healthStatus(), "VALID", status, current.lastHeartbeatAt(), current.lastCatalogSyncedAt());
        connectors.put(connectorId, next);
        audit("acct-market-admin", current.ownerOrgId(), "CONNECTOR_VC_ISSUE", "CONNECTOR", connectorId, "SUCCESS",
                "Connector VC 已签发：" + credential.credentialId());
        return credential;
    }

    public CredentialSnapshot verifyConnectorCredential(String connectorId) {
        connector(connectorId);
        return credentials.stream()
                .filter(item -> item.subjectType().equals("CONNECTOR") && item.subjectId().equals(connectorId))
                .findFirst()
                .orElseGet(() -> issueConnectorCredential(connectorId));
    }

    public MarketConnector updateConnectorStatus(String connectorId, String status, String operation) {
        var current = connector(connectorId);
        var next = copyConnector(current, current.healthStatus(), current.trustStatus(), status, current.lastHeartbeatAt(), current.lastCatalogSyncedAt());
        connectors.put(connectorId, next);
        cascadeListings(connectorId, "ACTIVE".equals(status) ? "ACTIVE" : "FROZEN");
        audit("acct-market-admin", current.ownerOrgId(), operation, "CONNECTOR", connectorId, "SUCCESS",
                "Connector 状态更新为 " + status);
        return next;
    }

    public List<MarketConnector> syncNodes() {
        audit("acct-market-admin", "org-platform", "CONNECTOR_NODE_SYNC", "CONNECTOR", "ALL", "SUCCESS",
                "从 DID 节点目录同步 Connector 基础信息");
        return connectors.values().stream()
                .sorted(Comparator.comparing(MarketConnector::connectorId))
                .toList();
    }

    public PageResult<MarketListing> listings(String keyword, String status, String visibility) {
        var items = listings.values().stream()
                .filter(item -> matches(keyword, item.title(), item.description(), item.providerOrgName(), item.assetId()))
                .filter(item -> !StringUtils.hasText(status) || item.listingStatus().equalsIgnoreCase(status))
                .filter(item -> !StringUtils.hasText(visibility) || item.visibility().equalsIgnoreCase(visibility))
                .sorted(Comparator.comparing(MarketListing::catalogSyncedAt).reversed())
                .toList();
        return new PageResult<>(items, items.size());
    }

    public PageResult<MarketListing> publicListings(String keyword) {
        return listings(keyword, "ACTIVE", "PUBLIC");
    }

    public MarketListing listing(String listingId) {
        var listing = listings.get(listingId);
        if (listing == null) {
            throw new IllegalArgumentException("市场资产不存在：" + listingId);
        }
        return listing;
    }

    public MarketListing updateListingStatus(String listingId, String status, String operation) {
        var current = listing(listingId);
        var next = new MarketListing(
                current.listingId(),
                current.globalAssetKey(),
                current.providerOrgId(),
                current.providerOrgName(),
                current.providerConnectorId(),
                current.providerDid(),
                current.assetId(),
                current.title(),
                current.description(),
                current.themeDomain(),
                current.tags(),
                current.sensitivityLevel(),
                current.sampleSummary(),
                current.fieldSummary(),
                current.policySummary(),
                current.pricingMode(),
                current.applyMode(),
                current.visibility(),
                status,
                LocalDateTime.now());
        listings.put(listingId, next);
        audit("acct-market-admin", current.providerOrgId(), operation, "LISTING", listingId, "SUCCESS",
                "市场资产状态更新为 " + status);
        return next;
    }

    public List<MarketListing> syncCatalog(String connectorId) {
        var connector = connector(connectorId);
        var now = LocalDateTime.now();
        var nextConnector = copyConnector(connector, connector.healthStatus(), connector.trustStatus(), connector.status(), connector.lastHeartbeatAt(), now);
        connectors.put(connectorId, nextConnector);
        var owned = listings.values().stream()
                .filter(item -> item.providerConnectorId().equals(connectorId))
                .toList();
        if (owned.isEmpty()) {
            var listingId = "listing-" + connectorId + "-catalog-" + shortId();
            var listing = new MarketListing(
                    listingId,
                    connector.connectorDid() + ":asset-" + shortId() + ":v1",
                    connector.ownerOrgId(),
                    connector.ownerOrgName(),
                    connector.connectorId(),
                    connector.connectorDid(),
                    "asset-" + connectorId + "-federated",
                    connector.ownerOrgName() + " 联邦目录资产",
                    "从 Connector Catalog 同步生成的市场资产名片。",
                    "联邦目录",
                    List.of("联邦同步", "API"),
                    "L2",
                    "返回分页 JSON 样例，包含资产摘要、字段说明和质量标签。",
                    defaultFields(),
                    "仅允许有效组织 VC 和订单 STS 访问，默认需要审批。",
                    "NEGOTIABLE",
                    "APPROVAL_REQUIRED",
                    "ENTERPRISE_ONLY",
                    "ACTIVE",
                    now);
            listings.put(listingId, listing);
        }
        audit("acct-market-admin", connector.ownerOrgId(), "CATALOG_SYNC", "CONNECTOR", connectorId, "SUCCESS",
                "Connector Catalog 已同步");
        return listings.values().stream()
                .filter(item -> item.providerConnectorId().equals(connectorId))
                .sorted(Comparator.comparing(MarketListing::catalogSyncedAt).reversed())
                .toList();
    }

    public MarketListing syncListingFromEnterprise(String listingId) {
        return updateListingStatus(listingId, "ACTIVE", "ENTERPRISE_LISTING_SYNC");
    }

    public PageResult<MarketOrder> orders(String keyword) {
        var items = orders.values().stream()
                .filter(item -> matches(keyword, item.orderId(), item.assetTitle(), item.consumerOrgName(), item.applicantName()))
                .sorted(Comparator.comparing(MarketOrder::updatedAt).reversed())
                .toList();
        return new PageResult<>(items, items.size());
    }

    public PageResult<MarketOrder> ordersForAccount(String accountId, String keyword) {
        var contextOrgIds = contexts(accountId).stream().map(SubjectContext::subjectOrgId).collect(Collectors.toSet());
        var items = orders.values().stream()
                .filter(item -> item.applicantAccountId().equals(accountId) || contextOrgIds.contains(item.consumerOrgId()))
                .filter(item -> matches(keyword, item.orderId(), item.assetTitle(), item.consumerOrgName(), item.applicantName()))
                .sorted(Comparator.comparing(MarketOrder::updatedAt).reversed())
                .toList();
        return new PageResult<>(items, items.size());
    }

    public List<MarketOrder> deliveriesForAccount(String accountId) {
        return ordersForAccount(accountId, "").records().stream()
                .filter(item -> !"NOT_STARTED".equals(item.exchangeStatus()) || StringUtils.hasText(item.stsGrantId()))
                .toList();
    }

    public MarketOrder order(String orderId) {
        var order = orders.get(orderId);
        if (order == null) {
            throw new IllegalArgumentException("市场订单不存在：" + orderId);
        }
        return order;
    }

    public MarketOrder createOrder(CreateOrderRequest request) {
        var listing = listing(request.listingId());
        if (!"ACTIVE".equals(listing.listingStatus())) {
            throw new IllegalArgumentException("资产未上架或已冻结，不能创建订单");
        }
        var consumerOrg = organization(request.consumerOrgId());
        var account = account(request.applicantAccountId());
        var orderId = "order-" + shortId();
        var now = LocalDateTime.now();
        var order = new MarketOrder(
                orderId,
                listing.listingId(),
                listing.title(),
                listing.providerOrgId(),
                listing.providerConnectorId(),
                firstText(request.consumerSubjectType(), "ENTERPRISE"),
                consumerOrg.orgId(),
                consumerOrg.orgName(),
                firstText(request.consumerConnectorId(), findConnectorByOwner(consumerOrg.orgId())),
                account.accountId(),
                account.displayName(),
                firstText(request.usagePurpose(), "市场资产申请"),
                firstText(request.deliveryMode(), "MARKET_WORKSPACE"),
                "SUBMITTED",
                "PENDING",
                "NOT_STARTED",
                "PENDING",
                null,
                now,
                now);
        orders.put(orderId, order);
        audit(account.accountId(), consumerOrg.orgId(), "ORDER_CREATE", "MARKET_ORDER", orderId, "SUCCESS",
                "创建市场订单：" + listing.title());
        return order;
    }

    public MarketOrder updateOrderApproval(String orderId, String approvalStatus, String operation) {
        var current = order(orderId);
        var next = copyOrder(current, approvalStatus, current.trustStatus(), current.exchangeStatus(), current.billingStatus(), current.stsGrantId());
        orders.put(orderId, next);
        audit(current.applicantAccountId(), current.consumerOrgId(), operation, "MARKET_ORDER", orderId, "SUCCESS",
                "订单审批状态更新为 " + approvalStatus);
        return next;
    }

    public StsGrantSnapshot issueStsForOrder(String orderId) {
        var order = order(orderId);
        if (!"APPROVED".equals(order.approvalStatus())) {
            throw new IllegalArgumentException("订单未审批通过，不能签发 STS");
        }
        var listing = listing(order.listingId());
        var grant = issueSts(new IssueStsRequest(
                order.applicantAccountId(),
                order.consumerOrgId(),
                order.consumerConnectorId(),
                listing.assetId(),
                listing.listingId(),
                order.orderId(),
                "connector:" + order.consumerConnectorId(),
                "exchange:start"));
        var next = copyOrder(order, order.approvalStatus(), "VALID", order.exchangeStatus(), order.billingStatus(), grant.grantId());
        orders.put(orderId, next);
        return grant;
    }

    public ExchangeExecution startExchange(String orderId) {
        var order = order(orderId);
        if (!StringUtils.hasText(order.stsGrantId())) {
            throw new IllegalArgumentException("订单尚未签发 STS，不能发起交换");
        }
        var now = LocalDateTime.now();
        var execution = new ExchangeExecution(
                "exec-" + shortId(),
                order.orderId(),
                "neg-" + shortId(),
                "contract-" + shortId(),
                "transfer-" + shortId(),
                order.providerConnectorId(),
                order.consumerConnectorId(),
                "COMPLETED",
                null,
                now,
                now.plusSeconds(18));
        executions.put(orderId, execution);
        var next = copyOrder(order, order.approvalStatus(), order.trustStatus(), "COMPLETED", "SETTLED", order.stsGrantId());
        orders.put(orderId, next);
        var listing = listing(order.listingId());
        billings.add(new BillingRecord(
                "bill-" + shortId(),
                orderId,
                order.consumerSubjectType(),
                order.consumerOrgId(),
                order.applicantAccountId(),
                listing.providerOrgId(),
                new BigDecimal("128.00"),
                "CNY",
                "SETTLED",
                "wallet-settle-" + shortId(),
                LocalDateTime.now()));
        audit(order.applicantAccountId(), order.consumerOrgId(), "EXCHANGE_START", "MARKET_ORDER", orderId, "SUCCESS",
                "交换完成，contract=" + execution.contractAgreementId() + ", transfer=" + execution.transferId());
        return execution;
    }

    public ExchangeExecution exchangeStatus(String orderId) {
        return executions.getOrDefault(orderId, new ExchangeExecution(
                "exec-pending-" + orderId,
                orderId,
                null,
                null,
                null,
                order(orderId).providerConnectorId(),
                order(orderId).consumerConnectorId(),
                order(orderId).exchangeStatus(),
                null,
                null,
                null));
    }

    public List<CredentialSnapshot> credentials() {
        return credentials.stream()
                .sorted(Comparator.comparing(CredentialSnapshot::issuedAt).reversed())
                .toList();
    }

    public List<CredentialSnapshot> credentialsForAccount(String accountId) {
        var subjectIds = contexts(accountId).stream().map(SubjectContext::subjectOrgId).collect(Collectors.toCollection(ArrayList::new));
        subjectIds.add(accountId);
        return credentials.stream()
                .filter(item -> subjectIds.contains(item.subjectId()))
                .sorted(Comparator.comparing(CredentialSnapshot::issuedAt).reversed())
                .toList();
    }

    public List<Map<String, Object>> trustedIssuers() {
        return List.of(
                Map.of(
                        "issuerDid", "did:tds:market-issuer",
                        "issuerName", "TDS 数据市场默认签发方",
                        "issuerType", "MARKET",
                        "trustedScopes", List.of("ACCOUNT", "ORGANIZATION", "CONNECTOR", "STS"),
                        "status", "ACTIVE"),
                Map.of(
                        "issuerDid", "did:tds:org-b-issuer",
                        "issuerName", "企业 B 委托签发方",
                        "issuerType", "ENTERPRISE_DELEGATED",
                        "trustedScopes", List.of("EMPLOYEE", "ORGANIZATION"),
                        "status", "OBSERVING"));
    }

    public CredentialSnapshot issueCredential(String subjectType, String subjectId) {
        requireText(subjectType, "subjectType is required");
        requireText(subjectId, "subjectId is required");
        var did = switch (subjectType.toUpperCase(Locale.ROOT)) {
            case "CONNECTOR" -> connector(subjectId).connectorDid();
            case "ORGANIZATION" -> organization(subjectId).did();
            default -> "did:tds:account:" + subjectId;
        };
        var credential = new CredentialSnapshot(
                subjectType.toUpperCase(Locale.ROOT),
                subjectId,
                did,
                "vc-" + normalize(subjectType) + "-" + shortId(),
                "Tds" + capitalize(subjectType) + "IdentityCredential",
                "did:tds:market-issuer",
                "VALID",
                "VALID",
                LocalDateTime.now(),
                LocalDateTime.now().plusDays(180));
        credentials.add(credential);
        audit("acct-market-admin", subjectId, "VC_ISSUE", "CREDENTIAL", credential.credentialId(), "SUCCESS",
                "签发凭证：" + credential.credentialType());
        return credential;
    }

    public CredentialSnapshot revokeCredential(String credentialId) {
        var current = credentials.stream()
                .filter(item -> item.credentialId().equals(credentialId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("凭证不存在：" + credentialId));
        credentials.remove(current);
        var next = new CredentialSnapshot(
                current.subjectType(),
                current.subjectId(),
                current.did(),
                current.credentialId(),
                current.credentialType(),
                current.issuerDid(),
                "REVOKED",
                "REVOKED",
                current.issuedAt(),
                current.expiresAt());
        credentials.add(next);
        audit("acct-market-admin", current.subjectId(), "VC_REVOKE", "CREDENTIAL", credentialId, "SUCCESS",
                "撤销凭证：" + credentialId);
        return next;
    }

    public StsGrantSnapshot issueSts(IssueStsRequest request) {
        requireText(request.subjectAccountId(), "subjectAccountId is required");
        requireText(request.audience(), "audience is required");
        requireText(request.scope(), "scope is required");
        var grant = new StsGrantSnapshot(
                "sts-" + shortId(),
                request.subjectAccountId(),
                firstText(request.subjectOrgId(), ""),
                firstText(request.connectorId(), ""),
                firstText(request.assetId(), ""),
                firstText(request.listingId(), ""),
                firstText(request.orderId(), ""),
                request.audience(),
                request.scope(),
                UUID.randomUUID().toString().replace("-", "").substring(0, 12),
                "ACTIVE",
                LocalDateTime.now(),
                LocalDateTime.now().plusMinutes(30));
        stsGrants.put(grant.grantId(), grant);
        audit(request.subjectAccountId(), request.subjectOrgId(), "STS_ISSUE", "STS", grant.grantId(), "SUCCESS",
                "签发 STS：" + request.scope());
        return grant;
    }

    public StsGrantSnapshot introspectSts(String grantId) {
        var grant = stsGrants.get(grantId);
        if (grant == null) {
            throw new IllegalArgumentException("STS 不存在：" + grantId);
        }
        return grant;
    }

    public StsGrantSnapshot revokeSts(String grantId) {
        var grant = introspectSts(grantId);
        var next = new StsGrantSnapshot(
                grant.grantId(),
                grant.subjectAccountId(),
                grant.subjectOrgId(),
                grant.connectorId(),
                grant.assetId(),
                grant.listingId(),
                grant.orderId(),
                grant.audience(),
                grant.scope(),
                grant.tokenFingerprint(),
                "REVOKED",
                grant.issuedAt(),
                grant.expiresAt());
        stsGrants.put(grantId, next);
        audit(grant.subjectAccountId(), grant.subjectOrgId(), "STS_REVOKE", "STS", grantId, "SUCCESS",
                "撤销 STS：" + grant.scope());
        return next;
    }

    public List<StsGrantSnapshot> stsGrants() {
        return stsGrants.values().stream()
                .sorted(Comparator.comparing(StsGrantSnapshot::issuedAt).reversed())
                .toList();
    }

    public List<StsGrantSnapshot> stsGrantsForAccount(String accountId) {
        var contextOrgIds = contexts(accountId).stream().map(SubjectContext::subjectOrgId).collect(Collectors.toSet());
        return stsGrants.values().stream()
                .filter(item -> item.subjectAccountId().equals(accountId) || contextOrgIds.contains(item.subjectOrgId()))
                .sorted(Comparator.comparing(StsGrantSnapshot::issuedAt).reversed())
                .toList();
    }

    public PageResult<BillingRecord> billings(String keyword) {
        var items = billings.stream()
                .filter(item -> matches(keyword, item.billingId(), item.orderId(), item.payerOrgId(), item.payeeOrgId()))
                .sorted(Comparator.comparing(BillingRecord::createdAt).reversed())
                .toList();
        return new PageResult<>(items, items.size());
    }

    public PageResult<BillingRecord> billingsForAccount(String accountId) {
        var contextOrgIds = contexts(accountId).stream().map(SubjectContext::subjectOrgId).collect(Collectors.toSet());
        var items = billings.stream()
                .filter(item -> item.payerAccountId().equals(accountId) || contextOrgIds.contains(item.payerOrgId()))
                .sorted(Comparator.comparing(BillingRecord::createdAt).reversed())
                .toList();
        return new PageResult<>(items, items.size());
    }

    public List<Map<String, Object>> draftsForAccount(String accountId) {
        var displayName = accountById(accountId).displayName();
        return List.of(
                new LinkedHashMap<>(Map.of(
                        "draftId", "draft-supply-score",
                        "title", displayName + "的供应链景气指数草稿",
                        "themeDomain", "供应链",
                        "sensitivityLevel", "L2",
                        "pricingMode", "NEGOTIABLE",
                        "draftStatus", "REVIEWING",
                        "updatedAt", LocalDateTime.now().minusHours(3).toString())),
                new LinkedHashMap<>(Map.of(
                        "draftId", "draft-device-summary",
                        "title", "设备健康摘要样例",
                        "themeDomain", "工业设备",
                        "sensitivityLevel", "L1",
                        "pricingMode", "FREE",
                        "draftStatus", "DRAFT",
                        "updatedAt", LocalDateTime.now().minusDays(1).toString())));
    }

    public Map<String, Object> submitDraft(String accountId, Map<String, String> request) {
        requireText(request.get("title"), "title is required");
        var draft = new LinkedHashMap<String, Object>();
        draft.put("draftId", "draft-" + shortId());
        draft.put("title", request.get("title"));
        draft.put("themeDomain", firstText(request.get("themeDomain"), "未分类"));
        draft.put("sensitivityLevel", firstText(request.get("sensitivityLevel"), "L2"));
        draft.put("pricingMode", firstText(request.get("pricingMode"), "NEGOTIABLE"));
        draft.put("draftStatus", "SUBMITTED");
        draft.put("updatedAt", LocalDateTime.now().toString());
        audit(accountId, contexts(accountId).stream().findFirst().map(SubjectContext::subjectOrgId).orElse(""),
                "PORTAL_DRAFT_SUBMIT", "LISTING_DRAFT", String.valueOf(draft.get("draftId")), "SUCCESS",
                "用户端提交资产草稿：" + request.get("title"));
        return draft;
    }

    public PageResult<AuditRecord> audits(String keyword) {
        var items = audits.stream()
                .filter(item -> matches(keyword, item.operationType(), item.businessType(), item.businessId(), item.detail()))
                .sorted(Comparator.comparing(AuditRecord::createdAt).reversed())
                .toList();
        return new PageResult<>(items, items.size());
    }

    private void seed() {
        var now = LocalDateTime.now();
        accounts.put("acct-market-admin", new PlatformAccount("acct-market-admin", "market-admin", "13800000000",
                "admin@tds.market", "平台运营官", "PLATFORM_OPERATOR", "VERIFIED", "ACTIVE"));
        accounts.put("acct-zhangsan", new PlatformAccount("acct-zhangsan", "zhangsan", "13800000001",
                "zhangsan@company-b.example", "张三", "ENTERPRISE_LINKED", "VERIFIED", "ACTIVE"));
        accounts.put("acct-lisi", new PlatformAccount("acct-lisi", "lisi", "13800000002",
                "lisi@example.com", "李四", "PERSONAL", "VERIFIED", "ACTIVE"));

        addOrg(new Organization("org-platform", "TDS 数据市场平台", "PLATFORM", "did:tds:market-platform",
                "ACTIVE", "VALID", "ACTIVE", "ACTIVE", now.minusDays(30)));
        addOrg(new Organization("org-a", "企业 A 数据服务", "ENTERPRISE", "did:tds:org-a",
                "ACTIVE", "VALID", "ACTIVE", "ACTIVE", now.minusDays(20)));
        addOrg(new Organization("org-b", "企业 B 智能制造", "ENTERPRISE", "did:tds:org-b",
                "ACTIVE", "VALID", "ACTIVE", "ACTIVE", now.minusDays(18)));
        addOrg(new Organization("org-c", "企业 C 能源运营", "ENTERPRISE", "did:tds:org-c",
                "ACTIVE", "VALID", "ACTIVE", "ACTIVE", now.minusDays(12)));
        addOrg(new Organization("partner-p", "伙伴 P 集成商", "PARTNER", "did:tds:partner-p",
                "ACTIVE", "VALID", "ACTIVE", "ACTIVE", now.minusDays(9)));
        addOrg(new Organization("personal-lisi", "李四个人主体", "PERSONAL", "did:tds:personal-lisi",
                "ACTIVE", "VALID", "ACTIVE", "ACTIVE", now.minusDays(5)));

        memberships.add(new OrganizationMembership("acct-market-admin", "org-platform", "ADMIN", "PLATFORM_APPROVAL", "ACTIVE", now.minusDays(30)));
        memberships.add(new OrganizationMembership("acct-zhangsan", "org-b", "EMPLOYEE", "SSO", "ACTIVE", now.minusDays(10)));
        memberships.add(new OrganizationMembership("acct-lisi", "personal-lisi", "OWNER", "SELF_PERSONAL", "ACTIVE", now.minusDays(5)));
        partnerRelations.add(new PartnerRelation("org-b", "partner-p", List.of("CATALOG_READ", "ASSET_APPLY"), "ACTIVE", "ACTIVE"));

        contexts.put("acct-market-admin", new ArrayList<>(List.of(
                new SubjectContext("ctx-platform-admin", "PLATFORM", "org-platform", "平台运营官", "connector-market-hosted",
                        List.of("PLATFORM_ADMIN", "MARKET_OPERATOR", "TRUST_OPERATOR")))));
        contexts.put("acct-zhangsan", new ArrayList<>(List.of(
                new SubjectContext("ctx-org-b", "ENTERPRISE", "org-b", "企业 B 智能制造", "connector-b",
                        List.of("DATA_APPLICANT", "DATA_APPROVER")))));
        contexts.put("acct-lisi", new ArrayList<>(List.of(
                new SubjectContext("ctx-lisi-personal", "PERSONAL", "personal-lisi", "李四个人", "connector-market-hosted",
                        List.of("PERSONAL_DATA_CONSUMER")))));

        addConnector(new MarketConnector("connector-a", "企业 A Provider Connector", "org-a", "企业 A 数据服务",
                "tds-provider-a", "did:tds:connector-a", "https://a.example.com/api/protocol/2025-1",
                "https://a.internal/api/management", "FULL", List.of("CATALOG", "NEGOTIATION", "TRANSFER"),
                "ONLINE", "VALID", "ACTIVE", now.minusMinutes(12), now.minusMinutes(10)));
        addConnector(new MarketConnector("connector-b", "企业 B Consumer Connector", "org-b", "企业 B 智能制造",
                "tds-consumer-b", "did:tds:connector-b", "https://b.example.com/api/protocol/2025-1",
                "https://b.internal/api/management", "FULL", List.of("CATALOG", "NEGOTIATION", "TRANSFER"),
                "ONLINE", "VALID", "ACTIVE", now.minusMinutes(8), now.minusMinutes(6)));
        addConnector(new MarketConnector("connector-c", "企业 C Provider Connector", "org-c", "企业 C 能源运营",
                "tds-provider-c", "did:tds:connector-c", "https://c.example.com/api/protocol/2025-1",
                "https://c.internal/api/management", "FULL", List.of("CATALOG", "NEGOTIATION", "TRANSFER"),
                "DEGRADED", "VALID", "ACTIVE", now.minusMinutes(20), now.minusMinutes(40)));
        addConnector(new MarketConnector("connector-market-hosted", "市场托管 Consumer Connector", "org-platform", "TDS 数据市场平台",
                "tds-market-hosted", "did:tds:connector-market-hosted", "https://market.example.com/api/protocol/2025-1",
                "https://market.internal/api/management", "HOSTED", List.of("CATALOG", "NEGOTIATION", "TRANSFER", "PERSONAL_DELIVERY"),
                "ONLINE", "VALID", "ACTIVE", now.minusMinutes(2), now.minusMinutes(2)));

        seedCredentials(now);
        seedListings(now);
        seedOrders(now);
        seedAudits(now);
    }

    private void seedCredentials(LocalDateTime now) {
        credentials.add(new CredentialSnapshot("ORGANIZATION", "org-a", "did:tds:org-a", "vc-org-a",
                "TdsOrganizationCredential", "did:tds:market-issuer", "VALID", "VALID", now.minusDays(19), now.plusDays(120)));
        credentials.add(new CredentialSnapshot("ORGANIZATION", "org-b", "did:tds:org-b", "vc-org-b",
                "TdsOrganizationCredential", "did:tds:market-issuer", "VALID", "VALID", now.minusDays(17), now.plusDays(120)));
        credentials.add(new CredentialSnapshot("CONNECTOR", "connector-a", "did:tds:connector-a", "vc-connector-a",
                "TdsConnectorIdentityCredential", "did:tds:market-issuer", "VALID", "VALID", now.minusDays(18), now.plusDays(180)));
        credentials.add(new CredentialSnapshot("CONNECTOR", "connector-b", "did:tds:connector-b", "vc-connector-b",
                "TdsConnectorIdentityCredential", "did:tds:market-issuer", "VALID", "VALID", now.minusDays(15), now.plusDays(180)));
        credentials.add(new CredentialSnapshot("ACCOUNT", "acct-lisi", "did:tds:personal-lisi", "vc-account-lisi",
                "TdsAccountIdentityCredential", "did:tds:market-issuer", "VALID", "VALID", now.minusDays(4), now.plusDays(90)));
    }

    private void seedListings(LocalDateTime now) {
        addListing(new MarketListing("listing-credit-risk", "did:tds:connector-a:asset-credit-risk:v1", "org-a", "企业 A 数据服务",
                "connector-a", "did:tds:connector-a", "asset-credit-risk", "企业信用风险评分",
                "覆盖企业经营、司法、工商变更和履约行为的综合评分资产。",
                "企业征信", List.of("征信", "评分", "API"), "L3", "返回企业统一社会信用代码、评分、风险标签和更新时间。",
                defaultFields(), "仅允许有效企业组织 VC 访问，需要用途审批和订单 STS。", "PAY_PER_USE", "APPROVAL_REQUIRED",
                "ENTERPRISE_ONLY", "ACTIVE", now.minusMinutes(16)));
        addListing(new MarketListing("listing-business-change", "did:tds:connector-a:asset-business-change:v1", "org-a", "企业 A 数据服务",
                "connector-a", "did:tds:connector-a", "asset-business-change", "工商变更事件流",
                "面向风控、供应链和运营系统的企业变更订阅资产。",
                "企业工商", List.of("工商", "订阅", "事件"), "L2", "提供法人、股东、注册资本、经营范围等变更摘要。",
                defaultFields(), "支持订阅模式，伙伴机构需具备 partner relation 授权。", "SUBSCRIPTION", "APPROVAL_REQUIRED",
                "PUBLIC", "ACTIVE", now.minusMinutes(15)));
        addListing(new MarketListing("listing-supply-order", "did:tds:connector-b:asset-supply-order:v1", "org-b", "企业 B 智能制造",
                "connector-b", "did:tds:connector-b", "asset-supply-order", "供应链订单指数",
                "按地区、品类和周期聚合后的供应链订单热度指数。",
                "供应链", List.of("制造", "指数", "聚合"), "L2", "不暴露订单明细，只提供聚合指数和趋势。",
                defaultFields(), "允许个人查看样例，正式使用需企业审批。", "NEGOTIABLE", "OPEN",
                "PUBLIC", "ACTIVE", now.minusMinutes(12)));
        addListing(new MarketListing("listing-energy-load", "did:tds:connector-c:asset-energy-load:v1", "org-c", "企业 C 能源运营",
                "connector-c", "did:tds:connector-c", "asset-energy-load", "园区能耗负载曲线",
                "面向双碳和能耗优化的园区负载曲线数据。",
                "能源", List.of("能源", "双碳", "时序"), "L2", "小时级负载、峰谷、设备类型和节能建议。",
                defaultFields(), "Provider Connector 当前 DEGRADED，新订单需要平台复核。", "PAY_PER_USE", "APPROVAL_REQUIRED",
                "ENTERPRISE_ONLY", "FROZEN", now.minusMinutes(40)));
        addListing(new MarketListing("listing-device-health", "did:tds:connector-c:asset-device-health:v1", "org-c", "企业 C 能源运营",
                "connector-c", "did:tds:connector-c", "asset-device-health", "设备健康状态摘要",
                "设备运行状态、告警摘要和维护建议。",
                "工业设备", List.of("设备", "运维", "摘要"), "L1", "提供设备健康分、状态、告警数量和建议动作。",
                defaultFields(), "公开目录可见，个人可通过市场托管 Connector 使用。", "FREE", "OPEN",
                "PUBLIC", "ACTIVE", now.minusMinutes(32)));
    }

    private void seedOrders(LocalDateTime now) {
        var order = new MarketOrder("order-demo-001", "listing-credit-risk", "企业信用风险评分", "org-a", "connector-a",
                "ENTERPRISE", "org-b", "企业 B 智能制造", "connector-b", "acct-zhangsan", "张三",
                "供应商准入风控评分", "OBJECT_STORAGE", "APPROVED", "VALID", "COMPLETED", "SETTLED",
                "sts-demo-001", now.minusHours(2), now.minusMinutes(70));
        orders.put(order.orderId(), order);
        executions.put(order.orderId(), new ExchangeExecution("exec-demo-001", order.orderId(), "neg-demo-001",
                "contract-demo-001", "transfer-demo-001", "connector-a", "connector-b", "COMPLETED", null,
                now.minusMinutes(90), now.minusMinutes(88)));
        var grant = new StsGrantSnapshot("sts-demo-001", "acct-zhangsan", "org-b", "connector-b", "asset-credit-risk",
                "listing-credit-risk", order.orderId(), "connector:connector-b", "exchange:start", "9fd2314b81aa",
                "ACTIVE", now.minusHours(2), now.plusMinutes(12));
        stsGrants.put(grant.grantId(), grant);
        billings.add(new BillingRecord("bill-demo-001", order.orderId(), "ENTERPRISE", "org-b", "acct-zhangsan",
                "org-a", new BigDecimal("128.00"), "CNY", "SETTLED", "wallet-settle-demo-001", now.minusMinutes(70)));
    }

    private void seedAudits(LocalDateTime now) {
        audits.add(new AuditRecord("audit-001", "req-001", "acct-market-admin", "org-platform", "CONNECTOR_NODE_SYNC",
                "CONNECTOR", "ALL", "SUCCESS", "从 DID 节点目录同步 4 个 Connector。", now.minusMinutes(55)));
        audits.add(new AuditRecord("audit-002", "req-002", "acct-market-admin", "org-platform", "CATALOG_SYNC",
                "CONNECTOR", "connector-a", "SUCCESS", "企业 A Connector 目录同步完成。", now.minusMinutes(50)));
        audits.add(new AuditRecord("audit-003", "req-003", "acct-zhangsan", "org-b", "EXCHANGE_START",
                "MARKET_ORDER", "order-demo-001", "SUCCESS", "企业 B 代表身份完成企业 A 资产交换。", now.minusMinutes(48)));
    }

    private void addOrg(Organization organization) {
        organizations.put(organization.orgId(), organization);
    }

    private void addConnector(MarketConnector connector) {
        connectors.put(connector.connectorId(), connector);
        healthRecords.add(new ConnectorHealthRecord(connector.connectorId(), "STATUS",
                "OFFLINE".equals(connector.healthStatus()) ? "FAILED" : "SUCCESS", 36L,
                "Connector seed health status: " + connector.healthStatus(), LocalDateTime.now().minusMinutes(5)));
    }

    private void addListing(MarketListing listing) {
        listings.put(listing.listingId(), listing);
    }

    private Organization organization(String orgId) {
        var organization = organizations.get(orgId);
        if (organization == null) {
            throw new IllegalArgumentException("组织不存在：" + orgId);
        }
        return organization;
    }

    private PlatformAccount account(String accountId) {
        var account = accounts.get(accountId);
        if (account == null) {
            throw new IllegalArgumentException("账号不存在：" + accountId);
        }
        return account;
    }

    private int countOrganizations(String type) {
        return (int) organizations.values().stream().filter(item -> item.orgType().equals(type)).count();
    }

    private int countConnectors(String status) {
        return (int) connectors.values().stream().filter(item -> item.status().equals(status)).count();
    }

    private String findConnectorByOwner(String ownerOrgId) {
        return connectors.values().stream()
                .filter(item -> item.ownerOrgId().equals(ownerOrgId))
                .findFirst()
                .map(MarketConnector::connectorId)
                .orElse("connector-market-hosted");
    }

    private void cascadeListings(String connectorId, String status) {
        listings.values().stream()
                .filter(item -> item.providerConnectorId().equals(connectorId))
                .map(item -> updateListingStatus(item.listingId(), status, "CONNECTOR_STATUS_CASCADE"))
                .collect(Collectors.toList());
    }

    private MarketConnector copyConnector(MarketConnector current, String healthStatus, String trustStatus, String status,
            LocalDateTime lastHeartbeatAt, LocalDateTime lastCatalogSyncedAt) {
        return new MarketConnector(
                current.connectorId(),
                current.connectorName(),
                current.ownerOrgId(),
                current.ownerOrgName(),
                current.participantId(),
                current.connectorDid(),
                current.protocolAddress(),
                current.managementBaseUrl(),
                current.deploymentMode(),
                current.capabilities(),
                healthStatus,
                trustStatus,
                status,
                lastHeartbeatAt,
                lastCatalogSyncedAt);
    }

    private MarketOrder copyOrder(MarketOrder current, String approvalStatus, String trustStatus, String exchangeStatus,
            String billingStatus, String stsGrantId) {
        return new MarketOrder(
                current.orderId(),
                current.listingId(),
                current.assetTitle(),
                current.providerOrgId(),
                current.providerConnectorId(),
                current.consumerSubjectType(),
                current.consumerOrgId(),
                current.consumerOrgName(),
                current.consumerConnectorId(),
                current.applicantAccountId(),
                current.applicantName(),
                current.usagePurpose(),
                current.deliveryMode(),
                approvalStatus,
                trustStatus,
                exchangeStatus,
                billingStatus,
                stsGrantId,
                current.createdAt(),
                LocalDateTime.now());
    }

    private List<Map<String, String>> defaultFields() {
        return List.of(
                new LinkedHashMap<>(Map.of("name", "subjectId", "type", "STRING", "level", "L1", "description", "主体编号")),
                new LinkedHashMap<>(Map.of("name", "score", "type", "DECIMAL", "level", "L2", "description", "评分或指数")),
                new LinkedHashMap<>(Map.of("name", "updatedAt", "type", "DATETIME", "level", "L1", "description", "更新时间")));
    }

    private boolean matches(String keyword, String... values) {
        if (!StringUtils.hasText(keyword)) {
            return true;
        }
        var lowerKeyword = keyword.toLowerCase(Locale.ROOT);
        for (var value : values) {
            if (value != null && value.toLowerCase(Locale.ROOT).contains(lowerKeyword)) {
                return true;
            }
        }
        return false;
    }

    private void audit(String accountId, String orgId, String operationType, String businessType, String businessId,
            String result, String detail) {
        audits.add(new AuditRecord(
                "audit-" + shortId(),
                "req-" + shortId(),
                firstText(accountId, "system"),
                firstText(orgId, ""),
                operationType,
                businessType,
                businessId,
                result,
                detail,
                LocalDateTime.now()));
    }

    private void requireText(String value, String message) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(message);
        }
    }

    private String firstText(String value, String defaultValue) {
        return StringUtils.hasText(value) ? value : defaultValue;
    }

    private String normalize(String value) {
        return value == null
                ? shortId()
                : value.toLowerCase(Locale.ROOT)
                        .replaceAll("[^a-z0-9\\u4e00-\\u9fa5]+", "-")
                        .replaceAll("^-|-$", "");
    }

    private String capitalize(String value) {
        if (!StringUtils.hasText(value)) {
            return "Unknown";
        }
        var lower = value.toLowerCase(Locale.ROOT);
        return lower.substring(0, 1).toUpperCase(Locale.ROOT) + lower.substring(1);
    }

    private String shortId() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 8);
    }
}
