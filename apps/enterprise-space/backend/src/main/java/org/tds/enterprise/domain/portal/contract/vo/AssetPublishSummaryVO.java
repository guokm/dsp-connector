package org.tds.enterprise.domain.portal.contract.vo;

/**
 * 资产发布单摘要。
 */
public record AssetPublishSummaryVO(
        String publishOrderNo,
        String draftId,
        String assetId,
        String assetName,
        String submitter,
        String status,
        String publishStatus,
        String policyTemplateCode,
        String contractTemplateCode,
        String policyId,
        String contractDefinitionIds,
        String updatedAt) {
}
