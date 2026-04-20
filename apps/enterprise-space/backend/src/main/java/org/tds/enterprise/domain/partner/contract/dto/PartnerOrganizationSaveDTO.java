package org.tds.enterprise.domain.partner.contract.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * 伙伴机构保存参数。
 */
@Schema(description = "伙伴机构保存参数")
public record PartnerOrganizationSaveDTO(
        String partnerOrgId,
        @NotBlank(message = "伙伴机构名称不能为空")
        String name,
        String status) {
}
