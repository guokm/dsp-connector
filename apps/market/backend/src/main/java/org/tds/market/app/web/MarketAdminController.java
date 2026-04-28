package org.tds.market.app.web;

import jakarta.servlet.http.HttpServletRequest;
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
import org.tds.market.foundation.api.ApiResponse;

@RestController
@RequestMapping("/api/data-market/admin")
@Tag(name = "数据市场后台管理 API", description = "平台运营、组织、Connector、资产治理、订单、身份、账单和审计管理接口")
public class MarketAdminController {
    private final MarketApplicationService marketService;
    private final MarketRequestContext requestContext;

    public MarketAdminController(MarketApplicationService marketService, MarketRequestContext requestContext) {
        this.marketService = marketService;
        this.requestContext = requestContext;
    }

    @GetMapping("/overview")
    @Operation(summary = "后台管理总览", description = "返回运营指标、热门资产、近期订单、Connector 健康和审计轨迹")
    public ApiResponse<?> overview(HttpServletRequest request) {
        requestContext.requireAdmin(request);
        return ApiResponse.ok(marketService.overview());
    }

    @GetMapping("/organizations")
    @Operation(summary = "后台组织查询", description = "按关键字查询入驻组织和个人主体")
    public ApiResponse<?> organizations(HttpServletRequest request, @RequestParam(required = false) String keyword) {
        requestContext.requireAdmin(request);
        return ApiResponse.ok(marketService.organizations(keyword));
    }

    @GetMapping("/connectors")
    @Operation(summary = "后台 Connector 查询", description = "按关键字查询入驻 Connector")
    public ApiResponse<?> connectors(HttpServletRequest request, @RequestParam(required = false) String keyword) {
        requestContext.requireAdmin(request);
        return ApiResponse.ok(marketService.connectors(keyword));
    }

    @GetMapping("/listings")
    @Operation(summary = "后台资产查询", description = "按关键字、状态和可见性查询市场资产")
    public ApiResponse<?> listings(
            HttpServletRequest request,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String visibility) {
        requestContext.requireAdmin(request);
        return ApiResponse.ok(marketService.listings(keyword, status, visibility));
    }

    @GetMapping("/orders")
    @Operation(summary = "后台订单查询", description = "查询所有资产申请和使用订单")
    public ApiResponse<?> orders(HttpServletRequest request, @RequestParam(required = false) String keyword) {
        requestContext.requireAdmin(request);
        return ApiResponse.ok(marketService.orders(keyword));
    }

    @GetMapping("/identity/credentials")
    @Operation(summary = "后台凭证治理", description = "查询 DID/VC 凭证快照")
    public ApiResponse<?> credentials(HttpServletRequest request) {
        requestContext.requireAdmin(request);
        return ApiResponse.ok(marketService.credentials());
    }

    @GetMapping("/identity/sts")
    @Operation(summary = "后台 STS 治理", description = "查询 STS 授权快照")
    public ApiResponse<?> stsGrants(HttpServletRequest request) {
        requestContext.requireAdmin(request);
        return ApiResponse.ok(marketService.stsGrants());
    }

    @GetMapping("/wallet")
    @Operation(summary = "后台钱包投影", description = "查询 wallet-service 钱包镜像投影；市场不执行真实资金结算")
    public ApiResponse<?> wallet(HttpServletRequest request) {
        requestContext.requireAdmin(request);
        return ApiResponse.ok(marketService.walletProjections());
    }

    @GetMapping("/listings/reviews")
    @Operation(summary = "市场资产发布审核流程", description = "查询企业审批、市场审核、企业 Connector Catalog 校验和详情同步状态")
    public ApiResponse<?> listingReviews(HttpServletRequest request) {
        requestContext.requireAdmin(request);
        return ApiResponse.ok(marketService.publishWorkflows());
    }

