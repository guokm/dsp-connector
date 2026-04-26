package org.tds.market.domain.listing.infrastructure.persistence;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;
import org.tds.market.domain.listing.infrastructure.persistence.entity.MarketListingEntity;
import org.tds.market.domain.listing.infrastructure.persistence.entity.MarketListingSyncRecordEntity;
import org.tds.market.domain.listing.infrastructure.persistence.mapper.MarketListingMapper;
import org.tds.market.domain.listing.infrastructure.persistence.mapper.MarketListingSyncRecordMapper;
import org.tds.market.domain.model.MarketModels.ListingSyncRecord;
import org.tds.market.domain.model.MarketModels.MarketListing;

@Repository
@Profile("mysql")
public class MybatisMarketListingPersistence implements MarketListingPersistence {
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private final MarketListingMapper listingMapper;
    private final MarketListingSyncRecordMapper syncRecordMapper;

    public MybatisMarketListingPersistence(MarketListingMapper listingMapper, MarketListingSyncRecordMapper syncRecordMapper) {
        this.listingMapper = listingMapper;
        this.syncRecordMapper = syncRecordMapper;
    }

    @Override
    public MarketListing listingById(String listingId) {
        var entity = listingMapper.selectById(listingId);
        return entity == null ? null : toListing(entity);
    }

    @Override
    public List<MarketListing> listings(String keyword, String status, String visibility) {
        return listingMapper.selectList(new LambdaQueryWrapper<MarketListingEntity>()
                        .orderByDesc(MarketListingEntity::getCatalogSyncedAt))
                .stream()
                .map(this::toListing)
                .filter(item -> matches(keyword, item.title(), item.description(), item.providerOrgName(), item.assetId()))
                .filter(item -> !StringUtils.hasText(status) || item.listingStatus().equalsIgnoreCase(status))
                .filter(item -> !StringUtils.hasText(visibility) || item.visibility().equalsIgnoreCase(visibility))
                .toList();
    }

    @Override
    public void saveListing(MarketListing listing, ListingSource source) {
        var entity = toListingEntity(listing, source);
        if (listingMapper.updateById(entity) == 0) {
            listingMapper.insert(entity);
        }
    }

    @Override
    public ListingSyncRecord syncRecordByEventId(String sourceEventId) {
        var records = syncRecordMapper.selectList(new LambdaQueryWrapper<MarketListingSyncRecordEntity>()
                .eq(MarketListingSyncRecordEntity::getSourceEventId, sourceEventId)
                .last("LIMIT 1"));
        return records.isEmpty() ? null : toSyncRecord(records.getFirst());
    }

    @Override
    public List<ListingSyncRecord> syncRecords() {
        return syncRecordMapper.selectList(new LambdaQueryWrapper<MarketListingSyncRecordEntity>()
                        .orderByDesc(MarketListingSyncRecordEntity::getReceivedAt))
                .stream()
                .map(this::toSyncRecord)
                .toList();
    }

    @Override
    public int maxAssetVersion(String sourceAssetDraftId) {
        return syncRecordMapper.selectList(new LambdaQueryWrapper<MarketListingSyncRecordEntity>()
                        .eq(MarketListingSyncRecordEntity::getSourceAssetDraftId, sourceAssetDraftId))
                .stream()
                .map(MarketListingSyncRecordEntity::getAssetVersion)
                .filter(item -> item != null)
                .max(Integer::compareTo)
                .orElse(0);
    }

    @Override
    public String payloadHash(String sourceAssetDraftId, int assetVersion) {
        var records = syncRecordMapper.selectList(new LambdaQueryWrapper<MarketListingSyncRecordEntity>()
                .eq(MarketListingSyncRecordEntity::getSourceAssetDraftId, sourceAssetDraftId)
                .eq(MarketListingSyncRecordEntity::getAssetVersion, assetVersion)
                .orderByDesc(MarketListingSyncRecordEntity::getReceivedAt)
                .last("LIMIT 1"));
        return records.isEmpty() ? null : records.getFirst().getPayloadHash();
    }

    @Override
    public void saveSyncRecord(ListingSyncRecord record) {
        var entity = toSyncRecordEntity(record);
        if (syncRecordMapper.updateById(entity) == 0) {
            syncRecordMapper.insert(entity);
        }
    }

    private MarketListing toListing(MarketListingEntity entity) {
        return new MarketListing(
                entity.getListingId(),
                entity.getGlobalAssetKey(),
                entity.getProviderOrgId(),
                entity.getProviderOrgName(),
                entity.getProviderConnectorId(),
                entity.getProviderDid(),
                entity.getAssetId(),
                entity.getTitle(),
                entity.getDescription(),
                entity.getThemeDomain(),
                stringList(entity.getTagsJson()),
                entity.getSensitivityLevel(),
                entity.getSampleSummary(),
                fieldSummary(entity.getFieldSummaryJson()),
                entity.getPolicySummary(),
                entity.getPricingMode(),
                entity.getApplyMode(),
                entity.getVisibility(),
                entity.getListingStatus(),
                entity.getCatalogSyncedAt());
    }

