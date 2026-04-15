package org.tds.identity;

import org.tds.identity.client.IdentityCredentialRecord;
import org.tds.identity.client.IdentityProfileRecord;
import org.tds.identity.client.IdentityServiceClient;
import org.tds.identity.model.DidDocument;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 统一把 participantId / DID / token claims 收敛为可校验的 DID 文档。
 */
public class ParticipantIdentityResolver {

    private final DidService didService;
    private final IdentityServiceClient identityServiceClient;
    private final Map<String, String> aliases;
    private final boolean preferChainIdentityConfigured;
    private final boolean allowServiceFallback;

    public ParticipantIdentityResolver(DidService didService, Map<String, String> aliases) {
        this(didService, null, aliases, false, true);
    }

    public ParticipantIdentityResolver(DidService didService, IdentityServiceClient identityServiceClient, Map<String, String> aliases) {
        this(didService, identityServiceClient, aliases, false, true);
    }

    public ParticipantIdentityResolver(DidService didService,
            IdentityServiceClient identityServiceClient,
            Map<String, String> aliases,
            boolean preferChainIdentity,
            boolean allowServiceFallback) {
        this.didService = didService;
        this.identityServiceClient = identityServiceClient;
        this.aliases = aliases == null ? Map.of() : Map.copyOf(aliases);
        this.preferChainIdentityConfigured = preferChainIdentity;
        this.allowServiceFallback = allowServiceFallback;
    }

    public String resolveDid(String participantIdentity) {
        if (isDid(participantIdentity)) {
            return participantIdentity.trim();
        }
        return lookupAlias(participantIdentity);
    }

    public String resolveDid(String participantIdentity, Map<String, Object> claims) {
        var explicitDid = firstNonBlank(stringClaim(claims, "did"), stringClaim(claims, "participantDid"), stringClaim(claims, "consumerDid"));
        if (isDid(explicitDid)) {
            return explicitDid.trim();
        }

        var identity = firstNonBlank(participantIdentity, stringClaim(claims, "client_id"), stringClaim(claims, "clientId"));
        if (isDid(identity)) {
            return identity.trim();
        }
        return lookupAlias(identity);
    }

    public DidDocument resolveDocument(String participantIdentity) {
        return resolveDocumentByDid(resolveDid(participantIdentity));
    }

    public DidDocument resolveDocument(String participantIdentity, Map<String, Object> claims) {
        return resolveDocumentByDid(resolveDid(participantIdentity, claims));
    }

    public IdentityProfileRecord resolveProfile(String participantIdentity) {
        return resolveProfile(participantIdentity, Map.of());
    }

    public IdentityProfileRecord resolveProfile(String participantIdentity, Map<String, Object> claims) {
        if (shouldPreferChainIdentity()) {
            var anchored = resolveAnchoredProfile(participantIdentity, claims);
            if (anchored != null) {
                return anchored;
            }
        }

        if (!allowServiceFallback || identityServiceClient == null || !identityServiceClient.isEnabled()) {
            return shouldPreferChainIdentity() ? resolveAnchoredProfile(participantIdentity, claims) : null;
        }

        var did = resolveDid(participantIdentity, claims);
        if (isDid(did)) {
            var didResult = identityServiceClient.getProfileByDid(did);
            if (didResult.succeeded()) {
                return didResult.getContent();
            }
        }

        var identity = firstNonBlank(participantIdentity, stringClaim(claims, "client_id"), stringClaim(claims, "clientId"));
        if (!identity.isBlank()) {
            var participantResult = identityServiceClient.getProfileByParticipantId(identity);
            if (participantResult.succeeded()) {
                return participantResult.getContent();
            }
        }
        return null;
    }

    public IdentityCredentialRecord resolveActiveCredential(String participantIdentity, Map<String, Object> claims) {
        if (shouldPreferChainIdentity()) {
            var anchored = resolveAnchoredCredential(participantIdentity, claims);
            if (anchored != null) {
                return anchored;
            }
        }

        if (!allowServiceFallback || identityServiceClient == null || !identityServiceClient.isEnabled()) {
            return shouldPreferChainIdentity() ? resolveAnchoredCredential(participantIdentity, claims) : null;
        }

        var did = resolveDid(participantIdentity, claims);
        var participantId = firstNonBlank(participantIdentity, stringClaim(claims, "client_id"), stringClaim(claims, "clientId"));
        var result = identityServiceClient.getLatestActiveCredential(did, participantId);
        return result.succeeded() ? result.getContent() : null;
    }