    @PostMapping("/listings/{listingId}/approve")
    @Operation(summary = "市场审核通过资产", description = "市场审核通过后校验企业 Connector Catalog 中已有资产并抓取企业端脱敏详情")
    public ApiResponse<?> approveListing(HttpServletRequest request, @PathVariable String listingId, @RequestBody(required = false) Map<String, String> payload) {
        requestContext.requireAdmin(request);
        return ApiResponse.ok(marketService.approveListingForMarket(listingId, payload));
    }

    @PostMapping("/listings/{listingId}/reject")
    @Operation(summary = "市场审核驳回资产", description = "驳回企业审批通过后的市场资产发布申请")
    public ApiResponse<?> rejectListing(HttpServletRequest request, @PathVariable String listingId, @RequestBody(required = false) Map<String, String> payload) {
        requestContext.requireAdmin(request);
        return ApiResponse.ok(marketService.rejectListingForMarket(listingId, payload));
    }

    @PostMapping("/listings/{listingId}/retry-create-asset")
    @Operation(summary = "重试企业资产校验", description = "按幂等 commandKey 重试企业 Connector Catalog 资产校验；市场托管资产才会重试 createAsset")
    public ApiResponse<?> retryCreateAsset(HttpServletRequest request, @PathVariable String listingId) {
        requestContext.requireAdmin(request);
        return ApiResponse.ok(marketService.retryCreateAsset(listingId));
    }

    @PostMapping("/listings/{listingId}/retry-detail-sync")
    @Operation(summary = "重试企业详情同步", description = "重新抓取并脱敏企业端资产详情")
    public ApiResponse<?> retryDetailSync(HttpServletRequest request, @PathVariable String listingId) {
        requestContext.requireAdmin(request);
        return ApiResponse.ok(marketService.retryDetailSync(listingId));
    }

    @GetMapping("/billing")
    @Operation(summary = "后台账单查询", description = "查询市场账单镜像")
    public ApiResponse<?> billing(HttpServletRequest request, @RequestParam(required = false) String keyword) {
        requestContext.requireAdmin(request);
        return ApiResponse.ok(marketService.billings(keyword));
    }

    @GetMapping("/audit")
    @Operation(summary = "后台审计查询", description = "查询市场关键动作审计")
    public ApiResponse<?> audits(HttpServletRequest request, @RequestParam(required = false) String keyword) {
        requestContext.requireAdmin(request);
        return ApiResponse.ok(marketService.audits(keyword));
    }

    @GetMapping("/sync-records")
    @Operation(summary = "企业资产同步记录", description = "查询企业协同空间资产同步到市场的处理记录")
    public ApiResponse<?> syncRecords(HttpServletRequest request) {
        requestContext.requireAdmin(request);
        return ApiResponse.ok(marketService.listingSyncRecords());
    }

    @GetMapping("/outbox")
    @Operation(summary = "Outbox 事件", description = "查询市场发送到底座或外部系统的事件")
    public ApiResponse<?> outbox(HttpServletRequest request) {
        requestContext.requireAdmin(request);
        return ApiResponse.ok(marketService.outboxEvents());
    }

    @GetMapping("/retry-tasks")
    @Operation(summary = "重试任务", description = "查询失败事件的重试任务")
    public ApiResponse<?> retryTasks(HttpServletRequest request) {
        requestContext.requireAdmin(request);
        return ApiResponse.ok(marketService.retryTasks());
    }

    @GetMapping("/functional-checks")
    @Operation(summary = "功能检查", description = "查询市场持久化、脚本、企业同步和可信交换适配状态")
    public ApiResponse<?> functionalChecks(HttpServletRequest request) {
        requestContext.requireAdmin(request);
        return ApiResponse.ok(marketService.functionalChecks());
    }

    @GetMapping("/production-readiness")
    @Operation(summary = "生产就绪清单", description = "查询生产级数据市场的能力、缺口、SSO、身份签发、Connector 管理和 Linux 镜像上传状态")
    public ApiResponse<?> productionReadiness(HttpServletRequest request) {
        requestContext.requireAdmin(request);
        return ApiResponse.ok(marketService.productionReadiness());
    }
}
