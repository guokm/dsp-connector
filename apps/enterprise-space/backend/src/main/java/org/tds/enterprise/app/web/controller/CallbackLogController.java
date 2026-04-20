package org.tds.enterprise.app.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.tds.enterprise.domain.subscription.application.SubscriptionManagementService;
import org.tds.enterprise.domain.subscription.contract.dto.CallbackRetryDTO;
import org.tds.enterprise.domain.subscription.contract.vo.SubscriptionCallbackLogVO;
import org.tds.enterprise.foundation.api.ApiResponse;
import org.tds.enterprise.foundation.api.PageResult;
import org.tds.enterprise.foundation.contract.dto.PageQueryDTO;

/**
 * 回调日志接口。
 */
@RestController
@RequestMapping("/api/enterprise-space/callback-log")
@Tag(name = "回调日志", description = "订阅回调日志与重试接口")
public class CallbackLogController {
    private final SubscriptionManagementService subscriptionManagementService;

    public CallbackLogController(SubscriptionManagementService subscriptionManagementService) {
        this.subscriptionManagementService = subscriptionManagementService;
    }

    @PostMapping("/list")
    @Operation(summary = "分页查询回调日志")
    public ApiResponse<PageResult<SubscriptionCallbackLogVO>> list(@RequestBody(required = false) PageQueryDTO queryDTO) {
        return ApiResponse.success(subscriptionManagementService.listCallbackLogs(queryDTO));
    }

    @PostMapping("/retry")
    @Operation(summary = "重试回调")
    public ApiResponse<SubscriptionCallbackLogVO> retry(@Valid @RequestBody CallbackRetryDTO command) {
        return ApiResponse.success(subscriptionManagementService.retryCallback(command));
    }
}
