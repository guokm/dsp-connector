package org.tds.contract;

import org.eclipse.edc.spi.monitor.Monitor;
import org.eclipse.edc.spi.result.ServiceResult;
import org.fisco.bcos.sdk.v3.client.Client;
import org.fisco.bcos.sdk.v3.transaction.manager.AssembleTransactionProcessor;
import org.fisco.bcos.sdk.v3.transaction.manager.TransactionProcessorFactory;
import org.fisco.bcos.sdk.v3.transaction.model.dto.TransactionResponse;
import org.tds.core.bcos.BcosClientService;

import java.math.BigInteger;
import java.util.List;

/**
 * DataContractNotary.sol 合约的 Java 调用封装
 * <p>
 * 提供两个核心操作：
 * <ul>
 *   <li>{@link #initiateTransfer} — 合约谈判达成 FINALIZED 时调用，在链上记录数据合约凭据</li>
 *   <li>{@link #completeTransfer} — 数据传输完成、SHA-256 哈希计算完毕后调用，封存数据指纹</li>
 * </ul>
 *
 * 两个操作均为链上写事务（需消耗 gas），采用同步等待接收结果。
 */
public class DataContractOnChainService {

    /** DataContractNotary.sol 最小 ABI */
    private static final String NOTARY_ABI = """
            [
              {"name":"initiateTransfer","type":"function","stateMutability":"nonpayable",
               "inputs":[
                 {"name":"_contractId","type":"string"},
                 {"name":"_providerDid","type":"string"},
                 {"name":"_consumerDid","type":"string"}
               ],"outputs":[]},
              {"name":"completeTransfer","type":"function","stateMutability":"nonpayable",
               "inputs":[
                 {"name":"_contractId","type":"string"},
                 {"name":"_dataHash","type":"string"}
               ],"outputs":[]},
              {"name":"markTransferFailed","type":"function","stateMutability":"nonpayable",
               "inputs":[
                 {"name":"_contractId","type":"string"},
                 {"name":"_reason","type":"string"}
               ],"outputs":[]},
              {"name":"getTransferLog","type":"function","stateMutability":"view",
               "inputs":[{"name":"_contractId","type":"string"}],
               "outputs":[
                 {"name":"contractId","type":"string"},
                 {"name":"providerDid","type":"string"},
                 {"name":"consumerDid","type":"string"},
                 {"name":"dataHash","type":"string"},
                 {"name":"status","type":"uint8"},
                 {"name":"initiatedAt","type":"uint256"},
                 {"name":"completedAt","type":"uint256"},
                 {"name":"updatedAt","type":"uint256"},
                 {"name":"failureReason","type":"string"}
               ]}
            ]""";

    private final Monitor monitor;
    private final BcosClientService bcosClientService;
    private final String notaryContractAddress;

    public DataContractOnChainService(Monitor monitor,
                                       BcosClientService bcosClientService,
                                       String notaryContractAddress) {
        this.monitor = monitor;
        this.bcosClientService = bcosClientService;
        this.notaryContractAddress = notaryContractAddress;
    }

    /**
     * 在链上发起数据交易记录（对应合约方法 initiateTransfer）
     *
     * @param contractId  EDC Contract Agreement ID
     * @param providerDid 提供方 DID（如 did:tds:provider-node）
     * @param consumerDid 消费方 DID（如 did:tds:consumer-node）
     * @return ServiceResult 包含链上交易 Hash 或错误信息
     */
    public ServiceResult<String> initiateTransfer(String contractId, String providerDid, String consumerDid) {
        if (!isReady()) {
            return ServiceResult.unexpected("DataContractOnChainService not ready (check blockchain config)");
        }
        try {
            var processor = buildProcessor();
            TransactionResponse response = processor.sendTransactionAndGetResponse(
                    notaryContractAddress, NOTARY_ABI, "initiateTransfer",
                    List.of(contractId, providerDid, consumerDid));

            return handleResponse("initiateTransfer", contractId, response);
        } catch (Exception e) {
            monitor.warning("[Contract] initiateTransfer exception for " + contractId + ": " + e.getMessage());
            return ServiceResult.unexpected("initiateTransfer exception: " + e.getMessage());
        }
    }

