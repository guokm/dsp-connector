package org.tds.enterprise.domain.subscription.contract.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * 订阅任务保存参数。
 */
@Schema(description = "订阅任务保存参数")
public record SubscriptionTaskSaveDTO(
        String subscriptionTaskId,
        @NotBlank(message = "申请单号不能为空")
        String applicationOrderNo,
        @NotBlank(message = "资产名称不能为空")
        String assetName,
        @NotBlank(message = "端点编号不能为空")
        String endpointId,
        @NotBlank(message = "调度表达式不能为空")
        String scheduleExpression) {
}
