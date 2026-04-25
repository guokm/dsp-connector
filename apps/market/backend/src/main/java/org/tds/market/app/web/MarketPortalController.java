package org.tds.market.app.web;

import jakarta.servlet.http.HttpServletRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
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
@Tag(name = "数据市场用户端 API", description = "注册用户在市场门户浏览、申请和使用资产的接口")
public class MarketPortalController {
    private final MarketApplicationService marketService;
    private final MarketRequestContext requestContext;

    public MarketPortalController(MarketApplicationService marketService, MarketRequestContext requestContext) {
        this.marketService = marketService;
        this.requestContext = requestContext;
    }

    @GetMapping("/account")
    @Operation(summary = "用户端账号信息", description = "返回当前登录用户的市场账号信息，禁止通过 accountId 冒充他人")
    public ApiResponse<?> account(HttpServletRequest request, @RequestParam(required = false) String accountId) {
        requestContext.assertNoPortalImpersonation(request, accountId);
        return ApiResponse.ok(marketService.accountById(requestContext.portalAccount(request)));
    }

    @GetMapping("/contexts")
    @Operation(summary = "用户端主体上下文", description = "返回当前用户可代表的个人或企业主体")
    public ApiResponse<?> contexts(HttpServletRequest request, @RequestParam(required = false) String accountId) {
        requestContext.assertNoPortalImpersonation(request, accountId);
        return ApiResponse.ok(marketService.contexts(requestContext.portalAccount(request)));
    }

    @GetMapping("/orders")
    @Operation(summary = "我的资产使用订单", description = "查询当前用户提交的资产申请和使用订单")
    public ApiResponse<?> orders(
            HttpServletRequest request,
            @RequestParam(required = false) String accountId,
            @RequestParam(required = false) String keyword) {
        requestContext.assertNoPortalImpersonation(request, accountId);
        return ApiResponse.ok(marketService.ordersForAccount(requestContext.portalAccount(request), keyword));
    }

    @PostMapping("/orders")
    @Operation(summary = "用户申请使用资产", description = "当前注册用户对市场资产发起使用申请")
    public ApiResponse<?> createOrder(HttpServletRequest request, @RequestBody CreateOrderRequest payload) {
        return ApiResponse.ok(marketService.createOrderForPrincipal(requestContext.portalAccount(request), payload));
    }

    @GetMapping("/deliveries")
    @Operation(summary = "我的交付记录", description = "查询当前用户资产使用成功后的交付入口")
    public ApiResponse<?> deliveries(HttpServletRequest request, @RequestParam(required = false) String accountId) {
        requestContext.assertNoPortalImpersonation(request, accountId);
        return ApiResponse.ok(marketService.deliveriesForAccount(requestContext.portalAccount(request)));
    }

    @GetMapping("/identity/credentials")
    @Operation(summary = "我的身份凭证", description = "查询当前用户相关 DID/VC 凭证快照")
    public ApiResponse<?> credentials(HttpServletRequest request, @RequestParam(required = false) String accountId) {
        requestContext.assertNoPortalImpersonation(request, accountId);
        return ApiResponse.ok(marketService.credentialsForAccount(requestContext.portalAccount(request)));
    }

    @GetMapping("/identity/sts")
    @Operation(summary = "我的 STS 授权", description = "查询当前用户资产使用订单产生的 STS 授权")
    public ApiResponse<?> stsGrants(HttpServletRequest request, @RequestParam(required = false) String accountId) {
        requestContext.assertNoPortalImpersonation(request, accountId);
        return ApiResponse.ok(marketService.stsGrantsForAccount(requestContext.portalAccount(request)));
    }

    @GetMapping("/billing")
    @Operation(summary = "我的账单", description = "查询当前用户资产使用产生的账单镜像")
    public ApiResponse<?> billing(HttpServletRequest request, @RequestParam(required = false) String accountId) {
        requestContext.assertNoPortalImpersonation(request, accountId);
        return ApiResponse.ok(marketService.billingsForAccount(requestContext.portalAccount(request)));
    }

    @GetMapping("/wallet")
    @Operation(summary = "我的钱包投影", description = "查询 wallet-service 钱包镜像投影；市场不执行真实充值或扣款")
    public ApiResponse<?> wallet(HttpServletRequest request, @RequestParam(required = false) String accountId) {
        requestContext.assertNoPortalImpersonation(request, accountId);
        return ApiResponse.ok(marketService.walletProjectionsForAccount(requestContext.portalAccount(request)));
    }

    @GetMapping("/drafts")
    @Operation(summary = "我的资产草稿", description = "查询当前用户在市场侧提交的资产草稿")
    public ApiResponse<?> drafts(HttpServletRequest request, @RequestParam(required = false) String accountId) {
        requestContext.assertNoPortalImpersonation(request, accountId);
        return ApiResponse.ok(marketService.draftsForAccount(requestContext.portalAccount(request)));
    }

    @PostMapping("/drafts")
    @Operation(summary = "提交资产草稿", description = "用户端提交资产草稿，后续由企业协同空间治理上架")
    public ApiResponse<?> submitDraft(
            HttpServletRequest request,
            @RequestParam(required = false) String accountId,
            @RequestBody Map<String, String> payload) {
        requestContext.assertNoPortalImpersonation(request, accountId);
        return ApiResponse.ok(marketService.submitDraftForPrincipal(requestContext.portalAccount(request), payload));
    }
}
