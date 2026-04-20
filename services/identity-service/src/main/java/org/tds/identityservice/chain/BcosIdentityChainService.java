package org.tds.identityservice.chain;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import org.fisco.bcos.sdk.v3.BcosSDK;
import org.fisco.bcos.sdk.v3.client.Client;
import org.fisco.bcos.sdk.v3.config.ConfigOption;
import org.fisco.bcos.sdk.v3.config.model.ConfigProperty;
import org.fisco.bcos.sdk.v3.transaction.manager.AssembleTransactionProcessor;
import org.fisco.bcos.sdk.v3.transaction.manager.TransactionProcessorFactory;
import org.fisco.bcos.sdk.v3.transaction.model.dto.CallResponse;
import org.fisco.bcos.sdk.v3.transaction.model.dto.TransactionResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.tds.identityservice.config.IdentityProperties;
import org.tds.identityservice.domain.IdentityCredentialRecord;
import org.tds.identityservice.domain.IdentityProfile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class BcosIdentityChainService {
    private static final Logger LOGGER = LoggerFactory.getLogger(BcosIdentityChainService.class);
    private static final List<String> DEFAULT_ACCOUNT_FILE_NAMES = List.of("chain-account.pem", "account.pem", "node.pem");
    private static final String DID_REGISTRY_ABI = """
            [
              {"name":"registerDID","type":"function","stateMutability":"nonpayable",
               "inputs":[{"name":"_did","type":"string"},{"name":"_docInfo","type":"string"}],
               "outputs":[]},
              {"name":"updateDID","type":"function","stateMutability":"nonpayable",
               "inputs":[{"name":"_did","type":"string"},{"name":"_docInfo","type":"string"}],
               "outputs":[]},
              {"name":"reactivateDID","type":"function","stateMutability":"nonpayable",
               "inputs":[{"name":"_did","type":"string"},{"name":"_docInfo","type":"string"}],
               "outputs":[]},
              {"name":"getDIDDocument","type":"function","stateMutability":"view",
               "inputs":[{"name":"_did","type":"string"}],
               "outputs":[{"name":"","type":"string"}]},
              {"name":"didExists","type":"function","stateMutability":"view",
               "inputs":[{"name":"_did","type":"string"}],
               "outputs":[{"name":"","type":"bool"}]}
            ]""";

    private final IdentityProperties identityProperties;
    private final ObjectMapper objectMapper;
    private Client client;
    private String lastError;

    public BcosIdentityChainService(IdentityProperties identityProperties) {
        this.identityProperties = identityProperties;
        this.objectMapper = new ObjectMapper().findAndRegisterModules();
    }

    @PostConstruct
    public void initialize() {
        if (!isChainEnabled()) {
            return;
        }

        try {
            validateDirectory("cert path", identityProperties.getChain().getCertPath());
            validateDirectory("account key store dir", identityProperties.getChain().getKeyStoreDir());

            var property = new ConfigProperty();

            Map<String, Object> network = new HashMap<>();
            network.put("peers", List.of(identityProperties.getChain().getPeerIpPort()));
            property.setNetwork(network);

            Map<String, Object> account = new HashMap<>();
            account.put("keyStoreDir", identityProperties.getChain().getKeyStoreDir());
            account.put("accountAddress", "");
            account.put("accountFileFormat", "pem");
            account.put("accountFilePath", resolvePemAccountFile(
                    identityProperties.getChain().getKeyStoreDir(),
                    identityProperties.getChain().getAccountFile()));
            property.setAccount(account);

            Map<String, Object> cryptoMaterial = new HashMap<>();
            cryptoMaterial.put("certPath", identityProperties.getChain().getCertPath());
            cryptoMaterial.put("useSMCrypto", String.valueOf(identityProperties.getChain().isSmCrypto()));
            property.setCryptoMaterial(cryptoMaterial);

            var configOption = new ConfigOption(property);
            var bcosSDK = new BcosSDK(configOption);
            client = bcosSDK.getClient(identityProperties.getChain().getGroup());
            lastError = null;
        } catch (Exception exception) {
            client = null;
            lastError = exception.getMessage();
            LOGGER.warn("Identity chain client initialization failed: {}", exception.getMessage());
        }
    }

    public boolean isChainEnabled() {
        return identityProperties.getChain().isMasterEnabled() && identityProperties.getChain().isEnabled();
    }

    public boolean isAnchorOnChain() {
        return isChainEnabled() && identityProperties.getChain().isAnchorOnChain();
    }

    public boolean isReady() {
        return client != null
                && isChainEnabled()
                && identityProperties.getChain().getDidRegistryAddress() != null
                && !identityProperties.getChain().getDidRegistryAddress().isBlank();
    }

    public String getLastError() {
        return lastError;
    }

    public String getPeer() {
        return identityProperties.getChain().getPeerIpPort();
    }

    public String getGroup() {
        return identityProperties.getChain().getGroup();
    }

    public String getCertPath() {
        return identityProperties.getChain().getCertPath();
    }

    public String getKeyStoreDir() {
        return identityProperties.getChain().getKeyStoreDir();
    }

    public boolean isSmCrypto() {
        return identityProperties.getChain().isSmCrypto();
    }

    public String getDidRegistryAddress() {
        return identityProperties.getChain().getDidRegistryAddress();
    }

    public ChainAnchorResult anchorProfile(IdentityProfile profile) {
        if (!isAnchorOnChain()) {
            return new ChainAnchorResult(false, "", "identity chain anchoring disabled");
        }
        if (!isReady()) {
            return new ChainAnchorResult(false, "", firstNonBlank(lastError, "Identity chain service is not ready"));
        }
        if (profile == null || blank(profile.getDid())) {
            return new ChainAnchorResult(false, "", "Identity profile DID is required for chain anchoring");
        }

        try {
            var document = resolveDocumentMap(profile.getDid());
            var body = document == null ? new LinkedHashMap<String, Object>() : document;
            var now = Instant.now().toString();
            body.put("did", profile.getDid());
            body.putIfAbsent("publicKeyBase64", "");
            body.put("serviceEndpoint", firstNonBlank(profile.getServiceEndpoint(), stringValue(body.get("serviceEndpoint"))));
            body.put("controller", firstNonBlank(stringValue(body.get("controller")), profile.getDid()));
            body.put("industry", firstNonBlank(stringValue(profile.getIdentityFields().get("industry")), stringValue(body.get("industry"))));
            body.put("participantId", firstNonBlank(profile.getParticipantId()));
            body.put("displayName", firstNonBlank(profile.getDisplayName(), profile.getIdentityId()));
            body.put("organizationId", firstNonBlank(profile.getOrganizationId()));
            body.put("organizationName", firstNonBlank(profile.getOrganizationName()));
            body.put("identityType", firstNonBlank(profile.getIdentityType(), "CONNECTOR"));
            body.put("issuerDid", firstNonBlank(profile.getIssuerDid(), identityProperties.getIssuerDid()));
            body.put("identityStatus", firstNonBlank(profile.getStatus(), "ACTIVE"));
            body.put("identityFields", copyMap(profile.getIdentityFields()));
            body.put("created", firstNonBlank(stringValue(body.get("created")), profile.getCreateTime(), now));
            body.put("updated", now);
            body.put("active", !"DISABLED".equalsIgnoreCase(firstNonBlank(profile.getStatus())));
            return writeDocument(profile.getDid(), body, document != null);
        } catch (Exception exception) {
            LOGGER.warn("Identity profile chain anchor failed: {}", exception.getMessage());
            return new ChainAnchorResult(false, "", exception.getMessage());
        }
    }

    public ChainAnchorResult anchorCredential(IdentityProfile profile, IdentityCredentialRecord credential) {
        if (!isAnchorOnChain()) {
            return new ChainAnchorResult(false, "", "identity chain anchoring disabled");
        }
        if (!isReady()) {
            return new ChainAnchorResult(false, "", firstNonBlank(lastError, "Identity chain service is not ready"));
        }
        if (profile == null || blank(profile.getDid())) {
            return new ChainAnchorResult(false, "", "Identity profile DID is required for credential chain anchoring");
        }
        if (credential == null) {
            return new ChainAnchorResult(false, "", "Identity credential is required");
        }

        try {
            var document = resolveDocumentMap(profile.getDid());
            var body = document == null ? new LinkedHashMap<String, Object>() : document;
            var now = Instant.now().toString();
            body.put("did", profile.getDid());
            body.putIfAbsent("publicKeyBase64", "");
            body.put("serviceEndpoint", firstNonBlank(profile.getServiceEndpoint(), stringValue(body.get("serviceEndpoint"))));
            body.put("controller", firstNonBlank(stringValue(body.get("controller")), profile.getDid()));
            body.put("industry", firstNonBlank(stringValue(credential.getIdentityFields().get("industry")),
                    stringValue(profile.getIdentityFields().get("industry")), stringValue(body.get("industry"))));
            body.put("participantId", firstNonBlank(profile.getParticipantId(), credential.getParticipantId()));
            body.put("displayName", firstNonBlank(profile.getDisplayName(), profile.getIdentityId()));
            body.put("organizationId", firstNonBlank(profile.getOrganizationId()));
            body.put("organizationName", firstNonBlank(profile.getOrganizationName()));
            body.put("identityType", firstNonBlank(profile.getIdentityType(), "CONNECTOR"));
            body.put("issuerDid", firstNonBlank(credential.getIssuerDid(), profile.getIssuerDid(), identityProperties.getIssuerDid()));
            body.put("identityStatus", firstNonBlank(profile.getStatus(), "ACTIVE"));
            body.put("credentialId", firstNonBlank(credential.getCredentialId()));
            body.put("credentialType", firstNonBlank(credential.getCredentialType(), "TdsIdentityCredential"));
            body.put("credentialStatus", firstNonBlank(credential.getCredentialStatus(), "ISSUED"));
            body.put("credentialHash", firstNonBlank(credential.getCredentialHash()));
            body.put("credentialIssuedAt", firstNonBlank(credential.getIssuedAt(), now));
            body.put("identityFields", copyMap(credential.getIdentityFields()));
            body.put("created", firstNonBlank(stringValue(body.get("created")), profile.getCreateTime(), now));
            body.put("updated", now);
            body.put("active", !"DISABLED".equalsIgnoreCase(firstNonBlank(profile.getStatus())));
            return writeDocument(profile.getDid(), body, document != null);
        } catch (Exception exception) {
            LOGGER.warn("Identity credential chain anchor failed: {}", exception.getMessage());
            return new ChainAnchorResult(false, "", exception.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> resolveDocumentMap(String did) throws Exception {
        var processor = buildProcessor();
        CallResponse response = processor.sendCall(
                client.getCryptoSuite().getCryptoKeyPair().getAddress(),
                identityProperties.getChain().getDidRegistryAddress(),
                DID_REGISTRY_ABI,
                "getDIDDocument",
                List.of(did));
        if (response.getReturnObject() == null || response.getReturnObject().isEmpty()) {
            return null;
        }
        var raw = response.getReturnObject().get(0);
        if (raw == null || String.valueOf(raw).isBlank()) {
            return null;
        }
        return objectMapper.readValue(String.valueOf(raw), new TypeReference<LinkedHashMap<String, Object>>() {
        });
    }

    private ChainAnchorResult writeDocument(String did, Map<String, Object> body, boolean documentExists) throws Exception {
        var processor = buildProcessor();
        var payload = objectMapper.writeValueAsString(body);
        var method = documentExists ? "updateDID" : (didExists(did) ? "reactivateDID" : "registerDID");
        TransactionResponse response = processor.sendTransactionAndGetResponse(
                identityProperties.getChain().getDidRegistryAddress(),
                DID_REGISTRY_ABI,
                method,
                List.of(did, payload));
        var receipt = response.getTransactionReceipt();
        if (receipt != null && isSuccessStatus(receipt.getStatus())) {
            return new ChainAnchorResult(true, receipt.getTransactionHash(), "");
        }
        return new ChainAnchorResult(false, "", firstNonBlank(response.getReturnMessage(), "unknown"));
    }

    private boolean didExists(String did) throws Exception {
        var processor = buildProcessor();
        CallResponse response = processor.sendCall(
                client.getCryptoSuite().getCryptoKeyPair().getAddress(),
                identityProperties.getChain().getDidRegistryAddress(),
                DID_REGISTRY_ABI,
                "didExists",
                List.of(did));
        if (response.getReturnObject() == null || response.getReturnObject().isEmpty()) {
            return false;
        }
        var raw = response.getReturnObject().get(0);
        if (raw instanceof Boolean flag) {
            return flag;
        }
        return raw != null && Boolean.parseBoolean(String.valueOf(raw));
    }

    private AssembleTransactionProcessor buildProcessor() throws Exception {
        return TransactionProcessorFactory.createAssembleTransactionProcessor(
                client, client.getCryptoSuite().getCryptoKeyPair());
    }

    private void validateDirectory(String label, String directory) {
        if (directory == null || directory.isBlank()) {
            throw new IllegalArgumentException("Missing blockchain " + label + " configuration.");
        }

        var path = Path.of(directory);
        if (!Files.isDirectory(path)) {
            throw new IllegalArgumentException("Blockchain " + label + " does not exist: " + directory);
        }
    }

    private String resolvePemAccountFile(String keyStoreDir, String configuredAccountFile) {
        if (configuredAccountFile != null && !configuredAccountFile.isBlank()) {
            var pemFile = Path.of(configuredAccountFile);
            if (!Files.isRegularFile(pemFile)) {
                throw new IllegalArgumentException("Configured identity chain pem account file does not exist: " + pemFile);
            }
            return pemFile.toString();
        }

        for (var candidateName : DEFAULT_ACCOUNT_FILE_NAMES) {
            var pemFile = Path.of(keyStoreDir, candidateName);
            if (Files.isRegularFile(pemFile)) {
                return pemFile.toString();
            }
        }

        throw new IllegalArgumentException(
                "No identity chain pem account file found in " + keyStoreDir
                        + ". Expected one of: " + String.join(", ", DEFAULT_ACCOUNT_FILE_NAMES));
    }

    private boolean isSuccessStatus(Object status) {
        if (status == null) {
            return false;
        }
        if (status instanceof Number number) {
            return number.longValue() == 0L;
        }
        var raw = String.valueOf(status);
        return "0".equals(raw) || "0x0".equalsIgnoreCase(raw);
    }

    private Map<String, Object> copyMap(Map<String, Object> source) {
        return source == null ? new LinkedHashMap<>() : new LinkedHashMap<>(source);
    }

    private String stringValue(Object value) {
        return value == null ? "" : String.valueOf(value);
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

    private boolean blank(String value) {
        return value == null || value.isBlank();
    }

    public record ChainAnchorResult(boolean anchored, String txHash, String errorDetail) {
    }
}
