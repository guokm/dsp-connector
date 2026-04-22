package org.tds.enterprise.domain.trust.infrastructure.persistence.repository;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;
import org.tds.enterprise.domain.partner.infrastructure.persistence.entity.PartnerOrgCertificationEntity;
import org.tds.enterprise.domain.partner.infrastructure.persistence.mapper.PartnerOrgCertificationMapper;
import org.tds.enterprise.domain.trust.contract.dto.TrustedIssuerSaveDTO;
import org.tds.enterprise.domain.trust.contract.vo.StsAccessGrantVO;
import org.tds.enterprise.domain.trust.contract.vo.TrustedCredentialVO;
import org.tds.enterprise.domain.trust.contract.vo.TrustedIssuerVO;
import org.tds.enterprise.domain.trust.infrastructure.persistence.entity.StsAccessGrantEntity;
import org.tds.enterprise.domain.trust.infrastructure.persistence.entity.TrustedIdentityCredentialEntity;
import org.tds.enterprise.domain.trust.infrastructure.persistence.entity.TrustedIssuerEntity;
import org.tds.enterprise.domain.trust.infrastructure.persistence.mapper.StsAccessGrantMapper;
import org.tds.enterprise.domain.trust.infrastructure.persistence.mapper.TrustedIdentityCredentialMapper;
import org.tds.enterprise.domain.trust.infrastructure.persistence.mapper.TrustedIssuerMapper;
import org.tds.enterprise.foundation.api.PageResult;
import org.tds.enterprise.foundation.contract.dto.PageQueryDTO;

/**
 * 可信身份仓储，统一收口签发方、VC 凭证和 STS 授权台账。
 */
@Repository
public class TrustRepository {
    private static final DateTimeFormatter DISPLAY_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final TrustedIssuerMapper trustedIssuerMapper;
    private final TrustedIdentityCredentialMapper trustedIdentityCredentialMapper;
    private final StsAccessGrantMapper stsAccessGrantMapper;
    private final PartnerOrgCertificationMapper partnerOrgCertificationMapper;

    public TrustRepository(
            TrustedIssuerMapper trustedIssuerMapper,
            TrustedIdentityCredentialMapper trustedIdentityCredentialMapper,
            StsAccessGrantMapper stsAccessGrantMapper,
            PartnerOrgCertificationMapper partnerOrgCertificationMapper) {
        this.trustedIssuerMapper = trustedIssuerMapper;
        this.trustedIdentityCredentialMapper = trustedIdentityCredentialMapper;
        this.stsAccessGrantMapper = stsAccessGrantMapper;
        this.partnerOrgCertificationMapper = partnerOrgCertificationMapper;
    }

    public PageResult<TrustedIssuerVO> pageIssuers(PageQueryDTO queryDTO) {
        var wrapper = Wrappers.<TrustedIssuerEntity>lambdaQuery()
                .eq(hasStatus(queryDTO), TrustedIssuerEntity::getTrustStatus, queryDTO.status())
                .orderByDesc(TrustedIssuerEntity::getUpdatedAt);
        if (hasKeyword(queryDTO)) {
            wrapper.and(item -> item
                    .like(TrustedIssuerEntity::getIssuerDid, queryDTO.keyword())
                    .or()
                    .like(TrustedIssuerEntity::getIssuerName, queryDTO.keyword()));
        }
        var result = trustedIssuerMapper.selectPage(buildPage(queryDTO), wrapper);
        return PageResult.of(result.getRecords().stream().map(this::toIssuerVO).toList(), result.getTotal(), result.getCurrent(), result.getSize());
    }

    public TrustedIssuerVO saveIssuer(TrustedIssuerSaveDTO command) {
        var entity = StringUtils.hasText(command.issuerId())
                ? trustedIssuerMapper.selectOne(Wrappers.<TrustedIssuerEntity>lambdaQuery()
                .eq(TrustedIssuerEntity::getIssuerId, command.issuerId())
                .last("limit 1"))
                : findIssuerEntityByDid(command.issuerDid()).orElse(null);
        if (entity == null) {
            entity = new TrustedIssuerEntity();
            entity.setIssuerId(StringUtils.hasText(command.issuerId()) ? command.issuerId() : "issuer-" + UUID.randomUUID().toString().substring(0, 8));
            entity.setCreatedAt(LocalDateTime.now());
        }
        entity.setIssuerDid(command.issuerDid());
        entity.setIssuerName(command.issuerName());
        entity.setTrustStatus(StringUtils.hasText(command.trustStatus()) ? command.trustStatus() : "TRUSTED");
        entity.setSupportedCredentialTypes(command.supportedCredentialTypes());
        entity.setLastCheckStatus("MANUAL");
        entity.setLastCheckMessage("人工维护可信签发方");
        entity.setLastCheckedAt(LocalDateTime.now());
        entity.setUpdatedAt(LocalDateTime.now());
        upsertIssuer(entity);
        return toIssuerVO(entity);
    }

