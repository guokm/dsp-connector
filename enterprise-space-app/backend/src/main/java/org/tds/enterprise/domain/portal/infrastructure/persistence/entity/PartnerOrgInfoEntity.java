package org.tds.enterprise.domain.portal.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

/**
 * 伙伴机构实体。
 */
@TableName("partner_org_info")
public class PartnerOrgInfoEntity {
    @TableId(type = IdType.AUTO)
    private Long id;

    private String partnerOrgId;
    private String name;
    private String status;
    private String color;
    private LocalDateTime lastSyncTime;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getPartnerOrgId() {
        return partnerOrgId;
    }

    public void setPartnerOrgId(String partnerOrgId) {
        this.partnerOrgId = partnerOrgId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getColor() {
        return color;
    }

    public void setColor(String color) {
        this.color = color;
    }

    public LocalDateTime getLastSyncTime() {
        return lastSyncTime;
    }

    public void setLastSyncTime(LocalDateTime lastSyncTime) {
        this.lastSyncTime = lastSyncTime;
    }
}
