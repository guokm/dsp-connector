package org.tds.market.app.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.tds.market.domain.application.MarketApplicationService;
import org.tds.market.domain.model.MarketModels.CreateConnectorRequest;
import org.tds.market.domain.model.MarketModels.CreateOrderRequest;
import org.tds.market.domain.model.MarketModels.CreateOrganizationRequest;
import org.tds.market.domain.model.MarketModels.InviteMemberRequest;
import org.tds.market.domain.model.MarketModels.IssueStsRequest;
import org.tds.market.domain.model.MarketModels.LoginRequest;
import org.tds.market.domain.model.MarketModels.RegisterAccountRequest;
import org.tds.market.foundation.api.ApiResponse;

@RestController
@RequestMapping("/api/data-market")
@Tag(name = "数据市场兼容 API", description = "保留旧版 /api/data-market 入口，覆盖账号、组织、Connector、资产、订单、身份、账单和审计")
public class MarketController {
    private final MarketApplicationService marketService;
    private final MarketRequestContext requestContext;

    public MarketController(MarketApplicationService marketService, MarketRequestContext requestContext) {
        this.marketService = marketService;
        this.requestContext = requestContext;
    }

    @GetMapping("/overview")
    @Operation(summary = "后台总览", description = "返回市场指标、热门资产、近期订单、Connector 健康和审计轨迹")
    public ApiResponse<?> overview(HttpServletRequest request) {
        requestContext.requireAdmin(request);
        return ApiResponse.ok(marketService.overview());
    }

    @GetMapping("/accounts/me")
    @Operation(summary = "当前账号", description = "根据登录态返回当前市场账号信息")
    public ApiResponse<?> me(HttpServletRequest request) {
        return ApiResponse.ok(marketService.accountById(requestContext.authenticatedAccountId()));
    }

    @PostMapping("/accounts/register")
    @Operation(summary = "注册平台用户", description = "注册个人市场账号；手机验证码默认使用当前日期 yyMMdd")
    public ApiResponse<?> register(@RequestBody RegisterAccountRequest request) {
        return ApiResponse.ok(marketService.registerAccountWithSession(request));
    }

    @PostMapping("/accounts/admin/register")
    @Operation(summary = "注册后台管理员", description = "注册平台后台管理员账号并创建管理端会话")
    public ApiResponse<?> registerAdmin(@RequestBody RegisterAccountRequest request) {
        return ApiResponse.ok(marketService.registerAdminAccountWithSession(request));
    }

    @PostMapping("/accounts/login")
    @Operation(summary = "登录平台账号", description = "按登录名创建市场会话并返回账号、上下文和 token")
    public ApiResponse<?> login(@RequestBody LoginRequest request) {
        return ApiResponse.ok(marketService.loginWithSession(request));
    }

    @PostMapping("/accounts/logout")
    @Operation(summary = "退出登录", description = "撤销当前 Bearer session，并返回退出状态")
    public ApiResponse<?> logout(HttpServletRequest request) {
        return ApiResponse.ok(marketService.logout(bearerToken(request)));
    }

    @PostMapping("/accounts/refresh")
    @Operation(summary = "刷新登录会话", description = "调用 IAM/OIDC 刷新令牌并换发市场会话")
    public ApiResponse<?> refresh(HttpServletRequest request) {
        return ApiResponse.ok(marketService.refreshSession(bearerToken(request)));
    }

    @GetMapping("/accounts/me/contexts")
    @Operation(summary = "我的主体上下文", description = "返回账号可代表的个人或企业主体，禁止用户端冒充其他账号")
    public ApiResponse<?> contexts(HttpServletRequest request, @RequestParam(required = false) String accountId) {
        requestContext.assertNoPortalImpersonation(request, accountId);
        return ApiResponse.ok(marketService.contexts(requestContext.authenticatedAccountId()));
    }

    @PostMapping("/accounts/me/switch-context")
    @Operation(summary = "切换主体上下文", description = "按 contextId 切换当前登录用户的代表主体并落库")
    public ApiResponse<?> switchContext(HttpServletRequest httpRequest, @RequestBody Map<String, String> request) {
        var accountId = requestContext.authenticatedAccountId();
        var contextId = request.getOrDefault("contextId", "");
        return ApiResponse.ok(marketService.switchCurrentContext(accountId, contextId));
    }

