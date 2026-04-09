package org.tds.walletservice.domain;

public class UserWalletAccount {
    private Long id;
    private String walletUserId;
    private String walletName;
    private String publisherUserId;
    private String publisherOrgId;
    private String ownerDeptId;
    private String connectorId;
    private String connectorName;
    private String walletAddress;
    private String walletDid;
    private Integer settlementRatioBps;
    private Long balance;
    private String status;
    private String createTime;
    private String updateTime;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getWalletUserId() {
        return walletUserId;
    }

    public void setWalletUserId(String walletUserId) {
        this.walletUserId = walletUserId;
    }

    public String getWalletName() {
        return walletName;
    }

    public void setWalletName(String walletName) {
        this.walletName = walletName;
    }

    public String getPublisherUserId() {
        return publisherUserId;
    }

    public void setPublisherUserId(String publisherUserId) {
        this.publisherUserId = publisherUserId;
    }

    public String getPublisherOrgId() {
        return publisherOrgId;
    }

    public void setPublisherOrgId(String publisherOrgId) {
        this.publisherOrgId = publisherOrgId;
    }

    public String getOwnerDeptId() {
        return ownerDeptId;
    }

    public void setOwnerDeptId(String ownerDeptId) {
        this.ownerDeptId = ownerDeptId;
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

    public String getWalletAddress() {
        return walletAddress;
    }

    public void setWalletAddress(String walletAddress) {
        this.walletAddress = walletAddress;
    }

    public String getWalletDid() {
        return walletDid;
    }

    public void setWalletDid(String walletDid) {
        this.walletDid = walletDid;
    }

    public Integer getSettlementRatioBps() {
        return settlementRatioBps;
    }

    public void setSettlementRatioBps(Integer settlementRatioBps) {
        this.settlementRatioBps = settlementRatioBps;
    }

    public Long getBalance() {
        return balance;
    }

    public void setBalance(Long balance) {
        this.balance = balance;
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
