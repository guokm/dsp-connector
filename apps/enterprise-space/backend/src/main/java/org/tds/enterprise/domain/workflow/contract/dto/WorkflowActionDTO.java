package org.tds.enterprise.domain.workflow.contract.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * 审批动作参数。
 */
@Schema(description = "审批动作参数")
public record WorkflowActionDTO(
        @NotBlank(message = "任务编号不能为空")
        String taskId,
        @Schema(description = "处理意见")
        String comment,
        @Schema(description = "目标处理人")
        String targetAssignee) {
}
