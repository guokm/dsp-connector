package org.tds.enterprise.domain.catalog.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

/**
 * 目录资产缓存实体。
 */
@TableName("catalog_asset_cache")
public class CatalogAssetEntity {
    @TableId(type = IdType.AUTO)
    private Long id;

    private String assetId;
    private String assetName;
    private String themeDomain;
    private String providerName;
    private String ownerDepartment;
    private String sensitivityLevel;
    private String status;
    private String applyStatus;
    private String governanceStatus;
    private String governanceMessage;
    private String lastGovernedBy;
    private LocalDateTime lastGovernedAt;
    private String maskingStrategy;
    private Boolean watermarkEnabled;
    private String lineageSummary;
    private String qualityRuleSummary;
    private String qualityStatus;
    private Integer qualityScore;
    private LocalDateTime qualityCheckedAt;
    private String description;
    private Integer heat;
    private LocalDateTime updatedAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getAssetId() {
        return assetId;
    }

    public void setAssetId(String assetId) {
        this.assetId = assetId;
    }

    public String getAssetName() {
        return assetName;
    }

    public void setAssetName(String assetName) {
        this.assetName = assetName;
    }

    public String getThemeDomain() {
        return themeDomain;
    }

    public void setThemeDomain(String themeDomain) {
        this.themeDomain = themeDomain;
    }

    public String getProviderName() {
        return providerName;
    }

    public void setProviderName(String providerName) {
        this.providerName = providerName;
    }

    public String getOwnerDepartment() {
        return ownerDepartment;
    }

    public void setOwnerDepartment(String ownerDepartment) {
        this.ownerDepartment = ownerDepartment;
    }

    public String getSensitivityLevel() {
        return sensitivityLevel;
    }

    public void setSensitivityLevel(String sensitivityLevel) {
        this.sensitivityLevel = sensitivityLevel;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getApplyStatus() {
        return applyStatus;
    }

    public void setApplyStatus(String applyStatus) {
        this.applyStatus = applyStatus;
    }

    public String getGovernanceStatus() {
        return governanceStatus;
    }

    public void setGovernanceStatus(String governanceStatus) {
        this.governanceStatus = governanceStatus;
    }

    public String getGovernanceMessage() {
        return governanceMessage;
    }

    public void setGovernanceMessage(String governanceMessage) {
        this.governanceMessage = governanceMessage;
    }

    public String getLastGovernedBy() {
        return lastGovernedBy;
    }

    public void setLastGovernedBy(String lastGovernedBy) {
        this.lastGovernedBy = lastGovernedBy;
    }

    public LocalDateTime getLastGovernedAt() {
        return lastGovernedAt;
    }

    public void setLastGovernedAt(LocalDateTime lastGovernedAt) {
        this.lastGovernedAt = lastGovernedAt;
    }

    public String getMaskingStrategy() {
        return maskingStrategy;
    }

    public void setMaskingStrategy(String maskingStrategy) {
        this.maskingStrategy = maskingStrategy;
    }

    public Boolean getWatermarkEnabled() {
        return watermarkEnabled;
    }

    public void setWatermarkEnabled(Boolean watermarkEnabled) {
        this.watermarkEnabled = watermarkEnabled;
    }

    public String getLineageSummary() {
        return lineageSummary;
    }

    public void setLineageSummary(String lineageSummary) {
        this.lineageSummary = lineageSummary;
    }

    public String getQualityRuleSummary() {
        return qualityRuleSummary;
    }

    public void setQualityRuleSummary(String qualityRuleSummary) {
        this.qualityRuleSummary = qualityRuleSummary;
    }

    public String getQualityStatus() {
        return qualityStatus;
    }

    public void setQualityStatus(String qualityStatus) {
        this.qualityStatus = qualityStatus;
    }

    public Integer getQualityScore() {
        return qualityScore;
    }

    public void setQualityScore(Integer qualityScore) {
        this.qualityScore = qualityScore;
    }

    public LocalDateTime getQualityCheckedAt() {
        return qualityCheckedAt;
    }

    public void setQualityCheckedAt(LocalDateTime qualityCheckedAt) {
        this.qualityCheckedAt = qualityCheckedAt;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Integer getHeat() {
        return heat;
    }

    public void setHeat(Integer heat) {
        this.heat = heat;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
