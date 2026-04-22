package org.tds.enterprise.domain.trust.contract.vo;

import java.util.List;

/**
 * 当前主体可信身份聚合视图。
 */
public record TrustProfileVO(
        String subjectType,
        String tenantId,
        String orgId,
        String orgName,
        String userId,
        String displayName,
        String partnerOrgId,
        String participantId,
        String did,
        String identityStatus,
        String certificationStatus,
        String credentialId,
        String issuerDid,
        String walletUserId,
        String walletStatus,
        Integer settlementRatioBps,
        String lastSyncTime,
        String ledgerSource,
        String statusMessage,
        List<TrustedCredentialVO> credentials,
        List<StsAccessGrantVO> stsGrants) {
}
