package org.tds.market.app.web;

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

    public MarketAdminController(MarketApplicationService marketService) {
        this.marketService = marketService;
    }

    @GetMapping("/overview")
    public ApiResponse<?> overview() {
        return ApiResponse.ok(marketService.overview());
    }

    @GetMapping("/organizations")
    public ApiResponse<?> organizations(@RequestParam(required = false) String keyword) {
        return ApiResponse.ok(marketService.organizations(keyword));
    }

    @GetMapping("/connectors")
    public ApiResponse<?> connectors(@RequestParam(required = false) String keyword) {
        return ApiResponse.ok(marketService.connectors(keyword));
    }

    @GetMapping("/listings")
    public ApiResponse<?> listings(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String visibility) {
        return ApiResponse.ok(marketService.listings(keyword, status, visibility));
    }

    @GetMapping("/orders")
    public ApiResponse<?> orders(@RequestParam(required = false) String keyword) {
        return ApiResponse.ok(marketService.orders(keyword));
    }

    @GetMapping("/identity/credentials")
    public ApiResponse<?> credentials() {
        return ApiResponse.ok(marketService.credentials());
    }

    @GetMapping("/identity/sts")
    public ApiResponse<?> stsGrants() {
        return ApiResponse.ok(marketService.stsGrants());
    }

    @GetMapping("/billing")
    public ApiResponse<?> billing(@RequestParam(required = false) String keyword) {
        return ApiResponse.ok(marketService.billings(keyword));
    }

    @GetMapping("/audit")
    public ApiResponse<?> audits(@RequestParam(required = false) String keyword) {
        return ApiResponse.ok(marketService.audits(keyword));
    }
}
