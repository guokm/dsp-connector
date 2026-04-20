package org.tds.enterprise.domain.tenant.contract.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * 租户保存参数。
 */
@Schema(description = "租户保存参数")
public record TenantSaveDTO(
        @Schema(description = "租户编号")
        String tenantId,
        @Schema(description = "租户编码")
        @NotBlank(message = "租户编码不能为空")
        String tenantCode,
        @Schema(description = "租户名称")
        @NotBlank(message = "租户名称不能为空")
        String tenantName,
        @Schema(description = "联系人")
        String contactName,
        @Schema(description = "联系电话")
        String contactPhone,
        @Schema(description = "说明")
        String description) {
}
