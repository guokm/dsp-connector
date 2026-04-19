package org.tds.enterprise.foundation.integration;

import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class TdsGatewayClient {

    private final RestTemplate restTemplate;
    private final TdsGatewayProperties properties;

    public TdsGatewayClient(RestTemplateBuilder restTemplateBuilder, TdsGatewayProperties properties) {
        this.restTemplate = restTemplateBuilder
                .setConnectTimeout(Duration.ofSeconds(3))
                .setReadTimeout(Duration.ofSeconds(8))
                .build();
        this.properties = properties;
    }

    public boolean enabled() {
        return properties.isEnabled();
    }

    public Map<String, Object> publishApprovedAsset(
            String assetCode,
            String assetName,
            String assetType,
            String ownerOrg,
            String deliveryMode,
            String consumerScope,
            String description
    ) {
        if (!enabled()) {
            return Map.of(
                    "integrationStatus", "SKIPPED",
                    "message", "enterprise.tds.enabled=false"
            );
        }

        var assetId = "asset-" + assetCode;
        var policyId = "policy-" + assetCode;
        var contractId = "contract-" + assetCode;

        try {
            post("/v3/assets", buildAssetPayload(assetId, assetName, ownerOrg, assetType, deliveryMode, description));
            post("/v3/policydefinitions", buildPolicyPayload(policyId, consumerScope));
            post("/v3/contractdefinitions", buildContractPayload(contractId, policyId, assetId));
            return Map.of(
                    "integrationStatus", "TDS_REGISTERED",
                    "assetId", assetId,
                    "policyId", policyId,
                    "contractDefinitionId", contractId,
                    "message", "asset, policy and contract definition pushed to TDS management API"
            );
        } catch (RestClientException exception) {
            return Map.of(
                    "integrationStatus", "TDS_REGISTER_FAILED",
                    "message", exception.getMessage()
            );
        }
    }

    private void post(String path, Map<String, Object> payload) {
        restTemplate.postForEntity(
                properties.getBaseUrl() + path,
                new HttpEntity<>(payload, buildHeaders()),
                Object.class
        );
    }

    private HttpHeaders buildHeaders() {
        var headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("x-api-key", properties.getApiKey());
        return headers;
    }

    private Map<String, Object> buildAssetPayload(
            String assetId,
            String assetName,
            String ownerOrg,
            String assetType,
            String deliveryMode,
            String description
    ) {
        var payload = new LinkedHashMap<String, Object>();
        payload.put("@context", Map.of("edc", "https://w3id.org/edc/v0.0.1/ns/"));
        payload.put("@id", assetId);
        payload.put("properties", Map.of(
                "name", assetName,
                "description", description == null ? "" : description,
                "contenttype", "application/json",
                "deliveryMode", deliveryMode,
                "ownerOrg", ownerOrg,
                "assetType", assetType
        ));
        payload.put("dataAddress", Map.of(
                "type", "HttpData",
                "baseUrl", properties.getProtocolAddress(),
                "proxyMethod", "true"
        ));
        return payload;
    }

    private Map<String, Object> buildPolicyPayload(String policyId, String consumerScope) {
        return Map.of(
                "@context", Map.of(
                        "edc", "https://w3id.org/edc/v0.0.1/ns/",
                        "odrl", "http://www.w3.org/ns/odrl/2/"
                ),
                "@id", policyId,
                "policy", Map.of(
                        "@type", "odrl:Set",
                        "odrl:permission", List.of(Map.of(
                                "odrl:action", Map.of("@id", "use"),
                                "odrl:constraint", List.of(Map.of(
                                        "odrl:leftOperand", "purpose",
                                        "odrl:operator", Map.of("@id", "odrl:eq"),
                                        "odrl:rightOperand", consumerScope == null ? "业务协同" : consumerScope
                                ))
                        ))
                )
        );
    }

    private Map<String, Object> buildContractPayload(String contractId, String policyId, String assetId) {
        return Map.of(
                "@context", Map.of("edc", "https://w3id.org/edc/v0.0.1/ns/"),
                "@id", contractId,
                "accessPolicyId", policyId,
                "contractPolicyId", policyId,
                "assetsSelector", List.of(Map.of(
                        "operandLeft", "https://w3id.org/edc/v0.0.1/ns/id",
                        "operator", "=",
                        "operandRight", assetId
                ))
        );
    }
}
