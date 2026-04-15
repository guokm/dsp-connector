package org.tds.identityservice.api;

import java.util.LinkedHashMap;
import java.util.Map;

public class IdentityCredentialIssueRequest {
    private String credentialId;
    private String identityId;
    private String participantId;
    private String did;
    private String credentialType;
    private String vcFormat;
    private String issuerDid;
    private String expirationDate;
    private Map<String, Object> additionalClaims = new LinkedHashMap<>();

    public String getCredentialId() {
        return credentialId;
    }

    public void setCredentialId(String credentialId) {
        this.credentialId = credentialId;
    }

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

    public String getCredentialType() {
        return credentialType;
    }

    public void setCredentialType(String credentialType) {
        this.credentialType = credentialType;
    }

    public String getVcFormat() {
        return vcFormat;
    }

    public void setVcFormat(String vcFormat) {
        this.vcFormat = vcFormat;
    }

    public String getIssuerDid() {
        return issuerDid;
    }

    public void setIssuerDid(String issuerDid) {
        this.issuerDid = issuerDid;
    }

    public String getExpirationDate() {
        return expirationDate;
    }

    public void setExpirationDate(String expirationDate) {
        this.expirationDate = expirationDate;
    }

    public Map<String, Object> getAdditionalClaims() {
        return additionalClaims;
    }

    public void setAdditionalClaims(Map<String, Object> additionalClaims) {
        this.additionalClaims = additionalClaims == null ? new LinkedHashMap<>() : new LinkedHashMap<>(additionalClaims);
    }
}
