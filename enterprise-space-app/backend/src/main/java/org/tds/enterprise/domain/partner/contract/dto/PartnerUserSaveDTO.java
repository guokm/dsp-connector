package org.tds.enterprise.domain.partner.contract.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import java.util.List;

/**
 * 伙伴用户保存参数。
 */
@Schema(description = "伙伴用户保存参数")
public record PartnerUserSaveDTO(
        String partnerUserId,
        @NotBlank(message = "伙伴机构编号不能为空")
        String partnerOrgId,
        @NotBlank(message = "租户编号不能为空")
        String tenantId,
        @NotBlank(message = "登录账号不能为空")
        String username,
        @NotBlank(message = "登录密码不能为空")
        String password,
        @NotBlank(message = "展示名称不能为空")
        String displayName,
        List<String> roleCodes) {
}
