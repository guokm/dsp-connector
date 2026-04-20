package org.tds.enterprise.domain.subscription.contract.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * 订阅回调端点保存参数。
 */
@Schema(description = "订阅回调端点保存参数")
public record SubscriptionEndpointSaveDTO(
        String endpointId,
        @Schema(description = "端点名称", example = "经营分析回调")
        @NotBlank(message = "端点名称不能为空")
        String endpointName,
        @Schema(description = "回调地址", example = "https://callback.example.com/analysis")
        @NotBlank(message = "回调地址不能为空")
        String callbackUrl,
        @Schema(description = "回调密钥", example = "secret-001")
        String secretKey,
        @Schema(description = "状态", example = "ENABLED")
        String status) {
}