    private MarketListingEntity toListingEntity(MarketListing listing, ListingSource source) {
        var entity = new MarketListingEntity();
        entity.setListingId(listing.listingId());
        entity.setSourceSystem(source == null ? "market-seed" : source.sourceSystem());
        entity.setSourceTenantId(source == null ? null : source.sourceTenantId());
        entity.setSourceOrgId(source == null ? listing.providerOrgId() : source.sourceOrgId());
        entity.setSourceAssetDraftId(source == null ? listing.assetId() : source.sourceAssetDraftId());
        entity.setSourcePublishOrderId(source == null ? null : source.sourcePublishOrderId());
        entity.setAssetVersion(source == null ? 1 : source.assetVersion());
        entity.setPayloadHash(source == null ? null : source.payloadHash());
        entity.setGlobalAssetKey(listing.globalAssetKey());
        entity.setProviderOrgId(listing.providerOrgId());
        entity.setProviderOrgName(listing.providerOrgName());
        entity.setProviderConnectorId(listing.providerConnectorId());
        entity.setProviderDid(listing.providerDid());
        entity.setAssetId(listing.assetId());
        entity.setTitle(listing.title());
        entity.setDescription(listing.description());
        entity.setThemeDomain(listing.themeDomain());
        entity.setTagsJson(jsonArray(listing.tags()));
        entity.setSensitivityLevel(listing.sensitivityLevel());
        entity.setSampleSummary(listing.sampleSummary());
        entity.setFieldSummaryJson(jsonObjectArray(listing.fieldSummary()));
        entity.setPolicySummary(listing.policySummary());
        entity.setPricingMode(listing.pricingMode());
        entity.setApplyMode(listing.applyMode());
        entity.setVisibility(listing.visibility());
        entity.setListingStatus(listing.listingStatus());
        entity.setCatalogSyncedAt(listing.catalogSyncedAt());
        return entity;
    }

    private ListingSyncRecord toSyncRecord(MarketListingSyncRecordEntity entity) {
        return new ListingSyncRecord(
                entity.getSyncRecordId(),
                entity.getSourceEventId(),
                entity.getSchemaVersion(),
                entity.getSourceSystem(),
                entity.getSourceTenantId(),
                entity.getSourceAssetDraftId(),
                entity.getSourcePublishOrderId(),
                entity.getAssetVersion(),
                entity.getListingId(),
                entity.getPayloadHash(),
                entity.getSyncStatus(),
                entity.getErrorMessage(),
                entity.getReceivedAt(),
                entity.getProcessedAt());
    }

    private MarketListingSyncRecordEntity toSyncRecordEntity(ListingSyncRecord record) {
        var entity = new MarketListingSyncRecordEntity();
        entity.setSyncRecordId(record.syncRecordId());
        entity.setSourceEventId(record.sourceEventId());
        entity.setSchemaVersion(record.schemaVersion());
        entity.setSourceSystem(record.sourceSystem());
        entity.setSourceTenantId(record.sourceTenantId());
        entity.setSourceAssetDraftId(record.sourceAssetDraftId());
        entity.setSourcePublishOrderId(record.sourcePublishOrderId());
        entity.setAssetVersion(record.assetVersion());
        entity.setListingId(record.listingId());
        entity.setPayloadHash(record.payloadHash());
        entity.setSyncStatus(record.syncStatus());
        entity.setErrorMessage(record.errorMessage());
        entity.setReceivedAt(record.receivedAt());
        entity.setProcessedAt(record.processedAt());
        return entity;
    }

    private List<String> stringList(String json) {
        if (!StringUtils.hasText(json)) {
            return List.of();
        }
        try {
            return OBJECT_MAPPER.readValue(json, new TypeReference<>() {
            });
        } catch (Exception ex) {
            return List.of();
        }
    }

    private List<Map<String, String>> fieldSummary(String json) {
        if (!StringUtils.hasText(json)) {
            return List.of();
        }
        try {
            return OBJECT_MAPPER.readValue(json, new TypeReference<>() {
            });
        } catch (Exception ex) {
            return List.of();
        }
    }

    private String jsonArray(List<String> values) {
        try {
            return OBJECT_MAPPER.writeValueAsString(values == null ? List.of() : values);
        } catch (Exception ex) {
            return "[]";
        }
    }

    private String jsonObjectArray(List<Map<String, String>> values) {
        try {
            return OBJECT_MAPPER.writeValueAsString(values == null ? List.of() : values);
        } catch (Exception ex) {
            return "[]";
        }
    }

    private boolean matches(String keyword, String... values) {
        if (!StringUtils.hasText(keyword)) {
            return true;
        }
        var lowerKeyword = keyword.toLowerCase();
        for (var value : values) {
            if (value != null && value.toLowerCase().contains(lowerKeyword)) {
                return true;
            }
        }
        return false;
    }
}
