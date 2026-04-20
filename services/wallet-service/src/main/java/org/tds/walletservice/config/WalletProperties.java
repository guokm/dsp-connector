package org.tds.walletservice.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "wallet")
public class WalletProperties {
    private boolean productionMode;
    private boolean enabled = true;
    private String apiKey = "password";
    private final Chain chain = new Chain();

    public boolean isProductionMode() {
        return productionMode;
    }

    public void setProductionMode(boolean productionMode) {
        this.productionMode = productionMode;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    public Chain getChain() {
        return chain;
    }

    public static class Chain {
        private boolean masterEnabled;
        private boolean enabled;
        private String peerIpPort = "127.0.0.1:20200";
        private String certPath = "";
        private String keyStoreDir = "";
        private String accountFile = "";
        private String group = "group0";
        private boolean smCrypto;
        private String settlementContractAddress = "";
        private String tokenContractAddress = "";

        public boolean isMasterEnabled() {
            return masterEnabled;
        }

        public void setMasterEnabled(boolean masterEnabled) {
            this.masterEnabled = masterEnabled;
        }

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public String getPeerIpPort() {
            return peerIpPort;
        }

        public void setPeerIpPort(String peerIpPort) {
            this.peerIpPort = peerIpPort;
        }

        public String getCertPath() {
            return certPath;
        }

        public void setCertPath(String certPath) {
            this.certPath = certPath;
        }

        public String getKeyStoreDir() {
            return keyStoreDir;
        }

        public void setKeyStoreDir(String keyStoreDir) {
            this.keyStoreDir = keyStoreDir;
        }

        public String getAccountFile() {
            return accountFile;
        }

        public void setAccountFile(String accountFile) {
            this.accountFile = accountFile;
        }

        public String getGroup() {
            return group;
        }

        public void setGroup(String group) {
            this.group = group;
        }

        public boolean isSmCrypto() {
            return smCrypto;
        }

        public void setSmCrypto(boolean smCrypto) {
            this.smCrypto = smCrypto;
        }

        public String getSettlementContractAddress() {
            return settlementContractAddress;
        }

        public void setSettlementContractAddress(String settlementContractAddress) {
            this.settlementContractAddress = settlementContractAddress;
        }

        public String getTokenContractAddress() {
            return tokenContractAddress;
        }

        public void setTokenContractAddress(String tokenContractAddress) {
            this.tokenContractAddress = tokenContractAddress;
        }
    }
}
