package org.tds.enterprise.domain.partner.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 伙伴用户账号实体。
 */
@Data
@TableName("partner_user_account")
public class PartnerUserAccountEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String partnerUserId;
    private String partnerOrgId;
    private String tenantId;
    private String username;
    private String password;
    private String passwordAlgorithm;
    private Integer failedLoginCount;
    private LocalDateTime lockedUntil;
    private LocalDateTime passwordUpdatedAt;
    private String displayName;
    private String roleCodes;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