    public TrustedIssuerVO upsertIssuer(TrustedIssuerEntity entity) {
        var existing = findIssuerEntityByDid(entity.getIssuerDid()).orElse(null);
        if (existing == null) {
            if (!StringUtils.hasText(entity.getIssuerId())) {
                entity.setIssuerId("issuer-" + UUID.randomUUID().toString().substring(0, 8));
            }
            if (entity.getCreatedAt() == null) {
                entity.setCreatedAt(LocalDateTime.now());
            }
            if (entity.getUpdatedAt() == null) {
                entity.setUpdatedAt(LocalDateTime.now());
            }
            trustedIssuerMapper.insert(entity);
            return toIssuerVO(entity);
        }
        existing.setIssuerName(StringUtils.hasText(entity.getIssuerName()) ? entity.getIssuerName() : existing.getIssuerName());
        existing.setTrustStatus(StringUtils.hasText(entity.getTrustStatus()) ? entity.getTrustStatus() : existing.getTrustStatus());
        existing.setSupportedCredentialTypes(StringUtils.hasText(entity.getSupportedCredentialTypes()) ? entity.getSupportedCredentialTypes() : existing.getSupportedCredentialTypes());
        existing.setLastCheckStatus(entity.getLastCheckStatus());
        existing.setLastCheckMessage(entity.getLastCheckMessage());
        existing.setLastCheckedAt(entity.getLastCheckedAt());
        existing.setUpdatedAt(LocalDateTime.now());
        trustedIssuerMapper.updateById(existing);
        return toIssuerVO(existing);
    }

    public Optional<TrustedIssuerEntity> findIssuerEntityByDid(String issuerDid) {
        if (!StringUtils.hasText(issuerDid)) {
            return Optional.empty();
        }
        return Optional.ofNullable(trustedIssuerMapper.selectOne(Wrappers.<TrustedIssuerEntity>lambdaQuery()
                .eq(TrustedIssuerEntity::getIssuerDid, issuerDid)
                .last("limit 1")));
    }

    public PageResult<TrustedCredentialVO> pageCredentials(PageQueryDTO queryDTO) {
        var wrapper = Wrappers.<TrustedIdentityCredentialEntity>lambdaQuery()
                .eq(hasStatus(queryDTO), TrustedIdentityCredentialEntity::getCredentialStatus, queryDTO.status())
                .orderByDesc(TrustedIdentityCredentialEntity::getUpdatedAt);
        if (hasKeyword(queryDTO)) {
            wrapper.and(item -> item
                    .like(TrustedIdentityCredentialEntity::getCredentialId, queryDTO.keyword())
                    .or()
                    .like(TrustedIdentityCredentialEntity::getPartnerOrgId, queryDTO.keyword())
                    .or()
                    .like(TrustedIdentityCredentialEntity::getDid, queryDTO.keyword()));
        }
        var result = trustedIdentityCredentialMapper.selectPage(buildPage(queryDTO), wrapper);
        return PageResult.of(result.getRecords().stream().map(this::toCredentialVO).toList(), result.getTotal(), result.getCurrent(), result.getSize());
    }

    public TrustedCredentialVO upsertCredential(TrustedIdentityCredentialEntity entity) {
        var existing = findCredentialEntity(entity.getCredentialId()).orElse(null);
        if (existing == null) {
            if (entity.getCreatedAt() == null) {
                entity.setCreatedAt(LocalDateTime.now());
            }
            if (entity.getUpdatedAt() == null) {
                entity.setUpdatedAt(LocalDateTime.now());
            }
            trustedIdentityCredentialMapper.insert(entity);
            return toCredentialVO(entity);
        }
        existing.setIdentityId(entity.getIdentityId());
        existing.setPartnerOrgId(entity.getPartnerOrgId());
        existing.setParticipantId(entity.getParticipantId());
        existing.setDid(entity.getDid());
        existing.setIssuerDid(entity.getIssuerDid());
        existing.setIssuerName(entity.getIssuerName());
        existing.setCredentialType(entity.getCredentialType());
        existing.setVcFormat(entity.getVcFormat());
        existing.setCredentialStatus(entity.getCredentialStatus());
        existing.setCredentialHash(entity.getCredentialHash());
        existing.setIssuedAt(entity.getIssuedAt());
        existing.setExpirationDate(entity.getExpirationDate());
        existing.setRevokedAt(entity.getRevokedAt());
        existing.setRevocationReason(entity.getRevocationReason());
        existing.setVerifyStatus(entity.getVerifyStatus());
        existing.setLastVerifiedAt(entity.getLastVerifiedAt());
        existing.setRawSummary(entity.getRawSummary());
        existing.setUpdatedAt(LocalDateTime.now());
        trustedIdentityCredentialMapper.updateById(existing);
        return toCredentialVO(existing);
    }

