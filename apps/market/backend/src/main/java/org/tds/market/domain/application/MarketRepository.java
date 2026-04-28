package org.tds.market.domain.application;

import static org.tds.market.domain.model.MarketModels.AuditRecord;
import static org.tds.market.domain.model.MarketModels.AuditArchiveRecord;
import static org.tds.market.domain.model.MarketModels.BillingRecord;
import static org.tds.market.domain.model.MarketModels.AssetDetailSnapshot;
import static org.tds.market.domain.model.MarketModels.CatalogSnapshot;
import static org.tds.market.domain.model.MarketModels.ConnectorHealthRecord;
import static org.tds.market.domain.model.MarketModels.CredentialSnapshot;
import static org.tds.market.domain.model.MarketModels.ExchangeStatusEvent;
import static org.tds.market.domain.model.MarketModels.RetryTask;
import static org.tds.market.domain.model.MarketModels.OutboxEvent;
import static org.tds.market.domain.model.MarketModels.ListingSyncRecord;
import static org.tds.market.domain.model.MarketModels.IdempotencyRecord;
import static org.tds.market.domain.model.MarketModels.FunctionalChecks;
import static org.tds.market.domain.model.MarketModels.EnterpriseSyncResult;
import static org.tds.market.domain.model.MarketModels.EnterpriseMembershipAuthorizedEvent;
import static org.tds.market.domain.model.MarketModels.EnterpriseAssetPublishedEvent;
import static org.tds.market.domain.model.MarketModels.DeliveryRecord;
import static org.tds.market.domain.model.MarketModels.ExchangeExecution;
import static org.tds.market.domain.model.MarketModels.MarketConnector;
import static org.tds.market.domain.model.MarketModels.MarketListing;
import static org.tds.market.domain.model.MarketModels.MarketOrder;
import static org.tds.market.domain.model.MarketModels.ListingPublishWorkflow;
import static org.tds.market.domain.model.MarketModels.OrderApprovalPolicy;
import static org.tds.market.domain.model.MarketModels.OrgIssuerAuthorization;
import static org.tds.market.domain.model.MarketModels.PortalDraft;
import static org.tds.market.domain.model.MarketModels.MetricCard;
import static org.tds.market.domain.model.MarketModels.Organization;
import static org.tds.market.domain.model.MarketModels.OrganizationMembership;
import static org.tds.market.domain.model.MarketModels.Overview;
import static org.tds.market.domain.model.MarketModels.PageResult;
import static org.tds.market.domain.model.MarketModels.PartnerRelation;
import static org.tds.market.domain.model.MarketModels.PlatformAccount;
import static org.tds.market.domain.model.MarketModels.ProductionCapability;
import static org.tds.market.domain.model.MarketModels.SettlementSnapshot;
import static org.tds.market.domain.model.MarketModels.SubjectCredentialBinding;
import static org.tds.market.domain.model.MarketModels.WalletProjection;
import static org.tds.market.domain.model.MarketModels.WalletSnapshot;
import static org.tds.market.domain.model.MarketModels.StsGrantSnapshot;
import static org.tds.market.domain.model.MarketModels.SubjectContext;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;
import org.tds.market.domain.account.infrastructure.persistence.MarketAuthPersistence;
import org.tds.market.domain.application.query.MarketJdbcAccountQueryService;
import org.tds.market.domain.application.query.MarketJdbcCredentialQueryService;
import org.tds.market.domain.application.query.MarketJdbcFlowQueryService;
import org.tds.market.domain.application.query.MarketJdbcListingQueryService;
import org.tds.market.domain.application.query.MarketJdbcOrderQueryService;
import org.tds.market.domain.application.query.MarketJdbcTableCounter;
import org.tds.market.domain.connector.infrastructure.persistence.MarketConnectorPersistence;
import org.tds.market.domain.identity.infrastructure.persistence.MarketCredentialPersistence;
import org.tds.market.domain.listing.infrastructure.persistence.MarketListingPersistence;
import org.tds.market.domain.listing.infrastructure.persistence.MarketListingPersistence.ListingSource;
import org.tds.market.domain.model.MarketModels.CreateConnectorRequest;
import org.tds.market.domain.model.MarketModels.CreateOrderRequest;
import org.tds.market.domain.model.MarketModels.CreateOrganizationRequest;
import org.tds.market.domain.application.TrustedSpaceExchangeAdapter.DataExchangeCommand;
import org.tds.market.domain.application.TrustedSpaceAssetAdapter.AssetCreationResult;
import org.tds.market.domain.application.TrustedSpaceAssetAdapter.CreateAssetCommand;
import org.tds.market.domain.model.MarketModels.IssueStsRequest;
import org.tds.market.domain.model.MarketModels.LoginRequest;
import org.tds.market.domain.model.MarketModels.AuthSession;
import org.tds.market.domain.model.MarketModels.RegisterAccountRequest;
import org.tds.market.domain.order.infrastructure.persistence.MarketFlowPersistence;
import org.tds.market.domain.order.infrastructure.persistence.MarketOrderPersistence;

@Repository
public class MarketRepository implements MarketSessionQuery, MarketSubjectContextQuery {
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final DateTimeFormatter REGISTRATION_CODE_FORMAT = DateTimeFormatter.ofPattern("yyMMdd");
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
    private final List<DeliveryRecord> deliveries = new ArrayList<>();
    private final List<AuditRecord> audits = new ArrayList<>();
    private final Map<String, ListingSyncRecord> listingSyncRecords = new ConcurrentHashMap<>();
    private final Map<String, OutboxEvent> outboxEvents = new ConcurrentHashMap<>();
    private final Map<String, RetryTask> retryTasks = new ConcurrentHashMap<>();
    private final Map<String, IdempotencyRecord> idempotencyRecords = new ConcurrentHashMap<>();
    private final Map<String, String> listingPayloadHashes = new ConcurrentHashMap<>();
    private final Map<String, AuthSession> sessions = new ConcurrentHashMap<>();
    private final Map<String, PortalDraft> portalDrafts = new ConcurrentHashMap<>();
    private final Map<String, ListingPublishWorkflow> publishWorkflows = new ConcurrentHashMap<>();
    private final Map<String, AssetDetailSnapshot> detailSnapshots = new ConcurrentHashMap<>();
    private final Map<String, WalletProjection> walletProjections = new ConcurrentHashMap<>();
    private final Map<String, EnterpriseAssetPublishedEvent> latestAssetEvents = new ConcurrentHashMap<>();
    private final Map<String, OrgIssuerAuthorization> issuerAuthorizations = new ConcurrentHashMap<>();
    private final Map<String, SubjectCredentialBinding> subjectCredentialBindings = new ConcurrentHashMap<>();
    private final Map<String, CatalogSnapshot> catalogSnapshots = new ConcurrentHashMap<>();
    private final Map<String, OrderApprovalPolicy> approvalPolicies = new ConcurrentHashMap<>();
    private final Map<String, ExchangeStatusEvent> exchangeStatusEvents = new ConcurrentHashMap<>();
    private final Map<String, WalletSnapshot> walletSnapshots = new ConcurrentHashMap<>();
    private final Map<String, SettlementSnapshot> settlementSnapshots = new ConcurrentHashMap<>();
    private final Map<String, AuditArchiveRecord> auditArchives = new ConcurrentHashMap<>();
    private final Map<String, Integer> loginFailures = new ConcurrentHashMap<>();
    private final Map<String, String> lockedLoginNames = new ConcurrentHashMap<>();
    private final Map<String, String> localAccountPasswords = new ConcurrentHashMap<>();
    private final Map<String, SubjectContext> currentContexts = new ConcurrentHashMap<>();
    private TrustedSpaceExchangeAdapter trustedSpaceExchangeAdapter = new LocalTrustedSpaceExchangeAdapter();
    private TrustedSpaceAssetAdapter trustedSpaceAssetAdapter = new LocalTrustedSpaceAssetAdapter();
    private EnterpriseAssetDetailClient enterpriseAssetDetailClient = new LocalEnterpriseAssetDetailClient();
    private ConnectorCatalogClient connectorCatalogClient = new LocalConnectorCatalogClient();
    private VerificationCodeService verificationCodeService = new LocalDateVerificationCodeService();
    private IdentityAuthClient identityAuthClient = new LocalIdentityAuthClient("market-dev-password");
    private IdentityCredentialClient identityCredentialClient = new LocalIdentityCredentialClient();
    private ConnectorManagementClient connectorManagementClient = new LocalConnectorManagementClient();
    private TrustedSpaceWalletAdapter trustedSpaceWalletAdapter;
    private MarketAuthPersistence authPersistence;
    private MarketListingPersistence listingPersistence;
    private MarketOrderPersistence orderPersistence;
    private MarketFlowPersistence flowPersistence;
    private MarketConnectorPersistence connectorPersistence;
    private MarketCredentialPersistence credentialPersistence;
    private JdbcTemplate jdbcTemplate;
    private MarketJdbcAccountQueryService jdbcAccountQuery;
    private MarketJdbcListingQueryService jdbcListingQuery;
    private MarketJdbcOrderQueryService jdbcOrderQuery;
    private MarketJdbcCredentialQueryService jdbcCredentialQuery;
    private MarketJdbcFlowQueryService jdbcFlowQuery;
    private MarketJdbcTableCounter jdbcTableCounter;
    private boolean demoMode = true;

    public MarketRepository() {
        seed();
    }

    @Value("${tds.market.security.demo-mode:true}")
    public void setDemoMode(boolean demoMode) {
        this.demoMode = demoMode;
        if (!demoMode) {
            purgeDemoSessions();
        }
    }

    @Autowired(required = false)
    public void setJdbcTemplate(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
        this.jdbcAccountQuery = new MarketJdbcAccountQueryService(jdbcTemplate);
        this.jdbcListingQuery = new MarketJdbcListingQueryService(jdbcTemplate);
        this.jdbcOrderQuery = new MarketJdbcOrderQueryService(jdbcTemplate);
        this.jdbcCredentialQuery = new MarketJdbcCredentialQueryService(jdbcTemplate);
        this.jdbcFlowQuery = new MarketJdbcFlowQueryService(jdbcTemplate);
        this.jdbcTableCounter = new MarketJdbcTableCounter(jdbcTemplate);
        if (!demoMode) {
            purgeDemoSessions();
        }
        if (countTable("market_listing", 0) == 0) {
            mirrorSeedToDatabase();
        }
    }

    @Autowired(required = false)
    public void setTrustedSpaceExchangeAdapter(TrustedSpaceExchangeAdapter trustedSpaceExchangeAdapter) {
        if (trustedSpaceExchangeAdapter != null) {
            this.trustedSpaceExchangeAdapter = trustedSpaceExchangeAdapter;
        }
    }

    @Autowired(required = false)
    public void setTrustedSpaceAssetAdapter(TrustedSpaceAssetAdapter trustedSpaceAssetAdapter) {
        if (trustedSpaceAssetAdapter != null) {
            this.trustedSpaceAssetAdapter = trustedSpaceAssetAdapter;
        }
    }

    @Autowired(required = false)
    public void setEnterpriseAssetDetailClient(EnterpriseAssetDetailClient enterpriseAssetDetailClient) {
        if (enterpriseAssetDetailClient != null) {
            this.enterpriseAssetDetailClient = enterpriseAssetDetailClient;
        }
    }

    @Autowired(required = false)
    public void setConnectorCatalogClient(ConnectorCatalogClient connectorCatalogClient) {
        if (connectorCatalogClient != null) {
            this.connectorCatalogClient = connectorCatalogClient;
        }
    }

    @Autowired(required = false)
    public void setVerificationCodeService(VerificationCodeService verificationCodeService) {
        if (verificationCodeService != null) {
            this.verificationCodeService = verificationCodeService;
        }
    }

    @Autowired(required = false)
    public void setIdentityAuthClient(IdentityAuthClient identityAuthClient) {
        if (identityAuthClient != null) {
            this.identityAuthClient = identityAuthClient;
        }
    }

    @Autowired(required = false)
    public void setIdentityCredentialClient(IdentityCredentialClient identityCredentialClient) {
        if (identityCredentialClient != null) {
            this.identityCredentialClient = identityCredentialClient;
        }
    }

    @Autowired(required = false)
    public void setConnectorManagementClient(ConnectorManagementClient connectorManagementClient) {
        if (connectorManagementClient != null) {
            this.connectorManagementClient = connectorManagementClient;
        }
    }

    @Autowired(required = false)
    public void setTrustedSpaceWalletAdapter(TrustedSpaceWalletAdapter trustedSpaceWalletAdapter) {
        this.trustedSpaceWalletAdapter = trustedSpaceWalletAdapter;
    }

    @Autowired(required = false)
    public void setAuthPersistence(MarketAuthPersistence authPersistence) {
        this.authPersistence = authPersistence;
    }

    @Autowired(required = false)
    public void setListingPersistence(MarketListingPersistence listingPersistence) {
        this.listingPersistence = listingPersistence;
    }

    @Autowired(required = false)
    public void setOrderPersistence(MarketOrderPersistence orderPersistence) {
        this.orderPersistence = orderPersistence;
    }

    @Autowired(required = false)
    public void setFlowPersistence(MarketFlowPersistence flowPersistence) {
        this.flowPersistence = flowPersistence;
    }

    @Autowired(required = false)
    public void setConnectorPersistence(MarketConnectorPersistence connectorPersistence) {
        this.connectorPersistence = connectorPersistence;
    }

    @Autowired(required = false)
    public void setCredentialPersistence(MarketCredentialPersistence credentialPersistence) {
        this.credentialPersistence = credentialPersistence;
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

    public Map<String, Object> publicOverview() {
        var publicListings = publicListings(null).records();
        return new LinkedHashMap<>(Map.of(
                "metrics", List.of(
                        new MetricCard("公开资产", String.valueOf(publicListings.size()), "可直接浏览", "PUBLIC"),
                        new MetricCard("入驻企业", String.valueOf(countOrganizations("ENTERPRISE")), "企业同步投影", "ACTIVE"),
                        new MetricCard("在线 Connector", String.valueOf(countConnectors("ACTIVE")), "可信交换可用", "ONLINE")),
                "featuredListings", publicListings.stream().limit(6).toList()));
    }

    public PlatformAccount currentAccount() {
        return accountById("acct-market-admin");
    }

    public PlatformAccount accountById(String accountId) {
        return account(accountId);
    }

    public PlatformAccount registerAccount(RegisterAccountRequest request) {
        requireText(request.loginName(), "loginName is required");
        verifyRegistrationCode(request);
        var accountId = "acct-" + normalize(request.loginName());
        if (accounts.containsKey(accountId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "账号已存在：" + request.loginName());
        }
        var account = new PlatformAccount(
                accountId,
                request.loginName(),
                firstText(request.phone(), ""),
                firstText(request.email(), request.loginName() + "@example.com"),
                firstText(request.displayName(), request.loginName()),
                "PERSONAL",
                "UNVERIFIED",
                "ACTIVE");
        accounts.put(accountId, account);
        rememberLocalPassword(request);
        mirrorAccount(account);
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
        var personalContext = new SubjectContext(
                "ctx-" + personalOrgId,
                "PERSONAL",
                personalOrgId,
                account.displayName() + "个人",
                "connector-market-hosted",
                List.of("PERSONAL_DATA_CONSUMER"));
        contexts.put(accountId, new ArrayList<>(List.of(personalContext)));
        mirrorSubjectContext(accountId, personalContext);
        setCurrentContext(accountId, personalContext.contextId());
        var credential = new CredentialSnapshot(
                "ACCOUNT",
                accountId,
                "did:tds:" + personalOrgId,
                "vc-account-" + normalize(request.loginName()),
                "TdsAccountIdentityCredential",
                "did:tds:market-issuer",
                "VALID",
                "VALID",
                LocalDateTime.now(),
                LocalDateTime.now().plusDays(180));
        credentials.add(credential);
        mirrorCredential(credential);
        var binding = new SubjectCredentialBinding(
                "binding-" + normalize(request.loginName()),
                "org-platform",
                accountId,
                personalOrgId,
                "did:tds:" + personalOrgId,
                credential.credentialId(),
                credential.credentialType(),
                "ACTIVE",
                credential.issuedAt(),
                credential.expiresAt());
        subjectCredentialBindings.put(binding.bindingId(), binding);
        mirrorSubjectCredentialBinding(binding);
        audit(accountId, personalOrgId, "ACCOUNT_REGISTER", "ACCOUNT", accountId, "SUCCESS", "平台注册账号：" + account.displayName());
        return account;
    }

    private void rememberLocalPassword(RegisterAccountRequest request) {
        if ("local-session".equalsIgnoreCase(identityAuthClient.mode()) && StringUtils.hasText(request.password())) {
            localAccountPasswords.put(normalize(request.loginName()), request.password());
        }
    }

    private void verifyRegistrationCode(RegisterAccountRequest request) {
        var providedCode = firstText(request.verificationCode(), LocalDate.now().format(REGISTRATION_CODE_FORMAT));
        if (!verificationCodeService.verify(request.phone(), request.loginName(), providedCode)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "手机验证码不正确，开发环境使用当前日期 yyMMdd，生产环境走短信验证码服务");
        }
    }

    public PlatformAccount login(LoginRequest request) {
        var auth = authenticateLogin(request);
        return accountForLogin(request, auth);
    }

