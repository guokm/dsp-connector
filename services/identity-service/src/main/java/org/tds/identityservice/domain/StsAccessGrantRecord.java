package org.tds.identityservice.domain;

import java.util.LinkedHashMap;
import java.util.Map;

public class StsAccessGrantRecord {
    private Long id;
    private String grantId;
    private String credentialId;
    private String identityId;
    private String participantId;
    private String subjectDid;
    private String issuerDid;
    private String partnerOrgId;
    private String subjectOrgId;
    private String requesterUserId;
    private String requesterOrgId;
    private String audience;
    private String scope;
    private String tokenType;
    private String tokenHash;
    private String tokenFingerprint;
    private String businessRefType;
    private String businessRefId;
    private String metadataJson;
    private String status;
    private String issuedAt;
    private String expiresAt;
    private String revokedAt;
    private String revocationReason;
    private String createTime;
    private String updateTime;
    private Map<String, Object> metadata = new LinkedHashMap<>();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getGrantId() { return grantId; }
    public void setGrantId(String grantId) { this.grantId = grantId; }
    public String getCredentialId() { return credentialId; }
    public void setCredentialId(String credentialId) { this.credentialId = credentialId; }
    public String getIdentityId() { return identityId; }
    public void setIdentityId(String identityId) { this.identityId = identityId; }
    public String getParticipantId() { return participantId; }
    public void setParticipantId(String participantId) { this.participantId = participantId; }
    public String getSubjectDid() { return subjectDid; }
    public void setSubjectDid(String subjectDid) { this.subjectDid = subjectDid; }
    public String getIssuerDid() { return issuerDid; }
    public void setIssuerDid(String issuerDid) { this.issuerDid = issuerDid; }
    public String getPartnerOrgId() { return partnerOrgId; }
    public void setPartnerOrgId(String partnerOrgId) { this.partnerOrgId = partnerOrgId; }
    public String getSubjectOrgId() { return subjectOrgId; }
    public void setSubjectOrgId(String subjectOrgId) { this.subjectOrgId = subjectOrgId; }
    public String getRequesterUserId() { return requesterUserId; }
    public void setRequesterUserId(String requesterUserId) { this.requesterUserId = requesterUserId; }
    public String getRequesterOrgId() { return requesterOrgId; }
    public void setRequesterOrgId(String requesterOrgId) { this.requesterOrgId = requesterOrgId; }
    public String getAudience() { return audience; }
    public void setAudience(String audience) { this.audience = audience; }
    public String getScope() { return scope; }
    public void setScope(String scope) { this.scope = scope; }
    public String getTokenType() { return tokenType; }
    public void setTokenType(String tokenType) { this.tokenType = tokenType; }
    public String getTokenHash() { return tokenHash; }
    public void setTokenHash(String tokenHash) { this.tokenHash = tokenHash; }
    public String getTokenFingerprint() { return tokenFingerprint; }
    public void setTokenFingerprint(String tokenFingerprint) { this.tokenFingerprint = tokenFingerprint; }
    public String getBusinessRefType() { return businessRefType; }
    public void setBusinessRefType(String businessRefType) { this.businessRefType = businessRefType; }
    public String getBusinessRefId() { return businessRefId; }
    public void setBusinessRefId(String businessRefId) { this.businessRefId = businessRefId; }
    public String getMetadataJson() { return metadataJson; }
    public void setMetadataJson(String metadataJson) { this.metadataJson = metadataJson; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getIssuedAt() { return issuedAt; }
    public void setIssuedAt(String issuedAt) { this.issuedAt = issuedAt; }
    public String getExpiresAt() { return expiresAt; }
    public void setExpiresAt(String expiresAt) { this.expiresAt = expiresAt; }
    public String getRevokedAt() { return revokedAt; }
    public void setRevokedAt(String revokedAt) { this.revokedAt = revokedAt; }
    public String getRevocationReason() { return revocationReason; }
    public void setRevocationReason(String revocationReason) { this.revocationReason = revocationReason; }
    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }
    public String getUpdateTime() { return updateTime; }
    public void setUpdateTime(String updateTime) { this.updateTime = updateTime; }
    public Map<String, Object> getMetadata() { return metadata; }
    public void setMetadata(Map<String, Object> metadata) {
        this.metadata = metadata == null ? new LinkedHashMap<>() : new LinkedHashMap<>(metadata);
    }
}
