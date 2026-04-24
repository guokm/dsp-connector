package org.tds.market.app.web;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.tds.market.domain.application.MarketApplicationService;
import org.tds.market.domain.model.MarketModels.CreateOrderRequest;
import org.tds.market.foundation.api.ApiResponse;

@RestController
@RequestMapping("/api/data-market/portal")
public class MarketPortalController {
    private final MarketApplicationService marketService;
    private final MarketRequestContext requestContext;

    public MarketPortalController(MarketApplicationService marketService, MarketRequestContext requestContext) {
        this.marketService = marketService;
        this.requestContext = requestContext;
    }

    @GetMapping("/account")
    public ApiResponse<?> account(HttpServletRequest request, @RequestParam(required = false) String accountId) {
        requestContext.assertNoPortalImpersonation(request, accountId);
        return ApiResponse.ok(marketService.accountById(requestContext.portalAccount(request)));
    }

    @GetMapping("/contexts")
    public ApiResponse<?> contexts(HttpServletRequest request, @RequestParam(required = false) String accountId) {
        requestContext.assertNoPortalImpersonation(request, accountId);
        return ApiResponse.ok(marketService.contexts(requestContext.portalAccount(request)));
    }

    @GetMapping("/orders")
    public ApiResponse<?> orders(
            HttpServletRequest request,
            @RequestParam(required = false) String accountId,
            @RequestParam(required = false) String keyword) {
        requestContext.assertNoPortalImpersonation(request, accountId);
        return ApiResponse.ok(marketService.ordersForAccount(requestContext.portalAccount(request), keyword));
    }

    @PostMapping("/orders")
    public ApiResponse<?> createOrder(HttpServletRequest request, @RequestBody CreateOrderRequest payload) {
        return ApiResponse.ok(marketService.createOrderForPrincipal(requestContext.portalAccount(request), payload));
    }

    @GetMapping("/deliveries")
    public ApiResponse<?> deliveries(HttpServletRequest request, @RequestParam(required = false) String accountId) {
        requestContext.assertNoPortalImpersonation(request, accountId);
        return ApiResponse.ok(marketService.deliveriesForAccount(requestContext.portalAccount(request)));
    }

    @GetMapping("/identity/credentials")
    public ApiResponse<?> credentials(HttpServletRequest request, @RequestParam(required = false) String accountId) {
        requestContext.assertNoPortalImpersonation(request, accountId);
        return ApiResponse.ok(marketService.credentialsForAccount(requestContext.portalAccount(request)));
    }

    @GetMapping("/identity/sts")
    public ApiResponse<?> stsGrants(HttpServletRequest request, @RequestParam(required = false) String accountId) {
        requestContext.assertNoPortalImpersonation(request, accountId);
        return ApiResponse.ok(marketService.stsGrantsForAccount(requestContext.portalAccount(request)));
    }

    @GetMapping("/billing")
    public ApiResponse<?> billing(HttpServletRequest request, @RequestParam(required = false) String accountId) {
        requestContext.assertNoPortalImpersonation(request, accountId);
        return ApiResponse.ok(marketService.billingsForAccount(requestContext.portalAccount(request)));
    }

    @GetMapping("/drafts")
    public ApiResponse<?> drafts(HttpServletRequest request, @RequestParam(required = false) String accountId) {
        requestContext.assertNoPortalImpersonation(request, accountId);
        return ApiResponse.ok(marketService.draftsForAccount(requestContext.portalAccount(request)));
    }

    @PostMapping("/drafts")
    public ApiResponse<?> submitDraft(
            HttpServletRequest request,
            @RequestParam(required = false) String accountId,
            @RequestBody Map<String, String> payload) {
        requestContext.assertNoPortalImpersonation(request, accountId);
        return ApiResponse.ok(marketService.submitDraftForPrincipal(requestContext.portalAccount(request), payload));
    }
}