    @GetMapping("/organizations")
    @Operation(summary = "查询组织", description = "按关键字查询入驻企业、伙伴或个人主体")
    public ApiResponse<?> organizations(@RequestParam(required = false) String keyword) {
        return ApiResponse.ok(marketService.organizations(keyword));
    }

    @PostMapping("/organizations/onboarding")
    @Operation(summary = "提交组织入驻", description = "创建企业或伙伴组织入驻申请")
    public ApiResponse<?> createOrganization(@Valid @RequestBody CreateOrganizationRequest request) {
        return ApiResponse.ok(marketService.createOrganization(request));
    }

    @PostMapping("/organizations/{orgId}/approve")
    @Operation(summary = "审批组织入驻", description = "将组织置为已入驻/可用状态")
    public ApiResponse<?> approveOrganization(@PathVariable String orgId) {
        return ApiResponse.ok(marketService.approveOrganization(orgId));
    }

    @PostMapping("/organizations/{orgId}/suspend")
    @Operation(summary = "暂停组织", description = "暂停指定组织及其市场能力")
    public ApiResponse<?> suspendOrganization(@PathVariable String orgId) {
        return ApiResponse.ok(marketService.suspendOrganization(orgId));
    }

    @GetMapping("/organizations/{orgId}/members")
    @Operation(summary = "组织成员列表", description = "查询组织成员和授权来源")
    public ApiResponse<?> members(@PathVariable String orgId) {
        return ApiResponse.ok(marketService.memberships(orgId));
    }

    @PostMapping("/organizations/{orgId}/members/invite")
    @Operation(summary = "邀请组织成员", description = "后台向组织添加成员关系")
    public ApiResponse<?> inviteMember(@PathVariable String orgId, @RequestBody InviteMemberRequest request) {
        return ApiResponse.ok(marketService.inviteMember(orgId, request));
    }

    @PostMapping("/organizations/{orgId}/members/sync-from-enterprise-space")
    @Operation(summary = "从企业协同空间同步成员", description = "兼容入口：返回指定组织当前成员投影")
    public ApiResponse<?> syncMembers(@PathVariable String orgId) {
        return ApiResponse.ok(marketService.memberships(orgId));
    }

    @GetMapping("/partner-relations")
    @Operation(summary = "伙伴关系列表", description = "查询企业与伙伴之间的数据协作授权关系")
    public ApiResponse<?> partnerRelations() {
        return ApiResponse.ok(marketService.partnerRelations());
    }

    @GetMapping("/connectors")
    @Operation(summary = "查询 Connector", description = "按关键字查询入驻市场的 Connector 节点")
    public ApiResponse<?> connectors(@RequestParam(required = false) String keyword) {
        return ApiResponse.ok(marketService.connectors(keyword));
    }

    @PostMapping("/connectors")
    @Operation(summary = "登记 Connector", description = "为企业或平台登记可信数据空间 Connector")
    public ApiResponse<?> createConnector(@RequestBody CreateConnectorRequest request) {
        return ApiResponse.ok(marketService.createConnector(request));
    }

    @GetMapping("/connectors/{connectorId}")
    @Operation(summary = "Connector 详情", description = "查询单个 Connector 的身份、地址、健康和可信状态")
    public ApiResponse<?> connector(@PathVariable String connectorId) {
        return ApiResponse.ok(marketService.connector(connectorId));
    }

    @GetMapping("/connectors/{connectorId}/health-records")
    @Operation(summary = "Connector 健康记录", description = "查询 Connector 历史健康检查结果")
    public ApiResponse<?> connectorHealth(@PathVariable String connectorId) {
        return ApiResponse.ok(marketService.connectorHealth(connectorId));
    }

