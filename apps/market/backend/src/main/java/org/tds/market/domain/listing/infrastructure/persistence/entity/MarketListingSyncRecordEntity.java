package org.tds.market.domain.listing.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("market_listing_sync_record")
public class MarketListingSyncRecordEntity {
    @TableId
    private String syncRecordId;
    private String sourceEventId;
    private String schemaVersion;
    private String sourceSystem;
    private String sourceTenantId;
    private String sourceAssetDraftId;
    private String sourcePublishOrderId;
    private Integer assetVersion;
    private String listingId;
    private String payloadHash;
    private String syncStatus;
    private String errorMessage;
    private LocalDateTime receivedAt;
    private LocalDateTime processedAt;

    public String getSyncRecordId() {
        return syncRecordId;
    }

    public void setSyncRecordId(String syncRecordId) {
        this.syncRecordId = syncRecordId;
    }

    public String getSourceEventId() {
        return sourceEventId;
    }

    public void setSourceEventId(String sourceEventId) {
        this.sourceEventId = sourceEventId;
    }

    public String getSchemaVersion() {
        return schemaVersion;
    }

    public void setSchemaVersion(String schemaVersion) {
        this.schemaVersion = schemaVersion;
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

    public String getListingId() {
        return listingId;
    }

    public void setListingId(String listingId) {
        this.listingId = listingId;
    }

    public String getPayloadHash() {
        return payloadHash;
    }

    public void setPayloadHash(String payloadHash) {
        this.payloadHash = payloadHash;
    }

    public String getSyncStatus() {
        return syncStatus;
    }

    public void setSyncStatus(String syncStatus) {
        this.syncStatus = syncStatus;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public LocalDateTime getReceivedAt() {
        return receivedAt;
    }

    public void setReceivedAt(LocalDateTime receivedAt) {
        this.receivedAt = receivedAt;
    }

    public LocalDateTime getProcessedAt() {
        return processedAt;
    }

    public void setProcessedAt(LocalDateTime processedAt) {
        this.processedAt = processedAt;
    }
}
