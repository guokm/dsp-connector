package org.tds.enterprise.domain.trust.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 可信主体聚合快照实体。
 */
@Data
@TableName("trust_subject_profile")
public class TrustSubjectProfileEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String subjectId;
    private String subjectType;
    private String tenantId;
    private String orgId;
    private String userId;
    private String partnerOrgId;
    private String displayName;
    private String participantId;
    private String did;
    private String identityStatus;
    private String defaultCredentialId;
    private String walletUserId;
    private String walletStatus;
    private Integer settlementRatioBps;
    private LocalDateTime lastIdentitySyncedAt;
    private LocalDateTime lastWalletSyncedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
