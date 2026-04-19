package org.tds.enterprise.domain.tenant.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 租户应用绑定实体。
 */
@Data
@TableName("tenant_application_binding")
public class TenantApplicationBindingEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String bindingId;
    private String tenantId;
    private String appCode;
    private String appName;
    private Boolean enabledFlag;
}
