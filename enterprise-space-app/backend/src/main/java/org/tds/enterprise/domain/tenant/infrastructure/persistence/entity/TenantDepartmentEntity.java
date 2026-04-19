package org.tds.enterprise.domain.tenant.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 部门实体。
 */
@Data
@TableName("tenant_department")
public class TenantDepartmentEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String departmentId;
    private String tenantId;
    private String orgId;
    private String departmentName;
    private String parentId;
    private String leaderName;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
