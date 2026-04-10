package org.tds.walletservice.domain;

public class WalletConnectorBinding {
    private Long id;
    private Long walletAccountId;
    private String walletUserId;
    private String walletDid;
    private String connectorDid;
    private String connectorId;
    private String connectorName;
    private Integer settlementRatioBps;
    private String status;
    private String createTime;
    private String updateTime;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getWalletAccountId() {
        return walletAccountId;
    }

    public void setWalletAccountId(Long walletAccountId) {
        this.walletAccountId = walletAccountId;
    }

    public String getWalletUserId() {
        return walletUserId;
    }

    public void setWalletUserId(String walletUserId) {
        this.walletUserId = walletUserId;
    }

    public String getWalletDid() {
        return walletDid;
    }

    public void setWalletDid(String walletDid) {
        this.walletDid = walletDid;
    }

    public String getConnectorDid() {
        return connectorDid;
    }

    public void setConnectorDid(String connectorDid) {
        this.connectorDid = connectorDid;
    }

    public String getConnectorId() {
        return connectorId;
    }

    public void setConnectorId(String connectorId) {
        this.connectorId = connectorId;
    }

    public String getConnectorName() {
        return connectorName;
    }

    public void setConnectorName(String connectorName) {
        this.connectorName = connectorName;
    }

    public Integer getSettlementRatioBps() {
        return settlementRatioBps;
    }

    public void setSettlementRatioBps(Integer settlementRatioBps) {
        this.settlementRatioBps = settlementRatioBps;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getCreateTime() {
        return createTime;
    }

    public void setCreateTime(String createTime) {
        this.createTime = createTime;
    }

    public String getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(String updateTime) {
        this.updateTime = updateTime;
    }
}
