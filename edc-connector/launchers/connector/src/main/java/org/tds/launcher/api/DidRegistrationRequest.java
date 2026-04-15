package org.tds.launcher.api;

public class DidRegistrationRequest {
    private String did;
    private String participantId;
    private String displayName;
    private String organizationId;
    private String organizationName;
    private String identityType;
    private String publicKeyBase64;
    private String serviceEndpoint;
    private String controller;
    private String industry;
    private java.util.Map<String, Object> identityFields;
    private Boolean issueCredential;
    private String created;
    private String updated;
    private Boolean active;

    public String getDid() {
        return did;
    }

    public void setDid(String did) {
        this.did = did;
    }

    public String getParticipantId() {
        return participantId;
    }

    public void setParticipantId(String participantId) {
        this.participantId = participantId;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public String getOrganizationId() {
        return organizationId;
    }

    public void setOrganizationId(String organizationId) {
        this.organizationId = organizationId;
    }

    public String getOrganizationName() {
        return organizationName;
    }

    public void setOrganizationName(String organizationName) {
        this.organizationName = organizationName;
    }

    public String getIdentityType() {
        return identityType;
    }

    public void setIdentityType(String identityType) {
        this.identityType = identityType;
    }

    public String getPublicKeyBase64() {
        return publicKeyBase64;
    }

    public void setPublicKeyBase64(String publicKeyBase64) {
        this.publicKeyBase64 = publicKeyBase64;
    }

    public String getServiceEndpoint() {
        return serviceEndpoint;
    }

    public void setServiceEndpoint(String serviceEndpoint) {
        this.serviceEndpoint = serviceEndpoint;
    }

    public String getController() {
        return controller;
    }

    public void setController(String controller) {
        this.controller = controller;
    }

    public String getIndustry() {
        return industry;
    }

    public void setIndustry(String industry) {
        this.industry = industry;
    }

    public java.util.Map<String, Object> getIdentityFields() {
        return identityFields;
    }

    public void setIdentityFields(java.util.Map<String, Object> identityFields) {
        this.identityFields = identityFields;
    }

    public Boolean getIssueCredential() {
        return issueCredential;
    }

    public void setIssueCredential(Boolean issueCredential) {
        this.issueCredential = issueCredential;
    }

    public String getCreated() {
        return created;
    }

    public void setCreated(String created) {
        this.created = created;
    }

    public String getUpdated() {
        return updated;
    }

    public void setUpdated(String updated) {
        this.updated = updated;
    }

    public Boolean getActive() {
        return active;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }
}
