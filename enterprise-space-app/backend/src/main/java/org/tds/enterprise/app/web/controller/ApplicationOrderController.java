package org.tds.enterprise.app.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.tds.enterprise.domain.portal.application.PortalCommandApplicationService;
import org.tds.enterprise.domain.portal.application.PortalQueryApplicationService;
import org.tds.enterprise.domain.portal.contract.dto.CreateApplicationOrderDTO;
import org.tds.enterprise.domain.portal.contract.dto.PortalPageQueryDTO;
import org.tds.enterprise.foundation.api.ApiResponse;

/**
 * 数据申请单接口。
 */
@RestController
@RequestMapping("/api/enterprise-space/applications")
@Tag(name = "数据申请", description = "数据申请单列表接口")
public class ApplicationOrderController {
    private final PortalCommandApplicationService portalCommandApplicationService;
    private final PortalQueryApplicationService portalQueryApplicationService;

    public ApplicationOrderController(
            PortalCommandApplicationService portalCommandApplicationService,
            PortalQueryApplicationService portalQueryApplicationService) {
        this.portalCommandApplicationService = portalCommandApplicationService;
        this.portalQueryApplicationService = portalQueryApplicationService;
    }

    @PostMapping("/list")
    @Operation(summary = "分页查询申请单")
    public ApiResponse<?> list(@RequestBody(required = false) PortalPageQueryDTO queryDTO) {
        return ApiResponse.success(portalQueryApplicationService.listApplications(queryDTO));
    }

    @PostMapping("/create")
    @Operation(summary = "新建数据申请单")
    public ApiResponse<?> create(@Valid @RequestBody CreateApplicationOrderDTO command) {
        return ApiResponse.success(portalCommandApplicationService.createApplicationOrder(command));
    }

    @PostMapping("/submit")
    @Operation(summary = "提交数据申请单")
    public ApiResponse<?> submit(@Valid @RequestBody CreateApplicationOrderDTO command) {
        return ApiResponse.success(portalCommandApplicationService.createApplicationOrder(command));
    }
}
