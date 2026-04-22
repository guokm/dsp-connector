package org.tds.identityservice.web;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.tds.identityservice.api.IdentityCredentialIssueRequest;
import org.tds.identityservice.api.IdentityCredentialRevokeRequest;
import org.tds.identityservice.api.IdentityProfileRequest;
import org.tds.identityservice.api.StsTokenIntrospectRequest;
import org.tds.identityservice.api.StsTokenIssueRequest;
import org.tds.identityservice.api.StsTokenRevokeRequest;
import org.tds.identityservice.service.IdentityApplicationService;

import java.util.Map;

@RestController
@RequestMapping("/api/identity")
public class IdentityController {
    private final IdentityApplicationService identityApplicationService;

    public IdentityController(IdentityApplicationService identityApplicationService) {
        this.identityApplicationService = identityApplicationService;
    }

    @GetMapping("/status")
    public Object status() {
        return identityApplicationService.status();
    }

    @PostMapping("/profiles")
    public Object upsertProfile(@RequestBody IdentityProfileRequest request) {
        requireEnabled();
        return identityApplicationService.upsertProfile(request);
    }

    @GetMapping("/profiles")
    public Object profiles(@RequestParam(required = false) String participantId,
            @RequestParam(required = false) String did,
            @RequestParam(required = false) String identityType,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int offset,
            @RequestParam(defaultValue = "10") int limit) {
        requireEnabled();
        var normalizedOffset = Math.max(0, offset);
        var normalizedLimit = Math.max(1, limit);
        return Map.of(
                "participantId", participantId == null ? "" : participantId,
                "did", did == null ? "" : did,
                "identityType", identityType == null ? "" : identityType,
                "status", status == null ? "" : status,
                "offset", normalizedOffset,
                "limit", normalizedLimit,
                "total", identityApplicationService.countProfiles(participantId, did, identityType, status),
                "items", identityApplicationService.findProfiles(participantId, did, identityType, status, normalizedOffset, normalizedLimit)
        );
    }

    @GetMapping("/profiles/{identityId}")
    public Object profile(@PathVariable String identityId) {
        requireEnabled();
        var profile = identityApplicationService.findProfile(identityId);
        if (profile == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "No identity profile found for identityId=" + identityId);
        }
        return profile;
    }

    @GetMapping("/profiles/by-did/{did}")
    public Object profileByDid(@PathVariable String did) {
        requireEnabled();
        var profile = identityApplicationService.findProfileByDid(did);
        if (profile == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "No identity profile found for did=" + did);
        }
        return profile;
    }

    @GetMapping("/profiles/by-participant/{participantId}")
    public Object profileByParticipantId(@PathVariable String participantId) {
        requireEnabled();
        var profile = identityApplicationService.findProfileByParticipantId(participantId);
        if (profile == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "No identity profile found for participantId=" + participantId);
        }
        return profile;
    }

    @PostMapping("/credentials/issue")
    public Object issueCredential(@RequestBody IdentityCredentialIssueRequest request) {
        requireEnabled();
        return identityApplicationService.issueCredential(request);
    }

    @GetMapping("/credentials")
    public Object credentials(@RequestParam(required = false) String identityId,
            @RequestParam(required = false) String participantId,
            @RequestParam(required = false) String did,
            @RequestParam(required = false) String credentialStatus,
            @RequestParam(defaultValue = "0") int offset,
            @RequestParam(defaultValue = "10") int limit) {
        requireEnabled();
        var normalizedOffset = Math.max(0, offset);
        var normalizedLimit = Math.max(1, limit);
        return Map.of(
                "identityId", identityId == null ? "" : identityId,
                "participantId", participantId == null ? "" : participantId,
                "did", did == null ? "" : did,
                "credentialStatus", credentialStatus == null ? "" : credentialStatus,
                "offset", normalizedOffset,
                "limit", normalizedLimit,
                "total", identityApplicationService.countCredentials(identityId, participantId, did, credentialStatus),
                "items", identityApplicationService.findCredentials(identityId, participantId, did, credentialStatus, normalizedOffset, normalizedLimit)
        );
    }

    @GetMapping("/credentials/{credentialId}")
    public Object credential(@PathVariable String credentialId) {
        requireEnabled();
        var record = identityApplicationService.findCredential(credentialId);
        if (record == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "No identity credential found for credentialId=" + credentialId);
        }
        return record;
    }

    @GetMapping("/credentials/latest-active")
    public Object latestActiveCredential(@RequestParam(required = false) String participantId,
            @RequestParam(required = false) String did) {
        requireEnabled();
        var record = identityApplicationService.findLatestActiveCredential(did, participantId);
        if (record == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "No active credential found for participantId=" + participantId + " did=" + did);
        }
        return record;
    }

    @PostMapping("/credentials/{credentialId}/revoke")
    public Object revokeCredential(@PathVariable String credentialId,
            @RequestBody(required = false) IdentityCredentialRevokeRequest request) {
        requireEnabled();
        var record = identityApplicationService.revokeCredential(credentialId, request == null ? "" : request.getReason());
        if (record == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "No identity credential found for credentialId=" + credentialId);
        }
        return record;
    }

    @PostMapping("/sts/issue")
    public Object issueStsToken(@RequestBody StsTokenIssueRequest request) {
        requireEnabled();
        return identityApplicationService.issueStsToken(request);
    }

    @PostMapping("/sts/introspect")
    public Object introspectStsToken(@RequestBody StsTokenIntrospectRequest request) {
        requireEnabled();
        return identityApplicationService.introspectStsToken(request);
    }

    @GetMapping("/sts")
    public Object stsGrants(@RequestParam(required = false) String partnerOrgId,
            @RequestParam(required = false) String credentialId,
            @RequestParam(required = false) String subjectDid,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String businessRefId,
            @RequestParam(defaultValue = "0") int offset,
            @RequestParam(defaultValue = "10") int limit) {
        requireEnabled();
        return identityApplicationService.findStsGrants(partnerOrgId, credentialId, subjectDid, status,
                businessRefId, offset, limit);
    }

    @GetMapping("/sts/{grantId}")
    public Object stsGrant(@PathVariable String grantId) {
        requireEnabled();
        var grant = identityApplicationService.findStsGrant(grantId);
        if (grant == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "No STS access grant found for grantId=" + grantId);
        }
        return grant;
    }

    @PostMapping("/sts/{grantId}/revoke")
    public Object revokeStsToken(@PathVariable String grantId,
            @RequestBody(required = false) StsTokenRevokeRequest request) {
        requireEnabled();
        var payload = request == null
                ? new StsTokenRevokeRequest(grantId, null, "")
                : new StsTokenRevokeRequest(grantId, request.token(), request.reason());
        var grant = identityApplicationService.revokeStsToken(payload);
        if (grant == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "No STS access grant found for grantId=" + grantId);
        }
        return grant;
    }

    @PostMapping("/sts/revoke")
    public Object revokeStsToken(@RequestBody StsTokenRevokeRequest request) {
        requireEnabled();
        var grant = identityApplicationService.revokeStsToken(request);
        if (grant == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No STS access grant found");
        }
        return grant;
    }

    private void requireEnabled() {
        if (!identityApplicationService.isEnabled()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Identity service is disabled");
        }
    }
}
