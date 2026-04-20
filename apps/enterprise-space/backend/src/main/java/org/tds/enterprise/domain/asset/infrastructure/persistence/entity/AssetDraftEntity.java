package org.tds.enterprise.domain.asset.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 资产草稿实体。
 */
@Data
@TableName("asset_draft")
public class AssetDraftEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String draftId;
    private String tenantId;
    private String assetName;
    private String themeDomain;
    private String description;
    private String deliveryMode;
    private String ownerName;
    private String status;
    private String creator;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
