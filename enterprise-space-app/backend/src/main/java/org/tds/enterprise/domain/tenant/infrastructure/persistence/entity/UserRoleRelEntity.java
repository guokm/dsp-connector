package org.tds.enterprise.domain.tenant.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 用户角色关系实体。
 */
@Data
@TableName("user_role_rel")
public class UserRoleRelEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String userId;
    private String roleCode;
    private LocalDateTime createdAt;
}
