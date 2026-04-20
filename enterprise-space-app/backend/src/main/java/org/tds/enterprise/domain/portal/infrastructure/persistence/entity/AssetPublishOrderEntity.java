package org.tds.enterprise.domain.portal.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 资产发布单实体。
 */
@Data
@TableName("asset_publish_order")
public class AssetPublishOrderEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String publishOrderNo;
    private String tenantId;
    private String orgId;
    private String draftId;
    private String assetName;
    private String submitter;
    private String approvalStatus;
    private String publishStatus;
    private String assetId;
    private String policyTemplateId;
    private String policyTemplateCode;
    private String contractTemplateId;
    private String contractTemplateCode;
    private String policyId;
    private String contractDefinitionIds;
    private String integrationStatus;
    private String publishErrorMessage;
    private LocalDateTime updatedAt;
}
