package org.tds.enterprise.domain.asset.contract.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 目录同步参数。
 */
@Schema(description = "目录同步参数")
public record CatalogSyncDTO(
        @Schema(description = "同步类型", example = "INCREMENT")
        String syncType) {
}
