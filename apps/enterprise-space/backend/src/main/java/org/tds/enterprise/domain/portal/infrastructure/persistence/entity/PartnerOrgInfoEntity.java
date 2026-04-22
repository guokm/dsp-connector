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
    private String tenantId;
    private String name;
    private String status;
    private String color;
    private String participantId;
    private String did;
    private String identityStatus;
    private String walletUserId;
    private String walletStatus;
    private Integer settlementRatioBps;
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

    public String getTenantId() {
        return tenantId;
    }

    public void setTenantId(String tenantId) {
        this.tenantId = tenantId;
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

    public String getParticipantId() {
        return participantId;
    }

    public void setParticipantId(String participantId) {
        this.participantId = participantId;
    }

    public String getDid() {
        return did;
    }

    public void setDid(String did) {
        this.did = did;
    }

    public String getIdentityStatus() {
        return identityStatus;
    }

    public void setIdentityStatus(String identityStatus) {
        this.identityStatus = identityStatus;
    }

    public String getWalletUserId() {
        return walletUserId;
    }

    public void setWalletUserId(String walletUserId) {
        this.walletUserId = walletUserId;
    }

    public String getWalletStatus() {
        return walletStatus;
    }

    public void setWalletStatus(String walletStatus) {
        this.walletStatus = walletStatus;
    }

    public Integer getSettlementRatioBps() {
        return settlementRatioBps;
    }

    public void setSettlementRatioBps(Integer settlementRatioBps) {
        this.settlementRatioBps = settlementRatioBps;
    }

    public LocalDateTime getLastSyncTime() {
        return lastSyncTime;
    }

    public void setLastSyncTime(LocalDateTime lastSyncTime) {
        this.lastSyncTime = lastSyncTime;
    }
}
