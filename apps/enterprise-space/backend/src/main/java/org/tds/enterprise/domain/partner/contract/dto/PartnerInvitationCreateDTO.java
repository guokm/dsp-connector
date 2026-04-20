package org.tds.enterprise.domain.partner.contract.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * 发起伙伴邀请参数。
 */
@Schema(description = "发起伙伴邀请参数")
public record PartnerInvitationCreateDTO(
        @NotBlank(message = "伙伴机构编号不能为空")
        String partnerOrgId,
        @NotBlank(message = "邀请邮箱不能为空")
        String invitedEmail) {
}
