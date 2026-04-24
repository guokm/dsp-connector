package org.tds.market.app.web;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.tds.market.domain.application.MarketApplicationService;
import org.tds.market.foundation.api.ApiResponse;

@RestController
@RequestMapping("/api/data-market/public")
public class MarketPublicController {
    private final MarketApplicationService marketService;

    public MarketPublicController(MarketApplicationService marketService) {
        this.marketService = marketService;
    }

    @GetMapping("/overview")
    public ApiResponse<?> overview() {
        return ApiResponse.ok(marketService.publicOverview());
    }

    @GetMapping("/listings")
    public ApiResponse<?> listings(@RequestParam(required = false) String keyword) {
        return ApiResponse.ok(marketService.publicListings(keyword));
    }

    @GetMapping("/listings/{listingId}")
    public ApiResponse<?> listing(@PathVariable String listingId) {
        return ApiResponse.ok(marketService.publicListing(listingId));
    }
}