    public String resolveIdentityField(String fieldName, String participantIdentity, Map<String, Object> claims) {
        if (fieldName == null || fieldName.isBlank()) {
            return "";
        }

        if (shouldPreferChainIdentity()) {
            var document = resolveDocument(participantIdentity, claims);
            var value = resolveIdentityFieldFromDocument(fieldName, document);
            if (!value.isBlank()) {
                return value;
            }
        }

        var profile = resolveProfile(participantIdentity, claims);
        if (profile != null) {
            var value = profile.getIdentityFields().get(fieldName);
            if (value != null && !String.valueOf(value).isBlank()) {
                return String.valueOf(value).trim();
            }
            value = profile.getCredentialSubject().get(fieldName);
            if (value != null && !String.valueOf(value).isBlank()) {
                return String.valueOf(value).trim();
            }
            if ("organizationId".equals(fieldName)) {
                return firstNonBlank(profile.getOrganizationId());
            }
            if ("identityType".equals(fieldName)) {
                return firstNonBlank(profile.getIdentityType());
            }
        }
        return "";
    }

    public static Map<String, String> parseAliases(String raw) {
        if (raw == null || raw.isBlank()) {
            return Map.of();
        }

        var aliases = new LinkedHashMap<String, String>();
        for (var entry : raw.split("[,\\n]+")) {
            var normalized = entry == null ? "" : entry.trim();
            if (normalized.isBlank()) {
                continue;
            }
            var separator = normalized.indexOf('=');
            if (separator <= 0 || separator == normalized.length() - 1) {
                continue;
            }
            var key = normalized.substring(0, separator).trim();
            var value = normalized.substring(separator + 1).trim();
            if (!key.isBlank() && !value.isBlank()) {
                aliases.put(key, value);
            }
        }
        return Collections.unmodifiableMap(aliases);
    }

    private DidDocument resolveDocumentByDid(String did) {
        if (didService == null || did == null || did.isBlank()) {
            return null;
        }
        var result = didService.resolve(did);
        return result.succeeded() ? result.getContent() : null;
    }

    private String lookupAlias(String identity) {
        if (identity == null || identity.isBlank()) {
            return "";
        }
        return aliases.getOrDefault(identity.trim(), "");
    }

    private String stringClaim(Map<String, Object> claims, String key) {
        if (claims == null || key == null || key.isBlank()) {
            return "";
        }
        var value = claims.get(key);
        return value == null ? "" : String.valueOf(value).trim();
    }

    private boolean isDid(String value) {
        return value != null && value.trim().startsWith("did:");
    }

