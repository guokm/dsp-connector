package org.tds.enterprise.foundation.contract.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 通用分页查询参数。
 */
@Schema(description = "通用分页查询参数")
public record PageQueryDTO(
        @Schema(description = "页码", example = "1")
        Integer pageNo,
        @Schema(description = "分页大小", example = "10")
        Integer pageSize,
        @Schema(description = "关键词")
        String keyword,
        @Schema(description = "状态")
        String status) {
}
