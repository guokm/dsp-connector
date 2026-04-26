package org.tds.market.domain.listing.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("market_listing")
public class MarketListingEntity {
    @TableId
    private String listingId;
    private String sourceSystem;
    private String sourceTenantId;
    private String sourceOrgId;
    private String sourceAssetDraftId;
    private String sourcePublishOrderId;
    private Integer assetVersion;
    private String payloadHash;
    private String globalAssetKey;
    private String providerOrgId;
    private String providerOrgName;
    private String providerConnectorId;
    private String providerDid;
    private String assetId;
    private String title;
    private String description;
    private String themeDomain;
    private String tagsJson;
    private String sensitivityLevel;
    private String sampleSummary;
    private String fieldSummaryJson;
    private String policySummary;
    private String pricingMode;
    private String applyMode;
    private String visibility;
    private String listingStatus;
    private LocalDateTime catalogSyncedAt;

    public String getListingId() {
        return listingId;
    }

    public void setListingId(String listingId) {
        this.listingId = listingId;
    }

    public String getSourceSystem() {
        return sourceSystem;
    }

    public void setSourceSystem(String sourceSystem) {
        this.sourceSystem = sourceSystem;
    }

    public String getSourceTenantId() {
        return sourceTenantId;
    }

    public void setSourceTenantId(String sourceTenantId) {
        this.sourceTenantId = sourceTenantId;
    }

    public String getSourceOrgId() {
        return sourceOrgId;
    }

    public void setSourceOrgId(String sourceOrgId) {
        this.sourceOrgId = sourceOrgId;
    }

    public String getSourceAssetDraftId() {
        return sourceAssetDraftId;
    }

    public void setSourceAssetDraftId(String sourceAssetDraftId) {
        this.sourceAssetDraftId = sourceAssetDraftId;
    }

    public String getSourcePublishOrderId() {
        return sourcePublishOrderId;
    }

    public void setSourcePublishOrderId(String sourcePublishOrderId) {
        this.sourcePublishOrderId = sourcePublishOrderId;
    }

    public Integer getAssetVersion() {
        return assetVersion;
    }

    public void setAssetVersion(Integer assetVersion) {
        this.assetVersion = assetVersion;
    }

    public String getPayloadHash() {
        return payloadHash;
    }

    public void setPayloadHash(String payloadHash) {
        this.payloadHash = payloadHash;
    }

    public String getGlobalAssetKey() {
        return globalAssetKey;
    }

    public void setGlobalAssetKey(String globalAssetKey) {
        this.globalAssetKey = globalAssetKey;
    }

    public String getProviderOrgId() {
        return providerOrgId;
    }

    public void setProviderOrgId(String providerOrgId) {
        this.providerOrgId = providerOrgId;
    }

    public String getProviderOrgName() {
        return providerOrgName;
    }

    public void setProviderOrgName(String providerOrgName) {
        this.providerOrgName = providerOrgName;
    }

    public String getProviderConnectorId() {
        return providerConnectorId;
    }

    public void setProviderConnectorId(String providerConnectorId) {
        this.providerConnectorId = providerConnectorId;
    }

    public String getProviderDid() {
        return providerDid;
    }

    public void setProviderDid(String providerDid) {
        this.providerDid = providerDid;
    }

    public String getAssetId() {
        return assetId;
    }

    public void setAssetId(String assetId) {
        this.assetId = assetId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getThemeDomain() {
        return themeDomain;
    }

    public void setThemeDomain(String themeDomain) {
        this.themeDomain = themeDomain;
    }

    public String getTagsJson() {
        return tagsJson;
    }

    public void setTagsJson(String tagsJson) {
        this.tagsJson = tagsJson;
    }

    public String getSensitivityLevel() {
        return sensitivityLevel;
    }

    public void setSensitivityLevel(String sensitivityLevel) {
        this.sensitivityLevel = sensitivityLevel;
    }

    public String getSampleSummary() {
        return sampleSummary;
    }

    public void setSampleSummary(String sampleSummary) {
        this.sampleSummary = sampleSummary;
    }

    public String getFieldSummaryJson() {
        return fieldSummaryJson;
    }

    public void setFieldSummaryJson(String fieldSummaryJson) {
        this.fieldSummaryJson = fieldSummaryJson;
    }

    public String getPolicySummary() {
        return policySummary;
    }

    public void setPolicySummary(String policySummary) {
        this.policySummary = policySummary;
    }

    public String getPricingMode() {
        return pricingMode;
    }

    public void setPricingMode(String pricingMode) {
        this.pricingMode = pricingMode;
    }

    public String getApplyMode() {
        return applyMode;
    }

    public void setApplyMode(String applyMode) {
        this.applyMode = applyMode;
    }

    public String getVisibility() {
        return visibility;
    }

    public void setVisibility(String visibility) {
        this.visibility = visibility;
    }

    public String getListingStatus() {
        return listingStatus;
    }

    public void setListingStatus(String listingStatus) {
        this.listingStatus = listingStatus;
    }

    public LocalDateTime getCatalogSyncedAt() {
        return catalogSyncedAt;
    }

    public void setCatalogSyncedAt(LocalDateTime catalogSyncedAt) {
        this.catalogSyncedAt = catalogSyncedAt;
    }
}
