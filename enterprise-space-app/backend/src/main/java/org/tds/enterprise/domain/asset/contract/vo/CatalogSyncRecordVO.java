package org.tds.enterprise.domain.asset.contract.vo;

/**
 * 目录同步记录视图对象。
 */
public record CatalogSyncRecordVO(
        String syncId,
        String syncType,
        String syncStatus,
        String message,
        String startedAt,
        String finishedAt) {
}
