package org.tds.enterprise.domain.tenant.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 租户信息实体。
 */
@Data
@TableName("tenant_info")
public class TenantInfoEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String tenantId;
    private String tenantCode;
    private String tenantName;
    private String status;
    private String contactName;
    private String contactPhone;
    private String description;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
