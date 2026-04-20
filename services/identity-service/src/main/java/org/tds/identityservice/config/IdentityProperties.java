package org.tds.identityservice.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties(prefix = "identity")
public class IdentityProperties {
    private boolean productionMode;
    private boolean enabled = true;
    private String apiKey = "password";
    private String issuerDid = "did:tds:identity-issuer";
    private String issuerName = "TDS Identity Issuer";
    private String protocolMode = "dcp-prepared";
    private String supportedFormats = "JSON_LD_VC,JWT_VC_JSON";
    private String supportedCredentialTypes = "TdsIdentityCredential,TdsConnectorIdentityCredential";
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

    public String getIssuerDid() {
        return issuerDid;
    }

    public void setIssuerDid(String issuerDid) {
        this.issuerDid = issuerDid;
    }

    public String getIssuerName() {
        return issuerName;
    }

    public void setIssuerName(String issuerName) {
        this.issuerName = issuerName;
    }

    public String getProtocolMode() {
        return protocolMode;
    }

    public void setProtocolMode(String protocolMode) {
        this.protocolMode = protocolMode;
    }

    public String getSupportedFormats() {
        return supportedFormats;
    }

    public void setSupportedFormats(String supportedFormats) {
        this.supportedFormats = supportedFormats;
    }

    public String getSupportedCredentialTypes() {
        return supportedCredentialTypes;
    }

    public void setSupportedCredentialTypes(String supportedCredentialTypes) {
        this.supportedCredentialTypes = supportedCredentialTypes;
    }

    public List<String> supportedFormatList() {
        return splitList(supportedFormats);
    }

    public List<String> supportedCredentialTypeList() {
        return splitList(supportedCredentialTypes);
    }

    public Chain getChain() {
        return chain;
    }

    private List<String> splitList(String raw) {
        if (raw == null || raw.isBlank()) {
            return List.of();
        }
        return List.of(raw.split(",")).stream()
                .map(String::trim)
                .filter(item -> !item.isBlank())
                .toList();
    }

    public static class Chain {
        private boolean masterEnabled = false;
        private boolean enabled = true;
        private boolean anchorOnChain = false;
        private String peerIpPort = "127.0.0.1:20200";
        private String certPath = "/app/blockchain/cert";
        private String keyStoreDir = "/app/blockchain/accounts";
        private String accountFile = "";
        private String group = "group0";
        private boolean smCrypto = false;
        private String didRegistryAddress = "";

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

        public boolean isAnchorOnChain() {
            return anchorOnChain;
        }

        public void setAnchorOnChain(boolean anchorOnChain) {
            this.anchorOnChain = anchorOnChain;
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

        public String getDidRegistryAddress() {
            return didRegistryAddress;
        }

        public void setDidRegistryAddress(String didRegistryAddress) {
            this.didRegistryAddress = didRegistryAddress;
        }
    }
}
