package org.tds.enterprise.domain.asset.contract.vo;

/**
 * 资产草稿字段视图。
 */
public record AssetDraftFieldVO(
        String fieldId,
        String draftId,
        String fieldName,
        String fieldType,
        String classificationLevel,
        boolean nullableFlag,
        String description,
        Integer sortOrder) {
}
