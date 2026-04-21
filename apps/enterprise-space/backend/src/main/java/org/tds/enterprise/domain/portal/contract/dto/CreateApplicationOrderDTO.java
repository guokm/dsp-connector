package org.tds.enterprise.domain.portal.contract.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * 新建数据申请单参数。
 */
@Schema(description = "新建数据申请单参数")
public record CreateApplicationOrderDTO(
        @Schema(description = "目录资产编号", example = "asset-risk-001")
        @NotBlank(message = "资产编号不能为空")
        String assetId,
        @Schema(description = "资产名称", example = "客户经营评分标签")
        String assetName,
        @Schema(description = "审批通过后的执行类型：EXCHANGE=立即交换，SUBSCRIPTION=创建订阅任务", example = "EXCHANGE")
        String executionType,
        @Schema(description = "订阅回调端点编号，执行类型为 SUBSCRIPTION 时使用", example = "endpoint-001")
        String subscriptionEndpointId,
        @Schema(description = "订阅调度表达式，支持五段 cron 或 PT/30m/6h/1d 等简写", example = "30m")
        String subscriptionScheduleExpression) {
}
