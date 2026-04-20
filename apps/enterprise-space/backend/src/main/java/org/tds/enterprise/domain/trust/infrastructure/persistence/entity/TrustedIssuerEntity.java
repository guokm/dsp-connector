package org.tds.enterprise.domain.trust.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 可信签发方实体。
 */
@Data
@TableName("trusted_issuer_registry")
public class TrustedIssuerEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String issuerId;
    private String issuerDid;
    private String issuerName;
    private String trustStatus;
    private String supportedCredentialTypes;
    private String lastCheckStatus;
    private String lastCheckMessage;
    private LocalDateTime lastCheckedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
