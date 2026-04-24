package org.tds.market.app.web;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.tds.market.domain.application.MarketApplicationService;
import org.tds.market.domain.model.MarketModels.EnterpriseAssetPublishedEvent;
import org.tds.market.domain.model.MarketModels.EnterpriseMembershipAuthorizedEvent;
import org.tds.market.foundation.api.ApiResponse;

@RestController
@RequestMapping("/api/data-market/integration/enterprise")
public class MarketIntegrationController {
    private final MarketApplicationService marketService;
    private final MarketRequestContext requestContext;

    public MarketIntegrationController(MarketApplicationService marketService, MarketRequestContext requestContext) {
        this.marketService = marketService;
        this.requestContext = requestContext;
    }

    @PostMapping("/assets/sync")
    public ApiResponse<?> syncAsset(HttpServletRequest request, @RequestBody EnterpriseAssetPublishedEvent event) {
        requestContext.requireIntegration(request);
        return ApiResponse.ok(marketService.syncEnterpriseAsset(event));
    }

    @PostMapping("/memberships/sync")
    public ApiResponse<?> syncMembership(HttpServletRequest request, @RequestBody EnterpriseMembershipAuthorizedEvent event) {
        requestContext.requireIntegration(request);
        return ApiResponse.ok(marketService.syncEnterpriseMembership(event));
    }

    @GetMapping("/assets/{assetId}/market-status")
    public ApiResponse<?> marketStatus(HttpServletRequest request, @PathVariable String assetId) {
        requestContext.requireIntegration(request);
        return ApiResponse.ok(marketService.listingSyncRecords().stream()
                .filter(item -> assetId.equals(item.sourceAssetDraftId()) || assetId.equals(item.listingId()))
                .findFirst()
                .orElse(null));
    }
}