    private String firstNonBlank(String... values) {
        if (values == null) {
            return "";
        }
        for (var value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return "";
    }

    private IdentityProfileRecord resolveAnchoredProfile(String participantIdentity, Map<String, Object> claims) {
        var document = resolveDocument(participantIdentity, claims);
        if (document == null || !hasAnchoredIdentity(document)) {
            return null;
        }

        var profile = new IdentityProfileRecord();
        profile.setIdentityId(firstNonBlank(document.getDid(), document.getParticipantId()));
        profile.setParticipantId(firstNonBlank(document.getParticipantId(), participantIdentity));
        profile.setDid(firstNonBlank(document.getDid()));
        profile.setDisplayName(firstNonBlank(document.getDisplayName(), document.getDid()));
        profile.setOrganizationId(firstNonBlank(document.getOrganizationId()));
        profile.setOrganizationName(firstNonBlank(document.getOrganizationName()));
        profile.setIdentityType(firstNonBlank(document.getIdentityType(), "CONNECTOR"));
        profile.setServiceEndpoint(firstNonBlank(document.getServiceEndpoint()));
        profile.setIssuerDid(firstNonBlank(document.getIssuerDid()));
        profile.setStatus(firstNonBlank(document.getIdentityStatus(), document.isActive() ? "ACTIVE" : "DISABLED"));
        profile.setIdentityFields(document.getIdentityFields());
        profile.setCredentialSubject(buildCredentialSubject(document));
        profile.setCreateTime(firstNonBlank(document.getCreated()));
        profile.setUpdateTime(firstNonBlank(document.getUpdated()));
        return profile;
    }

    private IdentityCredentialRecord resolveAnchoredCredential(String participantIdentity, Map<String, Object> claims) {
        var document = resolveDocument(participantIdentity, claims);
        if (document == null || !hasAnchoredCredential(document)) {
            return null;
        }

        var credential = new IdentityCredentialRecord();
        credential.setCredentialId(firstNonBlank(document.getCredentialId()));
        credential.setIdentityId(firstNonBlank(document.getDid(), document.getParticipantId()));
        credential.setParticipantId(firstNonBlank(document.getParticipantId(), participantIdentity));
        credential.setDid(firstNonBlank(document.getDid()));
        credential.setIssuerDid(firstNonBlank(document.getIssuerDid()));
        credential.setIssuerName("CHAIN_ANCHORED");
        credential.setCredentialType(firstNonBlank(document.getCredentialType(), "TdsIdentityCredential"));
        credential.setVcFormat("CHAIN_ANCHORED_DID");
        credential.setCredentialStatus(firstNonBlank(document.getCredentialStatus(), "ISSUED"));
        credential.setCredentialHash(firstNonBlank(document.getCredentialHash()));
        credential.setIssuedAt(firstNonBlank(document.getCredentialIssuedAt(), document.getUpdated()));
        credential.setIdentityFields(document.getIdentityFields());
        credential.setSubject(buildCredentialSubject(document));
        credential.setCredential(Map.of(
                "id", firstNonBlank(document.getCredentialId()),
                "issuer", firstNonBlank(document.getIssuerDid()),
                "hash", firstNonBlank(document.getCredentialHash()),
                "source", "CHAIN_DID_DOCUMENT"
        ));
        credential.setCreateTime(firstNonBlank(document.getCreated()));
        credential.setUpdateTime(firstNonBlank(document.getUpdated()));
        return credential;
    }

    private boolean hasAnchoredIdentity(DidDocument document) {
        return document != null && (!firstNonBlank(document.getParticipantId()).isBlank()
                || !firstNonBlank(document.getDisplayName()).isBlank()
                || !firstNonBlank(document.getIdentityType()).isBlank()
                || !firstNonBlank(document.getIssuerDid()).isBlank()
                || !document.getIdentityFields().isEmpty());
    }

    private boolean hasAnchoredCredential(DidDocument document) {
        return document != null && (!firstNonBlank(document.getCredentialId()).isBlank()
                || !firstNonBlank(document.getCredentialHash()).isBlank()
                || !firstNonBlank(document.getCredentialStatus()).isBlank()
                || !firstNonBlank(document.getCredentialType()).isBlank());
    }

    private String resolveIdentityFieldFromDocument(String fieldName, DidDocument document) {
        if (document == null) {
            return "";
        }
        if (document.getIdentityFields() != null) {
            var value = document.getIdentityFields().get(fieldName);
            if (value != null && !String.valueOf(value).isBlank()) {
                return String.valueOf(value).trim();
            }
        }
        return switch (fieldName) {
            case "industry" -> firstNonBlank(document.getIndustry());
            case "organizationId" -> firstNonBlank(document.getOrganizationId());
            case "identityType" -> firstNonBlank(document.getIdentityType());
            case "participantId" -> firstNonBlank(document.getParticipantId());
            case "displayName" -> firstNonBlank(document.getDisplayName());
            default -> "";
        };
    }

    private Map<String, Object> buildCredentialSubject(DidDocument document) {
        var subject = new LinkedHashMap<String, Object>();
        subject.put("id", firstNonBlank(document.getDid(), document.getParticipantId()));
        subject.put("participantId", firstNonBlank(document.getParticipantId()));
        subject.put("did", firstNonBlank(document.getDid()));
        subject.put("displayName", firstNonBlank(document.getDisplayName()));
        subject.put("organizationId", firstNonBlank(document.getOrganizationId()));
        subject.put("organizationName", firstNonBlank(document.getOrganizationName()));
        subject.put("identityType", firstNonBlank(document.getIdentityType()));
        subject.put("serviceEndpoint", firstNonBlank(document.getServiceEndpoint()));
        if (document.getIdentityFields() != null) {
            subject.putAll(document.getIdentityFields());
        }
        return subject;
    }

    private boolean shouldPreferChainIdentity() {
        if (!preferChainIdentityConfigured) {
            return false;
        }
        if (didService == null || !didService.isReady()) {
            return false;
        }
        if (identityServiceClient == null || !identityServiceClient.isEnabled()) {
            return true;
        }
        try {
            var statusResult = identityServiceClient.getStatus();
            if (statusResult.succeeded()) {
                var status = statusResult.getContent();
                return status != null && status.isAnchorOnChain() && (status.isChainReady() || status.isChainEnabled());
            }
        } catch (Exception ignored) {
            // 身份服务临时不可达时，回退到本地配置，保证策略和谈判仍有确定行为。
        }
        return preferChainIdentityConfigured;
    }
}
