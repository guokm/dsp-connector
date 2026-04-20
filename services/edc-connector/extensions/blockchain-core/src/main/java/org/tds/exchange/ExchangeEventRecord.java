package org.tds.exchange;

/**
 * 交换事件日志统一对象。
 * 这份对象不绑定具体持久化框架，供合同、传输、奖励、钱包等模块统一写入与读取。
 */
public class ExchangeEventRecord {
    private Long id;
    private String eventId;
    private String phase;
    private String eventType;
    private String state;
    private String message;
    private String errorDetail;
    private String protocol;
    private String negotiationId;
    private String transferId;
    private String contractId;
    private String assetId;
    private String localParticipantId;
    private String localNodeDid;
    private String localConnectorRole;
    private String counterPartyId;
    private String counterPartyAddress;
    private String callbackAddress;
    private String connectorId;
    private String connectorName;
    private String publisherUserId;
    private String publisherOrgId;
    private String ownerDeptId;
    private String requesterUserId;
    private String requesterOrgId;
    private String approvalTicket;
    private String usagePurpose;
    private String createTime;
    private String detailJson;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getEventId() {
        return eventId;
    }

    public void setEventId(String eventId) {
        this.eventId = eventId;
    }

    public String getPhase() {
        return phase;
    }

    public void setPhase(String phase) {
        this.phase = phase;
    }

    public String getEventType() {
        return eventType;
    }

    public void setEventType(String eventType) {
        this.eventType = eventType;
    }

    public String getState() {
        return state;
    }

    public void setState(String state) {
        this.state = state;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getErrorDetail() {
        return errorDetail;
    }

    public void setErrorDetail(String errorDetail) {
        this.errorDetail = errorDetail;
    }

    public String getProtocol() {
        return protocol;
    }

    public void setProtocol(String protocol) {
        this.protocol = protocol;
    }

    public String getNegotiationId() {
        return negotiationId;
    }

    public void setNegotiationId(String negotiationId) {
        this.negotiationId = negotiationId;
    }

    public String getTransferId() {
        return transferId;
    }

    public void setTransferId(String transferId) {
        this.transferId = transferId;
    }

    public String getContractId() {
        return contractId;
    }

    public void setContractId(String contractId) {
        this.contractId = contractId;
    }

    public String getAssetId() {
        return assetId;
    }

    public void setAssetId(String assetId) {
        this.assetId = assetId;
    }

    public String getLocalParticipantId() {
        return localParticipantId;
    }

    public void setLocalParticipantId(String localParticipantId) {
        this.localParticipantId = localParticipantId;
    }

    public String getLocalNodeDid() {
        return localNodeDid;
    }

    public void setLocalNodeDid(String localNodeDid) {
        this.localNodeDid = localNodeDid;
    }

    public String getLocalConnectorRole() {
        return localConnectorRole;
    }

    public void setLocalConnectorRole(String localConnectorRole) {
        this.localConnectorRole = localConnectorRole;
    }

    public String getCounterPartyId() {
        return counterPartyId;
    }

    public void setCounterPartyId(String counterPartyId) {
        this.counterPartyId = counterPartyId;
    }

    public String getCounterPartyAddress() {
        return counterPartyAddress;
    }

    public void setCounterPartyAddress(String counterPartyAddress) {
        this.counterPartyAddress = counterPartyAddress;
    }

    public String getCallbackAddress() {
        return callbackAddress;
    }

    public void setCallbackAddress(String callbackAddress) {
        this.callbackAddress = callbackAddress;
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

    public String getRequesterUserId() {
        return requesterUserId;
    }

    public void setRequesterUserId(String requesterUserId) {
        this.requesterUserId = requesterUserId;
    }

    public String getRequesterOrgId() {
        return requesterOrgId;
    }

    public void setRequesterOrgId(String requesterOrgId) {
        this.requesterOrgId = requesterOrgId;
    }

    public String getApprovalTicket() {
        return approvalTicket;
    }

    public void setApprovalTicket(String approvalTicket) {
        this.approvalTicket = approvalTicket;
    }

    public String getUsagePurpose() {
        return usagePurpose;
    }

    public void setUsagePurpose(String usagePurpose) {
        this.usagePurpose = usagePurpose;
    }

    public String getCreateTime() {
        return createTime;
    }

    public void setCreateTime(String createTime) {
        this.createTime = createTime;
    }

    public String getDetailJson() {
        return detailJson;
    }

    public void setDetailJson(String detailJson) {
        this.detailJson = detailJson;
    }
}
