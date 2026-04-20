package org.tds.enterprise.domain.trust.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 可信身份凭证实体。
 */
@Data
@TableName("trusted_identity_credential")
public class TrustedIdentityCredentialEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String credentialId;
    private String identityId;
    private String partnerOrgId;
    private String participantId;
    private String did;
    private String issuerDid;
    private String issuerName;
    private String credentialType;
    private String vcFormat;
    private String credentialStatus;
    private String credentialHash;
    private String issuedAt;
    private String expirationDate;
    private String revokedAt;
    private String revocationReason;
    private String verifyStatus;
    private LocalDateTime lastVerifiedAt;
    private String rawSummary;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
