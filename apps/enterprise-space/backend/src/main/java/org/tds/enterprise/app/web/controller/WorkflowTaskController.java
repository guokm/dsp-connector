package org.tds.enterprise.app.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.tds.enterprise.domain.portal.application.PortalQueryApplicationService;
import org.tds.enterprise.domain.portal.contract.dto.PortalPageQueryDTO;
import org.tds.enterprise.domain.workflow.application.WorkflowApplicationService;
import org.tds.enterprise.domain.workflow.contract.dto.WorkflowActionDTO;
import org.tds.enterprise.foundation.api.ApiResponse;

/**
 * 审批待办接口。
 */
@RestController
@RequestMapping("/api/enterprise-space/approvals/todo")
@Tag(name = "审批待办", description = "审批待办列表接口")
public class WorkflowTaskController {
    private final PortalQueryApplicationService portalQueryApplicationService;
    private final WorkflowApplicationService workflowApplicationService;

    public WorkflowTaskController(
            PortalQueryApplicationService portalQueryApplicationService,
            WorkflowApplicationService workflowApplicationService) {
        this.portalQueryApplicationService = portalQueryApplicationService;
        this.workflowApplicationService = workflowApplicationService;
    }

    @PostMapping("/list")
    @Operation(summary = "分页查询待办任务")
    public ApiResponse<?> list(@RequestBody(required = false) PortalPageQueryDTO queryDTO) {
        return ApiResponse.success(portalQueryApplicationService.listTodoTasks(queryDTO));
    }

    @PostMapping("/approve")
    @Operation(summary = "审批通过")
    public ApiResponse<Void> approve(@Valid @RequestBody WorkflowActionDTO command) {
        workflowApplicationService.approve(command);
        return ApiResponse.success(null);
    }

    @PostMapping("/reject")
    @Operation(summary = "审批驳回")
    public ApiResponse<Void> reject(@Valid @RequestBody WorkflowActionDTO command) {
        workflowApplicationService.reject(command);
        return ApiResponse.success(null);
    }

    @PostMapping("/returnForSupplement")
    @Operation(summary = "打回补充材料")
    public ApiResponse<Void> returnForSupplement(@Valid @RequestBody WorkflowActionDTO command) {
        workflowApplicationService.returnForSupplement(command);
        return ApiResponse.success(null);
    }

    @PostMapping("/transfer")
    @Operation(summary = "转办任务")
    public ApiResponse<Void> transfer(@Valid @RequestBody WorkflowActionDTO command) {
        workflowApplicationService.transfer(command);
        return ApiResponse.success(null);
    }

    @PostMapping("/addSign")
    @Operation(summary = "加签任务")
    public ApiResponse<Void> addSign(@Valid @RequestBody WorkflowActionDTO command) {
        workflowApplicationService.addSign(command);
        return ApiResponse.success(null);
    }
}
