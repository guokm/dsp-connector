package org.tds.enterprise.domain.partner.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 伙伴邀请记录实体。
 */
@Data
@TableName("partner_invitation_record")
public class PartnerInvitationRecordEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String invitationCode;
    private String tenantId;
    private String partnerOrgId;
    private String invitedEmail;
    private String invitedBy;
    private String status;
    private LocalDateTime expireAt;
    private LocalDateTime acceptedAt;
    private LocalDateTime createdAt;
}
