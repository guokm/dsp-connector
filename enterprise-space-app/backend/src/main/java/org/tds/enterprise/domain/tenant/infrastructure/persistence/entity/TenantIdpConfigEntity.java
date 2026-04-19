package org.tds.enterprise.domain.tenant.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 身份源配置实体。
 */
@Data
@TableName("tenant_idp_config")
public class TenantIdpConfigEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String idpCode;
    private String tenantId;
    private String displayName;
    private String idpType;
    private String loginMode;
    private Boolean enabledFlag;
    private String configurationSummary;
}
