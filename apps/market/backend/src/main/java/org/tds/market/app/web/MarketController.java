package org.tds.market.app.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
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
public class MarketController {
    private final MarketApplicationService marketService;
    private final MarketRequestContext requestContext;

    public MarketController(MarketApplicationService marketService, MarketRequestContext requestContext) {
        this.marketService = marketService;
        this.requestContext = requestContext;
    }

    @GetMapping("/overview")
    public ApiResponse<?> overview(HttpServletRequest request) {
        requestContext.requireAdmin(request);
        return ApiResponse.ok(marketService.overview());
    }

    @GetMapping("/accounts/me")
    public ApiResponse<?> me(HttpServletRequest request) {
        return ApiResponse.ok(marketService.accountById(requestContext.authenticatedAccountId()));
    }

    @PostMapping("/accounts/register")
    public ApiResponse<?> register(@RequestBody RegisterAccountRequest request) {
        return ApiResponse.ok(marketService.registerAccountWithSession(request));
    }

    @PostMapping("/accounts/login")
    public ApiResponse<?> login(@RequestBody LoginRequest request) {
        return ApiResponse.ok(marketService.loginWithSession(request));
    }

    @PostMapping("/accounts/logout")
    public ApiResponse<?> logout() {
        return ApiResponse.ok(Map.of("status", "LOGGED_OUT"));
    }

    @GetMapping("/accounts/me/contexts")
    public ApiResponse<?> contexts(HttpServletRequest request, @RequestParam(required = false) String accountId) {
        requestContext.assertNoPortalImpersonation(request, accountId);
        return ApiResponse.ok(marketService.contexts(requestContext.authenticatedAccountId()));
    }

    @PostMapping("/accounts/me/switch-context")
    public ApiResponse<?> switchContext(@RequestBody Map<String, String> request) {
        var accountId = request.getOrDefault("accountId", "acct-market-admin");
        var contextId = request.getOrDefault("contextId", "");
        return ApiResponse.ok(marketService.contexts(accountId).stream()
                .filter(item -> item.contextId().equals(contextId))
                .findFirst()
                .orElseGet(() -> marketService.contexts(accountId).stream().findFirst().orElse(null)));
    }

    @GetMapping("/organizations")
    public ApiResponse<?> organizations(@RequestParam(required = false) String keyword) {
        return ApiResponse.ok(marketService.organizations(keyword));
    }

    @PostMapping("/organizations/onboarding")
    public ApiResponse<?> createOrganization(@Valid @RequestBody CreateOrganizationRequest request) {
        return ApiResponse.ok(marketService.createOrganization(request));
    }

    @PostMapping("/organizations/{orgId}/approve")
    public ApiResponse<?> approveOrganization(@PathVariable String orgId) {
        return ApiResponse.ok(marketService.approveOrganization(orgId));
    }

    @PostMapping("/organizations/{orgId}/suspend")
    public ApiResponse<?> suspendOrganization(@PathVariable String orgId) {
        return ApiResponse.ok(marketService.suspendOrganization(orgId));
    }

    @GetMapping("/organizations/{orgId}/members")
    public ApiResponse<?> members(@PathVariable String orgId) {
        return ApiResponse.ok(marketService.memberships(orgId));
    }

    @PostMapping("/organizations/{orgId}/members/invite")
    public ApiResponse<?> inviteMember(@PathVariable String orgId, @RequestBody InviteMemberRequest request) {
        return ApiResponse.ok(marketService.inviteMember(orgId, request));
    }

    @PostMapping("/organizations/{orgId}/members/sync-from-enterprise-space")
    public ApiResponse<?> syncMembers(@PathVariable String orgId) {
        return ApiResponse.ok(marketService.memberships(orgId));
    }

    @GetMapping("/partner-relations")
    public ApiResponse<?> partnerRelations() {
        return ApiResponse.ok(marketService.partnerRelations());
    }

    @GetMapping("/connectors")
    public ApiResponse<?> connectors(@RequestParam(required = false) String keyword) {
        return ApiResponse.ok(marketService.connectors(keyword));
    }

