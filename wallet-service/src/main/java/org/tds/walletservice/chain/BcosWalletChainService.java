package org.tds.walletservice.chain;

import jakarta.annotation.PostConstruct;
import org.fisco.bcos.sdk.v3.BcosSDK;
import org.fisco.bcos.sdk.v3.client.Client;
import org.fisco.bcos.sdk.v3.config.ConfigOption;
import org.fisco.bcos.sdk.v3.config.model.ConfigProperty;
import org.fisco.bcos.sdk.v3.transaction.manager.AssembleTransactionProcessor;
import org.fisco.bcos.sdk.v3.transaction.manager.TransactionProcessorFactory;
import org.fisco.bcos.sdk.v3.transaction.model.dto.TransactionResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.tds.walletservice.config.WalletProperties;
import org.tds.walletservice.domain.WalletSettlementRecord;

import java.math.BigInteger;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class BcosWalletChainService {
    private static final Logger LOGGER = LoggerFactory.getLogger(BcosWalletChainService.class);

    private static final String SETTLEMENT_ABI = """
            [
              {"name":"recordSettlement","type":"function","stateMutability":"nonpayable",
               "inputs":[
                 {"name":"_settlementId","type":"string"},
                 {"name":"_transferId","type":"string"},
                 {"name":"_contractId","type":"string"},
                 {"name":"_assetId","type":"string"},
                 {"name":"_connectorId","type":"string"},
                 {"name":"_publisherUserId","type":"string"},
                 {"name":"_walletUserId","type":"string"},
                 {"name":"_walletAddress","type":"address"},
                 {"name":"_amount","type":"uint256"},
                 {"name":"_ratioBps","type":"uint256"}
               ],"outputs":[]}
            ]""";

    private final WalletProperties walletProperties;
    private Client client;
    private String lastError;

    public BcosWalletChainService(WalletProperties walletProperties) {
        this.walletProperties = walletProperties;
    }

    @PostConstruct
    public void initialize() {
        if (!walletProperties.getChain().isMasterEnabled() || !walletProperties.getChain().isEnabled()) {
            return;
        }

        try {
            validateDirectory("cert path", walletProperties.getChain().getCertPath());
            validateDirectory("account key store dir", walletProperties.getChain().getKeyStoreDir());

            var property = new ConfigProperty();

            Map<String, Object> network = new HashMap<>();
            network.put("peers", List.of(walletProperties.getChain().getPeerIpPort()));
            property.setNetwork(network);

            Map<String, Object> account = new HashMap<>();
            account.put("keyStoreDir", walletProperties.getChain().getKeyStoreDir());
            account.put("accountAddress", "");
            account.put("accountFileFormat", "pem");
            account.put("accountFilePath", resolvePemAccountFile(walletProperties.getChain().getKeyStoreDir()));
            property.setAccount(account);

            Map<String, Object> cryptoMaterial = new HashMap<>();
            cryptoMaterial.put("certPath", walletProperties.getChain().getCertPath());
            cryptoMaterial.put("useSMCrypto", String.valueOf(walletProperties.getChain().isSmCrypto()));
            property.setCryptoMaterial(cryptoMaterial);

            var configOption = new ConfigOption(property);
            var bcosSDK = new BcosSDK(configOption);
            client = bcosSDK.getClient(walletProperties.getChain().getGroup());
            lastError = null;
        } catch (Exception exception) {
            client = null;
            lastError = exception.getMessage();
            LOGGER.warn("Wallet chain client initialization failed: {}", exception.getMessage());
        }
    }

    public boolean isChainEnabled() {
        return walletProperties.getChain().isMasterEnabled() && walletProperties.getChain().isEnabled();
    }

    public boolean isReady() {
        return client != null
                && walletProperties.getChain().isEnabled()
                && walletProperties.getChain().getSettlementContractAddress() != null
                && !walletProperties.getChain().getSettlementContractAddress().isBlank();
    }

    public String getLastError() {
        return lastError;
    }

    public String getPeer() {
        return walletProperties.getChain().getPeerIpPort();
    }

    public String getGroup() {
        return walletProperties.getChain().getGroup();
    }

    public String getCertPath() {
        return walletProperties.getChain().getCertPath();
    }

    public String getKeyStoreDir() {
        return walletProperties.getChain().getKeyStoreDir();
    }

    public boolean isSmCrypto() {
        return walletProperties.getChain().isSmCrypto();
    }

    public String getSettlementContractAddress() {
        return walletProperties.getChain().getSettlementContractAddress();
    }

    public ChainRecordResult recordSettlement(WalletSettlementRecord record) {
        if (!isReady()) {
            return new ChainRecordResult(false, "", firstNonBlank(lastError, "Wallet chain service is not ready"));
        }

        try {
            // 这里直接使用 ABI + 通用处理器，避免钱包服务再依赖额外的 Solidity wrapper 生成流程。
            AssembleTransactionProcessor processor =
                    TransactionProcessorFactory.createAssembleTransactionProcessor(
                            client, client.getCryptoSuite().getCryptoKeyPair());

            TransactionResponse response = processor.sendTransactionAndGetResponse(
                    walletProperties.getChain().getSettlementContractAddress(),
                    SETTLEMENT_ABI,
                    "recordSettlement",
                    List.of(
                            record.getSettlementId(),
                            firstNonBlank(record.getTransferId()),
                            firstNonBlank(record.getContractId()),
                            firstNonBlank(record.getAssetId()),
                            firstNonBlank(record.getConnectorId()),
                            firstNonBlank(record.getPublisherUserId()),
                            firstNonBlank(record.getWalletUserId()),
                            firstNonBlank(record.getWalletAddress()),
                            BigInteger.valueOf(record.getSettlementAmount() == null ? 0L : record.getSettlementAmount()),
                            BigInteger.valueOf(record.getSettlementRatioBps() == null ? 0 : record.getSettlementRatioBps())));

            var receipt = response.getTransactionReceipt();
            if (receipt != null && isSuccessStatus(receipt.getStatus())) {
                return new ChainRecordResult(true, receipt.getTransactionHash(), "");
            }

            return new ChainRecordResult(false, "", firstNonBlank(response.getReturnMessage(), "unknown"));
        } catch (Exception exception) {
            LOGGER.warn("Wallet chain anchor failed: {}", exception.getMessage());
            return new ChainRecordResult(false, "", exception.getMessage());
        }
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

    private String resolvePemAccountFile(String keyStoreDir) {
        var pemFile = Path.of(keyStoreDir, "sdk.key");
        if (!Files.isRegularFile(pemFile)) {
            throw new IllegalArgumentException("Wallet chain pem account file does not exist: " + pemFile);
        }
        return pemFile.toString();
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

    private String firstNonBlank(String... values) {
        for (var value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return "";
    }

    public record ChainRecordResult(boolean succeeded, String txHash, String errorDetail) {
    }
}
