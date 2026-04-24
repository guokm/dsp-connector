package org.tds.market.app.web;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.tds.market.domain.application.MarketApplicationService;
import org.tds.market.foundation.api.ApiResponse;

@RestController
@RequestMapping("/api/data-market/admin")
public class MarketAdminController {
    private final MarketApplicationService marketService;
    private final MarketRequestContext requestContext;

    public MarketAdminController(MarketApplicationService marketService, MarketRequestContext requestContext) {
        this.marketService = marketService;
        this.requestContext = requestContext;
    }

    @GetMapping("/overview")
    public ApiResponse<?> overview(HttpServletRequest request) {
        requestContext.requireAdmin(request);
        return ApiResponse.ok(marketService.overview());
    }

    @GetMapping("/organizations")
    public ApiResponse<?> organizations(HttpServletRequest request, @RequestParam(required = false) String keyword) {
        requestContext.requireAdmin(request);
        return ApiResponse.ok(marketService.organizations(keyword));
    }

    @GetMapping("/connectors")
    public ApiResponse<?> connectors(HttpServletRequest request, @RequestParam(required = false) String keyword) {
        requestContext.requireAdmin(request);
        return ApiResponse.ok(marketService.connectors(keyword));
    }

    @GetMapping("/listings")
    public ApiResponse<?> listings(
            HttpServletRequest request,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String visibility) {
        requestContext.requireAdmin(request);
        return ApiResponse.ok(marketService.listings(keyword, status, visibility));
    }

    @GetMapping("/orders")
    public ApiResponse<?> orders(HttpServletRequest request, @RequestParam(required = false) String keyword) {
        requestContext.requireAdmin(request);
        return ApiResponse.ok(marketService.orders(keyword));
    }

    @GetMapping("/identity/credentials")
    public ApiResponse<?> credentials(HttpServletRequest request) {
        requestContext.requireAdmin(request);
        return ApiResponse.ok(marketService.credentials());
    }

    @GetMapping("/identity/sts")
    public ApiResponse<?> stsGrants(HttpServletRequest request) {
        requestContext.requireAdmin(request);
        return ApiResponse.ok(marketService.stsGrants());
    }

    @GetMapping("/billing")
    public ApiResponse<?> billing(HttpServletRequest request, @RequestParam(required = false) String keyword) {
        requestContext.requireAdmin(request);
        return ApiResponse.ok(marketService.billings(keyword));
    }

    @GetMapping("/audit")
    public ApiResponse<?> audits(HttpServletRequest request, @RequestParam(required = false) String keyword) {
        requestContext.requireAdmin(request);
        return ApiResponse.ok(marketService.audits(keyword));
    }

    @GetMapping("/sync-records")
    public ApiResponse<?> syncRecords(HttpServletRequest request) {
        requestContext.requireAdmin(request);
        return ApiResponse.ok(marketService.listingSyncRecords());
    }

    @GetMapping("/outbox")
    public ApiResponse<?> outbox(HttpServletRequest request) {
        requestContext.requireAdmin(request);
        return ApiResponse.ok(marketService.outboxEvents());
    }

    @GetMapping("/retry-tasks")
    public ApiResponse<?> retryTasks(HttpServletRequest request) {
        requestContext.requireAdmin(request);
        return ApiResponse.ok(marketService.retryTasks());
    }

    @GetMapping("/functional-checks")
    public ApiResponse<?> functionalChecks(HttpServletRequest request) {
        requestContext.requireAdmin(request);
        return ApiResponse.ok(marketService.functionalChecks());
    }
}
