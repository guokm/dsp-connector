package org.tds.enterprise.domain.catalog.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 目录资产治理动作实体。
 */
@Data
@TableName("catalog_asset_governance_record")
public class CatalogGovernanceRecordEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String recordId;
    private String assetId;
    private String assetName;
    private String operation;
    private String fromStatus;
    private String toStatus;
    private String reason;
    private String operator;
    private LocalDateTime operatedAt;
}
