package org.tds.enterprise.domain.tenant.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 角色实体。
 */
@Data
@TableName("role_info")
public class RoleInfoEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String roleId;
    private String tenantId;
    private String roleCode;
    private String roleName;
    private String dataScope;
    private String permissionCodes;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
