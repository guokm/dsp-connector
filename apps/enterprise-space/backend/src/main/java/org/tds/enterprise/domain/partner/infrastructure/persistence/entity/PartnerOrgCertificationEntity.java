package org.tds.enterprise.domain.partner.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 伙伴机构认证实体。
 */
@Data
@TableName("partner_org_certification")
public class PartnerOrgCertificationEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String certificationId;
    private String partnerOrgId;
    private String creditCode;
    private String legalPerson;
    private String certificationStatus;
    private String auditRemark;
    private String credentialId;
    private String issuerDid;
    private LocalDateTime updatedAt;
}
