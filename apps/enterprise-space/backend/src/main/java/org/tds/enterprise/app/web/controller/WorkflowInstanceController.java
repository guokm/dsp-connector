package org.tds.enterprise.app.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.tds.enterprise.domain.workflow.application.WorkflowApplicationService;
import org.tds.enterprise.foundation.api.ApiResponse;
import org.tds.enterprise.foundation.contract.dto.PageQueryDTO;

/**
 * 审批实例接口。
 */
@RestController
@RequestMapping("/api/enterprise-space/workflow-instance")
@Tag(name = "审批实例", description = "审批实例与动作轨迹接口")
public class WorkflowInstanceController {
    private final WorkflowApplicationService workflowApplicationService;

    public WorkflowInstanceController(WorkflowApplicationService workflowApplicationService) {
        this.workflowApplicationService = workflowApplicationService;
    }

    @PostMapping("/list")
    @Operation(summary = "分页查询审批实例")
    public ApiResponse<?> list(@RequestBody(required = false) PageQueryDTO queryDTO) {
        return ApiResponse.success(workflowApplicationService.listInstances(queryDTO));
    }

    @PostMapping("/initiated/list")
    @Operation(summary = "分页查询我发起的审批实例")
    public ApiResponse<?> initiated(@RequestBody(required = false) PageQueryDTO queryDTO) {
        return ApiResponse.success(workflowApplicationService.listInitiatedInstances(queryDTO));
    }

    @PostMapping("/completed/list")
    @Operation(summary = "分页查询我处理过的审批实例")
    public ApiResponse<?> completed(@RequestBody(required = false) PageQueryDTO queryDTO) {
        return ApiResponse.success(workflowApplicationService.listCompletedInstances(queryDTO));
    }

    @GetMapping("/getById")
    @Operation(summary = "查询审批实例动作轨迹")
    public ApiResponse<?> getById(@RequestParam String instanceId) {
        return ApiResponse.success(workflowApplicationService.getInstanceDetail(instanceId));
    }
}
