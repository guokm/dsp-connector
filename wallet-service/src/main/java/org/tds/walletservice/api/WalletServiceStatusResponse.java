package org.tds.walletservice.api;

public class WalletServiceStatusResponse {
    private String service;
    private boolean enabled;
    private boolean ready;
    private boolean chainEnabled;
    private boolean chainReady;
    private boolean tokenReady;
    private String peer;
    private String group;
    private String certPath;
    private String keyStoreDir;
    private boolean smCrypto;
    private String settlementContractAddress;
    private String tokenContractAddress;
    private String lastError;

    public String getService() {
        return service;
    }

    public void setService(String service) {
        this.service = service;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean isReady() {
        return ready;
    }

    public void setReady(boolean ready) {
        this.ready = ready;
    }

    public boolean isChainEnabled() {
        return chainEnabled;
    }

    public void setChainEnabled(boolean chainEnabled) {
        this.chainEnabled = chainEnabled;
    }

    public boolean isChainReady() {
        return chainReady;
    }

    public void setChainReady(boolean chainReady) {
        this.chainReady = chainReady;
    }

    public boolean isTokenReady() {
        return tokenReady;
    }

    public void setTokenReady(boolean tokenReady) {
        this.tokenReady = tokenReady;
    }

    public String getPeer() {
        return peer;
    }

    public void setPeer(String peer) {
        this.peer = peer;
    }

    public String getGroup() {
        return group;
    }

    public void setGroup(String group) {
        this.group = group;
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

    public String getLastError() {
        return lastError;
    }

    public void setLastError(String lastError) {
        this.lastError = lastError;
    }
}
