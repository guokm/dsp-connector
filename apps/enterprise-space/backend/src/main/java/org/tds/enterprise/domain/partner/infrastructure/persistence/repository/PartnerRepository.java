package org.tds.enterprise.domain.partner.infrastructure.persistence.repository;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;
import org.tds.enterprise.domain.partner.contract.dto.PartnerCertificationDTO;
import org.tds.enterprise.domain.partner.contract.dto.PartnerInvitationAcceptDTO;
import org.tds.enterprise.domain.partner.contract.dto.PartnerInvitationCreateDTO;
import org.tds.enterprise.domain.partner.contract.dto.PartnerOrganizationSaveDTO;
import org.tds.enterprise.domain.partner.contract.dto.PartnerUserSaveDTO;
import org.tds.enterprise.domain.partner.contract.vo.PartnerInvitationVO;
import org.tds.enterprise.domain.partner.contract.vo.PartnerOrganizationVO;
import org.tds.enterprise.domain.partner.contract.vo.PartnerUserVO;
import org.tds.enterprise.foundation.integration.service.PartnerIdentitySyncResult;
import org.tds.enterprise.foundation.integration.service.PartnerWalletSyncResult;
import org.tds.enterprise.domain.partner.infrastructure.persistence.entity.PartnerInvitationRecordEntity;
import org.tds.enterprise.domain.partner.infrastructure.persistence.entity.PartnerOrgCertificationEntity;
import org.tds.enterprise.domain.partner.infrastructure.persistence.entity.PartnerUserAccountEntity;
import org.tds.enterprise.domain.partner.infrastructure.persistence.mapper.PartnerInvitationRecordMapper;
import org.tds.enterprise.domain.partner.infrastructure.persistence.mapper.PartnerOrgCertificationMapper;
import org.tds.enterprise.domain.partner.infrastructure.persistence.mapper.PartnerUserAccountMapper;
import org.tds.enterprise.domain.portal.infrastructure.persistence.entity.PartnerOrgInfoEntity;
import org.tds.enterprise.domain.portal.infrastructure.persistence.mapper.PartnerOrgInfoMapper;
import org.tds.enterprise.foundation.api.PageResult;
import org.tds.enterprise.foundation.contract.dto.PageQueryDTO;
import org.tds.enterprise.foundation.exception.BusinessException;
import org.tds.enterprise.foundation.security.PasswordSecurityService;
import org.tds.enterprise.foundation.support.CodeListHelper;

/**
 * 伙伴仓储。
 */
@Repository
public class PartnerRepository {
    private static final DateTimeFormatter DISPLAY_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final DateTimeFormatter SQL_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final PartnerOrgInfoMapper partnerOrgInfoMapper;
    private final PartnerOrgCertificationMapper partnerOrgCertificationMapper;
    private final PartnerInvitationRecordMapper partnerInvitationRecordMapper;
    private final PartnerUserAccountMapper partnerUserAccountMapper;
    private final PasswordSecurityService passwordSecurityService;

    public PartnerRepository(
            PartnerOrgInfoMapper partnerOrgInfoMapper,
            PartnerOrgCertificationMapper partnerOrgCertificationMapper,
            PartnerInvitationRecordMapper partnerInvitationRecordMapper,
            PartnerUserAccountMapper partnerUserAccountMapper,
            PasswordSecurityService passwordSecurityService) {
        this.partnerOrgInfoMapper = partnerOrgInfoMapper;
        this.partnerOrgCertificationMapper = partnerOrgCertificationMapper;
        this.partnerInvitationRecordMapper = partnerInvitationRecordMapper;
        this.partnerUserAccountMapper = partnerUserAccountMapper;
        this.passwordSecurityService = passwordSecurityService;
    }

