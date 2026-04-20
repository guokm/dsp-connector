package org.tds.launcher.api;

public class BusinessTransferContextRequest {
    private String transferId;
    private String contractId;
    private String assetId;
    private String connectorId;
    private String connectorName;
    private String publisherUserId;
    private String publisherOrgId;
    private String ownerDeptId;
    private String requesterUserId;
    private String requesterOrgId;
    private String approvalTicket;
    private String usagePurpose;
    private String providerNodeDid;

    public String getTransferId() { return transferId; }
    public void setTransferId(String transferId) { this.transferId = transferId; }

    public String getContractId() { return contractId; }
    public void setContractId(String contractId) { this.contractId = contractId; }

    public String getAssetId() { return assetId; }
    public void setAssetId(String assetId) { this.assetId = assetId; }

    public String getConnectorId() { return connectorId; }
    public void setConnectorId(String connectorId) { this.connectorId = connectorId; }

    public String getConnectorName() { return connectorName; }
    public void setConnectorName(String connectorName) { this.connectorName = connectorName; }

    public String getPublisherUserId() { return publisherUserId; }
    public void setPublisherUserId(String publisherUserId) { this.publisherUserId = publisherUserId; }

    public String getPublisherOrgId() { return publisherOrgId; }
    public void setPublisherOrgId(String publisherOrgId) { this.publisherOrgId = publisherOrgId; }

    public String getOwnerDeptId() { return ownerDeptId; }
    public void setOwnerDeptId(String ownerDeptId) { this.ownerDeptId = ownerDeptId; }

    public String getRequesterUserId() { return requesterUserId; }
    public void setRequesterUserId(String requesterUserId) { this.requesterUserId = requesterUserId; }

    public String getRequesterOrgId() { return requesterOrgId; }
    public void setRequesterOrgId(String requesterOrgId) { this.requesterOrgId = requesterOrgId; }

    public String getApprovalTicket() { return approvalTicket; }
    public void setApprovalTicket(String approvalTicket) { this.approvalTicket = approvalTicket; }

    public String getUsagePurpose() { return usagePurpose; }
    public void setUsagePurpose(String usagePurpose) { this.usagePurpose = usagePurpose; }

    public String getProviderNodeDid() { return providerNodeDid; }
    public void setProviderNodeDid(String providerNodeDid) { this.providerNodeDid = providerNodeDid; }
}
