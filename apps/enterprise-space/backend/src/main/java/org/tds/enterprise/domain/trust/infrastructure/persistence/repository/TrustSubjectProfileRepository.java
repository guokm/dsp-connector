package org.tds.enterprise.domain.trust.infrastructure.persistence.repository;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import java.time.LocalDateTime;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;
import org.tds.enterprise.domain.trust.contract.vo.TrustProfileVO;
import org.tds.enterprise.domain.trust.infrastructure.persistence.entity.TrustSubjectProfileEntity;
import org.tds.enterprise.domain.trust.infrastructure.persistence.mapper.TrustSubjectProfileMapper;

/**
 * 可信主体聚合快照仓储。
 */
@Repository
public class TrustSubjectProfileRepository {
    private final TrustSubjectProfileMapper mapper;

    public TrustSubjectProfileRepository(TrustSubjectProfileMapper mapper) {
        this.mapper = mapper;
    }

    public void upsertFromProfile(TrustProfileVO profile) {
        if (profile == null) {
            return;
        }
        var subjectId = resolveSubjectId(profile);
        if (!StringUtils.hasText(subjectId)) {
            return;
        }
        var entity = mapper.selectOne(Wrappers.<TrustSubjectProfileEntity>lambdaQuery()
                .eq(TrustSubjectProfileEntity::getSubjectId, subjectId)
                .last("limit 1"));
        var now = LocalDateTime.now();
        if (entity == null) {
            entity = new TrustSubjectProfileEntity();
            entity.setSubjectId(subjectId);
            entity.setCreatedAt(now);
        }
        entity.setSubjectType(profile.subjectType());
        entity.setTenantId(profile.tenantId());
        entity.setOrgId(profile.orgId());
        entity.setUserId(profile.userId());
        entity.setPartnerOrgId(profile.partnerOrgId());
        entity.setDisplayName(StringUtils.hasText(profile.orgName()) ? profile.orgName() : profile.displayName());
        entity.setParticipantId(profile.participantId());
        entity.setDid(profile.did());
        entity.setIdentityStatus(StringUtils.hasText(profile.identityStatus()) ? profile.identityStatus() : "UNKNOWN");
        entity.setDefaultCredentialId(profile.credentialId());
        entity.setWalletUserId(profile.walletUserId());
        entity.setWalletStatus(profile.walletStatus());
        entity.setSettlementRatioBps(profile.settlementRatioBps());
        entity.setLastIdentitySyncedAt(now);
        entity.setUpdatedAt(now);
        if (entity.getId() == null) {
            mapper.insert(entity);
        } else {
            mapper.updateById(entity);
        }
    }

    public void touchWalletSync(String subjectId) {
        if (!StringUtils.hasText(subjectId)) {
            return;
        }
        mapper.update(null, Wrappers.<TrustSubjectProfileEntity>lambdaUpdate()
                .set(TrustSubjectProfileEntity::getLastWalletSyncedAt, LocalDateTime.now())
                .set(TrustSubjectProfileEntity::getUpdatedAt, LocalDateTime.now())
                .eq(TrustSubjectProfileEntity::getSubjectId, subjectId));
    }

    private String resolveSubjectId(TrustProfileVO profile) {
        if ("PARTNER_ORG".equalsIgnoreCase(profile.subjectType()) && StringUtils.hasText(profile.partnerOrgId())) {
            return profile.partnerOrgId();
        }
        return StringUtils.hasText(profile.userId()) ? profile.userId() : profile.orgId();
    }
}