    public PageResult<PartnerOrganizationVO> pageOrganizations(PageQueryDTO queryDTO) {
        var result = partnerOrgInfoMapper.selectPage(buildPage(queryDTO), Wrappers.<PartnerOrgInfoEntity>lambdaQuery()
                .like(hasKeyword(queryDTO), PartnerOrgInfoEntity::getName, queryDTO.keyword())
                .orderByDesc(PartnerOrgInfoEntity::getLastSyncTime));
        return PageResult.of(result.getRecords().stream().map(this::toPartnerOrganizationVO).toList(), result.getTotal(), result.getCurrent(), result.getSize());
    }

    public PartnerOrganizationVO saveOrganization(PartnerOrganizationSaveDTO command) {
        var entity = new PartnerOrgInfoEntity();
        entity.setPartnerOrgId(command.partnerOrgId() == null || command.partnerOrgId().isBlank() ? "partner-org-" + UUID.randomUUID().toString().substring(0, 8) : command.partnerOrgId());
        entity.setName(command.name());
        entity.setStatus(command.status() == null || command.status().isBlank() ? "待补充资质" : command.status());
        entity.setColor(resolveColor(entity.getStatus()));
        entity.setLastSyncTime(LocalDateTime.now());
        partnerOrgInfoMapper.insert(entity);

        var certification = new PartnerOrgCertificationEntity();
        certification.setCertificationId("cert-" + UUID.randomUUID().toString().substring(0, 8));
        certification.setPartnerOrgId(entity.getPartnerOrgId());
        certification.setCertificationStatus("DRAFT");
        certification.setUpdatedAt(LocalDateTime.now());
        partnerOrgCertificationMapper.insert(certification);
        return toPartnerOrganizationVO(entity);
    }

    public PartnerOrganizationVO updateOrganization(PartnerOrganizationSaveDTO command) {
        var entity = partnerOrgInfoMapper.selectOne(Wrappers.<PartnerOrgInfoEntity>lambdaQuery()
                .eq(PartnerOrgInfoEntity::getPartnerOrgId, command.partnerOrgId())
                .last("limit 1"));
        entity.setName(command.name());
        if (StringUtils.hasText(command.status())) {
            entity.setStatus(command.status());
            entity.setColor(resolveColor(command.status()));
        }
        entity.setLastSyncTime(LocalDateTime.now());
        partnerOrgInfoMapper.updateById(entity);
        return toPartnerOrganizationVO(entity);
    }

    public PageResult<PartnerInvitationVO> pageInvitations(PageQueryDTO queryDTO) {
        var result = partnerInvitationRecordMapper.selectPage(buildPage(queryDTO), Wrappers.<PartnerInvitationRecordEntity>lambdaQuery()
                .like(hasKeyword(queryDTO), PartnerInvitationRecordEntity::getInvitedEmail, queryDTO.keyword())
                .orderByDesc(PartnerInvitationRecordEntity::getCreatedAt));
        return PageResult.of(result.getRecords().stream().map(this::toPartnerInvitationVO).toList(), result.getTotal(), result.getCurrent(), result.getSize());
    }

    public PartnerInvitationVO createInvitation(PartnerInvitationCreateDTO command, String operatorName) {
        var entity = new PartnerInvitationRecordEntity();
        entity.setInvitationCode("invite-" + UUID.randomUUID().toString().substring(0, 8));
        entity.setPartnerOrgId(command.partnerOrgId());
        entity.setInvitedEmail(command.invitedEmail());
        entity.setInvitedBy(operatorName);
        entity.setStatus("SENT");
        entity.setExpireAt(LocalDateTime.now().plusDays(7));
        entity.setCreatedAt(LocalDateTime.now());
        partnerInvitationRecordMapper.insert(entity);
        return toPartnerInvitationVO(entity);
    }

