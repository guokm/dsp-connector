package org.tds.enterprise.domain.tenant.contract.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * 租户应用绑定保存参数。
 */
@Schema(description = "租户应用绑定保存参数")
public record TenantApplicationSaveDTO(
        String bindingId,
        @NotBlank(message = "租户编号不能为空")
        String tenantId,
        @NotBlank(message = "应用编码不能为空")
        String appCode,
        @NotBlank(message = "应用名称不能为空")
        String appName,
        Boolean enabledFlag) {
}
