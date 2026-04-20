package org.tds.enterprise.domain.catalog.contract.vo;

/**
 * 目录字段视图。
 */
public record CatalogFieldVO(
        String fieldId,
        String fieldName,
        String fieldType,
        String classificationLevel,
        boolean nullableFlag,
        String description) {
}