    private IdentityAuthClient.AuthResult authenticateLogin(LoginRequest request) {
        requireText(request.loginName(), "loginName is required");
        if (isAdminLogin(request) && !isSuperAdminLoginName(request.loginName())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "管理后台仅允许超级管理员账号登录");
        }
        if (lockedLoginNames.containsKey(normalize(request.loginName()))) {
            throw new ResponseStatusException(HttpStatus.LOCKED, "账号已锁定，请联系管理员或 IAM 解锁");
        }
        var auth = authenticateLocalRegisteredAccount(request);
        if (auth == null) {
            auth = identityAuthClient.authenticate(request);
        }
        if (!auth.authenticated()) {
            recordLoginFailure(request.loginName(), auth.reason());
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, firstText(auth.reason(), "IAM 登录认证失败"));
        }
        return auth;
    }

    private IdentityAuthClient.AuthResult authenticateLocalRegisteredAccount(LoginRequest request) {
        if (!"local-session".equalsIgnoreCase(identityAuthClient.mode())) {
            return null;
        }
        var expectedPassword = localAccountPasswords.get(normalize(request.loginName()));
        if (!StringUtils.hasText(expectedPassword)) {
            return null;
        }
        if (!expectedPassword.equals(request.password())) {
            return new IdentityAuthClient.AuthResult(false, request.loginName(), "", "", LocalDateTime.now(), "账号密码不正确");
        }
        return identityAuthClient.authenticate(new LoginRequest(
                request.loginName(), null, request.verificationCode(), request.loginChannel()));
    }

    private PlatformAccount accountForLogin(LoginRequest request, IdentityAuthClient.AuthResult auth) {
        var account = accounts.values().stream()
                .filter(item -> item.loginName().equalsIgnoreCase(request.loginName()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("账号不存在：" + request.loginName()));
        if ("PLATFORM_OPERATOR".equalsIgnoreCase(account.accountType()) && !isSuperAdminLoginName(account.loginName())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "管理后台仅允许超级管理员账号登录");
        }
        loginFailures.remove(normalize(request.loginName()));
        audit(account.accountId(), "", "ACCOUNT_LOGIN", "ACCOUNT", account.accountId(), "SUCCESS",
                "登录数据市场平台，authMode=" + identityAuthClient.mode());
        return account;
    }

    private boolean isAdminLogin(LoginRequest request) {
        return "ADMIN".equalsIgnoreCase(firstText(request.loginChannel(), ""));
    }

    private boolean isSuperAdminLoginName(String loginName) {
        return "market-admin".equals(normalize(loginName));
    }

    public Map<String, Object> registerAccountWithSession(RegisterAccountRequest request) {
        var account = registerAccount(request);
        var session = createSession(account.accountId(), null);
        return authPayload(account, session);
    }

    public Map<String, Object> loginWithSession(LoginRequest request) {
        var auth = authenticateLogin(request);
        var account = accountForLogin(request, auth);
        var session = createSession(account.accountId(), auth.accessToken());
        return authPayload(account, session);
    }

    public Map<String, Object> refreshSession(String token) {
        var current = sessionByToken(token);
        if (current == null || !"ACTIVE".equalsIgnoreCase(current.status())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "当前会话不存在或已失效");
        }
        var refreshed = identityAuthClient.refresh(token);
        var session = createSession(current.accountId(), refreshed.accessToken());
        audit(current.accountId(), "", "ACCOUNT_TOKEN_REFRESH", "ACCOUNT", current.accountId(), "SUCCESS",
                "刷新市场会话，authMode=" + identityAuthClient.mode());
        return authPayload(account(current.accountId()), session);
    }

    public Map<String, Object> logout(String token) {
        var session = sessionByToken(token);
        if (session == null) {
            return Map.of("status", "LOGGED_OUT");
        }
        var revoked = new AuthSession(
                session.sessionId(),
                session.accountId(),
                session.tokenFingerprint(),
                "REVOKED",
                session.issuedAt(),
                session.expiresAt());
        sessions.put(revoked.sessionId(), revoked);
        mirrorSession(revoked);
        audit(revoked.accountId(), "", "ACCOUNT_LOGOUT", "ACCOUNT", revoked.accountId(), "SUCCESS", "退出数据市场平台");
        return Map.of("status", "LOGGED_OUT");
    }

    public AuthSession sessionByToken(String token) {
        if (!StringUtils.hasText(token)) {
            return null;
        }
        if (mybatisAuthSourceOfTruth()) {
            return authPersistence.sessionByToken(token);
        }
        if (jdbcSourceOfTruth()) {
            return jdbcAccountQuery.sessionByToken(token);
        }
        return sessions.values().stream()
                .filter(item -> token.equals(item.tokenFingerprint()))
                .findFirst()
                .orElse(null);
    }

    public List<SubjectContext> contexts(String accountId) {
        if (mybatisAuthSourceOfTruth()) {
            return authPersistence.contexts(accountId);
        }
        if (jdbcSourceOfTruth()) {
            return jdbcAccountQuery.contexts(accountId);
        }
        return contexts.getOrDefault(accountId, List.of());
    }

    public SubjectContext currentContext(String accountId) {
        var current = currentContexts.get(accountId);
        if (current != null) {
            return current;
        }
        return contexts(accountId).stream().findFirst().orElse(null);
    }

    public SubjectContext switchCurrentContext(String accountId, String contextId) {
        return setCurrentContext(accountId, contextId);
    }

    private SubjectContext setCurrentContext(String accountId, String contextId) {
        var selected = contexts(accountId).stream()
                .filter(item -> item.contextId().equals(contextId))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "当前账号无权切换到该代表主体"));
        currentContexts.put(accountId, selected);
        mirrorCurrentContext(accountId, selected);
        audit(accountId, selected.subjectOrgId(), "SUBJECT_CONTEXT_SWITCH", "SUBJECT_CONTEXT", selected.contextId(), "SUCCESS",
                "切换当前代表身份：" + selected.displayName());
        return selected;
    }

    public PlatformAccount principalAccount(String accountId, String fallbackAccountId) {
        var resolved = firstText(accountId, fallbackAccountId);
        return account(resolved);
    }

    public MarketOrder createOrderForPrincipal(String accountId, CreateOrderRequest request) {
        var account = account(accountId);
        var requestedOrgId = firstText(request.consumerOrgId(), "");
        var allowedContexts = contexts(account.accountId());
        var current = currentContext(account.accountId());
        if (current == null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "当前账号没有可代表主体");
        }
        if (StringUtils.hasText(requestedOrgId) && !current.subjectOrgId().equals(requestedOrgId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "资产申请必须使用当前代表身份，请先切换主体上下文");
        }
        if (StringUtils.hasText(request.consumerSubjectType()) && !current.subjectType().equals(request.consumerSubjectType())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "资产申请主体类型必须来自当前登录上下文");
        }
        if (StringUtils.hasText(request.consumerConnectorId()) && !current.connectorId().equals(request.consumerConnectorId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "资产申请 Connector 必须来自当前登录上下文");
        }
        var selectedContext = allowedContexts.stream()
                .filter(item -> item.contextId().equals(current.contextId()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("当前账号无权代表主体申请资产：" + current.subjectOrgId()));
        return createOrder(new CreateOrderRequest(
                request.listingId(),
                selectedContext.subjectType(),
                selectedContext.subjectOrgId(),
                selectedContext.connectorId(),
                account.accountId(),
                request.usagePurpose(),
                request.deliveryMode()));
    }

    public Map<String, Object> submitDraftForPrincipal(String accountId, Map<String, String> request) {
        account(accountId);
        return submitDraft(accountId, request);
    }

    public EnterpriseSyncResult syncEnterpriseAsset(EnterpriseAssetPublishedEvent event) {
        requireText(event.sourceEventId(), "sourceEventId is required");
        requireText(event.schemaVersion(), "schemaVersion is required");
        requireText(event.sourceTenantId(), "sourceTenantId is required");
        requireText(event.sourceAssetDraftId(), "sourceAssetDraftId is required");
        var existing = findListingSyncRecord(event.sourceEventId());
        if (existing != null) {
            return new EnterpriseSyncResult(event.sourceEventId(), existing.syncStatus(), existing.listingId(), existing.syncRecordId(), "duplicate event replay");
        }
        var now = LocalDateTime.now();
        var version = event.assetVersion() == null ? 1 : event.assetVersion();
        var payloadHash = payloadHash(event.listing());
        var sourceSystem = "enterprise-space";
        var listingKey = sourceSystem + ":" + event.sourceAssetDraftId() + ":" + version;
        var priorVersion = maxAssetVersion(event.sourceAssetDraftId());
        if (version < priorVersion) {
            var syncRecord = new ListingSyncRecord("sync-" + shortId(), event.sourceEventId(), event.schemaVersion(), sourceSystem,
                    event.sourceTenantId(), event.sourceAssetDraftId(), event.sourcePublishOrderId(), version, null, payloadHash,
                    "STALE_IGNORED", "stale assetVersion " + version + " < " + priorVersion, now, now);
            listingSyncRecords.put(event.sourceEventId(), syncRecord);
            audit("enterprise-space", event.sourceOrgId(), "ENTERPRISE_LISTING_SYNC", "LISTING", event.sourceAssetDraftId(), "STALE_IGNORED", syncRecord.errorMessage());
            return new EnterpriseSyncResult(event.sourceEventId(), syncRecord.syncStatus(), null, syncRecord.syncRecordId(), syncRecord.errorMessage());
        }
        var hashKey = event.sourceAssetDraftId() + ":" + version;
        var priorHash = lookupPayloadHash(hashKey, event.sourceAssetDraftId(), version);
        if (priorHash != null && !priorHash.equals(payloadHash)) {
            var syncRecord = new ListingSyncRecord("sync-" + shortId(), event.sourceEventId(), event.schemaVersion(), sourceSystem,
                    event.sourceTenantId(), event.sourceAssetDraftId(), event.sourcePublishOrderId(), version, null, payloadHash,
                    "CONFLICT", "same source asset/version received different payload hash", now, now);
            listingSyncRecords.put(event.sourceEventId(), syncRecord);
            audit("enterprise-space", event.sourceOrgId(), "ENTERPRISE_LISTING_SYNC", "LISTING", event.sourceAssetDraftId(), "CONFLICT", syncRecord.errorMessage());
            return new EnterpriseSyncResult(event.sourceEventId(), syncRecord.syncStatus(), null, syncRecord.syncRecordId(), syncRecord.errorMessage());
        }
        listingPayloadHashes.put(hashKey, payloadHash);
        var listingPayload = event.listing() == null ? Map.<String, Object>of() : event.listing();
        var listingId = "listing-" + normalize(event.sourceAssetDraftId());
        var providerOrgId = firstText(event.sourceOrgId(), stringValue(listingPayload.get("providerOrgId"), "org-a"));
        var providerOrg = organizations.get(providerOrgId);
        var providerOrgName = providerOrg == null ? stringValue(listingPayload.get("providerOrgName"), providerOrgId) : providerOrg.orgName();
        var connectorId = stringValue(listingPayload.get("connectorId"), findConnectorByOwner(providerOrgId));
        var providerDid = stringValue(listingPayload.get("providerDid"), connectors.containsKey(connectorId) ? connector(connectorId).connectorDid() : "did:tds:" + connectorId);
        var listing = new MarketListing(
                listingId,
                listingKey,
                providerOrgId,
                providerOrgName,
                connectorId,
                providerDid,
                event.sourceAssetDraftId(),
                stringValue(listingPayload.get("title"), "企业协同空间同步资产"),
                stringValue(listingPayload.get("summary"), "来自 enterprise-space 审批通过后的市场投影。"),
                stringValue(listingPayload.get("category"), "企业协同"),
                stringList(listingPayload.get("tags"), List.of("enterprise-space", "synced")),
                stringValue(listingPayload.get("sensitivityLevel"), "L2"),
                stringValue(listingPayload.get("sampleSummary"), "样例字段来自企业协同空间发布快照。"),
                defaultFields(),
                stringValue(listingPayload.get("policySummary"), "企业已在关联 Connector 上架资产，市场验证身份后签发 STS。"),
                stringValue(listingPayload.get("pricingMode"), "DISPLAY_LEDGER_ONLY"),
                "APPROVAL_REQUIRED",
                stringValue(listingPayload.get("visibility"), "PUBLIC"),
                "DELETE".equalsIgnoreCase(firstText(event.operation(), "UPSERT")) ? "OFFLINE" : "PENDING_REVIEW",
                now);
        listings.put(listingId, listing);
        mirrorListing(listing, new ListingSource(
                sourceSystem,
                event.sourceTenantId(),
                providerOrgId,
                event.sourceAssetDraftId(),
                event.sourcePublishOrderId(),
                version,
                payloadHash));
        var syncRecord = new ListingSyncRecord("sync-" + shortId(), event.sourceEventId(), event.schemaVersion(), sourceSystem,
                event.sourceTenantId(), event.sourceAssetDraftId(), event.sourcePublishOrderId(), version, listingId, payloadHash, "SYNCED", null, now, now);
        listingSyncRecords.put(event.sourceEventId(), syncRecord);
        mirrorListingSyncRecord(syncRecord);
        var syncIdempotency = new IdempotencyRecord(event.sourceEventId(), "ENTERPRISE_ASSET_SYNC", listingId, payloadHash, "COMPLETED", now, now);
        idempotencyRecords.put(event.sourceEventId(), syncIdempotency);
        mirrorIdempotency(syncIdempotency);
        latestAssetEvents.put(listingId, event);
        var approvalStatus = stringValue(listingPayload.get("approvalStatus"), "APPROVED");
        var detailUrl = safeDetailUrl(stringValue(listingPayload.get("detailUrl"), ""));
        var detailApi = stringValue(listingPayload.get("detailApi"), "");
        var workflow = new ListingPublishWorkflow(
                listingId,
                event.sourceAssetDraftId(),
                firstText(event.sourcePublishOrderId(), "publish-" + event.sourceAssetDraftId()),
                version,
                approvalStatus,
                stringValue(listingPayload.get("approvalProof"), event.sourceEventId()),
                "APPROVED".equalsIgnoreCase(approvalStatus) ? "MARKET_REVIEW_PENDING" : "ENTERPRISE_REJECTED",
                null,
                "PROVIDER_CATALOG_PENDING",
                null,
                "NOT_STARTED",
                detailUrl,
                detailApi,
                List.of(),
                now);
        publishWorkflows.put(listingId, workflow);
        portalDrafts.computeIfPresent(event.sourceAssetDraftId(), (ignored, draft) -> new PortalDraft(
                draft.draftId(), draft.accountId(), draft.subjectContextId(), draft.subjectOrgId(), draft.subjectType(), draft.subjectDisplayName(),
                draft.sourceConnectorId(), draft.title(), draft.themeDomain(), draft.sensitivityLevel(), draft.pricingMode(),
                firstText(detailUrl, draft.detailUrl()), firstText(detailApi, draft.detailApi()), draft.description(), draft.policySummary(),
                approvalStatus, workflow.marketReviewStatus(), workflow.trustedSpaceStatus(), workflow.detailSyncStatus(), "ENTERPRISE_APPROVED", listingId, null,
                draft.validationErrors(), now));
        audit("enterprise-space", providerOrgId, "ENTERPRISE_LISTING_SYNC", "LISTING", listingId, "SUCCESS",
                "企业协同空间资产发布事件已同步为市场 Listing，等待市场审核：" + listing.title());
        return new EnterpriseSyncResult(event.sourceEventId(), "SYNCED", listingId, syncRecord.syncRecordId(), "listing upserted; market review pending");
    }

    public EnterpriseSyncResult syncEnterpriseMembership(EnterpriseMembershipAuthorizedEvent event) {
        requireText(event.sourceEventId(), "sourceEventId is required");
        var existing = findIdempotencyRecord(event.sourceEventId());
        if (existing != null) {
            return new EnterpriseSyncResult(event.sourceEventId(), existing.status(), existing.businessId(), event.sourceEventId(), "duplicate event replay");
        }
        var now = LocalDateTime.now();
        var accountId = firstText(event.marketAccountId(), "pending-" + normalize(event.sourceUserId()));
        var pending = !accounts.containsKey(accountId);
        if (pending) {
            var pendingAccount = new PlatformAccount(accountId, accountId, "", accountId + "@pending.enterprise", accountId,
                    "ENTERPRISE_PENDING", "UNVERIFIED", "PENDING_BINDING");
            accounts.put(accountId, pendingAccount);
            mirrorAccount(pendingAccount);
        }
        var orgId = firstText(event.sourceOrgId(), event.sourceTenantId());
        var roleList = event.roles() == null || event.roles().isEmpty() ? List.of("DATA_APPLICANT") : event.roles();
        var membership = new OrganizationMembership(accountId, orgId, firstText(event.subjectType(), "ENTERPRISE_MEMBER"),
                "ENTERPRISE_SPACE_SYNC", pending ? "PENDING_ACCOUNT_LINK" : "ACTIVE", now);
        memberships.add(membership);
        mirrorMembership(accountId, orgId, membership.memberType(), membership.source(), membership.status(), event.sourceEventId(), now);
        if (!pending || accounts.containsKey(accountId)) {
            var context = new SubjectContext(
                    "ctx-" + orgId + "-" + normalize(accountId),
                    event.subjectType() != null && event.subjectType().contains("PARTNER") ? "PARTNER" : "ENTERPRISE",
                    orgId,
                    organizations.getOrDefault(orgId, new Organization(orgId, orgId, "ENTERPRISE", "did:tds:" + orgId, "ACTIVE", "VALID", "ACTIVE", "ACTIVE", now)).orgName(),
                    findConnectorByOwner(orgId),
                    roleList);
            contexts.computeIfAbsent(accountId, ignored -> new ArrayList<>()).add(context);
            mirrorSubjectContext(accountId, context);
        }
        var idempotency = new IdempotencyRecord(
                event.sourceEventId(),
                "ENTERPRISE_MEMBERSHIP_SYNC",
                accountId,
                payloadHash(Map.of("accountId", accountId, "roles", roleList.toString())),
                pending ? "PENDING_ACCOUNT_LINK" : "COMPLETED",
                now,
                now);
        idempotencyRecords.put(event.sourceEventId(), idempotency);
        mirrorIdempotency(idempotency);
        audit("enterprise-space", orgId, "ENTERPRISE_MEMBERSHIP_SYNC", "MEMBERSHIP", accountId, pending ? "PENDING" : "SUCCESS",
                "企业协同空间授权同步：" + roleList);
        return new EnterpriseSyncResult(event.sourceEventId(), pending ? "PENDING_ACCOUNT_LINK" : "SYNCED", accountId, event.sourceEventId(),
                pending ? "market account pending link" : "membership synced");
    }

    public List<ListingSyncRecord> listingSyncRecords() {
        if (mybatisListingSourceOfTruth()) {
            return listingPersistence.syncRecords();
        }
        if (jdbcSourceOfTruth()) {
            return jdbcListingQuery.syncRecords();
        }
        return listingSyncRecords.values().stream()
                .sorted(Comparator.comparing(ListingSyncRecord::receivedAt).reversed())
                .toList();
    }

    public List<OutboxEvent> outboxEvents() {
        if (mybatisOrderSourceOfTruth()) {
            return orderPersistence.outboxEvents();
        }
        if (jdbcSourceOfTruth()) {
            return jdbcOrderQuery.outboxEvents();
        }
        return outboxEvents.values().stream()
                .sorted(Comparator.comparing(OutboxEvent::createdAt).reversed())
                .toList();
    }

    public List<RetryTask> retryTasks() {
        if (mybatisFlowSourceOfTruth()) {
            return flowPersistence.retryTasks();
        }
        if (jdbcSourceOfTruth()) {
            return jdbcFlowQuery.retryTasks();
        }
        return retryTasks.values().stream()
                .sorted(Comparator.comparing(RetryTask::createdAt).reversed())
                .toList();
    }

    public FunctionalChecks functionalChecks() {
        var counts = new LinkedHashMap<String, Object>();
        counts.put("accounts", countTable("market_account", accounts.size()));
        counts.put("listings", countTable("market_listing", listings.size()));
        counts.put("orders", countTable("market_order", orders.size()));
        counts.put("stsGrants", countTable("market_sts_grant", stsGrants.size()));
        counts.put("deliveries", countTable("market_delivery_record", deliveries.size()));
        counts.put("auditRecords", countTable("market_audit_record", audits.size()));
        counts.put("outboxEvents", countTable("market_outbox_event", outboxEvents.size()));
        counts.put("retryTasks", countTable("market_retry_task", retryTasks.size()));
        counts.put("syncRecords", countTable("market_listing_sync_record", listingSyncRecords.size()));
        counts.put("issuerAuthorizations", countTable("market_org_issuer_authorization", issuerAuthorizations.size()));
        counts.put("subjectCredentialBindings", countTable("market_subject_credential_binding", subjectCredentialBindings.size()));
        counts.put("catalogSnapshots", countTable("market_catalog_snapshot", catalogSnapshots.size()));
        counts.put("assetDetailSnapshots", countTable("market_asset_detail_snapshot", detailSnapshots.size()));
        counts.put("approvalPolicies", countTable("market_order_approval_policy", approvalPolicies.size()));
        counts.put("exchangeStatusEvents", countTable("market_exchange_status_event", exchangeStatusEvents.size()));
        counts.put("walletSnapshots", countTable("market_wallet_snapshot", walletSnapshots.size()));
        counts.put("settlementSnapshots", countTable("market_settlement_snapshot", settlementSnapshots.size()));
        counts.put("auditArchives", countTable("market_audit_archive", auditArchives.size()));
        var retryable = retryTasks().stream().anyMatch(task -> "OPEN".equals(task.retryStatus()));
        var seeded = Number.class.cast(counts.get("listings")).longValue() > 0;
        var persistenceMode = persistenceMode();
        var productionCapabilities = productionCapabilities(persistenceMode, retryable);
        var productionGaps = productionCapabilities.stream()
                .filter(item -> !"PASS".equals(item.status()))
                .toList();
        return new FunctionalChecks(
                persistenceMode,
                mybatisAuthSourceOfTruth() || jdbcSourceOfTruth()
                        ? "schema.sql/init.sql applied through mysql profile"
                        : "schema.sql/init.sql available for mysql profile",
                seeded ? "SEEDED" : "EMPTY",
                "header principal + role matrix enabled",
                "OIDC/JWT gateway seam recorded; production IdP integration required",
                "personal and enterprise member subject contexts enabled",
                "multi-enterprise Connector registry, health, DID challenge and VC lifecycle enabled",
                "DID/VC/STS issue boundary enabled; production identity-service / trusted-space integration required",
                "asset-published.v1 and membership-authorized.v1 enabled",
                "TrustedSpaceExchangeAdapter boundary enabled; production EDC adapter integration required",
                retryable ? "RETRYABLE" : "READY",
                productionCapabilities,
                productionGaps,
                counts);
    }

    public Map<String, Object> productionReadiness() {
        var checks = functionalChecks();
        var readiness = new LinkedHashMap<String, Object>();
        readiness.put("architectureDocument", "PRODUCTION_DATA_MARKET_ARCHITECTURE.md");
        readiness.put("summary", readinessSummary(checks.productionGaps()));
        readiness.put("lastProbeTime", LocalDateTime.now());
        readiness.put("statusLegend", Map.of(
                "PASS", "代码/配置已满足当前生产护栏",
                "WARN", "可启动但需要运维处理或观察",
                "BLOCKED", "生产启动/发布前必须修复",
                "EXTERNAL_REQUIRED", "需接入外部权威服务或 staging endpoint"));
        readiness.put("persistenceMode", checks.persistenceMode());
        readiness.put("ssoStatus", checks.ssoStatus());
        readiness.put("accountCollaborationStatus", checks.accountCollaborationStatus());
        readiness.put("connectorGovernanceStatus", checks.connectorGovernanceStatus());
        readiness.put("identityIssuanceStatus", checks.identityIssuanceStatus());
        readiness.put("walletSettlementStatus", "trusted data space/base wallet-status API required; Market keeps snapshots, walletSettlementId and trace references only");
        readiness.put("walletAuthorityStatus", "AUTHORITATIVE_VIA_TRUSTED_SPACE_BASE");
        readiness.put("trustedSpaceAdapterStatus", checks.trustedSpaceAdapterStatus());
        readiness.put("linuxImagePublishStatus", "scripts/release/push-images-to-registry.sh requires Linux by default");
        readiness.put("capabilities", checks.productionCapabilities());
        readiness.put("gaps", checks.productionGaps());
        readiness.put("counts", checks.counts());
        return readiness;
    }

    private String readinessSummary(List<ProductionCapability> gaps) {
        if (gaps.isEmpty()) {
            return "READY";
        }
        if (gaps.stream().anyMatch(item -> "BLOCKED".equalsIgnoreCase(item.status()))) {
            return "BLOCKED";
        }
        if (gaps.stream().anyMatch(item -> "WARN".equalsIgnoreCase(item.status()))) {
            return "WARN";
        }
        return "EXTERNAL_REQUIRED";
    }

    private List<ProductionCapability> productionCapabilities(String persistenceMode, boolean retryable) {
        return List.of(
                capability(
                        "MYSQL_PERSISTENCE",
                        "市场 MySQL 持久化",
                        "mysql".equalsIgnoreCase(persistenceMode) ? "PASS" : "BLOCKED",
                        persistenceMode,
                        "生产环境继续使用 mysql profile 和 schema.sql/init.sql",
                        "spring.profiles.active,tds.market.persistence.mode,MARKET_DB_URL",
                        "prod 必须叠加 mysql profile，并在 readiness 中确认不是 memory"),
                capability(
                        "MULTI_ENTERPRISE_CONNECTOR_GOVERNANCE",
                        "多企业 Connector 管理",
                        "EXTERNAL_REQUIRED",
                        "Connector registry, health check, DID challenge, VC issue and status lifecycle",
                        "接入生产 Connector 管理面后补充真实健康探测 SLA",
                        "TDS_CONNECTOR_MANAGEMENT_MODE,TDS_CONNECTOR_HEALTH_PATH,TDS_CONNECTOR_CHALLENGE_PATH,TDS_CONNECTOR_VERIFY_CHALLENGE_PATH,TDS_CONNECTOR_CREDENTIAL_ISSUE_PATH,TDS_CONNECTOR_CREDENTIAL_VERIFY_PATH",
                        "生产配置必须指向真实 Connector management endpoint，不能使用 local/mock"),
                capability(
                        "ACCOUNT_COLLABORATION",
                        "账号协同",
                        "EXTERNAL_REQUIRED",
                        "personal subject context plus enterprise membership-authorized.v1 sync",
                        "接入 HR/SCIM 后补充离职回收和跨空间权限对账",
                        "TDS_ACCOUNT_AUTH_MODE,TDS_ACCOUNT_VERIFICATION_MODE,TDS_IAM_BASE_URL,TDS_SMS_VERIFY_PATH",
                        "账号、主体和当前代表身份必须来自登录会话/企业授权事件，不能来自请求传入 impersonation id"),
                capability(
                        "ASSET_USE_FLOW",
                        "资产上架和使用闭环",
                        "EXTERNAL_REQUIRED",
                        "enterprise asset sync, listing, order, STS, exchange, delivery and billing snapshot records",
                        "生产压测后补充 SLA 和限流策略",
                        "TDS_ASSET_CREATE_PATH,TDS_EXCHANGE_START_PATH,TDS_IDENTITY_STS_ISSUE_PATH",
                        "订单使用前校验当前代表身份和 VC，有效后才进入 STS/exchange"),
                capability(
                        "OUTBOX_RETRY_AUDIT",
                        "Outbox 重试和审计",
                        retryable ? "WARN" : "PASS",
                        retryable
                                ? "market_outbox_event has open retry task; DLQ/retry is visible"
                                : "market_outbox_event, retry task, audit and billing ledgers",
                        retryable ? "处理 OPEN retry task 并检查可信空间回调/DLQ" : "接入统一 observability 后补充 traceId 贯穿",
                        "market_outbox_event,market_retry_task",
                        "生产 cockpit 应显示 retry/DLQ/failure reason，避免交换失败静默"),
                capability(
                        "LINUX_IMAGE_PUBLISH",
                        "Linux 镜像上传",
                        "PASS",
                        "push-images-to-registry.sh requires Linux unless ALLOW_NON_LINUX_IMAGE_PUSH=1",
                        "在 Linux CI 或发布机执行 ACR 登录、构建和 push",
                        "TARGET_PLATFORM,REQUIRED_IMAGE_PLATFORM,ALLOW_NON_LINUX_IMAGE_PUSH",
                        "发布前验证 linux/amd64 manifest 并保留 rollback 镜像标签"),
                capability(
                        "SSO_GATEWAY",
                        "全系统 SSO 登录",
                        "EXTERNAL_REQUIRED",
                        "Market has bearer session and trusted-header seam",
                        "接入生产 OIDC/JWT 网关、统一登出、token 刷新和租户映射",
                        "TDS_ACCOUNT_AUTH_MODE,TDS_IAM_BASE_URL,TDS_IAM_LOGIN_PATH,TDS_IAM_REFRESH_PATH,TDS_IAM_AUTH_TOKEN",
                        "生产 profile 必须配置 iam + https IAM endpoint，禁用 local-session"),
                capability(
                        "IDENTITY_SERVICE_ADAPTER",
                        "identity-service 身份签发/校验/撤销",
                        "EXTERNAL_REQUIRED",
                        "DID/VC/STS issue/verify/revoke boundary is present in market service",
                        "配置生产 identity-service endpoint、证书、密钥托管和签发审计",
                        "TDS_IDENTITY_SERVICE_BASE_URL,TDS_IDENTITY_CREDENTIAL_MODE,TDS_IDENTITY_CREDENTIAL_ISSUE_PATH,TDS_IDENTITY_CREDENTIAL_VERIFY_PATH,TDS_IDENTITY_CREDENTIAL_REVOKE_PATH,TDS_IDENTITY_STS_ISSUE_PATH",
                        "生产必须走 identity-service / 可信空间 STS，Market 只保存凭证和 STS 快照"),
                capability(
                        "TRUSTED_SPACE_BASE_WALLET",
                        "可信数据空间底座钱包/交易/结算权威查询",
                        "EXTERNAL_REQUIRED",
                        "Market stores market_wallet_snapshot, market_settlement_snapshot, billing mirror and walletSettlementId only; real adapter exposes wallet, transaction and settlement status paths",
                        "通过可信数据空间底座统一接口查询钱包、交易和结算状态；底座内部可委托 wallet-service",
                        "TDS_TRUSTED_SPACE_BASE_URL,TDS_WALLET_SERVICE_BASE_URL,TDS_WALLET_QUERY_PATH,TDS_TRANSACTION_QUERY_PATH,TDS_SETTLEMENT_QUERY_PATH",
                        "不要在 Market 本域维护主账本；只持久化快照、traceId 和 signatureVerified"),
                capability(
                        "TRUSTED_SPACE_ADAPTER",
                        "可信数据空间底座交换",
                        "EXTERNAL_REQUIRED",
                        "TrustedSpaceExchangeAdapter isolates STS and exchange calls behind outbox",
                        "绑定生产 EDC 管理面、DSP 地址、policy/agreement 和 transfer result callback",
                        "TDS_MARKET_TRUSTED_SPACE_MODE,TDS_TRUSTED_SPACE_BASE_URL,TDS_ASSET_CREATE_PATH,TDS_EXCHANGE_START_PATH,TDS_TRUSTED_SPACE_AUTH_TOKEN",
                        "生产 profile 必须为 real + https，回调需具备幂等、验签、retry/DLQ 可见性"));
    }

    private ProductionCapability capability(
            String code,
            String name,
            String status,
            String evidence,
            String nextAction,
            String envKey,
            String remediationHint) {
        return new ProductionCapability(code, name, status, evidence, nextAction, envKey, remediationHint);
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
        requireText(request.participantId(), "participantId is required");
        requireText(request.connectorDid(), "connectorDid is required");
        requireText(request.protocolAddress(), "protocolAddress is required");
        requireText(request.managementBaseUrl(), "managementBaseUrl is required");
        var owner = organization(request.ownerOrgId());
        var now = LocalDateTime.now();
        var connector = new MarketConnector(
                request.connectorId(),
                firstText(request.connectorName(), request.connectorId()),
                owner.orgId(),
                owner.orgName(),
                request.participantId(),
                request.connectorDid(),
                request.protocolAddress(),
                request.managementBaseUrl(),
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
        var health = connectorManagementClient.health(current);
        var capabilities = health.capabilities() == null || health.capabilities().isEmpty() ? current.capabilities() : health.capabilities();
        var next = new MarketConnector(current.connectorId(), current.connectorName(), current.ownerOrgId(), current.ownerOrgName(),
                current.participantId(), current.connectorDid(), current.protocolAddress(), current.managementBaseUrl(), current.deploymentMode(),
                capabilities, health.healthStatus(), health.trustStatus(), current.status(), LocalDateTime.now(), current.lastCatalogSyncedAt());
        connectors.put(connectorId, next);
        healthRecords.add(new ConnectorHealthRecord(
                connectorId,
                "STATUS",
                "SUCCESS",
                health.latencyMs(),
                health.message(),
                LocalDateTime.now()));
        audit("acct-market-admin", current.ownerOrgId(), "CONNECTOR_HEALTH_CHECK", "CONNECTOR", connectorId, "SUCCESS",
                "Connector 健康检查通过，mode=" + connectorManagementClient.mode() + "，metadata=" + jsonValue(health.metadata()));
        return next;
    }

    public Map<String, Object> connectorChallenge(String connectorId) {
        var connector = connector(connectorId);
        var challengeId = "challenge-" + shortId();
        var challengeText = "TDS-MARKET:" + connector.connectorDid() + ":" + challengeId;
        connectorManagementClient.challenge(connector, challengeText);
        audit("acct-market-admin", connector.ownerOrgId(), "CONNECTOR_CHALLENGE_CREATE", "CONNECTOR", connectorId, "SUCCESS",
                "生成 Connector 入驻握手 challenge，mode=" + connectorManagementClient.mode());
        return Map.of(
                "connectorId", connectorId,
                "challengeId", challengeId,
                "challengeText", challengeText,
                "expiresAt", LocalDateTime.now().plusMinutes(10).toString());
    }

    public MarketConnector verifyConnectorChallenge(String connectorId) {
        var connector = connector(connectorId);
        var verified = connectorManagementClient.verifyChallenge(connector, "TDS-MARKET:" + connector.connectorDid());
        if (!verified.verified()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, firstText(verified.message(), "Connector challenge 验证失败"));
        }
        var next = copyConnector(connector, connector.healthStatus(), "VALID", "ACTIVE", LocalDateTime.now(), connector.lastCatalogSyncedAt());
        connectors.put(connectorId, next);
        audit("acct-market-admin", connector.ownerOrgId(), "CONNECTOR_CHALLENGE_VERIFY", "CONNECTOR", connectorId, "SUCCESS",
                "Connector DID / endpoint 控制权握手通过，traceId=" + firstText(verified.traceId(), "-"));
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
        var issued = connectorManagementClient.issueCredential(current);
        var issuedAt = issued.issuedAt() == null ? LocalDateTime.now() : issued.issuedAt();
        var credential = new CredentialSnapshot(
                "CONNECTOR",
                connectorId,
                current.connectorDid(),
                firstText(issued.credentialId(), "vc-connector-" + connectorId),
                "TdsConnectorIdentityCredential",
                "did:tds:market-issuer",
                firstText(issued.credentialStatus(), "VALID"),
                firstText(issued.verifyStatus(), "VALID"),
                issuedAt,
                issued.expiresAt() == null ? issuedAt.plusDays(180) : issued.expiresAt());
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
        var connector = connector(connectorId);
        var credential = credentials.stream()
                .filter(item -> item.subjectType().equals("CONNECTOR") && item.subjectId().equals(connectorId))
                .findFirst()
                .orElseGet(() -> issueConnectorCredential(connectorId));
        var verified = connectorManagementClient.verifyCredential(connector, credential.credentialId());
        if (!"VALID".equalsIgnoreCase(verified.status()) && !"VALID".equalsIgnoreCase(verified.verifyStatus())) {
            return revokeCredential(credential.credentialId());
        }
        return credential;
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
        if (mybatisListingSourceOfTruth()) {
            var items = listingPersistence.listings(keyword, status, visibility);
            return new PageResult<>(items, items.size());
        }
        if (jdbcSourceOfTruth()) {
            return jdbcListingQuery.listings(keyword, status, visibility);
        }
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
        if (mybatisListingSourceOfTruth()) {
            var listing = listingPersistence.listingById(listingId);
            if (listing != null) {
                return listing;
            }
            throw new IllegalArgumentException("市场资产不存在：" + listingId);
        }
        if (jdbcSourceOfTruth()) {
            var listing = jdbcListingQuery.listingById(listingId);
            if (listing != null) {
                return listing;
            }
            throw new IllegalArgumentException("市场资产不存在：" + listingId);
        }
        var listing = listings.get(listingId);
        if (listing == null) {
            throw new IllegalArgumentException("市场资产不存在：" + listingId);
        }
        return listing;
    }

    public MarketListing publicListing(String listingId) {
        var listing = listing(listingId);
        if (!"PUBLIC".equalsIgnoreCase(listing.visibility()) || !"ACTIVE".equalsIgnoreCase(listing.listingStatus())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "公开市场中不存在该资产");
        }
        return listing;
    }

    public Map<String, Object> publicListingDetail(String listingId) {
        return listingDetail(publicListing(listingId));
    }

    public List<CatalogSnapshot> catalogSnapshots(String connectorId) {
        return catalogSnapshots.values().stream()
                .filter(item -> !StringUtils.hasText(connectorId) || connectorId.equals(item.connectorId()))
                .sorted(Comparator.comparing(CatalogSnapshot::capturedAt).reversed())
                .toList();
    }

    public List<OrderApprovalPolicy> approvalPolicies() {
        listings.values().forEach(this::approvalPolicyForListing);
        return approvalPolicies.values().stream()
                .sorted(Comparator.comparing(OrderApprovalPolicy::updatedAt).reversed())
                .toList();
    }

    public OrderApprovalPolicy upsertApprovalPolicy(
            String listingId,
            String approvalMode,
            String identityRequirement,
            String approverType) {
        var listing = listing(listingId);
        var now = LocalDateTime.now();
        var policy = new OrderApprovalPolicy(
                "policy-" + normalize(listingId),
                listing.listingId(),
                listing.providerOrgId(),
                firstText(approvalMode, listing.applyMode()).toUpperCase(Locale.ROOT),
                firstText(identityRequirement, "VALID_SUBJECT_CREDENTIAL"),
                firstText(approverType, "OPEN".equalsIgnoreCase(firstText(approvalMode, listing.applyMode())) ? "SYSTEM" : "PROVIDER_OR_PLATFORM"),
                "ACTIVE",
                now);
        approvalPolicies.put(listing.listingId(), policy);
        mirrorApprovalPolicy(policy);
        audit("acct-market-admin", listing.providerOrgId(), "ORDER_APPROVAL_POLICY_UPSERT", "LISTING", listingId, "SUCCESS",
                "更新资产审批策略：" + policy.approvalMode());
        return policy;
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
        mirrorListing(next);
        audit("acct-market-admin", current.providerOrgId(), operation, "LISTING", listingId, "SUCCESS",
                "市场资产状态更新为 " + status);
        return next;
    }

    public List<MarketListing> syncCatalog(String connectorId) {
        var connector = connector(connectorId);
        var now = LocalDateTime.now();
        var catalog = connectorCatalogClient.fetch(connector);
        var snapshot = new CatalogSnapshot(
                "catalog-" + shortId(),
                connector.connectorId(),
                catalog.sourceUrl(),
                payloadHash(Map.of("connectorId", connector.connectorId(), "rawPayload", catalog.rawPayload())),
                catalog.syncStatus(),
                catalog.rawPayload(),
                now);
        catalogSnapshots.put(snapshot.snapshotId(), snapshot);
        mirrorCatalogSnapshot(snapshot);
        var nextConnector = copyConnector(connector, connector.healthStatus(), connector.trustStatus(), connector.status(), connector.lastHeartbeatAt(), now);
        connectors.put(connectorId, nextConnector);
        for (Map<String, Object> asset : catalog.assets()) {
            var listing = listingFromCatalogAsset(connector, asset, now);
            listings.put(listing.listingId(), listing);
            mirrorListing(listing);
            upsertCatalogPublishWorkflow(listing, asset, snapshot.snapshotId(), now);
            approvalPolicyForListing(listing);
        }
        var owned = listings.values().stream()
                .filter(item -> item.providerConnectorId().equals(connectorId))
                .toList();
        if (owned.isEmpty() && !connectorCatalogClient.authoritative()) {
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
            mirrorListing(listing);
            upsertCatalogPublishWorkflow(listing, Map.of(
                    "assetId", listing.assetId(),
                    "listingId", listing.listingId(),
                    "globalAssetKey", listing.globalAssetKey(),
                    "detailUrl", "https://" + connector.ownerOrgId() + ".example.com/assets/" + listing.assetId(),
                    "listingStatus", listing.listingStatus()), snapshot.snapshotId(), now);
            approvalPolicyForListing(listing);
        }
        audit("acct-market-admin", connector.ownerOrgId(), "CATALOG_SYNC", "CONNECTOR", connectorId, "SUCCESS",
                "Connector Catalog 已同步，snapshot=" + snapshot.snapshotId());
        return listings.values().stream()
                .filter(item -> item.providerConnectorId().equals(connectorId))
                .sorted(Comparator.comparing(MarketListing::catalogSyncedAt).reversed())
                .toList();
    }

    private MarketListing listingFromCatalogAsset(MarketConnector connector, Map<String, Object> asset, LocalDateTime now) {
        var assetId = firstText(stringValue(asset.get("assetId"), ""), stringValue(asset.get("id"), "asset-" + shortId()));
        var listingId = firstText(stringValue(asset.get("listingId"), ""), "listing-" + normalize(connector.connectorId()) + "-" + normalize(assetId));
        var tags = stringList(asset.get("tags"), List.of("Catalog"));
        var applyMode = stringValue(asset.get("applyMode"), "APPROVAL_REQUIRED").toUpperCase(Locale.ROOT);
        return new MarketListing(
                listingId,
                stringValue(asset.get("globalAssetKey"), connector.connectorDid() + ":" + assetId + ":v1"),
                stringValue(asset.get("providerOrgId"), connector.ownerOrgId()),
                stringValue(asset.get("providerOrgName"), connector.ownerOrgName()),
                connector.connectorId(),
                connector.connectorDid(),
                assetId,
                stringValue(firstPresent(asset, "title", "name"), connector.ownerOrgName() + " Catalog 资产"),
                stringValue(firstPresent(asset, "description", "summary"), "Connector Catalog 同步资产。"),
                stringValue(firstPresent(asset, "themeDomain", "category"), "Catalog"),
                tags,
                stringValue(asset.get("sensitivityLevel"), "L2"),
                stringValue(asset.get("sampleSummary"), "Catalog 提供的资产摘要"),
                defaultFields(),
                stringValue(asset.get("policySummary"), "以 Connector Catalog 策略和可信空间合约为准。"),
                stringValue(asset.get("pricingMode"), "NEGOTIABLE"),
                applyMode,
                stringValue(asset.get("visibility"), "ENTERPRISE_ONLY"),
                stringValue(asset.get("listingStatus"), "PENDING_REVIEW"),
                now);
    }

    private void upsertCatalogPublishWorkflow(MarketListing listing, Map<String, Object> asset, String snapshotId, LocalDateTime now) {
        var existing = publishWorkflows.get(listing.listingId());
        var marketReviewStatus = firstText(stringValue(asset.get("marketReviewStatus"), ""),
                "ACTIVE".equalsIgnoreCase(listing.listingStatus()) ? "MARKET_APPROVED" : "MARKET_REVIEW_PENDING");
        var detailUrl = safeDetailUrl(stringValue(asset.get("detailUrl"), ""));
        var detailApi = stringValue(asset.get("detailApi"), "");
        var workflow = new ListingPublishWorkflow(
                listing.listingId(),
                firstText(existing == null ? null : existing.draftId(), listing.assetId()),
                firstText(stringValue(asset.get("sourcePublishOrderId"), ""), existing == null ? "catalog-" + snapshotId : existing.sourcePublishOrderId()),
                existing == null ? 1 : existing.assetVersion(),
                "APPROVED",
                firstText(stringValue(asset.get("approvalProof"), ""), "connector-catalog:" + snapshotId),
                marketReviewStatus,
                existing == null ? null : existing.marketReviewComment(),
                "PROVIDER_CATALOG_VERIFIED",
                listing.assetId(),
                existing == null ? "NOT_STARTED" : existing.detailSyncStatus(),
                firstText(detailUrl, existing == null ? "" : existing.detailUrl()),
                firstText(detailApi, existing == null ? "" : existing.detailApi()),
                existing == null ? List.of() : existing.sanitizerWarnings(),
                now);
        publishWorkflows.put(listing.listingId(), workflow);
    }

    private Object firstPresent(Map<String, Object> source, String... keys) {
        for (String key : keys) {
            var value = source.get(key);
            if (value != null && StringUtils.hasText(String.valueOf(value))) {
                return value;
            }
        }
        return null;
    }

    public MarketListing syncListingFromEnterprise(String listingId) {
        return updateListingStatus(listingId, "ACTIVE", "ENTERPRISE_LISTING_SYNC");
    }

    public PageResult<MarketOrder> orders(String keyword) {
        if (mybatisOrderSourceOfTruth()) {
            var items = orderPersistence.orders(keyword);
            return new PageResult<>(items, items.size());
        }
        if (jdbcSourceOfTruth()) {
            return jdbcOrderQuery.orders(keyword);
        }
        var items = orders.values().stream()
                .filter(item -> matches(keyword, item.orderId(), item.assetTitle(), item.consumerOrgName(), item.applicantName()))
                .sorted(Comparator.comparing(MarketOrder::updatedAt).reversed())
                .toList();
        return new PageResult<>(items, items.size());
    }

    public PageResult<MarketOrder> ordersForAccount(String accountId, String keyword) {
        var contextOrgIds = contexts(accountId).stream().map(SubjectContext::subjectOrgId).collect(Collectors.toSet());
        if (mybatisOrderSourceOfTruth()) {
            var items = orderPersistence.ordersForAccount(accountId, contextOrgIds, keyword);
            return new PageResult<>(items, items.size());
        }
        if (jdbcSourceOfTruth()) {
            return jdbcOrderQuery.ordersForAccount(accountId, contextOrgIds, keyword);
        }
        var items = orders.values().stream()
                .filter(item -> item.applicantAccountId().equals(accountId) || contextOrgIds.contains(item.consumerOrgId()))
                .filter(item -> matches(keyword, item.orderId(), item.assetTitle(), item.consumerOrgName(), item.applicantName()))
                .sorted(Comparator.comparing(MarketOrder::updatedAt).reversed())
                .toList();
        return new PageResult<>(items, items.size());
    }

    public List<MarketOrder> deliveriesForAccount(String accountId) {
        var contextOrgIds = contexts(accountId).stream().map(SubjectContext::subjectOrgId).collect(Collectors.toSet());
        if (mybatisOrderSourceOfTruth()) {
            return orderPersistence.deliveredOrdersForAccount(accountId, contextOrgIds);
        }
        if (jdbcSourceOfTruth()) {
            return jdbcOrderQuery.deliveredOrdersForAccount(accountId, contextOrgIds);
        }
        return ordersForAccount(accountId, "").records().stream()
                .filter(item -> !"NOT_STARTED".equals(item.exchangeStatus()) || StringUtils.hasText(item.stsGrantId()))
                .toList();
    }

    public MarketOrder order(String orderId) {
        if (mybatisOrderSourceOfTruth()) {
            var order = orderPersistence.orderById(orderId);
            if (order != null) {
                return order;
            }
            throw new IllegalArgumentException("市场订单不存在：" + orderId);
        }
        if (jdbcSourceOfTruth()) {
            var order = jdbcOrderQuery.orderById(orderId);
            if (order != null) {
                return order;
            }
            throw new IllegalArgumentException("市场订单不存在：" + orderId);
        }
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
        var policy = approvalPolicyForListing(listing);
        var approvedByPolicy = "OPEN".equalsIgnoreCase(policy.approvalMode());
        var identityValid = hasActiveIdentity(account.accountId(), consumerOrg.orgId());
        if (!identityValid) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "当前代表主体没有有效身份凭证，不能创建资产使用订单或进入 STS/交换");
        }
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
                approvedByPolicy ? "APPROVED" : "SUBMITTED",
                "VALID",
                approvedByPolicy ? "EXCHANGE_INTENT_CREATED" : "NOT_STARTED",
                "PENDING",
                null,
                now,
                now);
        orders.put(orderId, order);
        mirrorOrder(order);
        if (approvedByPolicy) {
            createExchangeOutbox(order);
        }
        audit(account.accountId(), consumerOrg.orgId(), "ORDER_CREATE", "MARKET_ORDER", orderId, "SUCCESS",
                "创建市场订单：" + listing.title() + "，审批策略=" + policy.approvalMode());
        return order;
    }

    public MarketOrder updateOrderApproval(String orderId, String approvalStatus, String operation) {
        var current = order(orderId);
        var exchangeStatus = current.exchangeStatus();
        if ("APPROVED".equals(approvalStatus) && "NOT_STARTED".equals(exchangeStatus)) {
            exchangeStatus = "EXCHANGE_INTENT_CREATED";
        }
        var next = copyOrder(current, approvalStatus, current.trustStatus(), exchangeStatus, current.billingStatus(), current.stsGrantId());
        orders.put(orderId, next);
        mirrorOrder(next);
        if ("APPROVED".equals(approvalStatus)) {
            createExchangeOutbox(next);
        }
        audit(current.applicantAccountId(), current.consumerOrgId(), operation, "MARKET_ORDER", orderId, "SUCCESS",
                "订单审批状态更新为 " + approvalStatus);
        return next;
    }

    public StsGrantSnapshot issueStsForOrder(String orderId) {
        var order = order(orderId);
        if (!"APPROVED".equals(order.approvalStatus())) {
            throw new IllegalArgumentException("订单未审批通过，不能签发 STS");
        }
        if (!hasActiveIdentity(order.applicantAccountId(), order.consumerOrgId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "当前代表主体没有有效身份，不能签发 STS");
        }
        var existing = findActiveGrantByOrderId(orderId);
        if (existing != null) {
            return existing;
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
        var grantActive = "ACTIVE".equalsIgnoreCase(grant.status());
        var next = copyOrder(order, order.approvalStatus(), grantActive ? "VALID" : grant.status(),
                order.exchangeStatus(), order.billingStatus(), grantActive ? grant.grantId() : order.stsGrantId());
        orders.put(orderId, next);
        mirrorOrder(next);
        if (grantActive) {
            markOutboxRunning(orderId, "STS issued: " + grant.grantId());
        } else if ("FAILED".equalsIgnoreCase(grant.status()) || "ERROR".equalsIgnoreCase(grant.status())) {
            markOutboxFailed(orderId, "STS issue failed: " + grant.grantId());
        } else {
            markOutboxRunning(orderId, "STS issue " + grant.status() + ": " + grant.grantId());
        }
        return grant;
    }

    public ExchangeExecution startExchange(String orderId) {
        var order = order(orderId);
        if (!StringUtils.hasText(order.stsGrantId())) {
            throw new IllegalArgumentException("订单尚未签发 STS，不能发起交换");
        }
        var existing = findExchangeExecution(orderId);
        if (existing != null && "COMPLETED".equals(existing.exchangeStatus())) {
            return existing;
        }
        var commandKey = "exchange:" + orderId;
        var listing = listing(order.listingId());
        var exchange = trustedSpaceExchangeAdapter.startDataExchange(new DataExchangeCommand(
                order.orderId(),
                order.listingId(),
                listing.assetId(),
                order.providerConnectorId(),
                order.consumerConnectorId(),
                order.stsGrantId(),
                commandKey));
        var execution = new ExchangeExecution(
                existing == null ? firstText(exchange.executionId(), "exec-" + shortId()) : existing.executionId(),
                order.orderId(),
                exchange.negotiationId(),
                exchange.contractAgreementId(),
                exchange.transferId(),
                order.providerConnectorId(),
                order.consumerConnectorId(),
                firstText(exchange.exchangeStatus(), "COMPLETED"),
                exchange.errorMessage(),
                exchange.startedAt(),
                exchange.completedAt());
        executions.put(orderId, execution);
        mirrorExchange(execution);
        var exchangeTraceId = "trace-" + commandKey;
        recordExchangeStatusEvent(execution, exchangeTraceId, trustedSpaceWalletAdapter == null ? "LOCAL_DEMO_UNVERIFIED" : "AUTHORITATIVE_PENDING");
        var exchangeCompleted = "COMPLETED".equalsIgnoreCase(execution.exchangeStatus());
        if (exchangeCompleted && !billingExists(orderId)) {
            var billing = new BillingRecord(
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
                    LocalDateTime.now());
            recordWalletAndSettlementSnapshots(order, listing, billing, execution, exchangeTraceId);
            billings.add(billing);
            mirrorBilling(billing);
        }
        var next = copyOrder(order, order.approvalStatus(), order.trustStatus(),
                execution.exchangeStatus(), exchangeCompleted ? "SETTLED" : order.billingStatus(), order.stsGrantId());
        orders.put(orderId, next);
        mirrorOrder(next);
        if (exchangeCompleted && !deliveryExists(orderId)) {
            var delivery = new DeliveryRecord(
                    "delivery-" + shortId(),
                    "DLV-" + orderId.toUpperCase(Locale.ROOT),
                    orderId,
                    order.listingId(),
                    order.deliveryMode(),
                    "DELIVERED",
                    "/workspace/deliveries/" + orderId,
                    commandKey + ":delivery",
                    LocalDateTime.now());
            deliveries.add(delivery);
            mirrorDelivery(delivery);
        }
        if (exchangeCompleted) {
            markOutboxCompleted(orderId, "transfer completed: " + execution.transferId());
        } else {
            markOutboxRunning(orderId, firstText(execution.errorMessage(), "transfer started: " + execution.transferId()));
        }
        audit(order.applicantAccountId(), order.consumerOrgId(), "EXCHANGE_START", "MARKET_ORDER", orderId,
                exchangeCompleted ? "SUCCESS" : "PROCESSING",
                firstText(exchange.responseSummary(), "交换状态=" + execution.exchangeStatus()));
        return execution;
    }

    public ExchangeExecution exchangeStatus(String orderId) {
        var existing = findExchangeExecution(orderId);
        if (existing != null) {
            return existing;
        }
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

    public ExchangeExecution recordExchangeCallback(String orderId, Map<String, String> payload) {
        var order = order(orderId);
        var existing = findExchangeExecution(orderId);
        var signatureVerified = verifyCallbackSignature(payload) ? "VERIFIED" : "FAILED";
        if ("FAILED".equals(signatureVerified)) {
            markOutboxFailed(orderId, "exchange callback signature verification failed");
            audit(order.applicantAccountId(), order.consumerOrgId(), "EXCHANGE_CALLBACK", "MARKET_ORDER", orderId,
                    "FAILED", "回调签名校验失败");
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "可信空间回调签名校验失败");
        }
        var now = LocalDateTime.now();
        var execution = new ExchangeExecution(
                existing == null ? "exec-callback-" + shortId() : existing.executionId(),
                orderId,
                firstText(payload.get("negotiationId"), existing == null ? null : existing.negotiationId()),
                firstText(payload.get("contractAgreementId"), existing == null ? null : existing.contractAgreementId()),
                firstText(payload.get("transferId"), existing == null ? null : existing.transferId()),
                order.providerConnectorId(),
                order.consumerConnectorId(),
                firstText(payload.get("exchangeStatus"), order.exchangeStatus()),
                payload.get("errorMessage"),
                existing == null ? now : existing.startedAt(),
                "COMPLETED".equalsIgnoreCase(payload.get("exchangeStatus")) ? now : null);
        executions.put(orderId, execution);
        mirrorExchange(execution);
        var callbackTraceId = firstText(payload.get("traceId"), "trace-callback-" + orderId);
        recordExchangeStatusEvent(execution, callbackTraceId, signatureVerified);
        var exchangeCompleted = "COMPLETED".equalsIgnoreCase(execution.exchangeStatus());
        if (exchangeCompleted) {
            var listing = listing(order.listingId());
            if (!billingExists(orderId)) {
                var billing = new BillingRecord(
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
                        now);
                recordWalletAndSettlementSnapshots(order, listing, billing, execution, callbackTraceId);
                billings.add(billing);
                mirrorBilling(billing);
            }
            var next = copyOrder(order, order.approvalStatus(), order.trustStatus(), execution.exchangeStatus(),
                    "SETTLED", order.stsGrantId());
            orders.put(orderId, next);
            mirrorOrder(next);
            if (!deliveryExists(orderId)) {
                var delivery = new DeliveryRecord(
                        "delivery-" + shortId(),
                        "DLV-" + orderId.toUpperCase(Locale.ROOT),
                        orderId,
                        order.listingId(),
                        order.deliveryMode(),
                        "DELIVERED",
                        "/workspace/deliveries/" + orderId,
                        callbackTraceId + ":delivery",
                        now);
                deliveries.add(delivery);
                mirrorDelivery(delivery);
            }
            markOutboxCompleted(orderId, "callback completed: " + execution.transferId());
        } else if ("FAILED".equalsIgnoreCase(execution.exchangeStatus())) {
            var next = copyOrder(order, order.approvalStatus(), order.trustStatus(), execution.exchangeStatus(),
                    order.billingStatus(), order.stsGrantId());
            orders.put(orderId, next);
            mirrorOrder(next);
            markOutboxFailed(orderId, firstText(execution.errorMessage(), "callback failed"));
        } else {
            var next = copyOrder(order, order.approvalStatus(), order.trustStatus(), execution.exchangeStatus(),
                    order.billingStatus(), order.stsGrantId());
            orders.put(orderId, next);
            mirrorOrder(next);
            markOutboxRunning(orderId, "callback status: " + execution.exchangeStatus());
        }
        audit(order.applicantAccountId(), order.consumerOrgId(), "EXCHANGE_CALLBACK", "MARKET_ORDER", orderId,
                "SUCCESS", "可信空间回调已验签并投影：" + execution.exchangeStatus());
        return execution;
    }

    public List<CredentialSnapshot> credentials() {
        if (mybatisCredentialSourceOfTruth()) {
            return credentialPersistence.credentials();
        }
        if (jdbcSourceOfTruth()) {
            return jdbcCredentialQuery.credentials();
        }
        return credentials.stream()
                .sorted(Comparator.comparing(CredentialSnapshot::issuedAt).reversed())
                .toList();
    }

    public List<CredentialSnapshot> credentialsForAccount(String accountId) {
        var subjectIds = contexts(accountId).stream().map(SubjectContext::subjectOrgId).collect(Collectors.toCollection(ArrayList::new));
        subjectIds.add(accountId);
        if (mybatisCredentialSourceOfTruth()) {
            return credentialPersistence.credentialsForSubjects(subjectIds);
        }
        if (jdbcSourceOfTruth()) {
            return jdbcCredentialQuery.credentialsForSubjects(subjectIds);
        }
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

    public List<OrgIssuerAuthorization> issuerAuthorizations() {
        return issuerAuthorizations.values().stream()
                .sorted(Comparator.comparing(OrgIssuerAuthorization::grantedAt).reversed())
                .toList();
    }

    public OrgIssuerAuthorization grantIssuerAuthorization(String orgId, List<String> credentialTypes, List<String> scopes) {
        var org = organization(orgId);
        var now = LocalDateTime.now();
        var authorization = new OrgIssuerAuthorization(
                "issuer-auth-" + normalize(orgId),
                org.orgId(),
                org.did() + "#issuer",
                credentialTypes == null || credentialTypes.isEmpty()
                        ? List.of("TdsEnterpriseMemberCredential", "TdsOrganizationCredential")
                        : List.copyOf(credentialTypes),
                scopes == null || scopes.isEmpty() ? List.of("IDENTITY_ISSUE", "IDENTITY_REVOKE") : List.copyOf(scopes),
                "ACTIVE",
                "acct-market-admin",
                now,
                null);
        issuerAuthorizations.put(authorization.authorizationId(), authorization);
        mirrorIssuerAuthorization(authorization);
        audit("acct-market-admin", org.orgId(), "ORG_ISSUER_AUTHORIZE", "ORG_ISSUER_AUTHORIZATION",
                authorization.authorizationId(), "SUCCESS", "授予企业身份颁发权：" + org.orgName());
        return authorization;
    }

    public OrgIssuerAuthorization revokeIssuerAuthorization(String authorizationId) {
        var current = issuerAuthorizations.get(authorizationId);
        if (current == null) {
            throw new IllegalArgumentException("企业身份颁发授权不存在：" + authorizationId);
        }
        var next = new OrgIssuerAuthorization(
                current.authorizationId(),
                current.orgId(),
                current.issuerDid(),
                current.credentialTypes(),
                current.scopes(),
                "REVOKED",
                current.grantedBy(),
                current.grantedAt(),
                LocalDateTime.now());
        issuerAuthorizations.put(next.authorizationId(), next);
        mirrorIssuerAuthorization(next);
        audit("acct-market-admin", current.orgId(), "ORG_ISSUER_REVOKE", "ORG_ISSUER_AUTHORIZATION",
                authorizationId, "SUCCESS", "撤销企业身份颁发权");
        return next;
    }

    public List<SubjectCredentialBinding> subjectCredentialBindings(String accountId) {
        return subjectCredentialBindings.values().stream()
                .filter(item -> !StringUtils.hasText(accountId) || accountId.equals(item.subjectAccountId()))
                .sorted(Comparator.comparing(SubjectCredentialBinding::issuedAt).reversed())
                .toList();
    }

    public SubjectCredentialBinding issueSubjectCredential(
            String issuerOrgId,
            String subjectAccountId,
            String subjectOrgId,
            String credentialType) {
        var authorization = issuerAuthorizations.values().stream()
                .filter(item -> issuerOrgId.equals(item.orgId()) && "ACTIVE".equalsIgnoreCase(item.status()))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "企业未获得身份颁发权"));
        var account = account(subjectAccountId);
        var subjectOrg = organization(subjectOrgId);
        var type = firstText(credentialType, authorization.credentialTypes().isEmpty()
                ? "TdsEnterpriseMemberCredential"
                : authorization.credentialTypes().get(0));
        if (!authorization.credentialTypes().contains(type)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "企业未被授权签发该凭证类型：" + type);
        }
        var issued = identityCredentialClient.issue(new IdentityCredentialClient.CredentialIssueCommand(
                issuerOrgId,
                authorization.issuerDid(),
                account.accountId(),
                subjectOrg.orgId(),
                subjectOrg.did(),
                type));
        var issuedAt = issued.issuedAt() == null ? LocalDateTime.now() : issued.issuedAt();
        var credential = new CredentialSnapshot(
                "SUBJECT",
                subjectOrg.orgId(),
                subjectOrg.did(),
                firstText(issued.credentialId(), "vc-subject-" + normalize(subjectAccountId) + "-" + shortId()),
                type,
                authorization.issuerDid(),
                firstText(issued.credentialStatus(), "VALID"),
                firstText(issued.verifyStatus(), "VALID"),
                issuedAt,
                issued.expiresAt() == null ? issuedAt.plusDays(180) : issued.expiresAt());
        credentials.add(credential);
        mirrorCredential(credential);
        var binding = new SubjectCredentialBinding(
                "binding-" + shortId(),
                issuerOrgId,
                account.accountId(),
                subjectOrg.orgId(),
                subjectOrg.did(),
                credential.credentialId(),
                credential.credentialType(),
                "ACTIVE",
                credential.issuedAt(),
                credential.expiresAt());
        subjectCredentialBindings.put(binding.bindingId(), binding);
        mirrorSubjectCredentialBinding(binding);
        audit(account.accountId(), subjectOrg.orgId(), "SUBJECT_CREDENTIAL_ISSUE", "SUBJECT_CREDENTIAL_BINDING",
                binding.bindingId(), "SUCCESS", "企业签发身份：" + credential.credentialType() + "，identityMode=" + identityCredentialClient.mode());
        return binding;
    }

    public SubjectCredentialBinding revokeSubjectCredentialBinding(String bindingId) {
        var current = subjectCredentialBindings.get(bindingId);
        if (current == null) {
            throw new IllegalArgumentException("主体凭证绑定不存在：" + bindingId);
        }
        revokeCredential(current.credentialId());
        var next = new SubjectCredentialBinding(
                current.bindingId(),
                current.issuerOrgId(),
                current.subjectAccountId(),
                current.subjectOrgId(),
                current.subjectDid(),
                current.credentialId(),
                current.credentialType(),
                "REVOKED",
                current.issuedAt(),
                current.expiresAt());
        subjectCredentialBindings.put(bindingId, next);
        mirrorSubjectCredentialBinding(next);
        audit("acct-market-admin", current.subjectOrgId(), "SUBJECT_CREDENTIAL_REVOKE", "SUBJECT_CREDENTIAL_BINDING",
                bindingId, "SUCCESS", "撤销企业签发身份");
        return next;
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
        mirrorCredential(credential);
        audit("acct-market-admin", subjectId, "VC_ISSUE", "CREDENTIAL", credential.credentialId(), "SUCCESS",
                "签发凭证：" + credential.credentialType());
        return credential;
    }

    public CredentialSnapshot revokeCredential(String credentialId) {
        var current = credentials.stream()
                .filter(item -> item.credentialId().equals(credentialId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("凭证不存在：" + credentialId));
        var revoked = identityCredentialClient.revoke(credentialId);
        credentials.remove(current);
        var next = new CredentialSnapshot(
                current.subjectType(),
                current.subjectId(),
                current.did(),
                current.credentialId(),
                current.credentialType(),
                current.issuerDid(),
                firstText(revoked.status(), "REVOKED"),
                firstText(revoked.verifyStatus(), "REVOKED"),
                current.issuedAt(),
                current.expiresAt());
        credentials.add(next);
        mirrorCredential(next);
        audit("acct-market-admin", current.subjectId(), "VC_REVOKE", "CREDENTIAL", credentialId, "SUCCESS",
                "撤销凭证：" + credentialId);
        return next;
    }

    public StsGrantSnapshot issueSts(IssueStsRequest request) {
        requireText(request.subjectAccountId(), "subjectAccountId is required");
        requireText(request.audience(), "audience is required");
        requireText(request.scope(), "scope is required");
        var issued = trustedSpaceExchangeAdapter.issueStsToken(request);
        var issuedAt = issued.issuedAt() == null ? LocalDateTime.now() : issued.issuedAt();
        var grant = new StsGrantSnapshot(
                firstText(issued.grantId(), "sts-" + shortId()),
                request.subjectAccountId(),
                firstText(request.subjectOrgId(), ""),
                firstText(request.connectorId(), ""),
                firstText(request.assetId(), ""),
                firstText(request.listingId(), ""),
                firstText(request.orderId(), ""),
                request.audience(),
                request.scope(),
                firstText(issued.tokenFingerprint(), UUID.randomUUID().toString().replace("-", "").substring(0, 12)),
                firstText(issued.status(), "ACTIVE"),
                issuedAt,
                issued.expiresAt() == null ? issuedAt.plusMinutes(30) : issued.expiresAt());
        stsGrants.put(grant.grantId(), grant);
        mirrorStsGrant(grant);
        var grantActive = "ACTIVE".equalsIgnoreCase(grant.status());
        audit(request.subjectAccountId(), request.subjectOrgId(), "STS_ISSUE", "STS", grant.grantId(),
                grantActive ? "SUCCESS" : grant.status(),
                firstText(issued.responseSummary(), "签发 STS：" + request.scope()));
        return grant;
    }

    public StsGrantSnapshot introspectSts(String grantId) {
        StsGrantSnapshot grant = null;
        if (mybatisFlowSourceOfTruth()) {
            grant = flowPersistence.stsGrantById(grantId);
        } else if (jdbcSourceOfTruth()) {
            grant = jdbcFlowQuery.stsGrantById(grantId);
        } else {
            grant = stsGrants.get(grantId);
        }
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
        mirrorStsGrant(next);
        audit(grant.subjectAccountId(), grant.subjectOrgId(), "STS_REVOKE", "STS", grantId, "SUCCESS",
                "撤销 STS：" + grant.scope());
        return next;
    }

    public List<StsGrantSnapshot> stsGrants() {
        if (mybatisFlowSourceOfTruth()) {
            return flowPersistence.stsGrants();
        }
        if (jdbcSourceOfTruth()) {
            return jdbcFlowQuery.stsGrants();
        }
        return stsGrants.values().stream()
                .sorted(Comparator.comparing(StsGrantSnapshot::issuedAt).reversed())
                .toList();
    }

    public List<StsGrantSnapshot> stsGrantsForAccount(String accountId) {
        var contextOrgIds = contexts(accountId).stream().map(SubjectContext::subjectOrgId).collect(Collectors.toSet());
        if (mybatisFlowSourceOfTruth()) {
            return flowPersistence.stsGrantsForAccount(accountId, contextOrgIds);
        }
        if (jdbcSourceOfTruth()) {
            return jdbcFlowQuery.stsGrantsForAccount(accountId, contextOrgIds);
        }
        return stsGrants.values().stream()
                .filter(item -> item.subjectAccountId().equals(accountId) || contextOrgIds.contains(item.subjectOrgId()))
                .sorted(Comparator.comparing(StsGrantSnapshot::issuedAt).reversed())
                .toList();
    }

    public PageResult<BillingRecord> billings(String keyword) {
        if (mybatisFlowSourceOfTruth()) {
            var items = flowPersistence.billings(keyword);
            return new PageResult<>(items, items.size());
        }
        if (jdbcSourceOfTruth()) {
            return jdbcFlowQuery.billings(keyword);
        }
        var items = billings.stream()
                .filter(item -> matches(keyword, item.billingId(), item.orderId(), item.payerOrgId(), item.payeeOrgId()))
                .sorted(Comparator.comparing(BillingRecord::createdAt).reversed())
                .toList();
        return new PageResult<>(items, items.size());
    }

    public PageResult<BillingRecord> billingsForAccount(String accountId) {
        var contextOrgIds = contexts(accountId).stream().map(SubjectContext::subjectOrgId).collect(Collectors.toSet());
        if (mybatisFlowSourceOfTruth()) {
            var items = flowPersistence.billingsForAccount(accountId, contextOrgIds);
            return new PageResult<>(items, items.size());
        }
        if (jdbcSourceOfTruth()) {
            return jdbcFlowQuery.billingsForAccount(accountId, contextOrgIds);
        }
        var items = billings.stream()
                .filter(item -> item.payerAccountId().equals(accountId) || contextOrgIds.contains(item.payerOrgId()))
                .sorted(Comparator.comparing(BillingRecord::createdAt).reversed())
                .toList();
        return new PageResult<>(items, items.size());
    }

    public List<Map<String, Object>> draftsForAccount(String accountId) {
        var items = new ArrayList<Map<String, Object>>();
        portalDrafts.values().stream()
                .filter(item -> item.accountId().equals(accountId))
                .sorted(Comparator.comparing(PortalDraft::updatedAt).reversed())
                .map(this::draftDetail)
                .forEach(items::add);
        if (items.isEmpty()) {
            var displayName = accountById(accountId).displayName();
            var reviewing = new LinkedHashMap<String, Object>();
            reviewing.put("draftId", "draft-supply-score");
            reviewing.put("title", displayName + "的供应链景气指数草稿");
            reviewing.put("themeDomain", "供应链");
            reviewing.put("sensitivityLevel", "L2");
            reviewing.put("pricingMode", "NEGOTIABLE");
            reviewing.put("draftStatus", "ENTERPRISE_REVIEWING");
            reviewing.put("enterpriseApprovalStatus", "PENDING");
            reviewing.put("marketReviewStatus", "NOT_READY");
            reviewing.put("trustedSpaceStatus", "NOT_STARTED");
            reviewing.put("detailSyncStatus", "NOT_STARTED");
            reviewing.put("updatedAt", LocalDateTime.now().minusHours(3).toString());
            items.add(reviewing);
            var draft = new LinkedHashMap<String, Object>();
            draft.put("draftId", "draft-device-summary");
            draft.put("title", "设备健康摘要样例");
            draft.put("themeDomain", "工业设备");
            draft.put("sensitivityLevel", "L1");
            draft.put("pricingMode", "FREE");
            draft.put("draftStatus", "DRAFT");
            draft.put("enterpriseApprovalStatus", "NOT_SUBMITTED");
            draft.put("marketReviewStatus", "NOT_READY");
            draft.put("trustedSpaceStatus", "NOT_STARTED");
            draft.put("detailSyncStatus", "NOT_STARTED");
            draft.put("updatedAt", LocalDateTime.now().minusDays(1).toString());
            items.add(draft);
        }
        return items;
    }

    public Map<String, Object> submitDraft(String accountId, Map<String, String> request) {
        var payload = request == null ? Map.<String, String>of() : request;
        requireText(payload.get("title"), "title is required");
        var account = account(accountId);
        var selectedContext = selectContext(accountId, payload.get("subjectContextId"), payload.get("subjectOrgId"));
        if (!"ENTERPRISE".equalsIgnoreCase(selectedContext.subjectType())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "只有企业代表身份可以发布市场资产草稿");
        }
        var now = LocalDateTime.now();
        var draftId = "draft-" + shortId();
        var draft = new PortalDraft(
                draftId,
                account.accountId(),
                selectedContext.contextId(),
                selectedContext.subjectOrgId(),
                selectedContext.subjectType(),
                selectedContext.displayName(),
                firstText(payload.get("sourceConnectorId"), selectedContext.connectorId()),
                payload.get("title"),
                firstText(payload.get("themeDomain"), "未分类"),
                firstText(payload.get("sensitivityLevel"), "L2"),
                firstText(payload.get("pricingMode"), "NEGOTIABLE"),
                safeDetailUrl(payload.get("detailUrl")),
                firstText(payload.get("detailApi"), ""),
                firstText(payload.get("description"), "企业用户在市场提交的资产发布草稿，等待企业治理审批。"),
                firstText(payload.get("policySummary"), "企业审批通过后先上架到本企业 Connector，市场审核时校验 Catalog 资产。"),
                "PENDING",
                "NOT_READY",
                "NOT_STARTED",
                "NOT_STARTED",
                "SUBMITTED",
                null,
                null,
                List.of(),
                now);
        portalDrafts.put(draftId, draft);
        ensureWalletProjection(selectedContext.subjectType(), selectedContext.subjectOrgId());
        audit(accountId, selectedContext.subjectOrgId(), "PORTAL_DRAFT_SUBMIT", "LISTING_DRAFT", draftId, "SUCCESS",
                "用户端提交资产草稿并进入企业审批：" + payload.get("title"));
        return draftDetail(draft);
    }

    public List<Map<String, Object>> publishWorkflows() {
        return publishWorkflows.values().stream()
                .sorted(Comparator.comparing(ListingPublishWorkflow::updatedAt).reversed())
                .map(this::workflowDetail)
                .toList();
    }

    public List<WalletProjection> walletProjections() {
        if (trustedSpaceWalletAdapter != null) {
            return trustedSpaceWalletAdapter.walletProjections();
        }
        return walletProjections.values().stream()
                .sorted(Comparator.comparing(WalletProjection::updatedAt).reversed())
                .toList();
    }

    public List<WalletProjection> walletProjectionsForAccount(String accountId) {
        var orgIds = contexts(accountId).stream().map(SubjectContext::subjectOrgId).collect(Collectors.toSet());
        return walletProjections().stream()
                .filter(item -> item.subjectId().equals(accountId) || orgIds.contains(item.subjectId()))
                .sorted(Comparator.comparing(WalletProjection::updatedAt).reversed())
                .toList();
    }

    public List<WalletSnapshot> walletSnapshots(String subjectId) {
        return walletSnapshots.values().stream()
                .filter(item -> !StringUtils.hasText(subjectId) || subjectId.equals(item.subjectId()))
                .sorted(Comparator.comparing(WalletSnapshot::capturedAt).reversed())
                .toList();
    }

    public List<SettlementSnapshot> settlementSnapshots(String orderId) {
        return settlementSnapshots.values().stream()
                .filter(item -> !StringUtils.hasText(orderId) || orderId.equals(item.orderId()))
                .sorted(Comparator.comparing(SettlementSnapshot::capturedAt).reversed())
                .toList();
    }

    public List<ExchangeStatusEvent> exchangeStatusEvents(String orderId) {
        return exchangeStatusEvents.values().stream()
                .filter(item -> !StringUtils.hasText(orderId) || orderId.equals(item.orderId()))
                .sorted(Comparator.comparing(ExchangeStatusEvent::eventTime).reversed())
                .toList();
    }

    public List<AuditArchiveRecord> auditArchives() {
        return auditArchives.values().stream()
                .sorted(Comparator.comparing(AuditArchiveRecord::archivedAt).reversed())
                .toList();
    }

    public List<AuditArchiveRecord> archiveAuditTrail() {
        var previous = auditArchives.values().stream()
                .max(Comparator.comparing(AuditArchiveRecord::archivedAt))
                .map(AuditArchiveRecord::currentHash)
                .orElse("");
        for (AuditRecord audit : audits("").records()) {
            if (auditArchives.containsKey(audit.auditId())) {
                previous = auditArchives.get(audit.auditId()).currentHash();
                continue;
            }
            var currentHash = payloadHash(Map.of(
                    "previous", previous,
                    "auditId", audit.auditId(),
                    "detail", firstText(audit.detail(), "")));
            var archive = new AuditArchiveRecord(
                    "audit-archive-" + shortId(),
                    audit.auditId(),
                    previous,
                    currentHash,
                    "ARCHIVED",
                    LocalDateTime.now());
            auditArchives.put(audit.auditId(), archive);
            mirrorAuditArchive(archive);
            previous = currentHash;
        }
        return auditArchives();
    }

    public Map<String, Object> approveListingForMarket(String listingId, Map<String, String> request) {
        var current = publishWorkflows.get(listingId);
        if (current == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "企业审批工作流不存在，市场不能代替企业审批");
        }
        if (!"APPROVED".equalsIgnoreCase(current.enterpriseApprovalStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "企业审批未通过，市场不能确认发布");
        }
        var reviewed = new ListingPublishWorkflow(current.listingId(), current.draftId(), current.sourcePublishOrderId(), current.assetVersion(),
                current.enterpriseApprovalStatus(), current.approvalProof(), "MARKET_APPROVED",
                firstText(request == null ? null : request.get("comment"), "市场审核通过，准备校验企业 Connector Catalog 资产"),
                current.trustedSpaceStatus(), current.trustedSpaceAssetId(), current.detailSyncStatus(), current.detailUrl(), current.detailApi(),
                current.sanitizerWarnings(), LocalDateTime.now());
        publishWorkflows.put(listingId, reviewed);
        audit("acct-market-admin", listing(listingId).providerOrgId(), "MARKET_LISTING_APPROVE", "LISTING", listingId, "SUCCESS", reviewed.marketReviewComment());
        var afterAsset = verifyProviderAssetOrCreateHosted(reviewed);
        var afterDetail = syncEnterpriseDetail(afterAsset);
        publishListingIfReady(afterDetail);
        return workflowDetail(afterDetail);
    }

    public Map<String, Object> rejectListingForMarket(String listingId, Map<String, String> request) {
        var current = publishWorkflows.get(listingId);
        if (current == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "企业审批工作流不存在，市场不能代替企业审批");
        }
        var rejected = new ListingPublishWorkflow(current.listingId(), current.draftId(), current.sourcePublishOrderId(), current.assetVersion(),
                current.enterpriseApprovalStatus(), current.approvalProof(), "MARKET_REJECTED",
                firstText(request == null ? null : request.get("comment"), "市场审核驳回"),
                "NOT_STARTED", null, "NOT_STARTED", current.detailUrl(), current.detailApi(), current.sanitizerWarnings(), LocalDateTime.now());
        publishWorkflows.put(listingId, rejected);
        audit("acct-market-admin", listing(listingId).providerOrgId(), "MARKET_LISTING_REJECT", "LISTING", listingId, "SUCCESS", rejected.marketReviewComment());
        return workflowDetail(rejected);
    }

    public Map<String, Object> retryCreateAsset(String listingId) {
        var workflow = publishWorkflows.get(listingId);
        if (workflow == null) {
            throw new IllegalArgumentException("市场发布流程不存在：" + listingId);
        }
        var afterAsset = verifyProviderAssetOrCreateHosted(workflow);
        var afterDetail = syncEnterpriseDetail(afterAsset);
        publishListingIfReady(afterDetail);
        return workflowDetail(afterDetail);
    }

    public Map<String, Object> retryDetailSync(String listingId) {
        var workflow = publishWorkflows.get(listingId);
        if (workflow == null) {
            throw new IllegalArgumentException("市场发布流程不存在：" + listingId);
        }
        var afterDetail = syncEnterpriseDetail(workflow);
        publishListingIfReady(afterDetail);
        return workflowDetail(afterDetail);
    }

    private ListingPublishWorkflow verifyProviderAssetOrCreateHosted(ListingPublishWorkflow workflow) {
        var listing = listing(workflow.listingId());
        if (isMarketHostedListing(listing)) {
            return createTrustedAsset(workflow);
        }
        return verifyProviderCatalogAsset(workflow, listing);
    }

    private ListingPublishWorkflow verifyProviderCatalogAsset(ListingPublishWorkflow workflow, MarketListing listing) {
        if (!"APPROVED".equalsIgnoreCase(workflow.enterpriseApprovalStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "企业审批未通过，不能确认企业 Connector 资产");
        }
        if (!"MARKET_APPROVED".equalsIgnoreCase(workflow.marketReviewStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "市场审核未通过，不能确认企业 Connector 资产");
        }
        if (StringUtils.hasText(workflow.trustedSpaceAssetId()) && providerAssetReady(workflow)) {
            return workflow;
        }
        var commandKey = "catalog-verify:" + listing.providerConnectorId() + ":" + listing.assetId();
        var now = LocalDateTime.now();
        providerCatalogOutbox(commandKey, listing, workflow, "RUNNING", null, false);
        try {
            var asset = providerCatalogAsset(listing)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT,
                            "企业 Connector Catalog 中不存在资产：" + listing.assetId()));
            var detailUrl = safeDetailUrl(firstText(stringValue(asset.get("detailUrl"), ""), workflow.detailUrl()));
            var detailApi = firstText(stringValue(asset.get("detailApi"), ""), workflow.detailApi());
            var trustedAssetId = firstText(stringValue(asset.get("assetId"), ""), stringValue(asset.get("id"), listing.assetId()));
            var verified = new ListingPublishWorkflow(workflow.listingId(), workflow.draftId(), workflow.sourcePublishOrderId(),
                    workflow.assetVersion(), workflow.enterpriseApprovalStatus(), workflow.approvalProof(), workflow.marketReviewStatus(),
                    workflow.marketReviewComment(), "PROVIDER_CATALOG_VERIFIED", trustedAssetId, "DETAIL_SYNC_PENDING",
                    detailUrl, detailApi, workflow.sanitizerWarnings(), now);
            publishWorkflows.put(workflow.listingId(), verified);
            providerCatalogOutbox(commandKey, listing, verified, "COMPLETED", "provider catalog asset verified", false);
            idempotencyRecords.put(commandKey, new IdempotencyRecord(commandKey, "PROVIDER_CATALOG_VERIFY", listing.listingId(),
                    payloadHash(asset), "COMPLETED", now, now));
            mirrorIdempotency(idempotencyRecords.get(commandKey));
            audit("acct-market-admin", listing.providerOrgId(), "PROVIDER_CATALOG_VERIFY", "LISTING", listing.listingId(), "SUCCESS",
                    "企业 Connector Catalog 资产已确认：" + trustedAssetId);
            return verified;
        } catch (ResponseStatusException ex) {
            providerCatalogOutbox(commandKey, listing, workflow, "FAILED", ex.getReason(), true);
            audit("acct-market-admin", listing.providerOrgId(), "PROVIDER_CATALOG_VERIFY", "LISTING", listing.listingId(), "FAILED",
                    firstText(ex.getReason(), ex.getMessage()));
            throw ex;
        } catch (RuntimeException ex) {
            var failed = new ListingPublishWorkflow(workflow.listingId(), workflow.draftId(), workflow.sourcePublishOrderId(),
                    workflow.assetVersion(), workflow.enterpriseApprovalStatus(), workflow.approvalProof(), workflow.marketReviewStatus(),
                    workflow.marketReviewComment(), "PROVIDER_CATALOG_VERIFY_FAILED_RETRYABLE", workflow.trustedSpaceAssetId(),
                    workflow.detailSyncStatus(), workflow.detailUrl(), workflow.detailApi(), workflow.sanitizerWarnings(), now);
            publishWorkflows.put(workflow.listingId(), failed);
            providerCatalogOutbox(commandKey, listing, failed, "FAILED", ex.getMessage(), true);
            audit("acct-market-admin", listing.providerOrgId(), "PROVIDER_CATALOG_VERIFY", "LISTING", listing.listingId(), "FAILED",
                    ex.getMessage());
            return failed;
        }
    }

    private java.util.Optional<Map<String, Object>> providerCatalogAsset(MarketListing listing) {
        var catalog = connectorCatalogClient.fetch(connector(listing.providerConnectorId()));
        var matched = catalog.assets().stream()
                .filter(asset -> catalogAssetMatches(listing, asset))
                .findFirst();
        if (matched.isPresent() || connectorCatalogClient.authoritative()) {
            return matched;
        }
        var event = latestAssetEvents.get(listing.listingId());
        if (event != null && event.listing() != null) {
            var payload = new LinkedHashMap<>(event.listing());
            payload.putIfAbsent("assetId", listing.assetId());
            payload.putIfAbsent("listingId", listing.listingId());
            payload.putIfAbsent("globalAssetKey", listing.globalAssetKey());
            return java.util.Optional.of(payload);
        }
        return java.util.Optional.of(new LinkedHashMap<>(Map.of(
                "assetId", listing.assetId(),
                "listingId", listing.listingId(),
                "globalAssetKey", listing.globalAssetKey())));
    }

    private boolean catalogAssetMatches(MarketListing listing, Map<String, Object> asset) {
        return matchesCatalogValue(listing.assetId(), asset.get("assetId"), asset.get("id"))
                || matchesCatalogValue(listing.listingId(), asset.get("listingId"))
                || matchesCatalogValue(listing.globalAssetKey(), asset.get("globalAssetKey"));
    }

    private boolean matchesCatalogValue(String expected, Object... values) {
        if (!StringUtils.hasText(expected)) {
            return false;
        }
        for (Object value : values) {
            if (value != null && expected.equalsIgnoreCase(String.valueOf(value))) {
                return true;
            }
        }
        return false;
    }

    private boolean isMarketHostedListing(MarketListing listing) {
        return "org-platform".equalsIgnoreCase(listing.providerOrgId())
                || "connector-market-hosted".equalsIgnoreCase(listing.providerConnectorId());
    }

    private boolean providerAssetReady(ListingPublishWorkflow workflow) {
        return "PROVIDER_CATALOG_VERIFIED".equalsIgnoreCase(workflow.trustedSpaceStatus())
                || "CREATED".equalsIgnoreCase(workflow.trustedSpaceStatus());
    }

    private ListingPublishWorkflow createTrustedAsset(ListingPublishWorkflow workflow) {
        if (!"APPROVED".equalsIgnoreCase(workflow.enterpriseApprovalStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "企业审批未通过，不能调用可信数据空间 createAsset");
        }
        if (!"MARKET_APPROVED".equalsIgnoreCase(workflow.marketReviewStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "市场审核未通过，不能调用可信数据空间 createAsset");
        }
        if (StringUtils.hasText(workflow.trustedSpaceAssetId()) && "CREATED".equalsIgnoreCase(workflow.trustedSpaceStatus())) {
            return workflow;
        }
        var listing = listing(workflow.listingId());
        var commandKey = "create-asset:" + firstText(workflow.sourcePublishOrderId(), workflow.listingId()) + ":" + (workflow.assetVersion() == null ? 1 : workflow.assetVersion());
        var now = LocalDateTime.now();
        var existing = findIdempotencyRecord(commandKey);
        if (existing != null && "COMPLETED".equalsIgnoreCase(existing.status()) && StringUtils.hasText(workflow.trustedSpaceAssetId())) {
            return workflow;
        }
        createAssetOutbox(commandKey, listing, workflow, "RUNNING", null, false);
        try {
            var result = trustedSpaceAssetAdapter.createAsset(new CreateAssetCommand(
                    commandKey,
                    listing.listingId(),
                    listing.title(),
                    listing.providerOrgId(),
                    listing.providerConnectorId(),
                    workflow.detailUrl(),
                    new LinkedHashMap<>(Map.of(
                            "globalAssetKey", listing.globalAssetKey(),
                            "policySummary", listing.policySummary(),
                            "sensitivityLevel", listing.sensitivityLevel(),
                            "marketReviewStatus", workflow.marketReviewStatus()))));
            var completed = new ListingPublishWorkflow(workflow.listingId(), workflow.draftId(), workflow.sourcePublishOrderId(), workflow.assetVersion(),
                    workflow.enterpriseApprovalStatus(), workflow.approvalProof(), workflow.marketReviewStatus(), workflow.marketReviewComment(),
                    firstText(result.status(), "CREATED"), result.assetId(), "DETAIL_SYNC_PENDING", workflow.detailUrl(), workflow.detailApi(),
                    workflow.sanitizerWarnings(), now);
            publishWorkflows.put(workflow.listingId(), completed);
            createAssetOutbox(commandKey, listing, completed, "COMPLETED", result.message(), false);
            var metadata = result.metadata() == null ? Map.<String, Object>of() : result.metadata();
            idempotencyRecords.put(commandKey, new IdempotencyRecord(commandKey, "TRUSTED_SPACE_CREATE_ASSET", listing.listingId(),
                    payloadHash(metadata), "COMPLETED", now, now));
            mirrorIdempotency(idempotencyRecords.get(commandKey));
            audit("acct-market-admin", listing.providerOrgId(), "TRUSTED_SPACE_CREATE_ASSET", "LISTING", listing.listingId(), "SUCCESS",
                    "可信数据空间 createAsset 完成：" + result.assetId());
            return completed;
        } catch (RuntimeException ex) {
            var failed = new ListingPublishWorkflow(workflow.listingId(), workflow.draftId(), workflow.sourcePublishOrderId(), workflow.assetVersion(),
                    workflow.enterpriseApprovalStatus(), workflow.approvalProof(), workflow.marketReviewStatus(), workflow.marketReviewComment(),
                    "FAILED_RETRYABLE", workflow.trustedSpaceAssetId(), workflow.detailSyncStatus(), workflow.detailUrl(), workflow.detailApi(),
                    workflow.sanitizerWarnings(), now);
            publishWorkflows.put(workflow.listingId(), failed);
            createAssetOutbox(commandKey, listing, failed, "FAILED", ex.getMessage(), true);
            audit("acct-market-admin", listing.providerOrgId(), "TRUSTED_SPACE_CREATE_ASSET", "LISTING", listing.listingId(), "FAILED", ex.getMessage());
            return failed;
        }
    }

    private ListingPublishWorkflow syncEnterpriseDetail(ListingPublishWorkflow workflow) {
        if (!providerAssetReady(workflow)) {
            return workflow;
        }
        var listing = listing(workflow.listingId());
        var event = latestAssetEvents.get(workflow.listingId());
        var fallback = event == null || event.listing() == null ? Map.<String, Object>of() : event.listing();
        var now = LocalDateTime.now();
        try {
            var result = enterpriseAssetDetailClient.fetch(new EnterpriseAssetDetailClient.DetailFetchCommand(
                    listing.listingId(), workflow.detailUrl(), workflow.detailApi(), fallback));
            var sanitized = sanitizeDetailPayload(result.payload());
            var snapshot = new AssetDetailSnapshot(listing.listingId(), workflow.detailUrl(), workflow.detailApi(), result.status(),
                    sanitized.sections(), sanitized.warnings(), result.errorMessage(), now);
            detailSnapshots.put(listing.listingId(), snapshot);
            mirrorAssetDetailSnapshot(snapshot);
            var synced = new ListingPublishWorkflow(workflow.listingId(), workflow.draftId(), workflow.sourcePublishOrderId(), workflow.assetVersion(),
                    workflow.enterpriseApprovalStatus(), workflow.approvalProof(), workflow.marketReviewStatus(), workflow.marketReviewComment(),
                    workflow.trustedSpaceStatus(), workflow.trustedSpaceAssetId(), "SYNCED", workflow.detailUrl(), workflow.detailApi(),
                    snapshot.sanitizerWarnings(), now);
            publishWorkflows.put(workflow.listingId(), synced);
            audit("enterprise-space", listing.providerOrgId(), "ENTERPRISE_DETAIL_SYNC", "LISTING", listing.listingId(), "SUCCESS",
                    "企业端详情已抓取并脱敏：warnings=" + snapshot.sanitizerWarnings().size());
            return synced;
        } catch (RuntimeException ex) {
            var snapshot = new AssetDetailSnapshot(listing.listingId(), workflow.detailUrl(), workflow.detailApi(), "FAILED_RETRYABLE",
                    List.of(), List.of(), ex.getMessage(), now);
            detailSnapshots.put(listing.listingId(), snapshot);
            mirrorAssetDetailSnapshot(snapshot);
            var failed = new ListingPublishWorkflow(workflow.listingId(), workflow.draftId(), workflow.sourcePublishOrderId(), workflow.assetVersion(),
                    workflow.enterpriseApprovalStatus(), workflow.approvalProof(), workflow.marketReviewStatus(), workflow.marketReviewComment(),
                    workflow.trustedSpaceStatus(), workflow.trustedSpaceAssetId(), "FAILED_RETRYABLE", workflow.detailUrl(), workflow.detailApi(),
                    List.of(), now);
            publishWorkflows.put(workflow.listingId(), failed);
            audit("enterprise-space", listing.providerOrgId(), "ENTERPRISE_DETAIL_SYNC", "LISTING", listing.listingId(), "FAILED", ex.getMessage());
            return failed;
        }
    }

    private void publishListingIfReady(ListingPublishWorkflow workflow) {
        if ("APPROVED".equalsIgnoreCase(workflow.enterpriseApprovalStatus())
                && "MARKET_APPROVED".equalsIgnoreCase(workflow.marketReviewStatus())
                && providerAssetReady(workflow)
                && "SYNCED".equalsIgnoreCase(workflow.detailSyncStatus())) {
            var current = listing(workflow.listingId());
            if (!"ACTIVE".equalsIgnoreCase(current.listingStatus())) {
                updateListingStatus(workflow.listingId(), "ACTIVE", "MARKET_LISTING_PUBLISH");
            }
        }
    }

    private void providerCatalogOutbox(String commandKey, MarketListing listing, ListingPublishWorkflow workflow, String status, String message, boolean retryable) {
        var now = LocalDateTime.now();
        var prior = findOutboxByCommandKey(commandKey);
        var outbox = new OutboxEvent(
                prior == null ? "outbox-" + shortId() : prior.eventId(),
                "PROVIDER_CATALOG_VERIFY",
                "MARKET_LISTING",
                listing.listingId(),
                commandKey,
                new LinkedHashMap<>(Map.of(
                        "listingId", listing.listingId(),
                        "assetId", listing.assetId(),
                        "providerOrgId", listing.providerOrgId(),
                        "providerConnectorId", listing.providerConnectorId(),
                        "trustedSpaceAssetId", firstText(workflow.trustedSpaceAssetId(), ""))),
                status,
                retryable && prior != null ? prior.retryCount() + 1 : prior == null ? 0 : prior.retryCount(),
                retryable ? now.plusMinutes(5) : null,
                retryable ? message : null,
                prior == null ? now : prior.createdAt(),
                now);
        outboxEvents.put(commandKey, outbox);
        mirrorOutbox(outbox);
        if (retryable) {
            var retry = new RetryTask("retry-" + shortId(), outbox.eventId(), commandKey, "PROVIDER_CATALOG_VERIFY", "OPEN", outbox.retryCount(), message, now, now.plusMinutes(5));
            retryTasks.put(commandKey, retry);
            mirrorRetryTask(retry);
        }
    }

    private void createAssetOutbox(String commandKey, MarketListing listing, ListingPublishWorkflow workflow, String status, String message, boolean retryable) {
        var now = LocalDateTime.now();
        var prior = findOutboxByCommandKey(commandKey);
        var outbox = new OutboxEvent(
                prior == null ? "outbox-" + shortId() : prior.eventId(),
                "TRUSTED_SPACE_CREATE_ASSET",
                "MARKET_LISTING",
                listing.listingId(),
                commandKey,
                new LinkedHashMap<>(Map.of(
                        "listingId", listing.listingId(),
                        "title", listing.title(),
                        "providerOrgId", listing.providerOrgId(),
                        "trustedSpaceAssetId", firstText(workflow.trustedSpaceAssetId(), ""))),
                status,
                retryable && prior != null ? prior.retryCount() + 1 : prior == null ? 0 : prior.retryCount(),
                retryable ? now.plusMinutes(5) : null,
                retryable ? message : null,
                prior == null ? now : prior.createdAt(),
                now);
        outboxEvents.put(commandKey, outbox);
        mirrorOutbox(outbox);
        if (retryable) {
            var retry = new RetryTask("retry-" + shortId(), outbox.eventId(), commandKey, "TRUSTED_SPACE_CREATE_ASSET", "OPEN", outbox.retryCount(), message, now, now.plusMinutes(5));
            retryTasks.put(commandKey, retry);
            mirrorRetryTask(retry);
        }
    }

    private Map<String, Object> listingDetail(MarketListing listing) {
        var detail = new LinkedHashMap<String, Object>();
        detail.put("listingId", listing.listingId());
        detail.put("globalAssetKey", listing.globalAssetKey());
        detail.put("providerOrgId", listing.providerOrgId());
        detail.put("providerOrgName", listing.providerOrgName());
        detail.put("providerConnectorId", listing.providerConnectorId());
        detail.put("providerDid", listing.providerDid());
        detail.put("assetId", listing.assetId());
        detail.put("title", listing.title());
        detail.put("description", listing.description());
        detail.put("themeDomain", listing.themeDomain());
        detail.put("tags", listing.tags());
        detail.put("sensitivityLevel", listing.sensitivityLevel());
        detail.put("sampleSummary", listing.sampleSummary());
        detail.put("fieldSummary", listing.fieldSummary());
        detail.put("policySummary", listing.policySummary());
        detail.put("pricingMode", listing.pricingMode());
        detail.put("applyMode", listing.applyMode());
        detail.put("visibility", listing.visibility());
        detail.put("listingStatus", listing.listingStatus());
        detail.put("catalogSyncedAt", listing.catalogSyncedAt());
        detail.put("publishWorkflow", publicWorkflowDetail(publishWorkflows.get(listing.listingId())));
        detail.put("detailSnapshot", publicDetailSnapshot(detailSnapshots.get(listing.listingId())));
        return detail;
    }

    private Map<String, Object> draftDetail(PortalDraft draft) {
        var map = new LinkedHashMap<String, Object>();
        map.put("draftId", draft.draftId());
        map.put("accountId", draft.accountId());
        map.put("subjectContextId", draft.subjectContextId());
        map.put("subjectOrgId", draft.subjectOrgId());
        map.put("subjectType", draft.subjectType());
        map.put("subjectDisplayName", draft.subjectDisplayName());
        map.put("sourceConnectorId", draft.sourceConnectorId());
        map.put("title", draft.title());
        map.put("themeDomain", draft.themeDomain());
        map.put("sensitivityLevel", draft.sensitivityLevel());
        map.put("pricingMode", draft.pricingMode());
        map.put("detailUrl", draft.detailUrl());
        map.put("detailApi", draft.detailApi());
        map.put("description", draft.description());
        map.put("policySummary", draft.policySummary());
        map.put("enterpriseApprovalStatus", draft.enterpriseApprovalStatus());
        map.put("marketReviewStatus", draft.marketReviewStatus());
        map.put("trustedSpaceStatus", draft.trustedSpaceStatus());
        map.put("detailSyncStatus", draft.detailSyncStatus());
        map.put("draftStatus", draft.draftStatus());
        map.put("listingId", draft.listingId());
        map.put("externalAssetId", draft.externalAssetId());
        map.put("validationErrors", draft.validationErrors());
        map.put("updatedAt", draft.updatedAt());
        return map;
    }

    private Map<String, Object> workflowDetail(ListingPublishWorkflow workflow) {
        if (workflow == null) {
            return null;
        }
        var map = new LinkedHashMap<String, Object>();
        map.put("listingId", workflow.listingId());
        map.put("draftId", workflow.draftId());
        map.put("sourcePublishOrderId", workflow.sourcePublishOrderId());
        map.put("assetVersion", workflow.assetVersion());
        map.put("enterpriseApprovalStatus", workflow.enterpriseApprovalStatus());
        map.put("approvalProof", workflow.approvalProof());
        map.put("marketReviewStatus", workflow.marketReviewStatus());
        map.put("marketReviewComment", workflow.marketReviewComment());
        map.put("trustedSpaceStatus", workflow.trustedSpaceStatus());
        map.put("trustedSpaceAssetId", workflow.trustedSpaceAssetId());
        map.put("detailSyncStatus", workflow.detailSyncStatus());
        map.put("detailUrl", workflow.detailUrl());
        map.put("detailApi", workflow.detailApi());
        map.put("sanitizerWarnings", workflow.sanitizerWarnings());
        map.put("updatedAt", workflow.updatedAt());
        map.put("detailSnapshot", detailSnapshots.get(workflow.listingId()));
        return map;
    }

    private Map<String, Object> publicWorkflowDetail(ListingPublishWorkflow workflow) {
        if (workflow == null) {
            return null;
        }
        var map = new LinkedHashMap<String, Object>();
        map.put("listingId", workflow.listingId());
        map.put("draftId", workflow.draftId());
        map.put("sourcePublishOrderId", workflow.sourcePublishOrderId());
        map.put("assetVersion", workflow.assetVersion());
        map.put("enterpriseApprovalStatus", workflow.enterpriseApprovalStatus());
        map.put("approvalProof", workflow.approvalProof());
        map.put("marketReviewStatus", workflow.marketReviewStatus());
        map.put("marketReviewComment", workflow.marketReviewComment());
        map.put("trustedSpaceStatus", workflow.trustedSpaceStatus());
        map.put("trustedSpaceAssetId", workflow.trustedSpaceAssetId());
        map.put("detailSyncStatus", workflow.detailSyncStatus());
        map.put("sanitizerWarnings", workflow.sanitizerWarnings());
        map.put("updatedAt", workflow.updatedAt());
        map.put("detailSnapshot", publicDetailSnapshot(detailSnapshots.get(workflow.listingId())));
        return map;
    }

    private Map<String, Object> publicDetailSnapshot(AssetDetailSnapshot snapshot) {
        if (snapshot == null) {
            return null;
        }
        var map = new LinkedHashMap<String, Object>();
        map.put("listingId", snapshot.listingId());
        map.put("syncStatus", snapshot.syncStatus());
        map.put("sanitizedSections", snapshot.sanitizedSections());
        map.put("sanitizerWarnings", snapshot.sanitizerWarnings());
        map.put("updatedAt", snapshot.updatedAt());
        return map;
    }

    private SubjectContext selectContext(String accountId, String contextId, String subjectOrgId) {
        var allowed = contexts(accountId);
        return allowed.stream()
                .filter(item -> !StringUtils.hasText(contextId) || item.contextId().equals(contextId))
                .filter(item -> !StringUtils.hasText(subjectOrgId) || item.subjectOrgId().equals(subjectOrgId))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "当前账号无权代表该主体发布资产"));
    }

    private void ensureWalletProjection(String subjectType, String subjectId) {
        var key = subjectType + ":" + subjectId;
        walletProjections.putIfAbsent(key, new WalletProjection(
                "wallet-proj-" + normalize(subjectId),
                subjectType,
                subjectId,
                "wallet-" + normalize(subjectId),
                "ACTIVE",
                "0.00",
                "CNY",
                "DISPLAY_ONLY_NO_REAL_MONEY_SETTLEMENT",
                "wallet-service-projection",
                LocalDateTime.now()));
    }

    private String safeDetailUrl(String value) {
        if (!StringUtils.hasText(value)) {
            return "";
        }
        try {
            return EnterpriseDetailFetchPolicy.requireAllowedDetailUrl(value);
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage());
        }
    }

    private SanitizedDetail sanitizeDetailPayload(Map<String, Object> payload) {
        if (payload == null || payload.isEmpty()) {
            return new SanitizedDetail(List.of(), List.of());
        }
        var allowed = List.of("title", "summary", "description", "fields", "fieldSummary", "policySummary", "quality", "coverage", "updateFrequency", "samples", "examples");
        var denyHints = List.of("password", "secret", "token", "apikey", "api_key", "jdbc", "sql", "dataaddress", "assetdataaddress", "credential", "privatekey", "detailurl", "detailapi");
        var section = new LinkedHashMap<String, Object>();
        var warnings = new ArrayList<String>();
        for (var entry : payload.entrySet()) {
            var key = String.valueOf(entry.getKey());
            var lower = key.toLowerCase(Locale.ROOT);
            if (lower.startsWith("publicdetail")) {
                continue;
            }
            if (denyHints.stream().anyMatch(lower::contains)) {
                warnings.add("stripped:" + key);
                continue;
            }
            if (allowed.contains(key)) {
                section.put(key, sanitizeValue(entry.getValue(), warnings, denyHints));
            }
        }
        addExplicitPublicDetailLink(payload, section, warnings);
        if (section.isEmpty()) {
            section.put("summary", "企业端详情已抓取，但没有可公开展示的字段。");
        }
        return new SanitizedDetail(List.of(section), warnings);
    }

    private void addExplicitPublicDetailLink(Map<String, Object> payload, Map<String, Object> section, List<String> warnings) {
        var publicUrl = stringValue(payload.get("publicDetailUrl"), "");
        var visibility = firstText(stringValue(payload.get("publicDetailVisibility"), ""), stringValue(payload.get("detailVisibility"), ""));
        if (!StringUtils.hasText(publicUrl)) {
            return;
        }
        if (!"PUBLIC".equalsIgnoreCase(visibility)) {
            warnings.add("stripped:publicDetailUrl:not-explicitly-public");
            return;
        }
        try {
            section.put("publicDetailLink", Map.of(
                    "label", firstText(stringValue(payload.get("publicDetailLabel"), ""), "企业公开详情页"),
                    "url", EnterpriseDetailFetchPolicy.requireAllowedDetailUrl(publicUrl),
                    "source", "enterprise-public-link"));
        } catch (IllegalArgumentException ex) {
            warnings.add("stripped:publicDetailUrl:" + ex.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    private Object sanitizeValue(Object value, List<String> warnings, List<String> denyHints) {
        if (value instanceof Map<?, ?> map) {
            var sanitized = new LinkedHashMap<String, Object>();
            for (var entry : map.entrySet()) {
                var key = String.valueOf(entry.getKey());
                var lower = key.toLowerCase(Locale.ROOT);
                if (denyHints.stream().anyMatch(lower::contains)) {
                    warnings.add("stripped:" + key);
                    continue;
                }
                sanitized.put(key, sanitizeValue(entry.getValue(), warnings, denyHints));
            }
            return sanitized;
        }
        if (value instanceof List<?> list) {
            return list.stream().map(item -> sanitizeValue(item, warnings, denyHints)).toList();
        }
        return value;
    }

    private record SanitizedDetail(List<Map<String, Object>> sections, List<String> warnings) {
    }

    public PageResult<AuditRecord> audits(String keyword) {
        if (mybatisFlowSourceOfTruth()) {
            var items = flowPersistence.audits(keyword);
            return new PageResult<>(items, items.size());
        }
        if (jdbcSourceOfTruth()) {
            return jdbcFlowQuery.audits(keyword);
        }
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
        localAccountPasswords.put("market-admin", "market-dev-password");
        sessions.put("session-market-admin", new AuthSession(
                "session-market-admin", "acct-market-admin", demoToken("market-admin"), "ACTIVE", now.minusHours(8), now.plusDays(7)));
        sessions.put("session-zhangsan", new AuthSession(
                "session-zhangsan", "acct-zhangsan", demoToken("market-zhangsan"), "ACTIVE", now.minusHours(4), now.plusDays(7)));
        sessions.put("session-lisi", new AuthSession(
                "session-lisi", "acct-lisi", demoToken("market-lisi"), "ACTIVE", now.minusHours(4), now.plusDays(7)));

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
        currentContexts.put("acct-market-admin", contexts.get("acct-market-admin").get(0));
        currentContexts.put("acct-zhangsan", contexts.get("acct-zhangsan").get(0));
        currentContexts.put("acct-lisi", contexts.get("acct-lisi").get(0));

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
        seedGovernance(now);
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

    private void seedGovernance(LocalDateTime now) {
        var issuer = new OrgIssuerAuthorization(
                "issuer-auth-org-b",
                "org-b",
                "did:tds:org-b#issuer",
                List.of("TdsEnterpriseMemberCredential", "TdsOrganizationCredential"),
                List.of("IDENTITY_ISSUE", "IDENTITY_REVOKE"),
                "ACTIVE",
                "acct-market-admin",
                now.minusDays(12),
                null);
        issuerAuthorizations.put(issuer.authorizationId(), issuer);
        var binding = new SubjectCredentialBinding(
                "binding-zhangsan-org-b",
                "org-b",
                "acct-zhangsan",
                "org-b",
                "did:tds:org-b",
                "vc-org-b",
                "TdsEnterpriseMemberCredential",
                "ACTIVE",
                now.minusDays(10),
                now.plusDays(120));
        subjectCredentialBindings.put(binding.bindingId(), binding);
        listings.values().forEach(this::approvalPolicyForListing);
        walletProjections.put("wallet-org-b", new WalletProjection(
                "wallet-org-b",
                "ORGANIZATION",
                "org-b",
                "wallet-org-b",
                "ACTIVE",
                "AUTHORITATIVE_VIA_TRUSTED_SPACE_BASE",
                "CNY",
                "READY",
                "seed-trusted-space-base-wallet-status-api",
                now.minusMinutes(30)));
        walletProjections.put("wallet-personal-lisi", new WalletProjection(
                "wallet-personal-lisi",
                "PERSONAL",
                "personal-lisi",
                "wallet-personal-lisi",
                "ACTIVE",
                "AUTHORITATIVE_VIA_TRUSTED_SPACE_BASE",
                "CNY",
                "READY",
                "seed-trusted-space-base-wallet-status-api",
                now.minusMinutes(25)));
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
        if (mybatisAuthSourceOfTruth()) {
            var account = authPersistence.accountById(accountId);
            if (account != null) {
                return account;
            }
            throw new IllegalArgumentException("账号不存在：" + accountId);
        }
        if (jdbcSourceOfTruth()) {
            var account = jdbcAccountQuery.accountById(accountId);
            if (account != null) {
                return account;
            }
            throw new IllegalArgumentException("账号不存在：" + accountId);
        }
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

    private OrderApprovalPolicy approvalPolicyForListing(MarketListing listing) {
        var existing = approvalPolicies.get(listing.listingId());
        if (existing != null) {
            return existing;
        }
        return upsertApprovalPolicy(
                listing.listingId(),
                firstText(listing.applyMode(), "APPROVAL_REQUIRED"),
                "VALID_SUBJECT_CREDENTIAL",
                "OPEN".equalsIgnoreCase(listing.applyMode()) ? "SYSTEM" : "PROVIDER_OR_PLATFORM");
    }

    private boolean hasActiveIdentity(String accountId, String subjectOrgId) {
        if ("real".equalsIgnoreCase(identityCredentialClient.mode())) {
            var verified = identityCredentialClient.verify(accountId, subjectOrgId, "VALID_SUBJECT_CREDENTIAL");
            return "VALID".equalsIgnoreCase(verified.status()) || "VALID".equalsIgnoreCase(verified.verifyStatus());
        }
        var now = LocalDateTime.now();
        var subjectOrg = organizations.get(subjectOrgId);
        var personalSubject = subjectOrg != null && "PERSONAL".equalsIgnoreCase(subjectOrg.orgType());
        var directCredential = credentials.stream()
                .anyMatch(item -> "VALID".equalsIgnoreCase(item.credentialStatus())
                        && personalSubject
                        && accountId.equals(item.subjectId())
                        && (item.expiresAt() == null || item.expiresAt().isAfter(now)));
        if (directCredential) {
            return true;
        }
        return subjectCredentialBindings.values().stream()
                .anyMatch(item -> "ACTIVE".equalsIgnoreCase(item.status())
                        && accountId.equals(item.subjectAccountId())
                        && subjectOrgId.equals(item.subjectOrgId())
                        && (item.expiresAt() == null || item.expiresAt().isAfter(now)));
    }

    private void recordExchangeStatusEvent(ExchangeExecution execution, String traceId, String signatureVerified) {
        var event = new ExchangeStatusEvent(
                "exchange-event-" + shortId(),
                execution.orderId(),
                execution.negotiationId(),
                execution.contractAgreementId(),
                execution.transferId(),
                execution.exchangeStatus(),
                traceId,
                firstText(signatureVerified, "UNVERIFIED"),
                execution.errorMessage(),
                LocalDateTime.now());
        exchangeStatusEvents.put(event.eventId(), event);
        mirrorExchangeStatusEvent(event);
    }

    private void recordWalletAndSettlementSnapshots(
            MarketOrder order,
            MarketListing listing,
            BillingRecord billing,
            ExchangeExecution execution,
            String traceId) {
        var now = LocalDateTime.now();
        var walletProjection = authoritativeWalletProjection(order);
        var transactionStatus = authoritativeTransactionStatus(order, billing, execution, traceId);
        var settlementStatus = authoritativeSettlementStatus(order, billing, walletProjection.walletId());
        requireVerifiedAuthority(transactionStatus, "可信空间交易状态");
        requireVerifiedAuthority(settlementStatus, "可信空间结算状态");
        var walletId = walletProjection.walletId();
        var wallet = new WalletSnapshot(
                "wallet-snapshot-" + shortId(),
                walletProjection.subjectType(),
                walletProjection.subjectId(),
                walletId,
                "did:tds:wallet:" + normalize(order.consumerOrgId()),
                walletProjection.balance(),
                walletProjection.currency(),
                walletProjection.walletStatus(),
                firstText(transactionStatus.traceId(), firstText(settlementStatus.traceId(), traceId)),
                transactionStatus.signatureVerified(),
                now);
        walletSnapshots.put(wallet.snapshotId(), wallet);
        mirrorWalletSnapshot(wallet);
        var settlement = new SettlementSnapshot(
                "settlement-snapshot-" + shortId(),
                order.orderId(),
                firstText(settlementStatus.externalId(), billing.walletSettlementId()),
                walletId,
                firstText(settlementStatus.amount(), billing.amount().toPlainString()),
                firstText(settlementStatus.currency(), billing.currency()),
                firstText(settlementStatus.status(), billing.billingStatus()),
                firstText(settlementStatus.traceId(), traceId),
                settlementStatus.signatureVerified(),
                now);
        settlementSnapshots.put(settlement.snapshotId(), settlement);
        mirrorSettlementSnapshot(settlement);
        audit(order.applicantAccountId(), listing.providerOrgId(), "WALLET_SETTLEMENT_SNAPSHOT", "MARKET_ORDER",
                order.orderId(), "SUCCESS", "钱包、交易和结算状态以可信数据空间底座权威接口为准，市场仅保存快照和引用");
    }

    private WalletProjection authoritativeWalletProjection(MarketOrder order) {
        if (trustedSpaceWalletAdapter == null) {
            return new WalletProjection(
                    "wallet-projection-local-" + normalize(order.consumerOrgId()),
                    order.consumerSubjectType(),
                    order.consumerOrgId(),
                    "wallet-" + normalize(order.consumerOrgId()),
                    "LOCAL_DEMO",
                    "0",
                    "CNY",
                    "LOCAL_DEMO",
                    "local-demo-only-not-production-authority",
                    LocalDateTime.now());
        }
        return trustedSpaceWalletAdapter.walletProjections().stream()
                .filter(item -> order.consumerOrgId().equals(item.subjectId())
                        || order.applicantAccountId().equals(item.subjectId()))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                        "可信数据空间底座未返回当前主体钱包权威状态"));
    }

    private TrustedSpaceWalletAdapter.AuthorityStatus authoritativeTransactionStatus(
            MarketOrder order,
            BillingRecord billing,
            ExchangeExecution execution,
            String traceId) {
        if (trustedSpaceWalletAdapter == null) {
            return new TrustedSpaceWalletAdapter.AuthorityStatus(
                    firstText(execution.transferId(), execution.executionId()),
                    "LOCAL_DEMO",
                    billing.amount().toPlainString(),
                    billing.currency(),
                    traceId,
                    "LOCAL_DEMO_UNVERIFIED",
                    "local-demo-only-not-production-authority");
        }
        return trustedSpaceWalletAdapter.transactionStatus(order.orderId(), execution.transferId(), traceId);
    }

    private TrustedSpaceWalletAdapter.AuthorityStatus authoritativeSettlementStatus(
            MarketOrder order,
            BillingRecord billing,
            String walletId) {
        if (trustedSpaceWalletAdapter == null) {
            return new TrustedSpaceWalletAdapter.AuthorityStatus(
                    billing.walletSettlementId(),
                    billing.billingStatus(),
                    billing.amount().toPlainString(),
                    billing.currency(),
                    "trace-local-demo-" + order.orderId(),
                    "LOCAL_DEMO_UNVERIFIED",
                    "local-demo-only-not-production-authority");
        }
        return trustedSpaceWalletAdapter.settlementStatus(order.orderId(), billing.walletSettlementId(), walletId);
    }

    private void requireVerifiedAuthority(TrustedSpaceWalletAdapter.AuthorityStatus status, String label) {
        if (trustedSpaceWalletAdapter == null) {
            return;
        }
        if (status == null || !StringUtils.hasText(status.status())) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, label + "缺失，不能写入市场快照");
        }
        if (!"VERIFIED".equalsIgnoreCase(status.signatureVerified())) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, label + "验签未通过，不能写入市场快照");
        }
    }




    private boolean mybatisAuthSourceOfTruth() {
        return authPersistence != null;
    }

    private String demoToken(String prefix) {
        return prefix + "-demo-token";
    }

    private void purgeDemoSessions() {
        localAccountPasswords.remove("market-admin");
        sessions.entrySet().removeIf(entry -> entry.getValue().tokenFingerprint().endsWith("-demo-token"));
    }

    private boolean mybatisListingSourceOfTruth() {
        return listingPersistence != null;
    }

    private boolean mybatisOrderSourceOfTruth() {
        return orderPersistence != null;
    }

    private boolean mybatisFlowSourceOfTruth() {
        return flowPersistence != null;
    }

    private boolean mybatisConnectorSourceOfTruth() {
        return connectorPersistence != null;
    }

    private boolean mybatisCredentialSourceOfTruth() {
        return credentialPersistence != null;
    }

    private String persistenceMode() {
        if (mybatisAuthSourceOfTruth() && mybatisListingSourceOfTruth()
                && mybatisOrderSourceOfTruth() && mybatisFlowSourceOfTruth()) {
            return "mysql-mybatis-plus-auth-listing-order-flow-source-of-truth";
        }
        if (mybatisAuthSourceOfTruth() && mybatisListingSourceOfTruth() && mybatisOrderSourceOfTruth()) {
            return "mysql-mybatis-plus-auth-listing-order-source-of-truth";
        }
        if (mybatisAuthSourceOfTruth() && mybatisListingSourceOfTruth()) {
            return "mysql-mybatis-plus-auth-listing-source-of-truth";
        }
        if (mybatisAuthSourceOfTruth() && mybatisOrderSourceOfTruth()) {
            return "mysql-mybatis-plus-auth-order-source-of-truth";
        }
        if (mybatisListingSourceOfTruth() && mybatisOrderSourceOfTruth()) {
            return "mysql-mybatis-plus-listing-order-source-of-truth";
        }
        if (mybatisAuthSourceOfTruth()) {
            return "mysql-mybatis-plus-auth-source-of-truth";
        }
        if (mybatisListingSourceOfTruth()) {
            return "mysql-mybatis-plus-listing-source-of-truth";
        }
        if (mybatisOrderSourceOfTruth()) {
            return "mysql-mybatis-plus-order-source-of-truth";
        }
        if (mybatisFlowSourceOfTruth()) {
            return "mysql-mybatis-plus-flow-source-of-truth";
        }
        return jdbcSourceOfTruth() ? "mysql-jdbc-source-of-truth" : "memory-test-fixture";
    }

    private boolean jdbcSourceOfTruth() {
        return jdbcTemplate != null;
    }

    private long countTable(String tableName, long fallback) {
        if (!jdbcSourceOfTruth()) {
            return fallback;
        }
        return jdbcTableCounter.count(tableName, fallback);
    }

    private ListingSyncRecord findListingSyncRecord(String sourceEventId) {
        if (mybatisListingSourceOfTruth()) {
            return listingPersistence.syncRecordByEventId(sourceEventId);
        }
        if (!jdbcSourceOfTruth()) {
            return listingSyncRecords.get(sourceEventId);
        }
        return jdbcListingQuery.syncRecordByEventId(sourceEventId);
    }

    private int maxAssetVersion(String sourceAssetDraftId) {
        if (mybatisListingSourceOfTruth()) {
            return listingPersistence.maxAssetVersion(sourceAssetDraftId);
        }
        if (!jdbcSourceOfTruth()) {
            return listingSyncRecords.values().stream()
                    .filter(item -> sourceAssetDraftId.equals(item.sourceAssetDraftId()))
                    .map(ListingSyncRecord::assetVersion)
                    .filter(item -> item != null)
                    .max(Integer::compareTo)
                    .orElse(0);
        }
        return jdbcListingQuery.maxAssetVersion(sourceAssetDraftId);
    }

    private String lookupPayloadHash(String hashKey, String sourceAssetDraftId, int version) {
        if (mybatisListingSourceOfTruth()) {
            var hash = listingPersistence.payloadHash(sourceAssetDraftId, version);
            if (StringUtils.hasText(hash)) {
                listingPayloadHashes.put(hashKey, hash);
            }
            return hash;
        }
        if (!jdbcSourceOfTruth()) {
            return listingPayloadHashes.get(hashKey);
        }
        var hash = jdbcListingQuery.payloadHash(sourceAssetDraftId, version);
        if (StringUtils.hasText(hash)) {
            listingPayloadHashes.put(hashKey, hash);
        }
        return hash;
    }

    private IdempotencyRecord findIdempotencyRecord(String key) {
        if (mybatisFlowSourceOfTruth()) {
            return flowPersistence.idempotencyByKey(key);
        }
        if (!jdbcSourceOfTruth()) {
            return idempotencyRecords.get(key);
        }
        return jdbcFlowQuery.idempotencyByKey(key);
    }

    private boolean outboxExists(String commandKey) {
        if (mybatisOrderSourceOfTruth()) {
            return orderPersistence.outboxExists(commandKey);
        }
        if (!jdbcSourceOfTruth()) {
            return outboxEvents.containsKey(commandKey);
        }
        return jdbcOrderQuery.outboxExists(commandKey);
    }

    private OutboxEvent findOutboxByCommandKey(String commandKey) {
        if (mybatisOrderSourceOfTruth()) {
            return orderPersistence.outboxByCommandKey(commandKey);
        }
        if (jdbcSourceOfTruth()) {
            return jdbcOrderQuery.outboxByCommandKey(commandKey);
        }
        return outboxEvents.get(commandKey);
    }

    private StsGrantSnapshot findActiveGrantByOrderId(String orderId) {
        if (mybatisFlowSourceOfTruth()) {
            return flowPersistence.activeGrantByOrderId(orderId);
        }
        if (jdbcSourceOfTruth()) {
            return jdbcFlowQuery.activeGrantByOrderId(orderId);
        }
        return stsGrants.values().stream()
                .filter(item -> orderId.equals(item.orderId()) && "ACTIVE".equalsIgnoreCase(item.status()))
                .findFirst()
                .orElse(null);
    }

    private ExchangeExecution findExchangeExecution(String orderId) {
        if (mybatisFlowSourceOfTruth()) {
            return flowPersistence.exchangeByOrderId(orderId);
        }
        if (jdbcSourceOfTruth()) {
            return jdbcFlowQuery.exchangeByOrderId(orderId);
        }
        return executions.get(orderId);
    }

    private boolean billingExists(String orderId) {
        if (mybatisFlowSourceOfTruth()) {
            return flowPersistence.billingExists(orderId);
        }
        if (jdbcSourceOfTruth()) {
            return jdbcFlowQuery.billingExists(orderId);
        }
        return billings.stream().anyMatch(item -> orderId.equals(item.orderId()));
    }

    private boolean deliveryExists(String orderId) {
        if (mybatisFlowSourceOfTruth()) {
            return flowPersistence.deliveryExists(orderId);
        }
        if (jdbcSourceOfTruth()) {
            return jdbcFlowQuery.deliveryExists(orderId);
        }
        return deliveries.stream().anyMatch(item -> orderId.equals(item.orderId()));
    }

    private String jsonObject(Map<String, Object> payload) {
        try {
            return OBJECT_MAPPER.writeValueAsString(payload == null ? Map.of() : payload);
        } catch (Exception ex) {
            return "{}";
        }
    }

    private String jsonValue(Object payload) {
        try {
            return OBJECT_MAPPER.writeValueAsString(payload == null ? List.of() : payload);
        } catch (Exception ex) {
            return "[]";
        }
    }

    private AuthSession createSession(String accountId, String fixedToken) {
        var session = new AuthSession(
                "session-" + shortId(),
                accountId,
                firstText(fixedToken, "mk-" + UUID.randomUUID().toString().replace("-", "")),
                "ACTIVE",
                LocalDateTime.now(),
                LocalDateTime.now().plusDays(7));
        sessions.put(session.sessionId(), session);
        mirrorSession(session);
        return session;
    }

    private Map<String, Object> authPayload(PlatformAccount account, AuthSession session) {
        return new LinkedHashMap<>(Map.of(
                "account", account,
                "session", session,
                "accessToken", session.tokenFingerprint()));
    }

    private void mirrorSeedToDatabase() {
        if (jdbcTemplate == null) {
            return;
        }
        accounts.values().forEach(this::mirrorAccount);
        if (demoMode) {
            sessions.values().forEach(this::mirrorSession);
        }
        contexts.forEach((accountId, values) -> values.forEach(context -> mirrorSubjectContext(accountId, context)));
        currentContexts.forEach(this::mirrorCurrentContext);
        connectors.values().forEach(this::mirrorConnector);
        listings.values().forEach(listing -> mirrorListing(listing));
        orders.values().forEach(this::mirrorOrder);
        stsGrants.values().forEach(this::mirrorStsGrant);
        billings.forEach(this::mirrorBilling);
        deliveries.forEach(this::mirrorDelivery);
        audits.forEach(this::mirrorAudit);
        listingSyncRecords.values().forEach(this::mirrorListingSyncRecord);
        outboxEvents.values().forEach(this::mirrorOutbox);
        retryTasks.values().forEach(this::mirrorRetryTask);
        idempotencyRecords.values().forEach(this::mirrorIdempotency);
        issuerAuthorizations.values().forEach(this::mirrorIssuerAuthorization);
        subjectCredentialBindings.values().forEach(this::mirrorSubjectCredentialBinding);
        catalogSnapshots.values().forEach(this::mirrorCatalogSnapshot);
        detailSnapshots.values().forEach(this::mirrorAssetDetailSnapshot);
        approvalPolicies.values().forEach(this::mirrorApprovalPolicy);
        exchangeStatusEvents.values().forEach(this::mirrorExchangeStatusEvent);
        walletSnapshots.values().forEach(this::mirrorWalletSnapshot);
        settlementSnapshots.values().forEach(this::mirrorSettlementSnapshot);
        auditArchives.values().forEach(this::mirrorAuditArchive);
    }

    private void mirrorAccount(PlatformAccount account) {
        if (mybatisAuthSourceOfTruth()) {
            authPersistence.saveAccount(account);
            return;
        }
        jdbcUpdate("""
                INSERT INTO market_account(account_id, login_name, phone, email, display_name, account_type, real_name_status, status)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE phone=VALUES(phone), email=VALUES(email), display_name=VALUES(display_name), account_type=VALUES(account_type), real_name_status=VALUES(real_name_status), status=VALUES(status)
                """, account.accountId(), account.loginName(), account.phone(), account.email(), account.displayName(), account.accountType(), account.realNameStatus(), account.status());
    }

    private void mirrorSession(AuthSession session) {
        if (mybatisAuthSourceOfTruth()) {
            authPersistence.saveSession(session);
            return;
        }
        jdbcUpdate("""
                INSERT INTO market_session(session_id, account_id, token_fingerprint, status, issued_at, expires_at)
                VALUES (?, ?, ?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE status=VALUES(status), issued_at=VALUES(issued_at), expires_at=VALUES(expires_at)
                """, session.sessionId(), session.accountId(), session.tokenFingerprint(), session.status(), session.issuedAt(), session.expiresAt());
    }

    private void mirrorSubjectContext(String accountId, SubjectContext context) {
        if (mybatisAuthSourceOfTruth()) {
            authPersistence.saveSubjectContext(accountId, context);
            return;
        }
        jdbcUpdate("""
                INSERT INTO market_subject_context(context_id, account_id, subject_type, subject_org_id, display_name, connector_id, roles_json, status)
                VALUES (?, ?, ?, ?, ?, ?, ?, 'ACTIVE')
                ON DUPLICATE KEY UPDATE display_name=VALUES(display_name), connector_id=VALUES(connector_id), roles_json=VALUES(roles_json), status='ACTIVE'
                """, context.contextId(), accountId, context.subjectType(), context.subjectOrgId(), context.displayName(), context.connectorId(), jsonArray(context.roles()));
    }

    private void mirrorCurrentContext(String accountId, SubjectContext context) {
        jdbcUpdate("""
                INSERT INTO market_current_subject_context(account_id, context_id, subject_type, subject_org_id, display_name, connector_id, switched_at)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE context_id=VALUES(context_id), subject_type=VALUES(subject_type), subject_org_id=VALUES(subject_org_id), display_name=VALUES(display_name), connector_id=VALUES(connector_id), switched_at=VALUES(switched_at)
                """, accountId, context.contextId(), context.subjectType(), context.subjectOrgId(), context.displayName(), context.connectorId(), LocalDateTime.now());
    }

    private void mirrorMembership(
            String accountId,
            String orgId,
            String memberType,
            String source,
            String status,
            String sourceEventId,
            LocalDateTime joinedAt) {
        if (mybatisAuthSourceOfTruth()) {
            authPersistence.saveMembership(accountId, orgId, memberType, source, status, sourceEventId, joinedAt);
            return;
        }
        jdbcUpdate("""
                INSERT INTO market_membership(account_id, org_id, member_type, source, status, source_event_id, joined_at)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE status=VALUES(status), member_type=VALUES(member_type), source=VALUES(source), joined_at=VALUES(joined_at)
                """, accountId, orgId, memberType, source, status, sourceEventId, joinedAt);
    }

    private void mirrorConnector(MarketConnector connector) {
        if (mybatisConnectorSourceOfTruth()) {
            connectorPersistence.saveConnector(connector);
            return;
        }
        jdbcUpdate("""
                INSERT INTO market_connector(connector_id, connector_name, owner_org_id, owner_org_name, participant_id, connector_did, protocol_address, management_base_url, deployment_mode, capabilities_json, health_status, trust_status, status, last_heartbeat_at, last_catalog_synced_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE connector_name=VALUES(connector_name), owner_org_name=VALUES(owner_org_name), capabilities_json=VALUES(capabilities_json), health_status=VALUES(health_status), trust_status=VALUES(trust_status), status=VALUES(status), last_heartbeat_at=VALUES(last_heartbeat_at), last_catalog_synced_at=VALUES(last_catalog_synced_at)
                """, connector.connectorId(), connector.connectorName(), connector.ownerOrgId(), connector.ownerOrgName(), connector.participantId(), connector.connectorDid(), connector.protocolAddress(), connector.managementBaseUrl(), connector.deploymentMode(), jsonArray(connector.capabilities()), connector.healthStatus(), connector.trustStatus(), connector.status(), connector.lastHeartbeatAt(), connector.lastCatalogSyncedAt());
    }

    private void mirrorListing(MarketListing listing) {
        mirrorListing(listing, null);
    }

    private void mirrorListing(MarketListing listing, ListingSource source) {
        if (mybatisListingSourceOfTruth()) {
            listingPersistence.saveListing(listing, source);
            return;
        }
        jdbcUpdate("""
                INSERT INTO market_listing(listing_id, global_asset_key, provider_org_id, provider_org_name, provider_connector_id, provider_did, asset_id, title, description, theme_domain, tags_json, sensitivity_level, sample_summary, field_summary_json, policy_summary, pricing_mode, apply_mode, visibility, listing_status, catalog_synced_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE title=VALUES(title), description=VALUES(description), tags_json=VALUES(tags_json), policy_summary=VALUES(policy_summary), pricing_mode=VALUES(pricing_mode), visibility=VALUES(visibility), listing_status=VALUES(listing_status), catalog_synced_at=VALUES(catalog_synced_at)
                """, listing.listingId(), listing.globalAssetKey(), listing.providerOrgId(), listing.providerOrgName(), listing.providerConnectorId(), listing.providerDid(), listing.assetId(), listing.title(), listing.description(), listing.themeDomain(), jsonArray(listing.tags()), listing.sensitivityLevel(), listing.sampleSummary(), "[]", listing.policySummary(), listing.pricingMode(), listing.applyMode(), listing.visibility(), listing.listingStatus(), listing.catalogSyncedAt());
    }

    private void mirrorOrder(MarketOrder order) {
        if (mybatisOrderSourceOfTruth()) {
            orderPersistence.saveOrder(order);
            return;
        }
        jdbcUpdate("""
                INSERT INTO market_order(order_id, listing_id, asset_title, provider_org_id, provider_connector_id, consumer_subject_type, consumer_org_id, consumer_org_name, consumer_connector_id, applicant_account_id, applicant_name, usage_purpose, delivery_mode, approval_status, trust_status, exchange_status, billing_status, sts_grant_id, order_request_id, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE approval_status=VALUES(approval_status), trust_status=VALUES(trust_status), exchange_status=VALUES(exchange_status), billing_status=VALUES(billing_status), sts_grant_id=VALUES(sts_grant_id), updated_at=VALUES(updated_at)
                """, order.orderId(), order.listingId(), order.assetTitle(), order.providerOrgId(), order.providerConnectorId(), order.consumerSubjectType(), order.consumerOrgId(), order.consumerOrgName(), order.consumerConnectorId(), order.applicantAccountId(), order.applicantName(), order.usagePurpose(), order.deliveryMode(), order.approvalStatus(), order.trustStatus(), order.exchangeStatus(), order.billingStatus(), order.stsGrantId(), "order-request:" + order.orderId(), order.createdAt(), order.updatedAt());
    }

    private void mirrorExchange(ExchangeExecution execution) {
        if (mybatisFlowSourceOfTruth()) {
            flowPersistence.saveExchange(execution);
            return;
        }
        jdbcUpdate("""
                INSERT INTO market_exchange_execution(execution_id, order_id, command_key, negotiation_id, contract_agreement_id, transfer_id, provider_connector_id, consumer_connector_id, exchange_status, error_message, started_at, completed_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE negotiation_id=VALUES(negotiation_id), contract_agreement_id=VALUES(contract_agreement_id), transfer_id=VALUES(transfer_id), exchange_status=VALUES(exchange_status), error_message=VALUES(error_message), completed_at=VALUES(completed_at)
                """, execution.executionId(), execution.orderId(), "exchange:" + execution.orderId(), execution.negotiationId(), execution.contractAgreementId(), execution.transferId(), execution.providerConnectorId(), execution.consumerConnectorId(), execution.exchangeStatus(), execution.errorMessage(), execution.startedAt(), execution.completedAt());
    }

    private void mirrorStsGrant(StsGrantSnapshot grant) {
        if (mybatisFlowSourceOfTruth()) {
            flowPersistence.saveStsGrant(grant);
            return;
        }
        jdbcUpdate("""
                INSERT INTO market_sts_grant(grant_id, subject_account_id, subject_org_id, connector_id, asset_id, listing_id, order_id, audience, scope, token_fingerprint, command_key, status, issued_at, expires_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE status=VALUES(status), token_fingerprint=VALUES(token_fingerprint), expires_at=VALUES(expires_at)
                """, grant.grantId(), grant.subjectAccountId(), grant.subjectOrgId(), grant.connectorId(), grant.assetId(), grant.listingId(), grant.orderId(), grant.audience(), grant.scope(), grant.tokenFingerprint(), "sts:" + firstText(grant.orderId(), grant.grantId()), grant.status(), grant.issuedAt(), grant.expiresAt());
    }

    private void mirrorCredential(CredentialSnapshot credential) {
        if (mybatisCredentialSourceOfTruth()) {
            credentialPersistence.saveCredential(credential);
            return;
        }
        jdbcUpdate("""
                INSERT INTO market_credential_snapshot(credential_id, subject_type, subject_id, did, credential_type, issuer_did, credential_status, verify_status, issued_at, expires_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE credential_status=VALUES(credential_status), verify_status=VALUES(verify_status), expires_at=VALUES(expires_at)
                """, credential.credentialId(), credential.subjectType(), credential.subjectId(), credential.did(), credential.credentialType(),
                credential.issuerDid(), credential.credentialStatus(), credential.verifyStatus(), credential.issuedAt(), credential.expiresAt());
    }

    private void mirrorBilling(BillingRecord billing) {
        if (mybatisFlowSourceOfTruth()) {
            flowPersistence.saveBilling(billing);
            return;
        }
        jdbcUpdate("""
                INSERT INTO market_billing_record(billing_id, ledger_no, order_id, payer_subject_type, payer_org_id, payer_account_id, payee_org_id, amount, currency, billing_status, wallet_settlement_id, command_key, created_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE billing_status=VALUES(billing_status), wallet_settlement_id=VALUES(wallet_settlement_id)
                """, billing.billingId(), "LEDGER-" + billing.billingId(), billing.orderId(), billing.payerSubjectType(), billing.payerOrgId(), billing.payerAccountId(), billing.payeeOrgId(), billing.amount(), billing.currency(), billing.billingStatus(), billing.walletSettlementId(), "billing:" + billing.orderId(), billing.createdAt());
    }

    private void mirrorDelivery(DeliveryRecord delivery) {
        if (mybatisFlowSourceOfTruth()) {
            flowPersistence.saveDelivery(delivery);
            return;
        }
        jdbcUpdate("""
                INSERT INTO market_delivery_record(delivery_id, delivery_no, order_id, listing_id, delivery_mode, delivery_status, workspace_url, command_key, created_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE delivery_status=VALUES(delivery_status), workspace_url=VALUES(workspace_url)
                """, delivery.deliveryId(), delivery.deliveryNo(), delivery.orderId(), delivery.listingId(), delivery.deliveryMode(), delivery.deliveryStatus(), delivery.workspaceUrl(), delivery.commandKey(), delivery.createdAt());
    }

    private void mirrorAudit(AuditRecord audit) {
        if (mybatisFlowSourceOfTruth()) {
            flowPersistence.saveAudit(audit);
            return;
        }
        jdbcUpdate("""
                INSERT INTO market_audit_record(audit_id, request_id, account_id, org_id, operation_type, business_type, business_id, result, detail, created_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE result=VALUES(result), detail=VALUES(detail)
                """, audit.auditId(), audit.requestId(), audit.accountId(), audit.orgId(), audit.operationType(), audit.businessType(), audit.businessId(), audit.result(), audit.detail(), audit.createdAt());
    }

    private void mirrorListingSyncRecord(ListingSyncRecord record) {
        if (mybatisListingSourceOfTruth()) {
            listingPersistence.saveSyncRecord(record);
            return;
        }
        jdbcUpdate("""
                INSERT INTO market_listing_sync_record(sync_record_id, source_event_id, schema_version, source_system, source_tenant_id, source_asset_draft_id, source_publish_order_id, asset_version, listing_id, payload_hash, sync_status, error_message, received_at, processed_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE sync_status=VALUES(sync_status), listing_id=VALUES(listing_id), error_message=VALUES(error_message), processed_at=VALUES(processed_at)
                """, record.syncRecordId(), record.sourceEventId(), record.schemaVersion(), record.sourceSystem(), record.sourceTenantId(), record.sourceAssetDraftId(), record.sourcePublishOrderId(), record.assetVersion(), record.listingId(), record.payloadHash(), record.syncStatus(), record.errorMessage(), record.receivedAt(), record.processedAt());
    }

    private void mirrorOutbox(OutboxEvent event) {
        if (mybatisOrderSourceOfTruth()) {
            orderPersistence.saveOutbox(event);
            return;
        }
        jdbcUpdate("""
                INSERT INTO market_outbox_event(event_id, event_type, aggregate_type, aggregate_id, command_key, payload_json, status, retry_count, next_retry_at, error_message, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE status=VALUES(status), retry_count=VALUES(retry_count), next_retry_at=VALUES(next_retry_at), error_message=VALUES(error_message), updated_at=VALUES(updated_at)
                """, event.eventId(), event.eventType(), event.aggregateType(), event.aggregateId(), event.commandKey(), jsonObject(event.payload()), event.status(), event.retryCount(), event.nextRetryAt(), event.errorMessage(), event.createdAt(), event.updatedAt());
    }

    private void mirrorRetryTask(RetryTask task) {
        if (mybatisFlowSourceOfTruth()) {
            flowPersistence.saveRetryTask(task);
            return;
        }
        jdbcUpdate("""
                INSERT INTO market_retry_task(retry_task_id, event_id, command_key, task_type, retry_status, retry_count, error_message, created_at, next_retry_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE retry_status=VALUES(retry_status), retry_count=VALUES(retry_count), error_message=VALUES(error_message), next_retry_at=VALUES(next_retry_at)
                """, task.retryTaskId(), task.eventId(), task.commandKey(), task.taskType(), task.retryStatus(), task.retryCount(), task.errorMessage(), task.createdAt(), task.nextRetryAt());
    }

    private void mirrorIdempotency(IdempotencyRecord record) {
        if (mybatisFlowSourceOfTruth()) {
            flowPersistence.saveIdempotency(record);
            return;
        }
        jdbcUpdate("""
                INSERT INTO market_idempotency_record(idempotency_key, business_type, business_id, payload_hash, result_json, status, created_at, updated_at)
                VALUES (?, ?, ?, ?, JSON_OBJECT('status', ?), ?, ?, ?)
                ON DUPLICATE KEY UPDATE business_id=VALUES(business_id), payload_hash=VALUES(payload_hash), result_json=VALUES(result_json), status=VALUES(status), updated_at=VALUES(updated_at)
                """, record.idempotencyKey(), record.businessType(), record.businessId(), record.payloadHash(), record.status(), record.status(), record.createdAt(), record.updatedAt());
    }

    private void mirrorIssuerAuthorization(OrgIssuerAuthorization authorization) {
        jdbcUpdate("""
                INSERT INTO market_org_issuer_authorization(authorization_id, org_id, issuer_did, credential_types_json, scopes_json, status, granted_by, granted_at, revoked_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE credential_types_json=VALUES(credential_types_json), scopes_json=VALUES(scopes_json), status=VALUES(status), revoked_at=VALUES(revoked_at)
                """, authorization.authorizationId(), authorization.orgId(), authorization.issuerDid(), jsonArray(authorization.credentialTypes()),
                jsonArray(authorization.scopes()), authorization.status(), authorization.grantedBy(), authorization.grantedAt(), authorization.revokedAt());
    }

    private void mirrorSubjectCredentialBinding(SubjectCredentialBinding binding) {
        jdbcUpdate("""
                INSERT INTO market_subject_credential_binding(binding_id, issuer_org_id, subject_account_id, subject_org_id, subject_did, credential_id, credential_type, status, issued_at, expires_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE status=VALUES(status), expires_at=VALUES(expires_at)
                """, binding.bindingId(), binding.issuerOrgId(), binding.subjectAccountId(), binding.subjectOrgId(), binding.subjectDid(),
                binding.credentialId(), binding.credentialType(), binding.status(), binding.issuedAt(), binding.expiresAt());
    }

    private void mirrorCatalogSnapshot(CatalogSnapshot snapshot) {
        jdbcUpdate("""
                INSERT INTO market_catalog_snapshot(snapshot_id, connector_id, source_url, payload_hash, sync_status, raw_payload, captured_at)
                VALUES (?, ?, ?, ?, ?, CAST(? AS JSON), ?)
                ON DUPLICATE KEY UPDATE sync_status=VALUES(sync_status), raw_payload=VALUES(raw_payload)
                """, snapshot.snapshotId(), snapshot.connectorId(), snapshot.sourceUrl(), snapshot.payloadHash(),
                snapshot.syncStatus(), snapshot.rawPayload(), snapshot.capturedAt());
    }

    private void mirrorAssetDetailSnapshot(AssetDetailSnapshot snapshot) {
        jdbcUpdate("""
                INSERT INTO market_asset_detail_snapshot(listing_id, detail_url, detail_api, sync_status, sanitized_sections_json, sanitizer_warnings_json, error_message, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE detail_url=VALUES(detail_url), detail_api=VALUES(detail_api), sync_status=VALUES(sync_status), sanitized_sections_json=VALUES(sanitized_sections_json), sanitizer_warnings_json=VALUES(sanitizer_warnings_json), error_message=VALUES(error_message), updated_at=VALUES(updated_at)
                """, snapshot.listingId(), snapshot.detailUrl(), snapshot.detailApi(), snapshot.syncStatus(),
                jsonValue(snapshot.sanitizedSections()), jsonArray(snapshot.sanitizerWarnings()), snapshot.errorMessage(), snapshot.updatedAt());
    }

    private void mirrorApprovalPolicy(OrderApprovalPolicy policy) {
        jdbcUpdate("""
                INSERT INTO market_order_approval_policy(policy_id, listing_id, provider_org_id, approval_mode, identity_requirement, approver_type, status, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE approval_mode=VALUES(approval_mode), identity_requirement=VALUES(identity_requirement), approver_type=VALUES(approver_type), status=VALUES(status), updated_at=VALUES(updated_at)
                """, policy.policyId(), policy.listingId(), policy.providerOrgId(), policy.approvalMode(), policy.identityRequirement(),
                policy.approverType(), policy.status(), policy.updatedAt());
    }

    private void mirrorExchangeStatusEvent(ExchangeStatusEvent event) {
        jdbcUpdate("""
                INSERT INTO market_exchange_status_event(event_id, order_id, negotiation_id, contract_agreement_id, transfer_id, exchange_status, trace_id, signature_verified, error_message, event_time)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE exchange_status=VALUES(exchange_status), error_message=VALUES(error_message)
                """, event.eventId(), event.orderId(), event.negotiationId(), event.contractAgreementId(), event.transferId(),
                event.exchangeStatus(), event.traceId(), event.signatureVerified(), event.errorMessage(), event.eventTime());
    }

    private void mirrorWalletSnapshot(WalletSnapshot snapshot) {
        jdbcUpdate("""
                INSERT INTO market_wallet_snapshot(snapshot_id, subject_type, subject_id, wallet_id, wallet_did, balance, currency, status, trace_id, signature_verified, captured_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE balance=VALUES(balance), status=VALUES(status), trace_id=VALUES(trace_id), signature_verified=VALUES(signature_verified)
                """, snapshot.snapshotId(), snapshot.subjectType(), snapshot.subjectId(), snapshot.walletId(), snapshot.walletDid(),
                snapshot.balance(), snapshot.currency(), snapshot.status(), snapshot.traceId(), snapshot.signatureVerified(), snapshot.capturedAt());
    }

    private void mirrorSettlementSnapshot(SettlementSnapshot snapshot) {
        jdbcUpdate("""
                INSERT INTO market_settlement_snapshot(snapshot_id, order_id, settlement_id, wallet_id, amount, currency, status, trace_id, signature_verified, captured_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE status=VALUES(status), trace_id=VALUES(trace_id), signature_verified=VALUES(signature_verified)
                """, snapshot.snapshotId(), snapshot.orderId(), snapshot.settlementId(), snapshot.walletId(), snapshot.amount(), snapshot.currency(),
                snapshot.status(), snapshot.traceId(), snapshot.signatureVerified(), snapshot.capturedAt());
    }

    private void mirrorAuditArchive(AuditArchiveRecord archive) {
        jdbcUpdate("""
                INSERT INTO market_audit_archive(archive_id, audit_id, previous_hash, current_hash, archive_status, archived_at)
                VALUES (?, ?, ?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE current_hash=VALUES(current_hash), archive_status=VALUES(archive_status), archived_at=VALUES(archived_at)
                """, archive.archiveId(), archive.auditId(), archive.previousHash(), archive.currentHash(), archive.archiveStatus(), archive.archivedAt());
    }

    private void jdbcUpdate(String sql, Object... args) {
        if (jdbcTemplate == null) {
            return;
        }
        jdbcTemplate.update(sql, args);
    }

    private String jsonArray(List<String> values) {
        if (values == null || values.isEmpty()) {
            return "[]";
        }
        return values.stream()
                .map(value -> "\"" + String.valueOf(value).replace("\"", "\\\"") + "\"")
                .collect(Collectors.joining(",", "[", "]"));
    }

    private void createExchangeOutbox(MarketOrder order) {
        var commandKey = "exchange:" + order.orderId();
        if (outboxExists(commandKey)) {
            return;
        }
        var now = LocalDateTime.now();
        var outbox = new OutboxEvent(
                "outbox-" + shortId(),
                "TRUSTED_SPACE_EXCHANGE_REQUESTED",
                "MARKET_ORDER",
                order.orderId(),
                commandKey,
                new LinkedHashMap<>(Map.of(
                        "orderId", order.orderId(),
                        "listingId", order.listingId(),
                        "consumerConnectorId", order.consumerConnectorId(),
                        "providerConnectorId", order.providerConnectorId())),
                "PENDING",
                0,
                now.plusMinutes(1),
                null,
                now,
                now);
        outboxEvents.put(commandKey, outbox);
        mirrorOutbox(outbox);
        var idempotency = new IdempotencyRecord(commandKey, "TRUSTED_SPACE_EXCHANGE",
                order.orderId(), payloadHash(Map.of("orderId", order.orderId(), "listingId", order.listingId())), "PENDING", now, now);
        idempotencyRecords.putIfAbsent(commandKey, idempotency);
        mirrorIdempotency(idempotency);
    }

    private void markOutboxRunning(String orderId, String message) {
        updateOutbox(orderId, "RUNNING", message, false);
    }

    private void markOutboxCompleted(String orderId, String message) {
        updateOutbox(orderId, "COMPLETED", message, false);
    }

    private void markOutboxFailed(String orderId, String message) {
        updateOutbox(orderId, "FAILED", message, true);
    }

    private void updateOutbox(String orderId, String status, String message, boolean retryable) {
        var commandKey = "exchange:" + orderId;
        var current = findOutboxByCommandKey(commandKey);
        if (current == null) {
            return;
        }
        var now = LocalDateTime.now();
        var next = new OutboxEvent(
                current.eventId(),
                current.eventType(),
                current.aggregateType(),
                current.aggregateId(),
                current.commandKey(),
                current.payload(),
                status,
                retryable ? current.retryCount() + 1 : current.retryCount(),
                retryable ? now.plusMinutes(5) : null,
                retryable ? message : null,
                current.createdAt(),
                now);
        outboxEvents.put(commandKey, next);
        mirrorOutbox(next);
        if (retryable) {
            var retryStatus = next.retryCount() >= 3 ? "DEAD_LETTER" : "OPEN";
            retryTasks.put(commandKey, new RetryTask("retry-" + shortId(), current.eventId(), commandKey, "TRUSTED_SPACE_EXCHANGE",
                    retryStatus, next.retryCount(), message, now, retryStatus.equals("DEAD_LETTER") ? null : now.plusMinutes(5)));
            mirrorRetryTask(retryTasks.get(commandKey));
            if ("DEAD_LETTER".equals(retryStatus)) {
                audit("system", current.aggregateId(), "EXCHANGE_DEAD_LETTER", current.aggregateType(), current.aggregateId(), "FAILED",
                        "交换重试超过阈值，进入 DLQ：" + message);
            }
        }
        var idempotency = findIdempotencyRecord(commandKey);
        if (idempotency != null) {
            var nextIdempotency = new IdempotencyRecord(idempotency.idempotencyKey(), idempotency.businessType(),
                    idempotency.businessId(), idempotency.payloadHash(), status, idempotency.createdAt(), now);
            idempotencyRecords.put(commandKey, nextIdempotency);
            mirrorIdempotency(nextIdempotency);
        }
    }

    private String payloadHash(Map<String, Object> payload) {
        return Integer.toHexString(String.valueOf(payload).hashCode());
    }

    private boolean verifyCallbackSignature(Map<String, String> payload) {
        if (payload == null) {
            return false;
        }
        var signature = firstText(payload.get("signatureVerified"), payload.get("signature"));
        return "VERIFIED".equalsIgnoreCase(signature) || "true".equalsIgnoreCase(signature);
    }

    private String stringValue(Object value, String defaultValue) {
        return value == null ? defaultValue : firstText(String.valueOf(value), defaultValue);
    }

    private void recordLoginFailure(String loginName, String reason) {
        var key = normalize(loginName);
        var count = loginFailures.merge(key, 1, Integer::sum);
        if (count >= 5) {
            lockedLoginNames.put(key, firstText(reason, "too many login failures"));
        }
        audit("anonymous", "", "ACCOUNT_LOGIN_FAILED", "ACCOUNT", firstText(loginName, ""), "FAILED",
                "登录失败次数=" + count + "，reason=" + firstText(reason, "IAM rejected"));
    }

    @SuppressWarnings("unchecked")
    private List<String> stringList(Object value, List<String> defaultValue) {
        if (value instanceof List<?> list) {
            return list.stream().map(String::valueOf).toList();
        }
        if (value instanceof String text && StringUtils.hasText(text)) {
            return List.of(text.split(","));
        }
        return defaultValue;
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
        var audit = new AuditRecord(
                "audit-" + shortId(),
                "req-" + shortId(),
                firstText(accountId, "system"),
                firstText(orgId, ""),
                operationType,
                businessType,
                businessId,
                result,
                detail,
                LocalDateTime.now());
        audits.add(audit);
        mirrorAudit(audit);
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
