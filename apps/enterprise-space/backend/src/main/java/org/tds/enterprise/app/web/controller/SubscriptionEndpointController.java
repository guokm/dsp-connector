package org.tds.enterprise.app.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.tds.enterprise.domain.subscription.application.SubscriptionManagementService;
import org.tds.enterprise.domain.subscription.contract.dto.SubscriptionEndpointSaveDTO;
import org.tds.enterprise.foundation.api.ApiResponse;
import org.tds.enterprise.foundation.contract.dto.PageQueryDTO;

/**
 * 订阅回调端点接口。
 */
@RestController
@RequestMapping("/api/enterprise-space/subscription-endpoint")
@Tag(name = "订阅回调端点", description = "订阅回调端点管理接口")
public class SubscriptionEndpointController {
    private final SubscriptionManagementService subscriptionManagementService;

    public SubscriptionEndpointController(SubscriptionManagementService subscriptionManagementService) {
        this.subscriptionManagementService = subscriptionManagementService;
    }

    @PostMapping("/list")
    @Operation(summary = "分页查询回调端点")
    public ApiResponse<?> list(@RequestBody(required = false) PageQueryDTO queryDTO) {
        return ApiResponse.success(subscriptionManagementService.listEndpoints(queryDTO));
    }

    @PostMapping("/save")
    @Operation(summary = "新增回调端点")
    public ApiResponse<?> save(@Valid @RequestBody SubscriptionEndpointSaveDTO command) {
        return ApiResponse.success(subscriptionManagementService.saveEndpoint(command));
    }

    @PutMapping("/update")
    @Operation(summary = "更新回调端点")
    public ApiResponse<?> update(@Valid @RequestBody SubscriptionEndpointSaveDTO command) {
        return ApiResponse.success(subscriptionManagementService.updateEndpoint(command));
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除回调端点")
    public ApiResponse<Void> delete(@RequestParam String endpointId) {
        subscriptionManagementService.deleteEndpoint(endpointId);
        return ApiResponse.success(null);
    }
}
