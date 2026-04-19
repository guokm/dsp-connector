package org.tds.enterprise.domain.catalog.contract.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 目录查询对象。
 */
@Schema(description = "目录分页查询参数")
public record CatalogQueryDTO(
        @Schema(description = "页码", example = "1")
        Integer pageNo,
        @Schema(description = "分页大小", example = "10")
        Integer pageSize,
        @Schema(description = "关键词")
        String keyword,
        @Schema(description = "主题域")
        String themeDomain,
        @Schema(description = "资产状态")
        String status) {
}
