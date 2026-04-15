package org.tds.identityservice.api;

import java.util.LinkedHashMap;
import java.util.Map;

public class IdentityProfileRequest {
    private String identityId;
    private String participantId;
    private String did;
    private String displayName;
    private String organizationId;
    private String organizationName;
    private String identityType;
    private String serviceEndpoint;
    private String issuerDid;
    private String status;
    private Map<String, Object> identityFields = new LinkedHashMap<>();

    public String getIdentityId() {
        return identityId;
    }

    public void setIdentityId(String identityId) {
        this.identityId = identityId;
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

    public String getServiceEndpoint() {
        return serviceEndpoint;
    }

    public void setServiceEndpoint(String serviceEndpoint) {
        this.serviceEndpoint = serviceEndpoint;
    }

    public String getIssuerDid() {
        return issuerDid;
    }

    public void setIssuerDid(String issuerDid) {
        this.issuerDid = issuerDid;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Map<String, Object> getIdentityFields() {
        return identityFields;
    }

    public void setIdentityFields(Map<String, Object> identityFields) {
        this.identityFields = identityFields == null ? new LinkedHashMap<>() : new LinkedHashMap<>(identityFields);
    }
}
