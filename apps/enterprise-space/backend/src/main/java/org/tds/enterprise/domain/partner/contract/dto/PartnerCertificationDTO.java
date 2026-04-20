package org.tds.enterprise.domain.partner.contract.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * 伙伴认证参数。
 */
@Schema(description = "伙伴认证参数")
public record PartnerCertificationDTO(
        @NotBlank(message = "伙伴机构编号不能为空")
        String partnerOrgId,
        @NotBlank(message = "统一社会信用代码不能为空")
        String creditCode,
        @NotBlank(message = "法定代表人不能为空")
        String legalPerson,
        String auditRemark) {
}