    @PostMapping("/connectors/{connectorId}/health-check")
    @Operation(summary = "触发 Connector 健康检查", description = "检查管理面、协议面和 Catalog 探测状态")
    public ApiResponse<?> healthCheck(@PathVariable String connectorId) {
        return ApiResponse.ok(marketService.healthCheck(connectorId));
    }

    @PostMapping("/connectors/{connectorId}/challenge")
    @Operation(summary = "生成 Connector 入驻挑战", description = "生成 DID/endpoint 控制权验证 challenge")
    public ApiResponse<?> connectorChallenge(@PathVariable String connectorId) {
        return ApiResponse.ok(marketService.connectorChallenge(connectorId));
    }

    @PostMapping("/connectors/{connectorId}/verify-challenge")
    @Operation(summary = "验证 Connector 入驻挑战", description = "验证 challenge 后标记 Connector 可信")
    public ApiResponse<?> verifyConnectorChallenge(@PathVariable String connectorId) {
        return ApiResponse.ok(marketService.verifyConnectorChallenge(connectorId));
    }

    @PostMapping("/connectors/{connectorId}/sync-catalog")
    @Operation(summary = "同步 Connector Catalog", description = "同步指定 Connector 的资产目录")
    public ApiResponse<?> syncCatalog(@PathVariable String connectorId) {
        return ApiResponse.ok(marketService.syncCatalog(connectorId));
    }

    @GetMapping("/connectors/catalog-snapshots")
    @Operation(summary = "Catalog 原始快照", description = "查询 Connector Catalog 原始抓取快照")
    public ApiResponse<?> catalogSnapshots(@RequestParam(required = false) String connectorId) {
        return ApiResponse.ok(marketService.catalogSnapshots(connectorId));
    }

    @PostMapping("/connectors/{connectorId}/issue-credential")
    @Operation(summary = "签发 Connector 凭证", description = "为 Connector 生成市场侧 VC 快照")
    public ApiResponse<?> issueConnectorCredential(@PathVariable String connectorId) {
        return ApiResponse.ok(marketService.issueConnectorCredential(connectorId));
    }

    @PostMapping("/connectors/{connectorId}/verify-credential")
    @Operation(summary = "验证 Connector 凭证", description = "验证或补发 Connector VC 快照")
    public ApiResponse<?> verifyConnectorCredential(@PathVariable String connectorId) {
        return ApiResponse.ok(marketService.verifyConnectorCredential(connectorId));
    }

    @PostMapping("/connectors/{connectorId}/suspend")
    @Operation(summary = "暂停 Connector", description = "暂停 Connector 并冻结关联资产")
    public ApiResponse<?> suspendConnector(@PathVariable String connectorId) {
        return ApiResponse.ok(marketService.suspendConnector(connectorId));
    }

    @PostMapping("/connectors/{connectorId}/activate")
    @Operation(summary = "激活 Connector", description = "恢复 Connector 并恢复关联资产")
    public ApiResponse<?> activateConnector(@PathVariable String connectorId) {
        return ApiResponse.ok(marketService.activateConnector(connectorId));
    }

    @PostMapping("/connectors/sync-nodes")
    @Operation(summary = "同步 DID 节点目录", description = "从节点目录同步 Connector 基础信息")
    public ApiResponse<?> syncNodes() {
        return ApiResponse.ok(marketService.syncNodes());
    }

    @GetMapping("/listings")
    @Operation(summary = "查询市场资产", description = "按关键字、状态和可见性查询市场资产名片")
    public ApiResponse<?> listings(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String visibility) {
        return ApiResponse.ok(marketService.listings(keyword, status, visibility));
    }

    @GetMapping("/listings/{listingId}")
    @Operation(summary = "市场资产详情", description = "查询资产名片、策略摘要和字段摘要")
    public ApiResponse<?> listing(@PathVariable String listingId) {
        return ApiResponse.ok(marketService.listing(listingId));
    }

    @PostMapping("/listings/{listingId}/freeze")
    @Operation(summary = "冻结市场资产", description = "冻结指定市场资产，禁止继续申请")
    public ApiResponse<?> freezeListing(@PathVariable String listingId) {
        return ApiResponse.ok(marketService.freezeListing(listingId));
    }

