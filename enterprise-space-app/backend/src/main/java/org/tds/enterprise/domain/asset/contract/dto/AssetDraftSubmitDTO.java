package org.tds.enterprise.domain.asset.contract.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * 提交资产发布参数。
 */
@Schema(description = "提交资产发布参数")
public record AssetDraftSubmitDTO(
        @NotBlank(message = "草稿编号不能为空")
        String draftId) {
}
