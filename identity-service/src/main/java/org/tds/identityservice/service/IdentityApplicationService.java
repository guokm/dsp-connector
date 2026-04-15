package org.tds.identityservice.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.tds.identityservice.api.IdentityCredentialIssueRequest;
import org.tds.identityservice.api.IdentityProfileRequest;
import org.tds.identityservice.api.IdentityServiceStatusResponse;
import org.tds.identityservice.chain.BcosIdentityChainService;
import org.tds.identityservice.config.IdentityProperties;
import org.tds.identityservice.domain.IdentityCredentialRecord;
import org.tds.identityservice.domain.IdentityProfile;
import org.tds.identityservice.persistence.IdentityCredentialMapper;
import org.tds.identityservice.persistence.IdentityProfileMapper;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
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

    private final IdentityProperties identityProperties;
    private final IdentityProfileMapper identityProfileMapper;
    private final IdentityCredentialMapper identityCredentialMapper;
    private final BcosIdentityChainService chainService;
    private final ObjectMapper objectMapper;

    public IdentityApplicationService(IdentityProperties identityProperties,
            IdentityProfileMapper identityProfileMapper,
            IdentityCredentialMapper identityCredentialMapper,
            BcosIdentityChainService chainService) {
        this.identityProperties = identityProperties;
        this.identityProfileMapper = identityProfileMapper;
        this.identityCredentialMapper = identityCredentialMapper;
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
