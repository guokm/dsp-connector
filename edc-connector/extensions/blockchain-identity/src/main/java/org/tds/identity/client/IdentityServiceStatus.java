package org.tds.identity.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.ArrayList;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public class IdentityServiceStatus {
    private String service;
    private boolean enabled;
    private boolean ready;
    private String issuerDid;
    private String issuerName;
    private String protocolMode;
    private boolean chainEnabled;
    private boolean chainReady;
    private boolean anchorOnChain;
    private String chainSourceMode;
    private String peer;
    private String group;
    private String didRegistryAddress;
    private String lastError;
    private List<String> supportedFormats = new ArrayList<>();
    private List<String> supportedCredentialTypes = new ArrayList<>();
    private String message;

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

    public boolean isAnchorOnChain() {
        return anchorOnChain;
    }

    public void setAnchorOnChain(boolean anchorOnChain) {
        this.anchorOnChain = anchorOnChain;
    }

    public String getChainSourceMode() {
        return chainSourceMode;
    }

    public void setChainSourceMode(String chainSourceMode) {
        this.chainSourceMode = chainSourceMode;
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

    public String getDidRegistryAddress() {
        return didRegistryAddress;
    }

    public void setDidRegistryAddress(String didRegistryAddress) {
        this.didRegistryAddress = didRegistryAddress;
    }

    public String getLastError() {
        return lastError;
    }

    public void setLastError(String lastError) {
        this.lastError = lastError;
    }

    public List<String> getSupportedFormats() {
        return supportedFormats;
    }

    public void setSupportedFormats(List<String> supportedFormats) {
        this.supportedFormats = supportedFormats == null ? new ArrayList<>() : new ArrayList<>(supportedFormats);
    }

    public List<String> getSupportedCredentialTypes() {
        return supportedCredentialTypes;
    }

    public void setSupportedCredentialTypes(List<String> supportedCredentialTypes) {
        this.supportedCredentialTypes = supportedCredentialTypes == null ? new ArrayList<>() : new ArrayList<>(supportedCredentialTypes);
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
