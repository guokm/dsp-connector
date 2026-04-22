package org.tds.identityservice.api;

import java.util.Map;

public record StsTokenIssueRequest(
        String grantId,
        String credentialId,
        String participantId,
        String did,
        String partnerOrgId,
        String subjectOrgId,
        String requesterUserId,
        String requesterOrgId,
        String audience,
        String scope,
        Integer ttlMinutes,
        String businessRefType,
        String businessRefId,
        Map<String, Object> metadata) {
}
