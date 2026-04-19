package org.tds.enterprise.domain.asset.infrastructure.persistence.repository;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;
import org.tds.enterprise.domain.asset.contract.dto.AssetDraftSaveDTO;
import org.tds.enterprise.domain.asset.contract.vo.AssetDraftVO;
import org.tds.enterprise.domain.asset.contract.vo.CatalogSyncRecordVO;
import org.tds.enterprise.domain.asset.infrastructure.persistence.entity.AssetDraftEntity;
import org.tds.enterprise.domain.asset.infrastructure.persistence.entity.AssetPublishSnapshotEntity;
import org.tds.enterprise.domain.asset.infrastructure.persistence.entity.CatalogSyncRecordEntity;
import org.tds.enterprise.domain.asset.infrastructure.persistence.mapper.AssetDraftMapper;
import org.tds.enterprise.domain.asset.infrastructure.persistence.mapper.AssetPublishSnapshotMapper;
import org.tds.enterprise.domain.asset.infrastructure.persistence.mapper.CatalogSyncRecordMapper;
import org.tds.enterprise.foundation.api.PageResult;
import org.tds.enterprise.foundation.contract.dto.PageQueryDTO;

/**
 * 资产与目录仓储。
 */
@Repository
public class AssetRepository {
    private static final DateTimeFormatter DISPLAY_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final AssetDraftMapper assetDraftMapper;
    private final CatalogSyncRecordMapper catalogSyncRecordMapper;
    private final AssetPublishSnapshotMapper assetPublishSnapshotMapper;

    public AssetRepository(
            AssetDraftMapper assetDraftMapper,
            CatalogSyncRecordMapper catalogSyncRecordMapper,
            AssetPublishSnapshotMapper assetPublishSnapshotMapper) {
        this.assetDraftMapper = assetDraftMapper;
        this.catalogSyncRecordMapper = catalogSyncRecordMapper;
        this.assetPublishSnapshotMapper = assetPublishSnapshotMapper;
    }

    public PageResult<AssetDraftVO> pageDrafts(PageQueryDTO queryDTO) {
        var pageNo = queryDTO == null || queryDTO.pageNo() == null || queryDTO.pageNo() <= 0 ? 1 : queryDTO.pageNo();
        var pageSize = queryDTO == null || queryDTO.pageSize() == null || queryDTO.pageSize() <= 0 ? 10 : queryDTO.pageSize();
        var page = new Page<AssetDraftEntity>(pageNo, pageSize);
        var result = assetDraftMapper.selectPage(page, Wrappers.<AssetDraftEntity>lambdaQuery()
                .like(queryDTO != null && StringUtils.hasText(queryDTO.keyword()), AssetDraftEntity::getAssetName, queryDTO.keyword())
                .eq(queryDTO != null && StringUtils.hasText(queryDTO.status()), AssetDraftEntity::getStatus, queryDTO.status())
                .orderByDesc(AssetDraftEntity::getUpdatedAt));
        return PageResult.of(result.getRecords().stream().map(this::toDraftVO).toList(), result.getTotal(), pageNo, pageSize);
    }

    public AssetDraftVO saveDraft(AssetDraftSaveDTO command, String creator) {
        var entity = new AssetDraftEntity();
        entity.setDraftId(command.draftId() == null || command.draftId().isBlank() ? "draft-" + UUID.randomUUID().toString().substring(0, 8) : command.draftId());
        entity.setTenantId(command.tenantId());
        entity.setAssetName(command.assetName());
        entity.setThemeDomain(command.themeDomain());
        entity.setDescription(command.description());
        entity.setDeliveryMode(command.deliveryMode());
        entity.setOwnerName(command.ownerName());
        entity.setStatus("DRAFT");
        entity.setCreator(creator);
        assetDraftMapper.insert(entity);
        return toDraftVO(entity);
    }

    public AssetDraftVO updateDraft(AssetDraftSaveDTO command) {
        var entity = findDraftEntity(command.draftId());
        entity.setTenantId(command.tenantId());
        entity.setAssetName(command.assetName());
        entity.setThemeDomain(command.themeDomain());
        entity.setDescription(command.description());
        entity.setDeliveryMode(command.deliveryMode());
        entity.setOwnerName(command.ownerName());
        assetDraftMapper.updateById(entity);
        return toDraftVO(entity);
    }

    public void deleteDraft(String draftId) {
        assetDraftMapper.delete(Wrappers.<AssetDraftEntity>lambdaQuery().eq(AssetDraftEntity::getDraftId, draftId));
    }

    public AssetDraftEntity findDraftEntity(String draftId) {
        return assetDraftMapper.selectOne(Wrappers.<AssetDraftEntity>lambdaQuery()
                .eq(AssetDraftEntity::getDraftId, draftId)
                .last("limit 1"));
    }

    public void markDraftPublished(String draftId) {
        var entity = findDraftEntity(draftId);
        if (entity != null) {
            entity.setStatus("PUBLISHED");
            assetDraftMapper.updateById(entity);
        }
    }

    public CatalogSyncRecordVO recordCatalogSync(String syncType, String status, String message) {
        var entity = new CatalogSyncRecordEntity();
        entity.setSyncId("sync-" + UUID.randomUUID().toString().substring(0, 8));
        entity.setSyncType(syncType);
        entity.setSyncStatus(status);
        entity.setMessage(message);
        entity.setStartedAt(LocalDateTime.now());
        entity.setFinishedAt(LocalDateTime.now());
        catalogSyncRecordMapper.insert(entity);
        return toCatalogSyncVO(entity);
    }

    public void savePublishSnapshot(String publishOrderNo, String snapshotContent) {
        var entity = new AssetPublishSnapshotEntity();
        entity.setSnapshotId("snapshot-" + UUID.randomUUID().toString().substring(0, 8));
        entity.setPublishOrderNo(publishOrderNo);
        entity.setSnapshotContent(snapshotContent);
        entity.setCreatedAt(LocalDateTime.now());
        assetPublishSnapshotMapper.insert(entity);
    }

    private AssetDraftVO toDraftVO(AssetDraftEntity entity) {
        return new AssetDraftVO(
                entity.getDraftId(),
                entity.getTenantId(),
                entity.getAssetName(),
                entity.getThemeDomain(),
                entity.getDescription(),
                entity.getDeliveryMode(),
                entity.getOwnerName(),
                entity.getStatus(),
                entity.getCreator(),
                entity.getUpdatedAt() == null ? "-" : entity.getUpdatedAt().format(DISPLAY_TIME_FORMATTER));
    }

    private CatalogSyncRecordVO toCatalogSyncVO(CatalogSyncRecordEntity entity) {
        return new CatalogSyncRecordVO(
                entity.getSyncId(),
                entity.getSyncType(),
                entity.getSyncStatus(),
                entity.getMessage(),
                entity.getStartedAt() == null ? "-" : entity.getStartedAt().format(DISPLAY_TIME_FORMATTER),
                entity.getFinishedAt() == null ? "-" : entity.getFinishedAt().format(DISPLAY_TIME_FORMATTER));
    }
}
