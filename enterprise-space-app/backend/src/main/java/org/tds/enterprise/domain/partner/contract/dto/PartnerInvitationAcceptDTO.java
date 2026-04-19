package org.tds.enterprise.domain.partner.contract.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * 接受伙伴邀请参数。
 */
@Schema(description = "接受伙伴邀请参数")
public record PartnerInvitationAcceptDTO(
        @NotBlank(message = "邀请编号不能为空")
        String invitationCode,
        @NotBlank(message = "登录账号不能为空")
        String username,
        @NotBlank(message = "展示名称不能为空")
        String displayName,
        @NotBlank(message = "登录密码不能为空")
        String password) {
}
