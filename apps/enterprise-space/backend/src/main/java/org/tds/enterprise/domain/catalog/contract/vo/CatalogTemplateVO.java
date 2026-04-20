package org.tds.enterprise.domain.catalog.contract.vo;

/**
 * 策略或合同模板视图。
 */
public record CatalogTemplateVO(
        String templateId,
        String templateType,
        String templateCode,
        String templateName,
        String description,
        String templateContent,
        String status,
        String createdBy,
        String updatedAt) {
}