    public PartnerInvitationVO acceptInvitation(PartnerInvitationAcceptDTO command) {
        var invitation = partnerInvitationRecordMapper.selectOne(Wrappers.<PartnerInvitationRecordEntity>lambdaQuery()
                .eq(PartnerInvitationRecordEntity::getInvitationCode, command.invitationCode())
                .last("limit 1"));
        invitation.setStatus("ACCEPTED");
        invitation.setAcceptedAt(LocalDateTime.now());
        partnerInvitationRecordMapper.updateById(invitation);

        var partnerUser = new PartnerUserAccountEntity();
        partnerUser.setPartnerUserId("pu-" + UUID.randomUUID().toString().substring(0, 8));
        partnerUser.setPartnerOrgId(invitation.getPartnerOrgId());
        partnerUser.setTenantId("tenant-partner-a");
        partnerUser.setUsername(command.username());
        applyPassword(partnerUser, command.password());
        partnerUser.setDisplayName(command.displayName());
        partnerUser.setRoleCodes("ROLE_PARTNER_ADMIN");
        partnerUser.setStatus("ACTIVE");
        partnerUserAccountMapper.insert(partnerUser);
        return toPartnerInvitationVO(invitation);
    }

    public PartnerOrganizationVO completeCertification(
            PartnerCertificationDTO command,
            PartnerIdentitySyncResult identityResult,
            PartnerWalletSyncResult walletResult) {
        var certification = partnerOrgCertificationMapper.selectOne(Wrappers.<PartnerOrgCertificationEntity>lambdaQuery()
                .eq(PartnerOrgCertificationEntity::getPartnerOrgId, command.partnerOrgId())
                .last("limit 1"));
        if (certification == null) {
            certification = new PartnerOrgCertificationEntity();
            certification.setCertificationId("cert-" + UUID.randomUUID().toString().substring(0, 8));
            certification.setPartnerOrgId(command.partnerOrgId());
            certification.setCreditCode(command.creditCode());
            certification.setLegalPerson(command.legalPerson());
            certification.setCertificationStatus("APPROVED");
            certification.setAuditRemark(command.auditRemark());
            certification.setCredentialId(identityResult == null ? null : identityResult.credentialId());
            certification.setIssuerDid(identityResult == null ? null : identityResult.issuerDid());
            certification.setUpdatedAt(LocalDateTime.now());
            partnerOrgCertificationMapper.insert(certification);
        } else {
            certification.setCreditCode(command.creditCode());
            certification.setLegalPerson(command.legalPerson());
            certification.setCertificationStatus("APPROVED");
            certification.setAuditRemark(command.auditRemark());
            certification.setCredentialId(identityResult == null ? certification.getCredentialId() : identityResult.credentialId());
            certification.setIssuerDid(identityResult == null ? certification.getIssuerDid() : identityResult.issuerDid());
            certification.setUpdatedAt(LocalDateTime.now());
            partnerOrgCertificationMapper.updateById(certification);
        }

        var org = partnerOrgInfoMapper.selectOne(Wrappers.<PartnerOrgInfoEntity>lambdaQuery()
                .eq(PartnerOrgInfoEntity::getPartnerOrgId, command.partnerOrgId())
                .last("limit 1"));
        org.setStatus("身份已校验");
        org.setColor(resolveColor(org.getStatus()));
        org.setParticipantId(identityResult == null ? org.getParticipantId() : identityResult.participantId());
        org.setDid(identityResult == null ? org.getDid() : identityResult.did());
        org.setIdentityStatus(identityResult == null ? org.getIdentityStatus() : identityResult.identityStatus());
        org.setWalletUserId(walletResult == null ? org.getWalletUserId() : walletResult.walletUserId());
        org.setWalletStatus(walletResult == null ? org.getWalletStatus() : walletResult.walletStatus());
        org.setSettlementRatioBps(walletResult == null ? org.getSettlementRatioBps() : walletResult.settlementRatioBps());
        org.setLastSyncTime(LocalDateTime.now());
        partnerOrgInfoMapper.updateById(org);
        return toPartnerOrganizationVO(org);
    }

