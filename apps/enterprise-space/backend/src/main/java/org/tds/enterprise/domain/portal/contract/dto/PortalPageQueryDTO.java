package org.tds.enterprise.domain.portal.contract.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 门户分页查询参数。
 */
@Schema(description = "门户分页查询参数")
public record PortalPageQueryDTO(
        @Schema(description = "页码", example = "1")
        Integer pageNo,
        @Schema(description = "分页大小", example = "10")
        Integer pageSize) {
}