    public Optional<TrustedIdentityCredentialEntity> findCredentialEntity(String credentialId) {
        if (!StringUtils.hasText(credentialId)) {
            return Optional.empty();
        }
        return Optional.ofNullable(trustedIdentityCredentialMapper.selectOne(Wrappers.<TrustedIdentityCredentialEntity>lambdaQuery()
                .eq(TrustedIdentityCredentialEntity::getCredentialId, credentialId)
                .last("limit 1")));
    }

    public Optional<TrustedCredentialVO> findCredential(String credentialId) {
        return findCredentialEntity(credentialId).map(this::toCredentialVO);
    }

    public List<TrustedIdentityCredentialEntity> listAllCredentialEntities() {
        return trustedIdentityCredentialMapper.selectList(Wrappers.<TrustedIdentityCredentialEntity>lambdaQuery()
                .orderByDesc(TrustedIdentityCredentialEntity::getUpdatedAt));
    }

    public List<TrustedCredentialVO> listCredentialsByPartnerOrgId(String partnerOrgId) {
        if (!StringUtils.hasText(partnerOrgId)) {
            return List.of();
        }
        return trustedIdentityCredentialMapper.selectList(Wrappers.<TrustedIdentityCredentialEntity>lambdaQuery()
                        .eq(TrustedIdentityCredentialEntity::getPartnerOrgId, partnerOrgId)
                        .orderByDesc(TrustedIdentityCredentialEntity::getUpdatedAt))
                .stream()
                .map(this::toCredentialVO)
                .toList();
    }

    public Optional<TrustedIdentityCredentialEntity> findLatestUsableCredential(String partnerOrgId) {
        return Optional.ofNullable(trustedIdentityCredentialMapper.selectOne(Wrappers.<TrustedIdentityCredentialEntity>lambdaQuery()
                .eq(TrustedIdentityCredentialEntity::getPartnerOrgId, partnerOrgId)
                .in(TrustedIdentityCredentialEntity::getCredentialStatus, "ACTIVE", "VALID", "SYNCED", "ISSUED")
                .orderByDesc(TrustedIdentityCredentialEntity::getUpdatedAt)
                .last("limit 1")));
    }

    public void updatePartnerCertificationCredential(String partnerOrgId, String credentialId, String issuerDid) {
        var certification = partnerOrgCertificationMapper.selectOne(Wrappers.<PartnerOrgCertificationEntity>lambdaQuery()
                .eq(PartnerOrgCertificationEntity::getPartnerOrgId, partnerOrgId)
                .last("limit 1"));
        if (certification == null) {
            return;
        }
        certification.setCredentialId(credentialId);
        certification.setIssuerDid(issuerDid);
        certification.setUpdatedAt(LocalDateTime.now());
        partnerOrgCertificationMapper.updateById(certification);
    }

    public PageResult<StsAccessGrantVO> pageStsGrants(PageQueryDTO queryDTO) {
        var wrapper = Wrappers.<StsAccessGrantEntity>lambdaQuery()
                .eq(hasStatus(queryDTO), StsAccessGrantEntity::getStatus, queryDTO.status())
                .orderByDesc(StsAccessGrantEntity::getIssuedAt);
        if (hasKeyword(queryDTO)) {
            wrapper.and(item -> item
                    .like(StsAccessGrantEntity::getGrantId, queryDTO.keyword())
                    .or()
                    .like(StsAccessGrantEntity::getPartnerOrgId, queryDTO.keyword())
                    .or()
                    .like(StsAccessGrantEntity::getAudience, queryDTO.keyword()));
        }
        var result = stsAccessGrantMapper.selectPage(buildPage(queryDTO), wrapper);
        return PageResult.of(result.getRecords().stream().map(this::toStsGrantVO).toList(), result.getTotal(), result.getCurrent(), result.getSize());
    }

