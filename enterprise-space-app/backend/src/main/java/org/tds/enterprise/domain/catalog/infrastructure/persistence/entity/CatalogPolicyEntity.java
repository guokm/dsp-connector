package org.tds.enterprise.domain.catalog.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 目录策略缓存实体。
 */
@Data
@TableName("catalog_asset_policy_cache")
public class CatalogPolicyEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String policyId;
    private String assetId;
    private String policyName;
    private String policyValue;
    private String policyDescription;
    private String policyRaw;
    private LocalDateTime updatedAt;
}
