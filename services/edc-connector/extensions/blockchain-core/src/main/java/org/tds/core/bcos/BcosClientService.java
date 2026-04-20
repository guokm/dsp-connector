package org.tds.core.bcos;

import org.fisco.bcos.sdk.v3.BcosSDK;
import org.fisco.bcos.sdk.v3.client.Client;
import org.fisco.bcos.sdk.v3.config.ConfigOption;
import org.fisco.bcos.sdk.v3.config.model.ConfigProperty;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * FISCO BCOS 网络通信服务中心
 * 解析底层 RPC 参数及 SSL 证书并持有对 FISCO 节点群组 Group0 的全局通信句柄
 */
public class BcosClientService {
    private static final List<String> DEFAULT_ACCOUNT_FILE_NAMES = List.of("chain-account.pem", "account.pem", "node.pem");

    private Client client;
    private String group;
    private String peerIpPort;
    private String certPath;
    private String keyStoreDir;
    private String accountFile;
    private boolean smCrypto;
    private boolean enabled;
    private String lastError;
    
    /**
     * @param peerIpPort 比如 "127.0.0.1:20200"
     * @param smCrypto 是否开启国密支持
     */
    public void init(String peerIpPort, String certPath, String keyStoreDir, String accountFile, String group, boolean smCrypto) throws Exception {
        this.enabled = true;
        this.lastError = null;
        this.certPath = certPath;
        this.keyStoreDir = keyStoreDir;
        this.accountFile = accountFile;
        this.smCrypto = smCrypto;
        validateDirectory("cert path", certPath);
        validateDirectory("account key store dir", keyStoreDir);

        ConfigProperty property = new ConfigProperty();
        
        // 核心一：网络连接配置
        Map<String, Object> network = new HashMap<>();
        network.put("peers", List.of(peerIpPort));
        property.setNetwork(network);
        
        // 核心二：用于签名交易的私钥凭证设定 
        Map<String, Object> account = new HashMap<>();
        account.put("keyStoreDir", keyStoreDir);
        account.put("accountAddress", ""); 
        account.put("accountFileFormat", "pem");
        account.put("accountFilePath", resolvePemAccountFile(keyStoreDir, accountFile));
        property.setAccount(account);
        
        // 核心三：通讯证书配置
        Map<String, Object> cryptoMaterial = new HashMap<>();
        cryptoMaterial.put("certPath", certPath);
        cryptoMaterial.put("useSMCrypto", String.valueOf(smCrypto));
        property.setCryptoMaterial(cryptoMaterial);

        // 组装并初始化全局唯一对象 Client
        ConfigOption configOption = new ConfigOption(property);
        BcosSDK bcosSDK = new BcosSDK(configOption);
        
        // 获取默认群组操作句柄
        this.client = bcosSDK.getClient(group);
        this.group = group;
        this.peerIpPort = peerIpPort;
    }

    public void markDisabled() {
        this.enabled = false;
        this.client = null;
        this.lastError = null;
    }

    public void markInitializationFailure(String error) {
        this.enabled = true;
        this.client = null;
        this.lastError = error;
    }
    
    public Client getClient() {
        return client;
    }

    public boolean isReady() {
        return client != null;
    }

    public String getGroup() {
        return group;
    }

    public String getPeerIpPort() {
        return peerIpPort;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public String getCertPath() {
        return certPath;
    }

    public String getKeyStoreDir() {
        return keyStoreDir;
    }

    public String getAccountFile() {
        return accountFile;
    }

    public boolean isSmCrypto() {
        return smCrypto;
    }

    public String getLastError() {
        return lastError;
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
                throw new IllegalArgumentException("Configured blockchain account pem file does not exist: " + pemFile);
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
                "No blockchain account pem file found in " + keyStoreDir
                        + ". Expected one of: " + String.join(", ", DEFAULT_ACCOUNT_FILE_NAMES));
    }
}
