package org.tds.enterprise.domain.subscription.contract.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * 回调重试参数。
 */
@Schema(description = "回调重试参数")
public record CallbackRetryDTO(
        @NotBlank(message = "回调日志编号不能为空")
        String callbackLogId) {
}
