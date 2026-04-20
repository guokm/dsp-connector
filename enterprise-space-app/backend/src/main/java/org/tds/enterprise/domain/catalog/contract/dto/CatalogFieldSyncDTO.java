package org.tds.enterprise.domain.catalog.contract.dto;

/**
 * 目录字段同步命令。
 */
public record CatalogFieldSyncDTO(
        String fieldName,
        String fieldType,
        String classificationLevel,
        Boolean nullableFlag,
        String description,
        Integer sortOrder) {
}
