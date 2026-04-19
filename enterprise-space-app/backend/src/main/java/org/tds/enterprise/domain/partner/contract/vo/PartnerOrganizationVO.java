package org.tds.enterprise.domain.partner.contract.vo;

/**
 * 伙伴机构视图对象。
 */
public record PartnerOrganizationVO(
        String partnerOrgId,
        String name,
        String status,
        String color,
        String certificationStatus,
        String lastSyncTime) {
}
