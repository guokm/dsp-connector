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
        @Schema(description = "提供部门")
        String ownerDepartment,
        @Schema(description = "敏感级别")
        String sensitivityLevel,
        @Schema(description = "可申请状态")
        String applyStatus,
        @Schema(description = "治理状态")
        String governanceStatus,
        @Schema(description = "视图范围：APPLY=我可申请，PUBLISH=我可发布，APPROVE=我可审批")
        String viewScope,
        @Schema(description = "资产状态")
        String status) {
}
