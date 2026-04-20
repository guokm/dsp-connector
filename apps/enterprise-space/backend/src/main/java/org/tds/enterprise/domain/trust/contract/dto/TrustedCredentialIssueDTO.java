package org.tds.enterprise.domain.trust.contract.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * 可信身份凭证签发请求。
 */
@Schema(description = "可信身份凭证签发请求")
public record TrustedCredentialIssueDTO(
        @Schema(description = "指定凭证编号；为空时系统自动生成")
        String credentialId,
        @NotBlank(message = "伙伴机构编号不能为空")
        @Schema(description = "伙伴机构编号", requiredMode = Schema.RequiredMode.REQUIRED)
        String partnerOrgId,
        @Schema(description = "凭证类型", example = "PartnerOrganizationCredential")
        String credentialType,
        @Schema(description = "VC 格式", example = "JWT_VC")
        String vcFormat,
        @Schema(description = "签发方 DID；为空时使用当前连接器 DID")
        String issuerDid,
        @Schema(description = "过期时间，建议使用 ISO-8601 字符串")
        String expirationDate,
        @Schema(description = "业务附加声明摘要")
        String claimSummary) {
}