    @PostMapping("/listings/{listingId}/offline")
    @Operation(summary = "下架市场资产", description = "将指定资产从市场下架")
    public ApiResponse<?> offlineListing(@PathVariable String listingId) {
        return ApiResponse.ok(marketService.offlineListing(listingId));
    }

    @PostMapping("/listings/{listingId}/restore")
    @Operation(summary = "恢复市场资产", description = "恢复已冻结或下架的市场资产")
    public ApiResponse<?> restoreListing(@PathVariable String listingId) {
        return ApiResponse.ok(marketService.restoreListing(listingId));
    }

    @GetMapping("/listings/approval-policies")
    @Operation(summary = "资产审批策略列表", description = "查询资产免审批或需审批策略")
    public ApiResponse<?> approvalPolicies() {
        return ApiResponse.ok(marketService.approvalPolicies());
    }

    @PostMapping("/listings/{listingId}/approval-policy")
    @Operation(summary = "配置资产审批策略", description = "配置资产 OPEN 或 APPROVAL_REQUIRED 策略")
    public ApiResponse<?> upsertApprovalPolicy(@PathVariable String listingId, @RequestBody Map<String, String> request) {
        return ApiResponse.ok(marketService.upsertApprovalPolicy(listingId, request));
    }

    @PostMapping("/listings/{listingId}/sync-from-enterprise-space")
    @Operation(summary = "从企业协同空间同步资产", description = "兼容入口：触发或查询企业资产同步结果")
    public ApiResponse<?> syncListingFromEnterprise(@PathVariable String listingId) {
        return ApiResponse.ok(marketService.syncListingFromEnterprise(listingId));
    }

    @GetMapping("/orders")
    @Operation(summary = "查询市场订单", description = "后台按关键字查询所有资产使用订单")
    public ApiResponse<?> orders(@RequestParam(required = false) String keyword) {
        return ApiResponse.ok(marketService.orders(keyword));
    }

    @PostMapping("/orders")
    @Operation(summary = "创建资产使用订单", description = "注册用户或代表主体申请使用市场资产")
    public ApiResponse<?> createOrder(HttpServletRequest httpRequest, @RequestBody CreateOrderRequest request) {
        return ApiResponse.ok(marketService.createOrderForPrincipal(requestContext.portalAccount(httpRequest), request));
    }

    @GetMapping("/orders/{orderId}")
    @Operation(summary = "订单详情", description = "查询市场订单审批、可信交换和账单状态")
    public ApiResponse<?> order(@PathVariable String orderId) {
        return ApiResponse.ok(marketService.order(orderId));
    }

    @PostMapping("/orders/{orderId}/submit")
    @Operation(summary = "提交订单", description = "将草稿订单提交审批")
    public ApiResponse<?> submitOrder(@PathVariable String orderId) {
        return ApiResponse.ok(marketService.submitOrder(orderId));
    }

    @PostMapping("/orders/{orderId}/approve")
    @Operation(summary = "审批通过订单", description = "审批订单并创建可信交换意图")
    public ApiResponse<?> approveOrder(@PathVariable String orderId) {
        return ApiResponse.ok(marketService.approveOrder(orderId));
    }

    @PostMapping("/orders/{orderId}/reject")
    @Operation(summary = "拒绝订单", description = "拒绝资产使用申请")
    public ApiResponse<?> rejectOrder(@PathVariable String orderId) {
        return ApiResponse.ok(marketService.rejectOrder(orderId));
    }

    @PostMapping("/orders/{orderId}/issue-sts")
    @Operation(summary = "签发订单 STS", description = "为已审批订单向可信数据空间签发访问令牌")
    public ApiResponse<?> issueOrderSts(@PathVariable String orderId) {
        return ApiResponse.ok(marketService.issueStsForOrder(orderId));
    }

    @PostMapping("/orders/{orderId}/start-exchange")
    @Operation(summary = "启动可信交换", description = "使用订单 STS 启动数据交换并生成交付、账单和审计")
    public ApiResponse<?> startExchange(@PathVariable String orderId) {
        return ApiResponse.ok(marketService.startExchange(orderId));
    }