    @PostMapping("/connectors")
    public ApiResponse<?> createConnector(@RequestBody CreateConnectorRequest request) {
        return ApiResponse.ok(marketService.createConnector(request));
    }

    @GetMapping("/connectors/{connectorId}")
    public ApiResponse<?> connector(@PathVariable String connectorId) {
        return ApiResponse.ok(marketService.connector(connectorId));
    }

    @GetMapping("/connectors/{connectorId}/health-records")
    public ApiResponse<?> connectorHealth(@PathVariable String connectorId) {
        return ApiResponse.ok(marketService.connectorHealth(connectorId));
    }

    @PostMapping("/connectors/{connectorId}/health-check")
    public ApiResponse<?> healthCheck(@PathVariable String connectorId) {
        return ApiResponse.ok(marketService.healthCheck(connectorId));
    }

    @PostMapping("/connectors/{connectorId}/challenge")
    public ApiResponse<?> connectorChallenge(@PathVariable String connectorId) {
        return ApiResponse.ok(marketService.connectorChallenge(connectorId));
    }

    @PostMapping("/connectors/{connectorId}/verify-challenge")
    public ApiResponse<?> verifyConnectorChallenge(@PathVariable String connectorId) {
        return ApiResponse.ok(marketService.verifyConnectorChallenge(connectorId));
    }

    @PostMapping("/connectors/{connectorId}/sync-catalog")
    public ApiResponse<?> syncCatalog(@PathVariable String connectorId) {
        return ApiResponse.ok(marketService.syncCatalog(connectorId));
    }

    @PostMapping("/connectors/{connectorId}/issue-credential")
    public ApiResponse<?> issueConnectorCredential(@PathVariable String connectorId) {
        return ApiResponse.ok(marketService.issueConnectorCredential(connectorId));
    }

    @PostMapping("/connectors/{connectorId}/verify-credential")
    public ApiResponse<?> verifyConnectorCredential(@PathVariable String connectorId) {
        return ApiResponse.ok(marketService.verifyConnectorCredential(connectorId));
    }

    @PostMapping("/connectors/{connectorId}/suspend")
    public ApiResponse<?> suspendConnector(@PathVariable String connectorId) {
        return ApiResponse.ok(marketService.suspendConnector(connectorId));
    }

    @PostMapping("/connectors/{connectorId}/activate")
    public ApiResponse<?> activateConnector(@PathVariable String connectorId) {
        return ApiResponse.ok(marketService.activateConnector(connectorId));
    }

    @PostMapping("/connectors/sync-nodes")
    public ApiResponse<?> syncNodes() {
        return ApiResponse.ok(marketService.syncNodes());
    }

    @GetMapping("/listings")
    public ApiResponse<?> listings(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String visibility) {
        return ApiResponse.ok(marketService.listings(keyword, status, visibility));
    }

    @GetMapping("/listings/{listingId}")
    public ApiResponse<?> listing(@PathVariable String listingId) {
        return ApiResponse.ok(marketService.listing(listingId));
    }

    @PostMapping("/listings/{listingId}/freeze")
    public ApiResponse<?> freezeListing(@PathVariable String listingId) {
        return ApiResponse.ok(marketService.freezeListing(listingId));
    }

    @PostMapping("/listings/{listingId}/offline")
    public ApiResponse<?> offlineListing(@PathVariable String listingId) {
        return ApiResponse.ok(marketService.offlineListing(listingId));
    }

    @PostMapping("/listings/{listingId}/restore")
    public ApiResponse<?> restoreListing(@PathVariable String listingId) {
        return ApiResponse.ok(marketService.restoreListing(listingId));
    }

    @PostMapping("/listings/{listingId}/sync-from-enterprise-space")
    public ApiResponse<?> syncListingFromEnterprise(@PathVariable String listingId) {
        return ApiResponse.ok(marketService.syncListingFromEnterprise(listingId));
    }

    @GetMapping("/orders")
    public ApiResponse<?> orders(@RequestParam(required = false) String keyword) {
        return ApiResponse.ok(marketService.orders(keyword));
    }