    public PageResult<PartnerUserVO> pageUsers(PageQueryDTO queryDTO) {
        var result = partnerUserAccountMapper.selectPage(buildPage(queryDTO), Wrappers.<PartnerUserAccountEntity>lambdaQuery()
                .like(hasKeyword(queryDTO), PartnerUserAccountEntity::getDisplayName, queryDTO.keyword())
                .eq(hasStatus(queryDTO), PartnerUserAccountEntity::getStatus, queryDTO.status())
                .orderByDesc(PartnerUserAccountEntity::getUpdatedAt));
        return PageResult.of(result.getRecords().stream().map(this::toPartnerUserVO).toList(), result.getTotal(), result.getCurrent(), result.getSize());
    }

    public PartnerUserVO savePartnerUser(PartnerUserSaveDTO command) {
        var entity = new PartnerUserAccountEntity();
        entity.setPartnerUserId(command.partnerUserId() == null || command.partnerUserId().isBlank() ? "pu-" + UUID.randomUUID().toString().substring(0, 8) : command.partnerUserId());
        entity.setPartnerOrgId(command.partnerOrgId());
        entity.setTenantId(command.tenantId());
        entity.setUsername(command.username());
        applyPassword(entity, command.password());
        entity.setDisplayName(command.displayName());
        entity.setRoleCodes(CodeListHelper.join(command.roleCodes()));
        entity.setStatus("ACTIVE");
        partnerUserAccountMapper.insert(entity);
        return toPartnerUserVO(entity);
    }

    public PartnerUserVO updatePartnerUser(PartnerUserSaveDTO command) {
        var entity = partnerUserAccountMapper.selectOne(Wrappers.<PartnerUserAccountEntity>lambdaQuery()
                .eq(PartnerUserAccountEntity::getPartnerUserId, command.partnerUserId())
                .last("limit 1"));
        entity.setPartnerOrgId(command.partnerOrgId());
        entity.setTenantId(command.tenantId());
        entity.setUsername(command.username());
        applyPassword(entity, command.password());
        entity.setDisplayName(command.displayName());
        entity.setRoleCodes(CodeListHelper.join(command.roleCodes()));
        partnerUserAccountMapper.updateById(entity);
        return toPartnerUserVO(entity);
    }

    public void deletePartnerUser(String partnerUserId) {
        partnerUserAccountMapper.delete(Wrappers.<PartnerUserAccountEntity>lambdaQuery().eq(PartnerUserAccountEntity::getPartnerUserId, partnerUserId));
    }

    public void resetPartnerPassword(String partnerUserId, String password) {
        var entity = partnerUserAccountMapper.selectOne(Wrappers.<PartnerUserAccountEntity>lambdaQuery()
                .eq(PartnerUserAccountEntity::getPartnerUserId, partnerUserId)
                .last("limit 1"));
        applyPassword(entity, password);
        partnerUserAccountMapper.updateById(entity);
    }

    public void recordPartnerLoginSuccess(PartnerUserAccountEntity entity, String upgradedPasswordHash) {
        var now = LocalDateTime.now();
        if (StringUtils.hasText(upgradedPasswordHash)) {
            entity.setPassword(upgradedPasswordHash);
            entity.setPasswordAlgorithm("BCRYPT");
            entity.setPasswordUpdatedAt(now);
        }
        entity.setFailedLoginCount(0);
        entity.setLockedUntil(null);
        entity.setUpdatedAt(now);
        partnerUserAccountMapper.updateById(entity);
    }

