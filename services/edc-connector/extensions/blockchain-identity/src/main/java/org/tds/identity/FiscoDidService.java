package org.tds.identity;

import org.eclipse.edc.spi.monitor.Monitor;
import org.eclipse.edc.spi.result.ServiceResult;
import org.fisco.bcos.sdk.v3.client.Client;
import org.fisco.bcos.sdk.v3.transaction.manager.AssembleTransactionProcessor;
import org.fisco.bcos.sdk.v3.transaction.manager.TransactionProcessorFactory;
import org.fisco.bcos.sdk.v3.transaction.model.dto.CallResponse;
import org.fisco.bcos.sdk.v3.transaction.model.dto.TransactionResponse;
import org.tds.core.bcos.BcosClientService;
import org.tds.identity.model.DidDocument;
import org.tds.identity.model.DidDocumentCodec;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * DID 身份服务 —— FISCO BCOS 链上实现
 * <p>
 * 通过 AssembleTransactionProcessor 调用 DIDRegistry.sol 合约，
 * 本地维护一个 TTL = 5 分钟的内存缓存，减少链上读取频率。
 */
public class FiscoDidService implements DidService {

    // DIDRegistry.sol 最小 ABI（仅包含此服务使用的函数）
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
               "outputs":[{"name":"","type":"bool"}]},
              {"name":"isDidActive","type":"function","stateMutability":"view",
               "inputs":[{"name":"_did","type":"string"}],
               "outputs":[{"name":"","type":"bool"}]},
              {"name":"getDIDRecord","type":"function","stateMutability":"view",
               "inputs":[{"name":"_did","type":"string"}],
               "outputs":[
                 {"name":"documentInfo","type":"string"},
                 {"name":"active","type":"bool"},
                 {"name":"createdAt","type":"uint256"},
                 {"name":"updatedAt","type":"uint256"}
               ]},
              {"name":"getDidCount","type":"function","stateMutability":"view",
               "inputs":[],
               "outputs":[{"name":"","type":"uint256"}]},
              {"name":"getDidAt","type":"function","stateMutability":"view",
               "inputs":[{"name":"index","type":"uint256"}],
               "outputs":[{"name":"","type":"string"}]},
              {"name":"deactivateDID","type":"function","stateMutability":"nonpayable",
               "inputs":[{"name":"_did","type":"string"}],
               "outputs":[]}
            ]""";

    // 缓存条目（带 TTL）
    private record CacheEntry(DidDocument doc, long expiresAt) {}

    private static final long CACHE_TTL_MS = 5 * 60 * 1_000L; // 5 分钟

    private final Monitor monitor;
    private final BcosClientService bcosClientService;
    private final String contractAddress;
    private final Map<String, CacheEntry> cache = new ConcurrentHashMap<>();

    public FiscoDidService(Monitor monitor, BcosClientService bcosClientService, String contractAddress) {
        this.monitor = monitor;
        this.bcosClientService = bcosClientService;
        this.contractAddress = contractAddress;
    }

    @Override
    public ServiceResult<DidDocument> register(DidDocument doc) {
        if (!isReady()) {
            return ServiceResult.unexpected("Blockchain client is not ready, cannot register DID: " + doc.getDid());
        }

        try {
            var processor = buildProcessor();
            String docJson = DidDocumentCodec.toJson(doc);
            var existing = resolveFromChain(doc.getDid());

            if (existing != null && existing.isActive()) {
                if (docJson.equals(DidDocumentCodec.toJson(existing))) {
                    monitor.info("[DID] Already registered on chain: " + doc.getDid());
                    putCache(doc.getDid(), existing);
                    return ServiceResult.success(existing);
                }

                TransactionResponse response = processor.sendTransactionAndGetResponse(
                        contractAddress, DID_REGISTRY_ABI, "updateDID", List.of(doc.getDid(), docJson));
                return handleWriteResponse(doc, "updateDID", response);
            }

            boolean exists = didExists(doc.getDid());
            String method = exists ? "reactivateDID" : "registerDID";
            TransactionResponse response = processor.sendTransactionAndGetResponse(
                    contractAddress, DID_REGISTRY_ABI, method, List.of(doc.getDid(), docJson));

            return handleWriteResponse(doc, method, response);
        } catch (Exception e) {
            monitor.warning("[DID] register exception: " + e.getMessage());
            return ServiceResult.unexpected("DID registration exception: " + e.getMessage());
        }
    }

    @Override
    public ServiceResult<DidDocument> resolve(String did) {
        if (did == null || did.isBlank()) {
            return ServiceResult.badRequest("DID must not be blank");
        }
        // 1. 优先命中本地缓存
        var cached = getCache(did);
        if (cached != null) {
            return ServiceResult.success(cached);
        }
        // 2. 链不可用时返回错误
        if (!bcosClientService.isReady()) {
            return ServiceResult.unexpected("Blockchain not ready, cannot resolve DID: " + did);
        }
        // 3. 从链上解析
        var doc = resolveFromChain(did);
        if (doc == null) {
            return ServiceResult.notFound("DID not found or inactive on chain: " + did);
        }
        putCache(did, doc);
        return ServiceResult.success(doc);
    }

    @Override
    public ServiceResult<List<DidDocument>> listDocuments(int offset, int limit, boolean includeInactive) {
        if (!isReady()) {
            return ServiceResult.unexpected("Blockchain client is not ready, cannot enumerate DID documents");
        }

        var safeOffset = Math.max(0, offset);
        var safeLimit = Math.max(1, limit);
        try {
            var total = getDidCount();
            if (safeOffset >= total) {
                return ServiceResult.success(List.of());
            }

            var end = Math.min(total, (long) safeOffset + safeLimit);
            var documents = new ArrayList<DidDocument>();
            for (long index = safeOffset; index < end; index++) {
                var did = getDidAt(index);
                if (did == null || did.isBlank()) {
                    continue;
                }

                var record = readDidRecord(did);
                if (record == null || record.isBlank()) {
                    continue;
                }

                var document = decodeDidRecord(did, record.documentInfo(), record.active());
                if (!includeInactive && !document.isActive()) {
                    continue;
                }

                if (document.isActive()) {
                    putCache(did, document);
                }
                documents.add(document);
            }
            return ServiceResult.success(List.copyOf(documents));
        } catch (UnsupportedOperationException exception) {
            monitor.warning("[DID] listDocuments unsupported by current DIDRegistry: " + exception.getMessage());
            return ServiceResult.unexpected("Current DIDRegistry does not support DID enumeration. Redeploy the latest contract and retry.");
        } catch (Exception exception) {
            monitor.warning("[DID] listDocuments exception: " + exception.getMessage());
            return ServiceResult.unexpected("DID enumeration exception: " + exception.getMessage());
        }
    }

    @Override
    public boolean verify(String did) {
        var result = resolve(did);
        return result.succeeded() && result.getContent().isActive();
    }

    @Override
    public boolean isReady() {
        return bcosClientService != null && bcosClientService.isReady() && contractAddress != null && !contractAddress.isBlank();
    }

    @Override
    public ServiceResult<Void> deactivate(String did) {
        if (!isReady()) {
            return ServiceResult.unexpected("Blockchain client is not ready");
        }
        try {
            var processor = buildProcessor();
            TransactionResponse response = processor.sendTransactionAndGetResponse(
                    contractAddress, DID_REGISTRY_ABI, "deactivateDID", List.of(did));
            if (response.getTransactionReceipt() != null
                    && isSuccessStatus(response.getTransactionReceipt().getStatus())) {
                cache.remove(did);
                monitor.info("[DID] Deactivated: " + did);
                return ServiceResult.success(null);
            }
            return ServiceResult.unexpected("deactivateDID call failed: " + response.getReturnMessage());
        } catch (Exception e) {
            return ServiceResult.unexpected("deactivateDID exception: " + e.getMessage());
        }
    }

    // ---------- private helpers ----------

    private DidDocument resolveFromChain(String did) {
        try {
            Client client = bcosClientService.getClient();
            var processor = buildProcessor();
            CallResponse response = processor.sendCall(
                    client.getCryptoSuite().getCryptoKeyPair().getAddress(),
                    contractAddress, DID_REGISTRY_ABI, "getDIDDocument", List.of(did));
            if (response.getReturnObject() == null || response.getReturnObject().isEmpty()) {
                return null;
            }
            Object raw = response.getReturnObject().get(0);
            if (raw == null || raw.toString().isBlank()) return null;
            return DidDocumentCodec.fromJson(raw.toString());
        } catch (Exception e) {
            // DID inactive → contract reverts → exception expected
            monitor.debug("[DID] resolveFromChain failed (may be inactive): " + did + " - " + e.getMessage());
            return null;
        }
    }

    private boolean didExists(String did) {
        try {
            Client client = bcosClientService.getClient();
            var processor = buildProcessor();
            CallResponse response = processor.sendCall(
                    client.getCryptoSuite().getCryptoKeyPair().getAddress(),
                    contractAddress, DID_REGISTRY_ABI, "didExists", List.of(did));
            return parseBoolean(response);
        } catch (Exception e) {
            monitor.debug("[DID] didExists failed for " + did + ": " + e.getMessage());
            return false;
        }
    }

    private long getDidCount() {
        try {
            Client client = bcosClientService.getClient();
            var processor = buildProcessor();
            CallResponse response = processor.sendCall(
                    client.getCryptoSuite().getCryptoKeyPair().getAddress(),
                    contractAddress, DID_REGISTRY_ABI, "getDidCount", List.of());
            return parseLong(response);
        } catch (Exception exception) {
            if (isMissingMethodError(exception)) {
                throw new UnsupportedOperationException(exception.getMessage(), exception);
            }
            throw new IllegalStateException("getDidCount failed: " + exception.getMessage(), exception);
        }
    }

    private String getDidAt(long index) {
        try {
            Client client = bcosClientService.getClient();
            var processor = buildProcessor();
            CallResponse response = processor.sendCall(
                    client.getCryptoSuite().getCryptoKeyPair().getAddress(),
                    contractAddress, DID_REGISTRY_ABI, "getDidAt", List.of(BigInteger.valueOf(index)));
            if (response.getReturnObject() == null || response.getReturnObject().isEmpty()) {
                return "";
            }
            var raw = response.getReturnObject().get(0);
            return raw == null ? "" : String.valueOf(raw);
        } catch (Exception exception) {
            if (isMissingMethodError(exception)) {
                throw new UnsupportedOperationException(exception.getMessage(), exception);
            }
            throw new IllegalStateException("getDidAt failed for index=" + index + ": " + exception.getMessage(), exception);
        }
    }

    private ChainDidRecord readDidRecord(String did) {
        try {
            Client client = bcosClientService.getClient();
            var processor = buildProcessor();
            CallResponse response = processor.sendCall(
                    client.getCryptoSuite().getCryptoKeyPair().getAddress(),
                    contractAddress, DID_REGISTRY_ABI, "getDIDRecord", List.of(did));
            if (response.getReturnObject() == null || response.getReturnObject().size() < 2) {
                return null;
            }

            var documentInfo = String.valueOf(response.getReturnObject().get(0));
            var active = Boolean.parseBoolean(String.valueOf(response.getReturnObject().get(1)));
            return new ChainDidRecord(documentInfo, active);
        } catch (Exception exception) {
            if (isMissingMethodError(exception)) {
                throw new UnsupportedOperationException(exception.getMessage(), exception);
            }
            throw new IllegalStateException("getDIDRecord failed for did=" + did + ": " + exception.getMessage(), exception);
        }
    }

    private ServiceResult<DidDocument> handleWriteResponse(DidDocument doc, String method, TransactionResponse response) {
        if (response.getTransactionReceipt() != null
                && isSuccessStatus(response.getTransactionReceipt().getStatus())) {
            monitor.info("[DID] " + method + " succeeded on chain: " + doc.getDid()
                    + " txHash=" + response.getTransactionReceipt().getTransactionHash());
            putCache(doc.getDid(), doc);
            return ServiceResult.success(doc);
        }

        String msg = response.getReturnMessage() != null ? response.getReturnMessage() : "unknown error";
        return ServiceResult.unexpected("DID write failed: " + msg);
    }

    private boolean parseBoolean(CallResponse response) {
        if (response.getReturnObject() == null || response.getReturnObject().isEmpty()) {
            return false;
        }

        Object raw = response.getReturnObject().get(0);
        if (raw instanceof Boolean value) {
            return value;
        }
        return Boolean.parseBoolean(String.valueOf(raw));
    }

    private long parseLong(CallResponse response) {
        if (response.getReturnObject() == null || response.getReturnObject().isEmpty()) {
            return 0L;
        }

        Object raw = response.getReturnObject().get(0);
        if (raw instanceof Number number) {
            return number.longValue();
        }
        if (raw instanceof BigInteger bigInteger) {
            return bigInteger.longValue();
        }
        return new BigInteger(String.valueOf(raw)).longValue();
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

    private AssembleTransactionProcessor buildProcessor() throws Exception {
        Client client = bcosClientService.getClient();
        return TransactionProcessorFactory.createAssembleTransactionProcessor(
                client, client.getCryptoSuite().getCryptoKeyPair());
    }

    private DidDocument decodeDidRecord(String did, String rawJson, boolean active) {
        var decoded = DidDocumentCodec.fromJson(rawJson);
        return new DidDocument(
                isBlank(decoded.getDid()) ? did : decoded.getDid(),
                decoded.getPublicKeyBase64(),
                decoded.getServiceEndpoint(),
                decoded.getController(),
                decoded.getIndustry(),
                decoded.getParticipantId(),
                decoded.getDisplayName(),
                decoded.getOrganizationId(),
                decoded.getOrganizationName(),
                decoded.getIdentityType(),
                decoded.getIssuerDid(),
                decoded.getIdentityStatus(),
                decoded.getCredentialId(),
                decoded.getCredentialType(),
                decoded.getCredentialStatus(),
                decoded.getCredentialHash(),
                decoded.getCredentialIssuedAt(),
                decoded.getIdentityFields(),
                decoded.getCreated(),
                decoded.getUpdated(),
                active);
    }

    private boolean isMissingMethodError(Exception exception) {
        var message = exception.getMessage();
        if (message == null) {
            return false;
        }
        var normalized = message.toLowerCase();
        return normalized.contains("function not found")
                || normalized.contains("method not found")
                || normalized.contains("can't find function")
                || normalized.contains("transactionreceipt status");
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private void putCache(String did, DidDocument doc) {
        cache.put(did, new CacheEntry(doc, System.currentTimeMillis() + CACHE_TTL_MS));
    }

    private DidDocument getCache(String did) {
        var entry = cache.get(did);
        if (entry == null) return null;
        if (System.currentTimeMillis() > entry.expiresAt()) {
            cache.remove(did);
            return null;
        }
        return entry.doc();
    }

    private record ChainDidRecord(String documentInfo, boolean active) {
        private boolean isBlank() {
            return documentInfo == null || documentInfo.isBlank();
        }
    }
}
