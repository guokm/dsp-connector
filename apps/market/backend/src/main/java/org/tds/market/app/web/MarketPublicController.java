package org.tds.market.app.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.tds.market.domain.application.MarketApplicationService;
import org.tds.market.foundation.api.ApiResponse;

@RestController
@RequestMapping("/api/data-market/public")
@Tag(name = "数据市场公开浏览 API", description = "无需登录即可浏览市场首页和公开资产名片")
public class MarketPublicController {
    private final MarketApplicationService marketService;

    public MarketPublicController(MarketApplicationService marketService) {
        this.marketService = marketService;
    }

    @GetMapping("/overview")
    @Operation(summary = "公开市场总览", description = "返回公开资产、入驻企业和在线 Connector 等首页数据")
    public ApiResponse<?> overview() {
        return ApiResponse.ok(marketService.publicOverview());
    }

    @GetMapping("/listings")
    @Operation(summary = "公开资产列表", description = "按关键字查询可公开浏览的市场资产")
    public ApiResponse<?> listings(@RequestParam(required = false) String keyword) {
        return ApiResponse.ok(marketService.publicListings(keyword));
    }

    @GetMapping("/listings/{listingId}")
    @Operation(summary = "公开资产详情", description = "查询公开资产名片和策略摘要，不暴露底层数据源地址")
    public ApiResponse<?> listing(@PathVariable String listingId) {
        return ApiResponse.ok(marketService.publicListingDetail(listingId));
    }
}
