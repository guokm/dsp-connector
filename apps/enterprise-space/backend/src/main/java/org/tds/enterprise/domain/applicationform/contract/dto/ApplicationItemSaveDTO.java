package org.tds.enterprise.domain.applicationform.contract.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import java.time.LocalDate;

/**
 * 申请项保存参数。
 */
@Schema(description = "申请项保存参数")
public record ApplicationItemSaveDTO(
        String itemId,
        @NotBlank(message = "申请单号不能为空")
        String applicationOrderNo,
        @NotBlank(message = "资产名称不能为空")
        String assetName,
        @NotBlank(message = "使用用途不能为空")
        String purpose,
        @NotBlank(message = "使用时效不能为空")
        String useDuration,
        @NotBlank(message = "目标系统不能为空")
        String targetSystem,
        @Schema(description = "审批单号", example = "TICKET-20260419-001")
        String approvalTicket,
        @Schema(description = "申请范围", example = "经营标签核心字段")
        String dataScope,
        @Schema(description = "使用开始日期", example = "2026-04-01")
        LocalDate useStartDate,
        @Schema(description = "使用结束日期", example = "2026-04-30")
        LocalDate useEndDate) {
}
