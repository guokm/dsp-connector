package org.tds.enterprise.domain.partner.contract.vo;

import java.util.List;

/**
 * 伙伴用户视图对象。
 */
public record PartnerUserVO(
        String partnerUserId,
        String partnerOrgId,
        String tenantId,
        String username,
        String displayName,
        List<String> roleCodes,
        String status) {
}
