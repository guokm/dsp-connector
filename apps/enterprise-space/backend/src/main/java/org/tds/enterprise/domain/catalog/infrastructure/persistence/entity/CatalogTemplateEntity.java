package org.tds.enterprise.domain.catalog.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 策略 / 合同模板实体。
 */
@Data
@TableName("catalog_policy_contract_template")
public class CatalogTemplateEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String templateId;
    private String templateType;
    private String templateCode;
    private String templateName;
    private String description;
    private String templateContent;
    private String status;
    private String createdBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
