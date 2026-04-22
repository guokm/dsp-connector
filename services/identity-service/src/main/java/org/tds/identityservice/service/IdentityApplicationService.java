package org.tds.identityservice.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.tds.identityservice.api.IdentityCredentialIssueRequest;
import org.tds.identityservice.api.IdentityProfileRequest;
import org.tds.identityservice.api.IdentityServiceStatusResponse;
import org.tds.identityservice.api.StsAccessGrantResponse;
import org.tds.identityservice.api.StsTokenIntrospectRequest;
import org.tds.identityservice.api.StsTokenIntrospectionResponse;
import org.tds.identityservice.api.StsTokenIssueRequest;
import org.tds.identityservice.api.StsTokenResponse;
import org.tds.identityservice.api.StsTokenRevokeRequest;
import org.tds.identityservice.chain.BcosIdentityChainService;
import org.tds.identityservice.config.IdentityProperties;
import org.tds.identityservice.domain.IdentityCredentialRecord;
import org.tds.identityservice.domain.IdentityProfile;
import org.tds.identityservice.domain.StsAccessGrantRecord;
import org.tds.identityservice.persistence.IdentityCredentialMapper;
import org.tds.identityservice.persistence.IdentityProfileMapper;
import org.tds.identityservice.persistence.StsAccessGrantMapper;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class IdentityApplicationService {
    private static final String STATUS_ACTIVE = "ACTIVE";
    private static final String STATUS_ISSUED = "ISSUED";
    private static final String STATUS_REVOKED = "REVOKED";
    private static final String STATUS_EXPIRED = "EXPIRED";
    private static final String TOKEN_TYPE_BEARER = "Bearer";

    private final IdentityProperties identityProperties;
    private final IdentityProfileMapper identityProfileMapper;
    private final IdentityCredentialMapper identityCredentialMapper;
    private final StsAccessGrantMapper stsAccessGrantMapper;
    private final BcosIdentityChainService chainService;
    private final ObjectMapper objectMapper;

    public IdentityApplicationService(IdentityProperties identityProperties,
            IdentityProfileMapper identityProfileMapper,
            IdentityCredentialMapper identityCredentialMapper,
            StsAccessGrantMapper stsAccessGrantMapper,
            BcosIdentityChainService chainService) {
        this.identityProperties = identityProperties;
        this.identityProfileMapper = identityProfileMapper;
        this.identityCredentialMapper = identityCredentialMapper;
        this.stsAccessGrantMapper = stsAccessGrantMapper;
        this.chainService = chainService;
        this.objectMapper = new ObjectMapper().findAndRegisterModules();
    }

    public boolean isEnabled() {
        return identityProperties.isEnabled();
    }

    public IdentityServiceStatusResponse status() {
        var response = new IdentityServiceStatusResponse();
        response.setService("TDS Identity Issuer");
        response.setEnabled(isEnabled());
        response.setReady(isEnabled() && (!chainService.isAnchorOnChain() || chainService.isReady()));
        response.setIssuerDid(identityProperties.getIssuerDid());
        response.setIssuerName(identityProperties.getIssuerName());
        response.setProtocolMode(identityProperties.getProtocolMode());
        response.setChainEnabled(chainService.isChainEnabled());
        response.setChainReady(chainService.isReady());
        response.setAnchorOnChain(chainService.isAnchorOnChain());
        response.setChainSourceMode(chainService.isAnchorOnChain() ? "CHAIN" : "SERVICE");
        response.setPeer(chainService.getPeer());
        response.setGroup(chainService.getGroup());
        response.setDidRegistryAddress(chainService.getDidRegistryAddress());
        response.setLastError(chainService.getLastError());
        response.setSupportedFormats(identityProperties.supportedFormatList());
        response.setSupportedCredentialTypes(identityProperties.supportedCredentialTypeList());
        response.setMessage(chainService.isAnchorOnChain()
                ? "Identity profiles and credentials are anchored into DID documents on chain; connector validation should resolve identity from chain first."
                : "Identity profiles and VC payloads are issued by this service; connector validation should query this service when chain anchoring is disabled.");
        return response;
    }

    @Transactional
    public IdentityProfile upsertProfile(IdentityProfileRequest request) {
        requireEnabled();
        if (request == null || blank(request.getIdentityId())) {
            throw new IllegalArgumentException("identityId is required");
        }
        if (blank(request.getDid()) && blank(request.getParticipantId())) {
            throw new IllegalArgumentException("did or participantId is required");
        }

        var now = Instant.now().toString();
        var existing = findExistingProfile(request);
        var profile = existing != null ? existing : new IdentityProfile();
        if (existing == null) {
            profile.setCreateTime(now);
        }

        profile.setIdentityId(firstNonBlank(request.getIdentityId(), profile.getIdentityId()));
        profile.setParticipantId(firstNonBlank(request.getParticipantId(), profile.getParticipantId()));
        profile.setDid(firstNonBlank(request.getDid(), profile.getDid()));
        profile.setDisplayName(firstNonBlank(request.getDisplayName(), profile.getDisplayName(), profile.getIdentityId()));
        profile.setOrganizationId(firstNonBlank(request.getOrganizationId(), profile.getOrganizationId()));
        profile.setOrganizationName(firstNonBlank(request.getOrganizationName(), profile.getOrganizationName()));
        profile.setIdentityType(firstNonBlank(request.getIdentityType(), profile.getIdentityType(), "CONNECTOR"));
        profile.setServiceEndpoint(firstNonBlank(request.getServiceEndpoint(), profile.getServiceEndpoint()));
        profile.setIssuerDid(firstNonBlank(request.getIssuerDid(), profile.getIssuerDid(), identityProperties.getIssuerDid()));
        profile.setStatus(firstNonBlank(request.getStatus(), profile.getStatus(), STATUS_ACTIVE));

        var identityFields = new LinkedHashMap<String, Object>();
        if (existing != null) {
            identityFields.putAll(existing.getIdentityFields());
        }
        identityFields.putAll(copyMap(request.getIdentityFields()));
        profile.setIdentityFields(identityFields);
        profile.setCredentialSubject(buildCredentialSubject(profile, identityFields));
        profile.setIdentityFieldsJson(writeJson(profile.getIdentityFields()));
        profile.setCredentialSubjectJson(writeJson(profile.getCredentialSubject()));
        profile.setUpdateTime(now);

        if (chainService.isAnchorOnChain() && blank(profile.getDid())) {
            throw new IllegalArgumentException("did is required when identity chain anchoring is enabled");
        }

        if (existing == null) {
            identityProfileMapper.insert(profile);
        } else {
            identityProfileMapper.updateById(profile);
        }
        var hydrated = hydrateProfile(profile);
        ensureProfileAnchored(hydrated);
        return hydrated;
    }

    public IdentityProfile findProfile(String identityId) {
        requireEnabled();
        return hydrateProfile(identityProfileMapper.findByIdentityId(identityId));
    }

    public IdentityProfile findProfileByDid(String did) {
        requireEnabled();
        return hydrateProfile(identityProfileMapper.findByDid(did));
    }

    public IdentityProfile findProfileByParticipantId(String participantId) {
        requireEnabled();
        return hydrateProfile(identityProfileMapper.findByParticipantId(participantId));
    }

    public int countProfiles(String participantId, String did, String identityType, String status) {
        requireEnabled();
        return identityProfileMapper.countRecent(firstNonBlank(participantId), firstNonBlank(did),
                firstNonBlank(identityType), firstNonBlank(status));
    }

    public List<IdentityProfile> findProfiles(String participantId, String did, String identityType, String status, int offset, int limit) {
        requireEnabled();
        return identityProfileMapper.findRecent(firstNonBlank(participantId), firstNonBlank(did),
                firstNonBlank(identityType), firstNonBlank(status), Math.max(0, offset), Math.max(1, limit)).stream()
                .map(this::hydrateProfile)
                .toList();
    }

    @Transactional
    public IdentityCredentialRecord issueCredential(IdentityCredentialIssueRequest request) {
        requireEnabled();
        if (request == null) {
            throw new IllegalArgumentException("identity credential request is required");
        }

        var profile = resolveProfileForCredential(request);
        if (profile == null) {
            throw new IllegalArgumentException("no identity profile found for identityId / did / participantId");
        }
        if (!STATUS_ACTIVE.equalsIgnoreCase(firstNonBlank(profile.getStatus(), STATUS_ACTIVE))) {
            throw new IllegalArgumentException("identity profile is not active: " + profile.getIdentityId());
        }

        var issuedAt = Instant.now().toString();
        var credential = new IdentityCredentialRecord();
        credential.setCredentialId(firstNonBlank(request.getCredentialId(), "vc-" + UUID.randomUUID()));
        credential.setIdentityId(profile.getIdentityId());
        credential.setParticipantId(firstNonBlank(profile.getParticipantId()));
        credential.setDid(firstNonBlank(profile.getDid()));
        credential.setIssuerDid(firstNonBlank(request.getIssuerDid(), profile.getIssuerDid(), identityProperties.getIssuerDid()));
        credential.setIssuerName(identityProperties.getIssuerName());
        credential.setCredentialType(firstNonBlank(request.getCredentialType(), "TdsIdentityCredential"));
        credential.setVcFormat(firstNonBlank(request.getVcFormat(), "JSON_LD_VC"));
        credential.setCredentialStatus(STATUS_ISSUED);
        credential.setIdentityFields(copyMap(profile.getIdentityFields()));
        credential.setSubject(buildCredentialSubject(profile, mergeMaps(profile.getIdentityFields(), request.getAdditionalClaims())));
        credential.setCredential(buildCredentialDocument(credential, request, profile, issuedAt));
        credential.setIdentityFieldsJson(writeJson(credential.getIdentityFields()));
        credential.setSubjectJson(writeJson(credential.getSubject()));
        credential.setCredentialJson(writeJson(credential.getCredential()));
        credential.setCredentialHash(sha256Hex(credential.getCredentialJson()));
        credential.setIssuedAt(issuedAt);
        credential.setExpirationDate(firstNonBlank(request.getExpirationDate()));
        credential.setRevokedAt("");
        credential.setRevocationReason("");
        credential.setCreateTime(issuedAt);
        credential.setUpdateTime(issuedAt);
        identityCredentialMapper.insert(credential);
        var hydrated = hydrateCredential(credential);
        ensureCredentialAnchored(profile, hydrated);
        return hydrated;
    }

    public IdentityCredentialRecord findCredential(String credentialId) {
        requireEnabled();
        return hydrateCredential(identityCredentialMapper.findByCredentialId(credentialId));
    }

    public IdentityCredentialRecord findLatestActiveCredential(String did, String participantId) {
        requireEnabled();
        return hydrateCredential(identityCredentialMapper.findLatestActive(firstNonBlank(did), firstNonBlank(participantId)));
    }

    public int countCredentials(String identityId, String participantId, String did, String credentialStatus) {
        requireEnabled();
        return identityCredentialMapper.countRecent(firstNonBlank(identityId), firstNonBlank(participantId),
                firstNonBlank(did), firstNonBlank(credentialStatus));
    }

    public List<IdentityCredentialRecord> findCredentials(String identityId, String participantId, String did, String credentialStatus,
            int offset, int limit) {
        requireEnabled();
        return identityCredentialMapper.findRecent(firstNonBlank(identityId), firstNonBlank(participantId),
                firstNonBlank(did), firstNonBlank(credentialStatus), Math.max(0, offset), Math.max(1, limit)).stream()
                .map(this::hydrateCredential)
                .toList();
    }

    @Transactional
    public IdentityCredentialRecord revokeCredential(String credentialId, String reason) {
        requireEnabled();
        var record = identityCredentialMapper.findByCredentialId(credentialId);
        if (record == null) {
            return null;
        }
        var revokedAt = Instant.now().toString();
        identityCredentialMapper.updateStatus(credentialId, STATUS_REVOKED, revokedAt, firstNonBlank(reason), revokedAt);
        var hydrated = hydrateCredential(identityCredentialMapper.findByCredentialId(credentialId));
        IdentityProfile profile = null;
        if (hydrated != null) {
            var lookup = new IdentityCredentialIssueRequest();
            lookup.setIdentityId(hydrated.getIdentityId());
            lookup.setParticipantId(hydrated.getParticipantId());
            lookup.setDid(hydrated.getDid());
            profile = resolveProfileForCredential(lookup);
        }
        if (profile != null && hydrated != null) {
            ensureCredentialAnchored(profile, hydrated);
        }
        return hydrated;
    }

    @Transactional
    public StsTokenResponse issueStsToken(StsTokenIssueRequest request) {
        requireEnabled();
        if (request == null) {
            throw new IllegalArgumentException("sts token issue request is required");
        }
        if (blank(request.audience())) {
            throw new IllegalArgumentException("audience is required");
        }

        var credential = resolveCredentialForSts(request);
        validateCredentialForSts(credential);

        var issuedAt = Instant.now();
        var ttl = request.ttlMinutes() == null || request.ttlMinutes() <= 0 ? 60 : request.ttlMinutes();
        var expiresAt = issuedAt.plusSeconds(Math.max(1, ttl) * 60L);
        var accessToken = "sts_" + UUID.randomUUID().toString().replace("-", "")
                + UUID.randomUUID().toString().replace("-", "");
        var tokenHash = sha256Hex(accessToken);

        var grant = new StsAccessGrantRecord();
        grant.setGrantId(firstNonBlank(request.grantId(), "sts-" + UUID.randomUUID().toString().substring(0, 8)));
        grant.setCredentialId(firstNonBlank(credential.getCredentialId()));
        grant.setIdentityId(firstNonBlank(credential.getIdentityId()));
        grant.setParticipantId(firstNonBlank(credential.getParticipantId()));
        grant.setSubjectDid(firstNonBlank(credential.getDid()));
        grant.setIssuerDid(firstNonBlank(credential.getIssuerDid()));
        grant.setPartnerOrgId(firstNonBlank(request.partnerOrgId()));
        grant.setSubjectOrgId(firstNonBlank(request.subjectOrgId()));
        grant.setRequesterUserId(firstNonBlank(request.requesterUserId()));
        grant.setRequesterOrgId(firstNonBlank(request.requesterOrgId()));
        grant.setAudience(firstNonBlank(request.audience()));
        grant.setScope(firstNonBlank(request.scope(), "tds:read"));
        grant.setTokenType(TOKEN_TYPE_BEARER);
        grant.setTokenHash(tokenHash);
        grant.setTokenFingerprint(tokenHash.length() > 12 ? tokenHash.substring(0, 12) : tokenHash);
        grant.setBusinessRefType(firstNonBlank(request.businessRefType()));
        grant.setBusinessRefId(firstNonBlank(request.businessRefId()));
        grant.setMetadata(request.metadata());
        grant.setMetadataJson(writeJson(grant.getMetadata()));
        grant.setStatus(STATUS_ACTIVE);
        grant.setIssuedAt(issuedAt.toString());
        grant.setExpiresAt(expiresAt.toString());
        grant.setRevokedAt("");
        grant.setRevocationReason("");
        grant.setCreateTime(issuedAt.toString());
        grant.setUpdateTime(issuedAt.toString());
        stsAccessGrantMapper.insert(grant);

        return new StsTokenResponse(
                grant.getGrantId(),
                accessToken,
                grant.getTokenFingerprint(),
                grant.getTokenType(),
                grant.getCredentialId(),
                grant.getSubjectDid(),
                grant.getPartnerOrgId(),
                grant.getAudience(),
                grant.getScope(),
                grant.getBusinessRefType(),
                grant.getBusinessRefId(),
                grant.getIssuedAt(),
                grant.getExpiresAt());
    }

    public StsTokenIntrospectionResponse introspectStsToken(StsTokenIntrospectRequest request) {
        requireEnabled();
        var token = request == null ? "" : normalizeBearerToken(request.token());
        if (blank(token)) {
            return inactive("missing_token");
        }
        var grant = hydrateStsGrant(stsAccessGrantMapper.findByTokenHash(sha256Hex(token)));
        if (grant == null) {
            return inactive("token_not_found");
        }
        if (!STATUS_ACTIVE.equalsIgnoreCase(firstNonBlank(grant.getStatus()))) {
            return inactive(grant, "token_" + firstNonBlank(grant.getStatus(), "inactive").toLowerCase());
        }
        if (isExpired(grant.getExpiresAt())) {
            expireGrant(grant);
            grant.setStatus(STATUS_EXPIRED);
            return inactive(grant, "token_expired");
        }
        if (request != null && !blank(request.audience()) && !request.audience().equals(grant.getAudience())) {
            return inactive(grant, "audience_mismatch");
        }
        if (request != null && !scopeCovers(grant.getScope(), request.scope())) {
            return inactive(grant, "scope_insufficient");
        }
        var credential = identityCredentialMapper.findByCredentialId(grant.getCredentialId());
        if (!isCredentialUsable(credential)) {
            return inactive(grant, "credential_inactive");
        }
        return active(grant);
    }

    @Transactional
    public StsAccessGrantResponse revokeStsToken(StsTokenRevokeRequest request) {
        requireEnabled();
        if (request == null || (blank(request.grantId()) && blank(request.token()))) {
            throw new IllegalArgumentException("grantId or token is required");
        }
        var grant = !blank(request.grantId())
                ? stsAccessGrantMapper.findByGrantId(request.grantId())
                : stsAccessGrantMapper.findByTokenHash(sha256Hex(normalizeBearerToken(request.token())));
        if (grant == null) {
            return null;
        }
        var now = Instant.now().toString();
        stsAccessGrantMapper.updateStatusByGrantId(grant.getGrantId(), STATUS_REVOKED, now,
                firstNonBlank(request.reason(), "manual revoke"), now);
        return findStsGrant(grant.getGrantId());
    }

    public StsAccessGrantResponse findStsGrant(String grantId) {
        requireEnabled();
        return toStsGrantResponse(hydrateStsGrant(stsAccessGrantMapper.findByGrantId(grantId)));
    }

    public Map<String, Object> findStsGrants(String partnerOrgId, String credentialId, String subjectDid,
            String status, String businessRefId, int offset, int limit) {
        requireEnabled();
        var normalizedOffset = Math.max(0, offset);
        var normalizedLimit = Math.max(1, limit);
        var total = stsAccessGrantMapper.countRecent(
                firstNonBlank(partnerOrgId),
                firstNonBlank(credentialId),
                firstNonBlank(subjectDid),
                firstNonBlank(status),
                firstNonBlank(businessRefId));
        var items = stsAccessGrantMapper.findRecent(
                        firstNonBlank(partnerOrgId),
                        firstNonBlank(credentialId),
                        firstNonBlank(subjectDid),
                        firstNonBlank(status),
                        firstNonBlank(businessRefId),
                        normalizedOffset,
                        normalizedLimit)
                .stream()
                .map(this::hydrateStsGrant)
                .map(this::toStsGrantResponse)
                .toList();
        return Map.of(
                "partnerOrgId", firstNonBlank(partnerOrgId),
                "credentialId", firstNonBlank(credentialId),
                "subjectDid", firstNonBlank(subjectDid),
                "status", firstNonBlank(status),
                "businessRefId", firstNonBlank(businessRefId),
                "offset", normalizedOffset,
                "limit", normalizedLimit,
                "total", total,
                "items", items);
    }

    private IdentityProfile findExistingProfile(IdentityProfileRequest request) {
        var byIdentityId = identityProfileMapper.findByIdentityId(request.getIdentityId());
        if (byIdentityId != null) {
            return hydrateProfile(byIdentityId);
        }
        if (!blank(request.getDid())) {
            var byDid = identityProfileMapper.findByDid(request.getDid());
            if (byDid != null) {
                return hydrateProfile(byDid);
            }
        }
        if (!blank(request.getParticipantId())) {
            var byParticipantId = identityProfileMapper.findByParticipantId(request.getParticipantId());
            if (byParticipantId != null) {
                return hydrateProfile(byParticipantId);
            }
        }
        return null;
    }

    private IdentityProfile resolveProfileForCredential(IdentityCredentialIssueRequest request) {
        if (!blank(request.getIdentityId())) {
            var profile = findProfile(request.getIdentityId());
            if (profile != null) {
                return profile;
            }
        }
        if (!blank(request.getDid())) {
            var profile = findProfileByDid(request.getDid());
            if (profile != null) {
                return profile;
            }
        }
        if (!blank(request.getParticipantId())) {
            return findProfileByParticipantId(request.getParticipantId());
        }
        return null;
    }

    private IdentityCredentialRecord resolveCredentialForSts(StsTokenIssueRequest request) {
        IdentityCredentialRecord credential = null;
        if (!blank(request.credentialId())) {
            credential = identityCredentialMapper.findByCredentialId(request.credentialId());
        }
        if (credential == null) {
            credential = identityCredentialMapper.findLatestActive(firstNonBlank(request.did()), firstNonBlank(request.participantId()));
        }
        if (credential == null) {
            throw new IllegalArgumentException("no active credential found for STS issue request");
        }
        return hydrateCredential(credential);
    }

    private void validateCredentialForSts(IdentityCredentialRecord credential) {
        if (!isCredentialUsable(credential)) {
            throw new IllegalArgumentException("credential is not usable for STS issue: "
                    + (credential == null ? "" : credential.getCredentialId()));
        }
    }

    private boolean isCredentialUsable(IdentityCredentialRecord credential) {
        return credential != null
                && STATUS_ISSUED.equalsIgnoreCase(firstNonBlank(credential.getCredentialStatus(), STATUS_ISSUED))
                && blank(credential.getRevokedAt())
                && !isExpired(credential.getExpirationDate());
    }

    private Map<String, Object> buildCredentialSubject(IdentityProfile profile, Map<String, Object> identityFields) {
        var subject = new LinkedHashMap<String, Object>();
        subject.put("id", firstNonBlank(profile.getDid(), profile.getParticipantId(), profile.getIdentityId()));
        subject.put("identityId", firstNonBlank(profile.getIdentityId()));
        subject.put("participantId", firstNonBlank(profile.getParticipantId()));
        subject.put("did", firstNonBlank(profile.getDid()));
        subject.put("displayName", firstNonBlank(profile.getDisplayName()));
        subject.put("organizationId", firstNonBlank(profile.getOrganizationId()));
        subject.put("organizationName", firstNonBlank(profile.getOrganizationName()));
        subject.put("identityType", firstNonBlank(profile.getIdentityType()));
        subject.put("serviceEndpoint", firstNonBlank(profile.getServiceEndpoint()));
        subject.putAll(copyMap(identityFields));
        return subject;
    }

    private Map<String, Object> buildCredentialDocument(IdentityCredentialRecord credential,
            IdentityCredentialIssueRequest request,
            IdentityProfile profile,
            String issuedAt) {
        var body = new LinkedHashMap<String, Object>();
        body.put("@context", List.of("https://www.w3.org/2018/credentials/v1", "https://w3id.org/tds/credentials/v1"));
        body.put("id", credential.getCredentialId());
        body.put("type", List.of("VerifiableCredential", credential.getCredentialType()));
        body.put("issuer", Map.of("id", credential.getIssuerDid(), "name", identityProperties.getIssuerName()));
        body.put("issuanceDate", issuedAt);
        if (!blank(request.getExpirationDate())) {
            body.put("expirationDate", request.getExpirationDate());
        }
        body.put("credentialSubject", List.of(buildCredentialSubject(profile, mergeMaps(profile.getIdentityFields(), request.getAdditionalClaims()))));
        body.put("tdsMetadata", Map.of(
                "participantId", firstNonBlank(profile.getParticipantId()),
                "did", firstNonBlank(profile.getDid()),
                "identityType", firstNonBlank(profile.getIdentityType()),
                "vcFormat", firstNonBlank(request.getVcFormat(), credential.getVcFormat()),
                "protocolMode", identityProperties.getProtocolMode()
        ));
        return body;
    }

    private IdentityProfile hydrateProfile(IdentityProfile profile) {
        if (profile == null) {
            return null;
        }
        profile.setIdentityFields(readJsonMap(profile.getIdentityFieldsJson()));
        profile.setCredentialSubject(readJsonMap(profile.getCredentialSubjectJson()));
        return profile;
    }

    private IdentityCredentialRecord hydrateCredential(IdentityCredentialRecord record) {
        if (record == null) {
            return null;
        }
        record.setIdentityFields(readJsonMap(record.getIdentityFieldsJson()));
        record.setSubject(readJsonMap(record.getSubjectJson()));
        record.setCredential(readJsonMap(record.getCredentialJson()));
        return record;
    }

    private StsAccessGrantRecord hydrateStsGrant(StsAccessGrantRecord record) {
        if (record == null) {
            return null;
        }
        record.setMetadata(readJsonMap(record.getMetadataJson()));
        return record;
    }

    private StsAccessGrantResponse toStsGrantResponse(StsAccessGrantRecord record) {
        if (record == null) {
            return null;
        }
        return new StsAccessGrantResponse(
                record.getGrantId(),
                record.getCredentialId(),
                record.getIdentityId(),
                record.getParticipantId(),
                record.getSubjectDid(),
                record.getIssuerDid(),
                record.getPartnerOrgId(),
                record.getSubjectOrgId(),
                record.getRequesterUserId(),
                record.getRequesterOrgId(),
                record.getAudience(),
                record.getScope(),
                record.getTokenType(),
                record.getTokenFingerprint(),
                record.getBusinessRefType(),
                record.getBusinessRefId(),
                record.getStatus(),
                record.getIssuedAt(),
                record.getExpiresAt(),
                record.getRevokedAt(),
                record.getRevocationReason(),
                record.getCreateTime(),
                record.getUpdateTime(),
                record.getMetadata());
    }

    private StsTokenIntrospectionResponse active(StsAccessGrantRecord record) {
        return toIntrospection(record, true, "active");
    }

    private StsTokenIntrospectionResponse inactive(String reason) {
        return new StsTokenIntrospectionResponse(false, reason, "", "", "", "", "", "", "", "",
                "", "", "", "", "", "", "", "", "", "", Map.of());
    }

    private StsTokenIntrospectionResponse inactive(StsAccessGrantRecord record, String reason) {
        return toIntrospection(record, false, reason);
    }

    private StsTokenIntrospectionResponse toIntrospection(StsAccessGrantRecord record, boolean active, String reason) {
        return new StsTokenIntrospectionResponse(
                active,
                reason,
                record.getGrantId(),
                record.getTokenType(),
                record.getCredentialId(),
                record.getIdentityId(),
                record.getParticipantId(),
                record.getSubjectDid(),
                record.getIssuerDid(),
                record.getPartnerOrgId(),
                record.getSubjectOrgId(),
                record.getRequesterUserId(),
                record.getRequesterOrgId(),
                record.getAudience(),
                record.getScope(),
                record.getBusinessRefType(),
                record.getBusinessRefId(),
                record.getIssuedAt(),
                record.getExpiresAt(),
                record.getStatus(),
                record.getMetadata());
    }

    private Map<String, Object> readJsonMap(String raw) {
        if (blank(raw)) {
            return new LinkedHashMap<>();
        }
        try {
            return objectMapper.readValue(raw, new TypeReference<LinkedHashMap<String, Object>>() {
            });
        } catch (Exception exception) {
            return new LinkedHashMap<>();
        }
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value == null ? Map.of() : value);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Failed to serialize identity payload", exception);
        }
    }

    private String sha256Hex(String raw) {
        try {
            var digest = MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (Exception exception) {
            return "";
        }
    }

    private Map<String, Object> copyMap(Map<String, Object> source) {
        return source == null ? new LinkedHashMap<>() : new LinkedHashMap<>(source);
    }

    private Map<String, Object> mergeMaps(Map<String, Object> first, Map<String, Object> second) {
        var merged = new LinkedHashMap<String, Object>();
        merged.putAll(copyMap(first));
        merged.putAll(copyMap(second));
        return merged;
    }

    private void requireEnabled() {
        if (!isEnabled()) {
            throw new IllegalStateException("Identity service is disabled");
        }
    }

    private void expireGrant(StsAccessGrantRecord record) {
        if (record == null || blank(record.getGrantId())) {
            return;
        }
        var now = Instant.now().toString();
        stsAccessGrantMapper.updateStatusByGrantId(record.getGrantId(), STATUS_EXPIRED, "", "token expired", now);
    }

    private boolean scopeCovers(String grantedScope, String requiredScope) {
        if (blank(requiredScope)) {
            return true;
        }
        var granted = splitScope(grantedScope);
        if (granted.contains("*")) {
            return true;
        }
        for (var required : splitScope(requiredScope)) {
            if (!granted.contains(required)) {
                return false;
            }
        }
        return true;
    }

    private List<String> splitScope(String raw) {
        if (blank(raw)) {
            return List.of();
        }
        return List.of(raw.split("[,\\s]+")).stream()
                .map(String::trim)
                .filter(item -> !item.isBlank())
                .toList();
    }

    private boolean isExpired(String value) {
        if (blank(value)) {
            return false;
        }
        try {
            return Instant.parse(value).isBefore(Instant.now());
        } catch (Exception ignored) {
            try {
                return LocalDateTime.parse(value).toInstant(ZoneOffset.UTC).isBefore(Instant.now());
            } catch (Exception ignoredAgain) {
                return false;
            }
        }
    }

    private String normalizeBearerToken(String token) {
        var normalized = firstNonBlank(token);
        return normalized.regionMatches(true, 0, "Bearer ", 0, "Bearer ".length())
                ? normalized.substring("Bearer ".length()).trim()
                : normalized;
    }

    private void ensureProfileAnchored(IdentityProfile profile) {
        if (!chainService.isAnchorOnChain()) {
            return;
        }
        var result = chainService.anchorProfile(profile);
        if (!result.anchored()) {
            throw new IllegalStateException("Failed to anchor identity profile on chain: " + result.errorDetail());
        }
    }

    private void ensureCredentialAnchored(IdentityProfile profile, IdentityCredentialRecord credential) {
        if (!chainService.isAnchorOnChain()) {
            return;
        }
        var result = chainService.anchorCredential(profile, credential);
        if (!result.anchored()) {
            throw new IllegalStateException("Failed to anchor identity credential on chain: " + result.errorDetail());
        }
    }

    private String firstNonBlank(String... values) {
        if (values == null) {
            return "";
        }
        for (var value : values) {
            if (!blank(value)) {
                return value.trim();
            }
        }
        return "";
    }

    private boolean blank(String value) {
        return value == null || value.isBlank();
    }
}
