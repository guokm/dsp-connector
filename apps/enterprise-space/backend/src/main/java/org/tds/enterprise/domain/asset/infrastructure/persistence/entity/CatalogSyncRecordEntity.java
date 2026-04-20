package org.tds.enterprise.domain.asset.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 目录同步记录实体。
 */
@Data
@TableName("catalog_sync_record")
public class CatalogSyncRecordEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String syncId;
    private String syncType;
    private String syncStatus;
    private String message;
    private LocalDateTime startedAt;
    private LocalDateTime finishedAt;
}
