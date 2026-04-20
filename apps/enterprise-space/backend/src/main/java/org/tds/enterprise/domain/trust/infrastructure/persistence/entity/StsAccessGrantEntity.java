package org.tds.enterprise.domain.trust.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * STS 访问授权实体。
 */
@Data
@TableName("sts_access_grant")
public class StsAccessGrantEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String grantId;
    private String partnerOrgId;
    private String credentialId;
    private String subjectDid;
    private String audience;
    private String scope;
    private String tokenHash;
    private String tokenFingerprint;
    private String dcpProofId;
    private String dcpProofStatus;
    private String dcpProofSummary;
    private String status;
    private LocalDateTime issuedAt;
    private LocalDateTime expiresAt;
}
