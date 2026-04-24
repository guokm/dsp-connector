package org.tds.market.app.web;

import jakarta.servlet.http.HttpServletRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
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
@Tag(name = "企业协同空间集成 API", description = "企业协同空间向数据市场同步资产上架和成员授权的服务接口")
public class MarketIntegrationController {
    private final MarketApplicationService marketService;
    private final MarketRequestContext requestContext;

    public MarketIntegrationController(MarketApplicationService marketService, MarketRequestContext requestContext) {
        this.marketService = marketService;
        this.requestContext = requestContext;
    }

    @PostMapping("/assets/sync")
    @Operation(summary = "同步企业资产上架", description = "企业协同空间审批通过后推送资产事件，市场创建或更新资产名片")
    public ApiResponse<?> syncAsset(HttpServletRequest request, @RequestBody EnterpriseAssetPublishedEvent event) {
        requestContext.requireIntegration(request);
        return ApiResponse.ok(marketService.syncEnterpriseAsset(event));
    }

    @PostMapping("/memberships/sync")
    @Operation(summary = "同步企业成员授权", description = "企业协同空间推送成员授权，市场创建企业代表主体上下文")
    public ApiResponse<?> syncMembership(HttpServletRequest request, @RequestBody EnterpriseMembershipAuthorizedEvent event) {
        requestContext.requireIntegration(request);
        return ApiResponse.ok(marketService.syncEnterpriseMembership(event));
    }

    @GetMapping("/assets/{assetId}/market-status")
    @Operation(summary = "查询资产市场同步状态", description = "按资产 ID 或 listingId 查询企业资产上架到市场的同步记录")
    public ApiResponse<?> marketStatus(HttpServletRequest request, @PathVariable String assetId) {
        requestContext.requireIntegration(request);
        return ApiResponse.ok(marketService.listingSyncRecords().stream()
                .filter(item -> assetId.equals(item.sourceAssetDraftId()) || assetId.equals(item.listingId()))
                .findFirst()
                .orElse(null));
    }
}
