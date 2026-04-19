package org.tds.enterprise.domain.asset.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 资产发布快照实体。
 */
@Data
@TableName("asset_publish_snapshot")
public class AssetPublishSnapshotEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String snapshotId;
    private String publishOrderNo;
    private String snapshotContent;
    private LocalDateTime createdAt;
}
