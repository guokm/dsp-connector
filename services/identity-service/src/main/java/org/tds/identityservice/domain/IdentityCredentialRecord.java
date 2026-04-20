package org.tds.identityservice.domain;

import java.util.LinkedHashMap;
import java.util.Map;

public class IdentityCredentialRecord {
    private Long id;
    private String credentialId;
    private String identityId;
    private String participantId;
    private String did;
    private String issuerDid;
    private String issuerName;
    private String credentialType;
    private String vcFormat;
    private String credentialStatus;
    private String identityFieldsJson;
    private String subjectJson;
    private String credentialJson;
    private String credentialHash;
    private String issuedAt;
    private String expirationDate;
    private String revokedAt;
    private String revocationReason;
    private String createTime;
    private String updateTime;
    private Map<String, Object> identityFields = new LinkedHashMap<>();
    private Map<String, Object> subject = new LinkedHashMap<>();
    private Map<String, Object> credential = new LinkedHashMap<>();

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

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

    public String getIssuerDid() {
        return issuerDid;
    }

    public void setIssuerDid(String issuerDid) {
        this.issuerDid = issuerDid;
    }

    public String getIssuerName() {
        return issuerName;
    }

    public void setIssuerName(String issuerName) {
        this.issuerName = issuerName;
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

    public String getCredentialStatus() {
        return credentialStatus;
    }

    public void setCredentialStatus(String credentialStatus) {
        this.credentialStatus = credentialStatus;
    }

    public String getIdentityFieldsJson() {
        return identityFieldsJson;
    }

    public void setIdentityFieldsJson(String identityFieldsJson) {
        this.identityFieldsJson = identityFieldsJson;
    }

    public String getSubjectJson() {
        return subjectJson;
    }

    public void setSubjectJson(String subjectJson) {
        this.subjectJson = subjectJson;
    }

    public String getCredentialJson() {
        return credentialJson;
    }

    public void setCredentialJson(String credentialJson) {
        this.credentialJson = credentialJson;
    }

    public String getCredentialHash() {
        return credentialHash;
    }

    public void setCredentialHash(String credentialHash) {
        this.credentialHash = credentialHash;
    }

    public String getIssuedAt() {
        return issuedAt;
    }

    public void setIssuedAt(String issuedAt) {
        this.issuedAt = issuedAt;
    }

    public String getExpirationDate() {
        return expirationDate;
    }

    public void setExpirationDate(String expirationDate) {
        this.expirationDate = expirationDate;
    }

    public String getRevokedAt() {
        return revokedAt;
    }

    public void setRevokedAt(String revokedAt) {
        this.revokedAt = revokedAt;
    }

    public String getRevocationReason() {
        return revocationReason;
    }

    public void setRevocationReason(String revocationReason) {
        this.revocationReason = revocationReason;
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

    public Map<String, Object> getIdentityFields() {
        return identityFields;
    }

    public void setIdentityFields(Map<String, Object> identityFields) {
        this.identityFields = identityFields == null ? new LinkedHashMap<>() : new LinkedHashMap<>(identityFields);
    }

    public Map<String, Object> getSubject() {
        return subject;
    }

    public void setSubject(Map<String, Object> subject) {
        this.subject = subject == null ? new LinkedHashMap<>() : new LinkedHashMap<>(subject);
    }

    public Map<String, Object> getCredential() {
        return credential;
    }

    public void setCredential(Map<String, Object> credential) {
        this.credential = credential == null ? new LinkedHashMap<>() : new LinkedHashMap<>(credential);
    }
}
