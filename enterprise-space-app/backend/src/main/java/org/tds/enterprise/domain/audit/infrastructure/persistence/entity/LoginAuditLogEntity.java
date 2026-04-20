package org.tds.enterprise.domain.audit.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 登录审计实体。
 */
@Data
@TableName("login_audit_log")
public class LoginAuditLogEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String tenantId;
    private String username;
    private String userType;
    private Boolean successFlag;
    private String failureReasonCode;
    private String errorMessage;
    private LocalDateTime lockedUntil;
    private LocalDateTime createdAt;
}
