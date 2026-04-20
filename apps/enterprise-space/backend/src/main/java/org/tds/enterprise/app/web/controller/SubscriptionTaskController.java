package org.tds.enterprise.app.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.tds.enterprise.domain.subscription.application.SubscriptionManagementService;
import org.tds.enterprise.domain.subscription.contract.dto.SubscriptionTaskSaveDTO;
import org.tds.enterprise.domain.subscription.contract.vo.SubscriptionCallbackLogVO;
import org.tds.enterprise.foundation.api.ApiResponse;
import org.tds.enterprise.foundation.contract.dto.PageQueryDTO;

/**
 * 订阅任务接口。
 */
@RestController
@RequestMapping("/api/enterprise-space/subscription-task")
@Tag(name = "订阅任务", description = "订阅任务管理接口")
public class SubscriptionTaskController {
    private final SubscriptionManagementService subscriptionManagementService;

    public SubscriptionTaskController(SubscriptionManagementService subscriptionManagementService) {
        this.subscriptionManagementService = subscriptionManagementService;
    }

    @PostMapping("/list")
    @Operation(summary = "分页查询订阅任务")
    public ApiResponse<?> list(@RequestBody(required = false) PageQueryDTO queryDTO) {
        return ApiResponse.success(subscriptionManagementService.listTasks(queryDTO));
    }

    @PostMapping("/save")
    @Operation(summary = "新增订阅任务")
    public ApiResponse<?> save(@Valid @RequestBody SubscriptionTaskSaveDTO command) {
        return ApiResponse.success(subscriptionManagementService.saveTask(command));
    }

    @PostMapping("/executeNow")
    @Operation(summary = "立即执行订阅")
    public ApiResponse<SubscriptionCallbackLogVO> executeNow(@RequestParam String subscriptionTaskId) {
        return ApiResponse.success(subscriptionManagementService.executeNow(subscriptionTaskId));
    }

    @PostMapping("/pause")
    @Operation(summary = "暂停订阅")
    public ApiResponse<?> pause(@RequestParam String subscriptionTaskId) {
        return ApiResponse.success(subscriptionManagementService.pause(subscriptionTaskId));
    }

    @PostMapping("/resume")
    @Operation(summary = "恢复订阅")
    public ApiResponse<?> resume(@RequestParam String subscriptionTaskId) {
        return ApiResponse.success(subscriptionManagementService.resume(subscriptionTaskId));
    }
}