    public LocalDateTime recordPartnerLoginFailure(PartnerUserAccountEntity entity, int maxFailedAttempts, int lockMinutes) {
        var lockUntil = LocalDateTime.now().plusMinutes(lockMinutes);
        // 失败次数用数据库原子自增，避免并发登录失败时丢计数。
        partnerUserAccountMapper.update(null, Wrappers.<PartnerUserAccountEntity>lambdaUpdate()
                .setSql("locked_until = case when ifnull(failed_login_count, 0) + 1 >= %d then '%s' else locked_until end"
                        .formatted(maxFailedAttempts, lockUntil.format(SQL_TIME_FORMATTER)))
                .setSql("failed_login_count = ifnull(failed_login_count, 0) + 1")
                .set(PartnerUserAccountEntity::getUpdatedAt, LocalDateTime.now())
                .eq(PartnerUserAccountEntity::getId, entity.getId()));
        var refreshed = partnerUserAccountMapper.selectById(entity.getId());
        return refreshed == null ? null : refreshed.getLockedUntil();
    }

    public Optional<PartnerUserAccountEntity> findByLogin(String tenantId, String username) {
        return Optional.ofNullable(partnerUserAccountMapper.selectOne(Wrappers.<PartnerUserAccountEntity>lambdaQuery()
                        .eq(PartnerUserAccountEntity::getTenantId, tenantId)
                        .eq(PartnerUserAccountEntity::getUsername, username)
                        .eq(PartnerUserAccountEntity::getStatus, "ACTIVE")
                        .last("limit 1")));
    }

    public Optional<PartnerUserAccountEntity> findByUserId(String partnerUserId) {
        return Optional.ofNullable(partnerUserAccountMapper.selectOne(Wrappers.<PartnerUserAccountEntity>lambdaQuery()
                        .eq(PartnerUserAccountEntity::getPartnerUserId, partnerUserId)
                        .eq(PartnerUserAccountEntity::getStatus, "ACTIVE")
                        .last("limit 1")));
    }

    public Optional<PartnerUserAccountEntity> findFirstByTenant(String tenantId) {
        return Optional.ofNullable(partnerUserAccountMapper.selectOne(Wrappers.<PartnerUserAccountEntity>lambdaQuery()
                        .eq(PartnerUserAccountEntity::getTenantId, tenantId)
                        .eq(PartnerUserAccountEntity::getStatus, "ACTIVE")
                        .orderByAsc(PartnerUserAccountEntity::getId)
                        .last("limit 1")));
    }

    public Optional<PartnerOrgInfoEntity> findOrganization(String partnerOrgId) {
        return Optional.ofNullable(partnerOrgInfoMapper.selectOne(Wrappers.<PartnerOrgInfoEntity>lambdaQuery()
                        .eq(PartnerOrgInfoEntity::getPartnerOrgId, partnerOrgId)
                        .last("limit 1")));
    }

    public Optional<PartnerOrganizationVO> findOrganizationView(String partnerOrgId) {
        return findOrganization(partnerOrgId).map(this::toPartnerOrganizationVO);
    }

    public PartnerOrganizationVO updateWalletSyncResult(
            String partnerOrgId,
            PartnerWalletSyncResult walletResult) {
        var org = partnerOrgInfoMapper.selectOne(Wrappers.<PartnerOrgInfoEntity>lambdaQuery()
                .eq(PartnerOrgInfoEntity::getPartnerOrgId, partnerOrgId)
                .last("limit 1"));
        if (org == null) {
            throw new BusinessException("未找到伙伴机构");
        }
        org.setWalletUserId(walletResult == null ? org.getWalletUserId() : walletResult.walletUserId());
        org.setWalletStatus(walletResult == null ? org.getWalletStatus() : walletResult.walletStatus());
        org.setSettlementRatioBps(walletResult == null ? org.getSettlementRatioBps() : walletResult.settlementRatioBps());
        org.setLastSyncTime(LocalDateTime.now());
        partnerOrgInfoMapper.updateById(org);
        return toPartnerOrganizationVO(org);
    }