    @GetMapping("/orders/{orderId}/exchange-status")
    @Operation(summary = "查询交换状态", description = "查询订单对应的可信交换执行状态")
    public ApiResponse<?> exchangeStatus(@PathVariable String orderId) {
        return ApiResponse.ok(marketService.exchangeStatus(orderId));
    }

    @GetMapping("/orders/{orderId}/exchange-events")
    @Operation(summary = "交换状态事件", description = "查询底座回调或查询形成的交换状态投影事件")
    public ApiResponse<?> exchangeEvents(@PathVariable String orderId) {
        return ApiResponse.ok(marketService.exchangeStatusEvents(orderId));
    }

    @PostMapping("/orders/{orderId}/retry-exchange")
    @Operation(summary = "重试可信交换", description = "对失败或未完成的订单交换执行重试")
    public ApiResponse<?> retryExchange(@PathVariable String orderId) {
        return ApiResponse.ok(marketService.retryExchange(orderId));
    }

    @PostMapping("/orders/{orderId}/exchange-callback")
    @Operation(summary = "可信空间交换回调", description = "验签后接收可信空间 negotiation/agreement/transfer 状态事件")
    public ApiResponse<?> exchangeCallback(@PathVariable String orderId, @RequestBody Map<String, String> payload) {
        return ApiResponse.ok(marketService.recordExchangeCallback(orderId, payload));
    }

    @GetMapping("/identity/credentials")
    @Operation(summary = "查询凭证快照", description = "查询账号、组织和 Connector 的 VC 快照")
    public ApiResponse<?> credentials() {
        return ApiResponse.ok(marketService.credentials());
    }

    @GetMapping("/identity/issuers")
    @Operation(summary = "可信签发方列表", description = "查询市场信任的 DID/VC 签发方")
    public ApiResponse<?> issuers() {
        return ApiResponse.ok(marketService.trustedIssuers());
    }

    @GetMapping("/identity/issuer-authorizations")
    @Operation(summary = "企业身份颁发授权", description = "查询平台授予企业的身份颁发权")
    public ApiResponse<?> issuerAuthorizations() {
        return ApiResponse.ok(marketService.issuerAuthorizations());
    }

    @PostMapping("/identity/issuer-authorizations/{orgId}/grant")
    @Operation(summary = "授予企业身份颁发权", description = "平台授权企业给用户或主体颁发身份")
    public ApiResponse<?> grantIssuerAuthorization(@PathVariable String orgId, @RequestBody Map<String, Object> request) {
        return ApiResponse.ok(marketService.grantIssuerAuthorization(orgId, request));
    }

    @PostMapping("/identity/issuer-authorizations/{authorizationId}/revoke")
    @Operation(summary = "撤销企业身份颁发权", description = "平台撤销企业身份颁发授权")
    public ApiResponse<?> revokeIssuerAuthorization(@PathVariable String authorizationId) {
        return ApiResponse.ok(marketService.revokeIssuerAuthorization(authorizationId));
    }

    @GetMapping("/identity/subject-bindings")
    @Operation(summary = "主体身份绑定", description = "查询企业给用户颁发身份后的绑定投影")
    public ApiResponse<?> subjectCredentialBindings(@RequestParam(required = false) String accountId) {
        return ApiResponse.ok(marketService.subjectCredentialBindings(accountId));
    }

    @PostMapping("/identity/subject-bindings/issue")
    @Operation(summary = "企业颁发用户身份", description = "企业在获得平台授权后给用户或主体颁发身份")
    public ApiResponse<?> issueSubjectCredential(@RequestBody Map<String, String> request) {
        return ApiResponse.ok(marketService.issueSubjectCredential(request));
    }

    @PostMapping("/identity/subject-bindings/{bindingId}/revoke")
    @Operation(summary = "撤销用户身份绑定", description = "撤销企业给用户颁发的身份")
    public ApiResponse<?> revokeSubjectCredentialBinding(@PathVariable String bindingId) {
        return ApiResponse.ok(marketService.revokeSubjectCredentialBinding(bindingId));
    }

