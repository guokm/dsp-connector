package org.tds.enterprise.app.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.tds.enterprise.foundation.api.ApiResponse;
import org.tds.enterprise.foundation.contract.dto.PageQueryDTO;
import org.tds.enterprise.foundation.integration.retry.application.IntegrationRetryManagementService;

/**
 * 集成补偿任务接口。
 */
@Tag(name = "集成补偿")
@RestController
@RequestMapping("/api/enterprise-space/integration-retry")
public class IntegrationRetryController {
    private final IntegrationRetryManagementService integrationRetryManagementService;

    public IntegrationRetryController(IntegrationRetryManagementService integrationRetryManagementService) {
        this.integrationRetryManagementService = integrationRetryManagementService;
    }

    @Operation(summary = "查询补偿任务")
    @PostMapping("/list")
    public ApiResponse<?> list(@RequestBody(required = false) PageQueryDTO queryDTO) {
        return ApiResponse.success(integrationRetryManagementService.list(queryDTO));
    }

    @Operation(summary = "立即重试补偿任务")
    @PostMapping("/retryNow")
    public ApiResponse<?> retryNow(@RequestParam String retryTaskId) {
        return ApiResponse.success(integrationRetryManagementService.retryNow(retryTaskId));
    }
}
