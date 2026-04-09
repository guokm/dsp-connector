package org.tds.launcher.api;

public class BusinessTransferContextRequest {
    private String transferId;
    private String contractId;
    private String assetId;
    private String requesterUserId;
    private String requesterOrgId;
    private String approvalTicket;
    private String usagePurpose;

    public String getTransferId() { return transferId; }
    public void setTransferId(String transferId) { this.transferId = transferId; }

    public String getContractId() { return contractId; }
    public void setContractId(String contractId) { this.contractId = contractId; }

    public String getAssetId() { return assetId; }
    public void setAssetId(String assetId) { this.assetId = assetId; }

    public String getRequesterUserId() { return requesterUserId; }
    public void setRequesterUserId(String requesterUserId) { this.requesterUserId = requesterUserId; }

    public String getRequesterOrgId() { return requesterOrgId; }
    public void setRequesterOrgId(String requesterOrgId) { this.requesterOrgId = requesterOrgId; }

    public String getApprovalTicket() { return approvalTicket; }
    public void setApprovalTicket(String approvalTicket) { this.approvalTicket = approvalTicket; }

    public String getUsagePurpose() { return usagePurpose; }
    public void setUsagePurpose(String usagePurpose) { this.usagePurpose = usagePurpose; }
}
