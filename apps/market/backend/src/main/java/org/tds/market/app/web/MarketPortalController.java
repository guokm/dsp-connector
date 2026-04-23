package org.tds.market.app.web;

import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.tds.market.domain.model.MarketModels.CreateOrderRequest;
import org.tds.market.domain.application.MarketApplicationService;
import org.tds.market.foundation.api.ApiResponse;

@RestController
@RequestMapping("/api/data-market/portal")
public class MarketPortalController {
    private static final String DEFAULT_ACCOUNT_ID = "acct-lisi";
    private final MarketApplicationService marketService;

    public MarketPortalController(MarketApplicationService marketService) {
        this.marketService = marketService;
    }

    @GetMapping("/account")
    public ApiResponse<?> account(@RequestParam(defaultValue = DEFAULT_ACCOUNT_ID) String accountId) {
        return ApiResponse.ok(marketService.accountById(accountId));
    }

    @GetMapping("/contexts")
    public ApiResponse<?> contexts(@RequestParam(defaultValue = DEFAULT_ACCOUNT_ID) String accountId) {
        return ApiResponse.ok(marketService.contexts(accountId));
    }

    @GetMapping("/orders")
    public ApiResponse<?> orders(
            @RequestParam(defaultValue = DEFAULT_ACCOUNT_ID) String accountId,
            @RequestParam(required = false) String keyword) {
        return ApiResponse.ok(marketService.ordersForAccount(accountId, keyword));
    }

    @PostMapping("/orders")
    public ApiResponse<?> createOrder(@RequestBody CreateOrderRequest request) {
        return ApiResponse.ok(marketService.createOrder(request));
    }

    @GetMapping("/deliveries")
    public ApiResponse<?> deliveries(@RequestParam(defaultValue = DEFAULT_ACCOUNT_ID) String accountId) {
        return ApiResponse.ok(marketService.deliveriesForAccount(accountId));
    }

    @GetMapping("/identity/credentials")
    public ApiResponse<?> credentials(@RequestParam(defaultValue = DEFAULT_ACCOUNT_ID) String accountId) {
        return ApiResponse.ok(marketService.credentialsForAccount(accountId));
    }

    @GetMapping("/identity/sts")
    public ApiResponse<?> stsGrants(@RequestParam(defaultValue = DEFAULT_ACCOUNT_ID) String accountId) {
        return ApiResponse.ok(marketService.stsGrantsForAccount(accountId));
    }

    @GetMapping("/billing")
    public ApiResponse<?> billing(@RequestParam(defaultValue = DEFAULT_ACCOUNT_ID) String accountId) {
        return ApiResponse.ok(marketService.billingsForAccount(accountId));
    }

    @GetMapping("/drafts")
    public ApiResponse<?> drafts(@RequestParam(defaultValue = DEFAULT_ACCOUNT_ID) String accountId) {
        return ApiResponse.ok(marketService.draftsForAccount(accountId));
    }

    @PostMapping("/drafts")
    public ApiResponse<?> submitDraft(
            @RequestParam(defaultValue = DEFAULT_ACCOUNT_ID) String accountId,
            @RequestBody Map<String, String> request) {
        return ApiResponse.ok(marketService.submitDraft(accountId, request));
    }
}
