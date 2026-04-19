package org.tds.enterprise.app.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.tds.enterprise.domain.asset.application.AssetManagementService;
import org.tds.enterprise.domain.portal.application.PortalCommandApplicationService;
import org.tds.enterprise.domain.portal.application.PortalQueryApplicationService;
import org.tds.enterprise.domain.portal.contract.dto.CreateAssetPublishOrderDTO;
import org.tds.enterprise.domain.portal.contract.dto.PortalPageQueryDTO;
import org.tds.enterprise.foundation.api.ApiResponse;

/**
 * 资产发布单接口。
 */
@RestController
@RequestMapping("/api/enterprise-space/assets/publish")
@Tag(name = "资产发布", description = "资产发布单与发布状态接口")
public class AssetPublishController {
    private final AssetManagementService assetManagementService;
    private final PortalCommandApplicationService portalCommandApplicationService;
    private final PortalQueryApplicationService portalQueryApplicationService;

    public AssetPublishController(
            AssetManagementService assetManagementService,
            PortalCommandApplicationService portalCommandApplicationService,
            PortalQueryApplicationService portalQueryApplicationService) {
        this.assetManagementService = assetManagementService;
        this.portalCommandApplicationService = portalCommandApplicationService;
        this.portalQueryApplicationService = portalQueryApplicationService;
    }

    @PostMapping("/list")
    @Operation(summary = "分页查询资产发布单")
    public ApiResponse<?> list(@RequestBody(required = false) PortalPageQueryDTO queryDTO) {
        return ApiResponse.success(portalQueryApplicationService.listPublishOrders(queryDTO));
    }

    @PostMapping("/create")
    @Operation(summary = "新建资产发布单")
    public ApiResponse<?> create(@Valid @RequestBody CreateAssetPublishOrderDTO command) {
        return ApiResponse.success(portalCommandApplicationService.createPublishOrder(command));
    }

    @PostMapping("/withdraw")
    @Operation(summary = "撤回发布单")
    public ApiResponse<Void> withdraw(@RequestParam String publishOrderNo) {
        assetManagementService.withdrawPublish(publishOrderNo);
        return ApiResponse.success(null);
    }

    @PostMapping("/republish")
    @Operation(summary = "重新发起发布")
    public ApiResponse<?> republish(@RequestParam String publishOrderNo) {
        return ApiResponse.success(assetManagementService.republish(publishOrderNo));
    }
}