    @PostMapping("/identity/credentials/issue")
    @Operation(summary = "签发身份凭证", description = "按主体类型和主体 ID 生成凭证快照")
    public ApiResponse<?> issueCredential(@RequestBody Map<String, String> request) {
        return ApiResponse.ok(marketService.issueCredential(request.get("subjectType"), request.get("subjectId")));
    }

    @PostMapping("/identity/credentials/verify")
    @Operation(summary = "验证身份凭证", description = "验证主体的 VC 快照状态")
    public ApiResponse<?> verifyCredential(@RequestBody Map<String, String> request) {
        return ApiResponse.ok(marketService.verifyCredential(request.get("subjectType"), request.get("subjectId")));
    }

    @PostMapping("/identity/credentials/{credentialId}/revoke")
    @Operation(summary = "撤销身份凭证", description = "撤销指定凭证快照")
    public ApiResponse<?> revokeCredential(@PathVariable String credentialId) {
        return ApiResponse.ok(marketService.revokeCredential(credentialId));
    }

    @GetMapping("/identity/sts")
    @Operation(summary = "查询 STS 授权", description = "查询市场签发的 STS 授权快照")
    public ApiResponse<?> stsGrants() {
        return ApiResponse.ok(marketService.stsGrants());
    }

    @PostMapping("/identity/sts/issue")
    @Operation(summary = "直接签发 STS", description = "按请求参数向可信数据空间签发 STS")
    public ApiResponse<?> issueSts(@RequestBody IssueStsRequest request) {
        return ApiResponse.ok(marketService.issueSts(request));
    }

    @PostMapping("/identity/sts/{grantId}/introspect")
    @Operation(summary = "解析 STS", description = "解析指定 STS 授权状态")
    public ApiResponse<?> introspectSts(@PathVariable String grantId) {
        return ApiResponse.ok(marketService.introspectSts(grantId));
    }

    @PostMapping("/identity/sts/{grantId}/revoke")
    @Operation(summary = "撤销 STS", description = "撤销指定 STS 授权")
    public ApiResponse<?> revokeSts(@PathVariable String grantId) {
        return ApiResponse.ok(marketService.revokeSts(grantId));
    }

    @GetMapping("/billing")
    @Operation(summary = "查询账单", description = "查询资产使用订单产生的账单镜像")
    public ApiResponse<?> billings(@RequestParam(required = false) String keyword) {
        return ApiResponse.ok(marketService.billings(keyword));
    }

    @GetMapping("/billing/wallet-snapshots")
    @Operation(summary = "钱包快照", description = "查询 wallet-service 钱包权威快照投影")
    public ApiResponse<?> walletSnapshots(@RequestParam(required = false) String subjectId) {
        return ApiResponse.ok(marketService.walletSnapshots(subjectId));
    }

    @GetMapping("/billing/settlement-snapshots")
    @Operation(summary = "结算快照", description = "查询 wallet-service 结算权威快照投影")
    public ApiResponse<?> settlementSnapshots(@RequestParam(required = false) String orderId) {
        return ApiResponse.ok(marketService.settlementSnapshots(orderId));
    }

    @GetMapping("/audit")
    @Operation(summary = "查询审计", description = "查询市场关键动作审计记录")
    public ApiResponse<?> audits(@RequestParam(required = false) String keyword) {
        return ApiResponse.ok(marketService.audits(keyword));
    }

    @GetMapping("/audit/archives")
    @Operation(summary = "审计哈希链归档", description = "查询审计不可篡改归档记录")
    public ApiResponse<?> auditArchives() {
        return ApiResponse.ok(marketService.auditArchives());
    }

    @PostMapping("/audit/archive")
    @Operation(summary = "执行审计归档", description = "按当前审计轨迹生成哈希链归档")
    public ApiResponse<?> archiveAuditTrail() {
        return ApiResponse.ok(marketService.archiveAuditTrail());
    }

    private String bearerToken(HttpServletRequest request) {
        var authorization = request.getHeader("Authorization");
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            return "";
        }
        return authorization.substring("Bearer ".length()).trim();
    }
}