    public PageResult<StsAccessGrantVO> pageStsGrantsByPartnerOrgId(String partnerOrgId, PageQueryDTO queryDTO) {
        var wrapper = Wrappers.<StsAccessGrantEntity>lambdaQuery()
                .eq(StsAccessGrantEntity::getPartnerOrgId, partnerOrgId)
                .eq(hasStatus(queryDTO), StsAccessGrantEntity::getStatus, queryDTO.status())
                .orderByDesc(StsAccessGrantEntity::getIssuedAt);
        if (hasKeyword(queryDTO)) {
            wrapper.and(item -> item
                    .like(StsAccessGrantEntity::getGrantId, queryDTO.keyword())
                    .or()
                    .like(StsAccessGrantEntity::getAudience, queryDTO.keyword())
                    .or()
                    .like(StsAccessGrantEntity::getScope, queryDTO.keyword()));
        }
        var result = stsAccessGrantMapper.selectPage(buildPage(queryDTO), wrapper);
        return PageResult.of(result.getRecords().stream().map(this::toStsGrantVO).toList(), result.getTotal(), result.getCurrent(), result.getSize());
    }

    public List<StsAccessGrantVO> listStsGrantsByPartnerOrgId(String partnerOrgId, int limit) {
        if (!StringUtils.hasText(partnerOrgId)) {
            return List.of();
        }
        var wrapper = Wrappers.<StsAccessGrantEntity>lambdaQuery()
                .eq(StsAccessGrantEntity::getPartnerOrgId, partnerOrgId)
                .orderByDesc(StsAccessGrantEntity::getIssuedAt);
        if (limit > 0) {
            wrapper.last("limit " + limit);
        }
        return stsAccessGrantMapper.selectList(wrapper)
                .stream()
                .map(this::toStsGrantVO)
                .toList();
    }

    public StsAccessGrantVO saveStsGrant(StsAccessGrantEntity entity) {
        stsAccessGrantMapper.insert(entity);
        return toStsGrantVO(entity);
    }

    private <T> Page<T> buildPage(PageQueryDTO queryDTO) {
        var pageNo = queryDTO == null || queryDTO.pageNo() == null || queryDTO.pageNo() <= 0 ? 1 : queryDTO.pageNo();
        var pageSize = queryDTO == null || queryDTO.pageSize() == null || queryDTO.pageSize() <= 0 ? 10 : queryDTO.pageSize();
        return new Page<>(pageNo, pageSize);
    }

    private boolean hasKeyword(PageQueryDTO queryDTO) {
        return queryDTO != null && StringUtils.hasText(queryDTO.keyword());
    }

    private boolean hasStatus(PageQueryDTO queryDTO) {
        return queryDTO != null && StringUtils.hasText(queryDTO.status());
    }

    private TrustedIssuerVO toIssuerVO(TrustedIssuerEntity entity) {
        return new TrustedIssuerVO(
                entity.getIssuerId(),
                entity.getIssuerDid(),
                entity.getIssuerName(),
                entity.getTrustStatus(),
                entity.getSupportedCredentialTypes(),
                entity.getLastCheckStatus(),
                entity.getLastCheckMessage(),
                format(entity.getLastCheckedAt()),
                format(entity.getUpdatedAt()));
    }

    private TrustedCredentialVO toCredentialVO(TrustedIdentityCredentialEntity entity) {
        return new TrustedCredentialVO(
                entity.getCredentialId(),
                entity.getIdentityId(),
                entity.getPartnerOrgId(),
                entity.getParticipantId(),
                entity.getDid(),
                entity.getIssuerDid(),
                entity.getIssuerName(),
                entity.getCredentialType(),
                entity.getVcFormat(),
                entity.getCredentialStatus(),
                entity.getCredentialHash(),
                entity.getIssuedAt(),
                entity.getExpirationDate(),
                entity.getRevokedAt(),
                entity.getRevocationReason(),
                entity.getVerifyStatus(),
                format(entity.getLastVerifiedAt()),
                entity.getRawSummary(),
                format(entity.getUpdatedAt()));
    }

    private StsAccessGrantVO toStsGrantVO(StsAccessGrantEntity entity) {
        return new StsAccessGrantVO(
                entity.getGrantId(),
                entity.getPartnerOrgId(),
                entity.getCredentialId(),
                entity.getSubjectDid(),
                entity.getAudience(),
                entity.getScope(),
                entity.getTokenFingerprint(),
                entity.getDcpProofId(),
                entity.getDcpProofStatus(),
                entity.getDcpProofSummary(),
                entity.getStatus(),
                format(entity.getIssuedAt()),
                format(entity.getExpiresAt()));
    }

    private String format(LocalDateTime value) {
        return value == null ? "-" : value.format(DISPLAY_TIME_FORMATTER);
    }
}