    /**
     * 在链上封存数据传输的完成记录（对应合约方法 completeTransfer）
     *
     * @param contractId EDC Contract Agreement ID
     * @param dataHash   数据文件的 SHA-256 哈希（十六进制字符串）
     * @return ServiceResult 包含链上交易 Hash 或错误信息
     */
    public ServiceResult<String> completeTransfer(String contractId, String dataHash) {
        if (!isReady()) {
            return ServiceResult.unexpected("DataContractOnChainService not ready");
        }
        try {
            var processor = buildProcessor();
            TransactionResponse response = processor.sendTransactionAndGetResponse(
                    notaryContractAddress, NOTARY_ABI, "completeTransfer",
                    List.of(contractId, dataHash));

            return handleResponse("completeTransfer", contractId, response);
        } catch (Exception e) {
            monitor.warning("[Contract] completeTransfer exception for " + contractId + ": " + e.getMessage());
            return ServiceResult.unexpected("completeTransfer exception: " + e.getMessage());
        }
    }

    public ServiceResult<String> markTransferFailed(String contractId, String reason) {
        if (!isReady()) {
            return ServiceResult.unexpected("DataContractOnChainService not ready");
        }
        try {
            var processor = buildProcessor();
            TransactionResponse response = processor.sendTransactionAndGetResponse(
                    notaryContractAddress, NOTARY_ABI, "markTransferFailed",
                    List.of(contractId, reason == null ? "" : reason));

            return handleResponse("markTransferFailed", contractId, response);
        } catch (Exception e) {
            monitor.warning("[Contract] markTransferFailed exception for " + contractId + ": " + e.getMessage());
            return ServiceResult.unexpected("markTransferFailed exception: " + e.getMessage());
        }
    }

    public ServiceResult<OnChainTransferStatus> queryTransferStatus(String contractId) {
        if (!isReady()) {
            return ServiceResult.unexpected("DataContractOnChainService not ready");
        }
        try {
            Client client = bcosClientService.getClient();
            var processor = buildProcessor();
            var response = processor.sendCall(
                    client.getCryptoSuite().getCryptoKeyPair().getAddress(),
                    notaryContractAddress, NOTARY_ABI, "getTransferLog", List.of(contractId));

            var result = response.getReturnObject();
            if (result == null || result.size() < 9) {
                return ServiceResult.notFound("No on-chain transfer log found for " + contractId);
            }

            var status = new OnChainTransferStatus(
                    stringValue(result, 0),
                    stringValue(result, 1),
                    stringValue(result, 2),
                    stringValue(result, 3),
                    intValue(result, 4),
                    longValue(result, 5),
                    longValue(result, 6),
                    longValue(result, 7),
                    stringValue(result, 8));
            return ServiceResult.success(status);
        } catch (Exception e) {
            monitor.warning("[Contract] queryTransferStatus exception for " + contractId + ": " + e.getMessage());
            return ServiceResult.unexpected("queryTransferStatus exception: " + e.getMessage());
        }
    }

    public boolean isReady() {
        return bcosClientService != null
                && bcosClientService.isReady()
                && notaryContractAddress != null
                && !notaryContractAddress.isBlank();
    }

    // ---------- private helpers ----------

    private AssembleTransactionProcessor buildProcessor() throws Exception {
        Client client = bcosClientService.getClient();
        return TransactionProcessorFactory.createAssembleTransactionProcessor(
                client, client.getCryptoSuite().getCryptoKeyPair());
    }

    /**
     * 统一解析 TransactionResponse：
     * 链上 status == "0x0" 表示成功，其余为失败。
     */
    private ServiceResult<String> handleResponse(String method, String contractId, TransactionResponse response) {
        var receipt = response.getTransactionReceipt();
        if (receipt == null) {
            return ServiceResult.unexpected(method + " returned null receipt for " + contractId);
        }
        String status = String.valueOf(receipt.getStatus());
        String txHash = receipt.getTransactionHash();

        if (isSuccessStatus(receipt.getStatus())) {
            monitor.info("[Contract] " + method + " OK. contractId=" + contractId + " txHash=" + txHash);
            return ServiceResult.success(txHash);
        } else {
            String msg = response.getReturnMessage() != null ? response.getReturnMessage() : status;
            monitor.warning("[Contract] " + method + " FAILED. contractId=" + contractId + " reason=" + msg);
            return ServiceResult.unexpected(method + " failed: " + msg);
        }
    }

    private String stringValue(List<Object> values, int index) {
        Object value = values.get(index);
        return value == null ? "" : String.valueOf(value);
    }

    private int intValue(List<Object> values, int index) {
        Object value = values.get(index);
        if (value instanceof Number number) {
            return number.intValue();
        }
        return new BigInteger(String.valueOf(value)).intValue();
    }

    private long longValue(List<Object> values, int index) {
        Object value = values.get(index);
        if (value instanceof Number number) {
            return number.longValue();
        }
        return new BigInteger(String.valueOf(value)).longValue();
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
}
