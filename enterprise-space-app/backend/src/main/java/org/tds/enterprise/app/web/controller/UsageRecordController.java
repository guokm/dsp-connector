package org.tds.enterprise.app.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.tds.enterprise.domain.subscription.application.SubscriptionManagementService;
import org.tds.enterprise.foundation.api.ApiResponse;

/**
 * 使用记录接口。
 */
@RestController
@RequestMapping("/api/enterprise-space/usage-record")
@Tag(name = "使用记录", description = "申请交换与订阅交付使用记录接口")
public class UsageRecordController {
    private final SubscriptionManagementService subscriptionManagementService;

    public UsageRecordController(SubscriptionManagementService subscriptionManagementService) {
        this.subscriptionManagementService = subscriptionManagementService;
    }

    @GetMapping("/list")
    @Operation(summary = "查询使用记录")
    public ApiResponse<?> list() {
        return ApiResponse.success(subscriptionManagementService.listUsageRecords());
    }
}
