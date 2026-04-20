package org.tds.enterprise.domain.applicationform.contract.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * 申请附件保存参数。
 */
@Schema(description = "申请附件保存参数")
public record ApplicationAttachmentSaveDTO(
        String attachmentId,
        @NotBlank(message = "申请单号不能为空")
        String applicationOrderNo,
        @NotBlank(message = "附件名称不能为空")
        String fileName,
        @NotBlank(message = "附件地址不能为空")
        String fileUrl) {
}