    @PostMapping("/orders")
    public ApiResponse<?> createOrder(HttpServletRequest httpRequest, @RequestBody CreateOrderRequest request) {
        return ApiResponse.ok(marketService.createOrderForPrincipal(requestContext.portalAccount(httpRequest), request));
    }

    @GetMapping("/orders/{orderId}")
    public ApiResponse<?> order(@PathVariable String orderId) {
        return ApiResponse.ok(marketService.order(orderId));
    }

    @PostMapping("/orders/{orderId}/submit")
    public ApiResponse<?> submitOrder(@PathVariable String orderId) {
        return ApiResponse.ok(marketService.submitOrder(orderId));
    }

    @PostMapping("/orders/{orderId}/approve")
    public ApiResponse<?> approveOrder(@PathVariable String orderId) {
        return ApiResponse.ok(marketService.approveOrder(orderId));
    }

    @PostMapping("/orders/{orderId}/reject")
    public ApiResponse<?> rejectOrder(@PathVariable String orderId) {
        return ApiResponse.ok(marketService.rejectOrder(orderId));
    }

    @PostMapping("/orders/{orderId}/issue-sts")
    public ApiResponse<?> issueOrderSts(@PathVariable String orderId) {
        return ApiResponse.ok(marketService.issueStsForOrder(orderId));
    }

    @PostMapping("/orders/{orderId}/start-exchange")
    public ApiResponse<?> startExchange(@PathVariable String orderId) {
        return ApiResponse.ok(marketService.startExchange(orderId));
    }

    @GetMapping("/orders/{orderId}/exchange-status")
    public ApiResponse<?> exchangeStatus(@PathVariable String orderId) {
        return ApiResponse.ok(marketService.exchangeStatus(orderId));
    }

    @PostMapping("/orders/{orderId}/retry-exchange")
    public ApiResponse<?> retryExchange(@PathVariable String orderId) {
        return ApiResponse.ok(marketService.retryExchange(orderId));
    }

    @GetMapping("/identity/credentials")
    public ApiResponse<?> credentials() {
        return ApiResponse.ok(marketService.credentials());
    }

    @GetMapping("/identity/issuers")
    public ApiResponse<?> issuers() {
        return ApiResponse.ok(marketService.trustedIssuers());
    }

    @PostMapping("/identity/credentials/issue")
    public ApiResponse<?> issueCredential(@RequestBody Map<String, String> request) {
        return ApiResponse.ok(marketService.issueCredential(request.get("subjectType"), request.get("subjectId")));
    }

    @PostMapping("/identity/credentials/verify")
    public ApiResponse<?> verifyCredential(@RequestBody Map<String, String> request) {
        return ApiResponse.ok(marketService.verifyCredential(request.get("subjectType"), request.get("subjectId")));
    }

    @PostMapping("/identity/credentials/{credentialId}/revoke")
    public ApiResponse<?> revokeCredential(@PathVariable String credentialId) {
        return ApiResponse.ok(marketService.revokeCredential(credentialId));
    }

    @GetMapping("/identity/sts")
    public ApiResponse<?> stsGrants() {
        return ApiResponse.ok(marketService.stsGrants());
    }

    @PostMapping("/identity/sts/issue")
    public ApiResponse<?> issueSts(@RequestBody IssueStsRequest request) {
        return ApiResponse.ok(marketService.issueSts(request));
    }

    @PostMapping("/identity/sts/{grantId}/introspect")
    public ApiResponse<?> introspectSts(@PathVariable String grantId) {
        return ApiResponse.ok(marketService.introspectSts(grantId));
    }

    @PostMapping("/identity/sts/{grantId}/revoke")
    public ApiResponse<?> revokeSts(@PathVariable String grantId) {
        return ApiResponse.ok(marketService.revokeSts(grantId));
    }

    @GetMapping("/billing")
    public ApiResponse<?> billings(@RequestParam(required = false) String keyword) {
        return ApiResponse.ok(marketService.billings(keyword));
    }

    @GetMapping("/audit")
    public ApiResponse<?> audits(@RequestParam(required = false) String keyword) {
        return ApiResponse.ok(marketService.audits(keyword));
    }
}
