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
}
