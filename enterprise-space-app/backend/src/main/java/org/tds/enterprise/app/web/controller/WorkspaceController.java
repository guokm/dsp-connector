package org.tds.enterprise.app.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.tds.enterprise.domain.workspace.application.WorkspaceApplicationService;
import org.tds.enterprise.foundation.api.ApiResponse;

/**
 * 首页工作台接口。
 */
@RestController
@RequestMapping("/api/enterprise-space/workspace")
@Tag(name = "工作台", description = "首页工作台聚合接口")
public class WorkspaceController {
    private final WorkspaceApplicationService workspaceApplicationService;

    public WorkspaceController(WorkspaceApplicationService workspaceApplicationService) {
        this.workspaceApplicationService = workspaceApplicationService;
    }

    @GetMapping("/dashboard")
    @Operation(summary = "查询首页工作台数据")
    public ApiResponse<?> dashboard() {
        return ApiResponse.success(workspaceApplicationService.getDashboard());
    }
}