    public PartnerOrganizationVO updateSettlementRatio(String partnerOrgId, Integer settlementRatioBps) {
        var org = partnerOrgInfoMapper.selectOne(Wrappers.<PartnerOrgInfoEntity>lambdaQuery()
                .eq(PartnerOrgInfoEntity::getPartnerOrgId, partnerOrgId)
                .last("limit 1"));
        if (org == null) {
            throw new BusinessException("未找到伙伴机构");
        }
        org.setSettlementRatioBps(settlementRatioBps);
        org.setLastSyncTime(LocalDateTime.now());
        partnerOrgInfoMapper.updateById(org);
        return toPartnerOrganizationVO(org);
    }

    private <T> Page<T> buildPage(PageQueryDTO queryDTO) {
        var pageNo = queryDTO == null || queryDTO.pageNo() == null || queryDTO.pageNo() <= 0 ? 1 : queryDTO.pageNo();
        var pageSize = queryDTO == null || queryDTO.pageSize() == null || queryDTO.pageSize() <= 0 ? 10 : queryDTO.pageSize();
        return new Page<>(pageNo, pageSize);
    }

    private void applyPassword(PartnerUserAccountEntity entity, String password) {
        var storedPassword = passwordSecurityService.normalizeForStorage(password);
        entity.setPassword(storedPassword.value());
        entity.setPasswordAlgorithm(storedPassword.algorithm());
        entity.setPasswordUpdatedAt(LocalDateTime.now());
        entity.setFailedLoginCount(0);
        entity.setLockedUntil(null);
    }

    private boolean hasKeyword(PageQueryDTO queryDTO) {
        return queryDTO != null && StringUtils.hasText(queryDTO.keyword());
    }

    private boolean hasStatus(PageQueryDTO queryDTO) {
        return queryDTO != null && StringUtils.hasText(queryDTO.status());
    }

    private PartnerOrganizationVO toPartnerOrganizationVO(PartnerOrgInfoEntity entity) {
        var certification = partnerOrgCertificationMapper.selectOne(Wrappers.<PartnerOrgCertificationEntity>lambdaQuery()
                .eq(PartnerOrgCertificationEntity::getPartnerOrgId, entity.getPartnerOrgId())
                .last("limit 1"));
        return new PartnerOrganizationVO(
                entity.getPartnerOrgId(),
                entity.getName(),
                entity.getStatus(),
                entity.getColor(),
                certification == null ? "DRAFT" : certification.getCertificationStatus(),
                entity.getParticipantId(),
                entity.getDid(),
                entity.getIdentityStatus(),
                certification == null ? null : certification.getCredentialId(),
                certification == null ? null : certification.getIssuerDid(),
                entity.getWalletUserId(),
                entity.getWalletStatus(),
                entity.getSettlementRatioBps(),
                entity.getLastSyncTime() == null ? "-" : entity.getLastSyncTime().format(DISPLAY_TIME_FORMATTER));
    }

    private PartnerInvitationVO toPartnerInvitationVO(PartnerInvitationRecordEntity entity) {
        return new PartnerInvitationVO(
                entity.getInvitationCode(),
                entity.getPartnerOrgId(),
                entity.getInvitedEmail(),
                entity.getInvitedBy(),
                entity.getStatus(),
                entity.getExpireAt() == null ? "-" : entity.getExpireAt().format(DISPLAY_TIME_FORMATTER),
                entity.getAcceptedAt() == null ? "-" : entity.getAcceptedAt().format(DISPLAY_TIME_FORMATTER));
    }

    private PartnerUserVO toPartnerUserVO(PartnerUserAccountEntity entity) {
        return new PartnerUserVO(
                entity.getPartnerUserId(),
                entity.getPartnerOrgId(),
                entity.getTenantId(),
                entity.getUsername(),
                entity.getDisplayName(),
                CodeListHelper.split(entity.getRoleCodes()),
                entity.getStatus());
    }

    private String resolveColor(String status) {
        if ("身份已校验".equals(status)) {
            return "#52C41A";
        }
        if ("待补充资质".equals(status)) {
            return "#FAAD14";
        }
        return "#1677FF";
    }
}
