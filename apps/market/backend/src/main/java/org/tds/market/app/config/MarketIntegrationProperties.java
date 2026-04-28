package org.tds.market.app.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "tds.market")
public class MarketIntegrationProperties {
    private final TrustedSpace trustedSpace = new TrustedSpace();
    private final EnterpriseDetail enterpriseDetail = new EnterpriseDetail();
    private final ConnectorCatalog connectorCatalog = new ConnectorCatalog();
    private final ConnectorManagement connectorManagement = new ConnectorManagement();
    private final AccountAccess accountAccess = new AccountAccess();
    private final IdentityCredential identityCredential = new IdentityCredential();

    public TrustedSpace getTrustedSpace() {
        return trustedSpace;
    }

    public EnterpriseDetail getEnterpriseDetail() {
        return enterpriseDetail;
    }

    public ConnectorCatalog getConnectorCatalog() {
        return connectorCatalog;
    }

    public ConnectorManagement getConnectorManagement() {
        return connectorManagement;
    }

    public AccountAccess getAccountAccess() {
        return accountAccess;
    }

    public IdentityCredential getIdentityCredential() {
        return identityCredential;
    }

    public static class TrustedSpace {
        private String mode = "mock";
        private String baseUrl = "";
        private String identityServiceBaseUrl = "";
        private String walletServiceBaseUrl = "";
        private String identityStsIssuePath = "/tds/identity/sts/issue";
        private String walletQueryPath = "/tds/wallets";
        private String transactionQueryPath = "/tds/transactions";
        private String settlementQueryPath = "/tds/settlements";
        private String assetCreatePath = "";
        private String exchangeStartPath = "";
        private String authHeader = "X-Market-Service-Token";
        private String authToken = "";
        private int stsTtlMinutes = 30;

        public String getMode() {
            return mode;
        }

        public void setMode(String mode) {
            this.mode = mode;
        }

        public String getBaseUrl() {
            return baseUrl;
        }

        public void setBaseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
        }

        public String getIdentityServiceBaseUrl() {
            return identityServiceBaseUrl;
        }

        public void setIdentityServiceBaseUrl(String identityServiceBaseUrl) {
            this.identityServiceBaseUrl = identityServiceBaseUrl;
        }

        public String getWalletServiceBaseUrl() {
            return walletServiceBaseUrl;
        }

        public void setWalletServiceBaseUrl(String walletServiceBaseUrl) {
            this.walletServiceBaseUrl = walletServiceBaseUrl;
        }

        public String getIdentityStsIssuePath() {
            return identityStsIssuePath;
        }

        public void setIdentityStsIssuePath(String identityStsIssuePath) {
            this.identityStsIssuePath = identityStsIssuePath;
        }

        public String getWalletQueryPath() {
            return walletQueryPath;
        }

        public void setWalletQueryPath(String walletQueryPath) {
            this.walletQueryPath = walletQueryPath;
        }

        public String getTransactionQueryPath() {
            return transactionQueryPath;
        }

        public void setTransactionQueryPath(String transactionQueryPath) {
            this.transactionQueryPath = transactionQueryPath;
        }

        public String getSettlementQueryPath() {
            return settlementQueryPath;
        }

        public void setSettlementQueryPath(String settlementQueryPath) {
            this.settlementQueryPath = settlementQueryPath;
        }

        public String getAssetCreatePath() {
            return assetCreatePath;
        }

        public void setAssetCreatePath(String assetCreatePath) {
            this.assetCreatePath = assetCreatePath;
        }

        public String getExchangeStartPath() {
            return exchangeStartPath;
        }

        public void setExchangeStartPath(String exchangeStartPath) {
            this.exchangeStartPath = exchangeStartPath;
        }

        public String getAuthHeader() {
            return authHeader;
        }

        public void setAuthHeader(String authHeader) {
            this.authHeader = authHeader;
        }

        public String getAuthToken() {
            return authToken;
        }

        public void setAuthToken(String authToken) {
            this.authToken = authToken;
        }

        public int getStsTtlMinutes() {
            return stsTtlMinutes;
        }

        public void setStsTtlMinutes(int stsTtlMinutes) {
            this.stsTtlMinutes = stsTtlMinutes;
        }
    }

    public static class EnterpriseDetail {
        private String mode = "local";
        private String authHeader = "";
        private String authToken = "";

        public String getMode() {
            return mode;
        }

        public void setMode(String mode) {
            this.mode = mode;
        }

        public String getAuthHeader() {
            return authHeader;
        }

        public void setAuthHeader(String authHeader) {
            this.authHeader = authHeader;
        }

        public String getAuthToken() {
            return authToken;
        }

        public void setAuthToken(String authToken) {
            this.authToken = authToken;
        }
    }

    public static class ConnectorCatalog {
        private String mode = "local";
        private String catalogPath = "/catalog";
        private String authHeader = "";
        private String authToken = "";

        public String getMode() {
            return mode;
        }

        public void setMode(String mode) {
            this.mode = mode;
        }

        public String getCatalogPath() {
            return catalogPath;
        }

        public void setCatalogPath(String catalogPath) {
            this.catalogPath = catalogPath;
        }

        public String getAuthHeader() {
            return authHeader;
        }

        public void setAuthHeader(String authHeader) {
            this.authHeader = authHeader;
        }

        public String getAuthToken() {
            return authToken;
        }

        public void setAuthToken(String authToken) {
            this.authToken = authToken;
        }
    }

    public static class ConnectorManagement {
        private String mode = "local";
        private String healthPath = "/health";
        private String challengePath = "/identity/challenges";
        private String verifyChallengePath = "/identity/challenges/verify";
        private String credentialIssuePath = "/identity/credentials/issue";
        private String credentialVerifyPath = "/identity/credentials/verify";
        private String authHeader = "";
        private String authToken = "";

        public String getMode() {
            return mode;
        }

        public void setMode(String mode) {
            this.mode = mode;
        }

        public String getHealthPath() {
            return healthPath;
        }

        public void setHealthPath(String healthPath) {
            this.healthPath = healthPath;
        }

        public String getChallengePath() {
            return challengePath;
        }

        public void setChallengePath(String challengePath) {
            this.challengePath = challengePath;
        }

        public String getVerifyChallengePath() {
            return verifyChallengePath;
        }

        public void setVerifyChallengePath(String verifyChallengePath) {
            this.verifyChallengePath = verifyChallengePath;
        }

        public String getCredentialIssuePath() {
            return credentialIssuePath;
        }

        public void setCredentialIssuePath(String credentialIssuePath) {
            this.credentialIssuePath = credentialIssuePath;
        }

        public String getCredentialVerifyPath() {
            return credentialVerifyPath;
        }

        public void setCredentialVerifyPath(String credentialVerifyPath) {
            this.credentialVerifyPath = credentialVerifyPath;
        }

        public String getAuthHeader() {
            return authHeader;
        }

        public void setAuthHeader(String authHeader) {
            this.authHeader = authHeader;
        }

        public String getAuthToken() {
            return authToken;
        }

        public void setAuthToken(String authToken) {
            this.authToken = authToken;
        }
    }

    public static class AccountAccess {
        private String verificationMode = "local-date";
        private String authMode = "local-session";
        private String baseUrl = "";
        private String smsVerifyPath = "/sms/verify";
        private String iamLoginPath = "/iam/login";
        private String iamRefreshPath = "/iam/token/refresh";
        private String authHeader = "";
        private String authToken = "";

        public String getVerificationMode() {
            return verificationMode;
        }

        public void setVerificationMode(String verificationMode) {
            this.verificationMode = verificationMode;
        }

        public String getAuthMode() {
            return authMode;
        }

        public void setAuthMode(String authMode) {
            this.authMode = authMode;
        }

        public String getBaseUrl() {
            return baseUrl;
        }

        public void setBaseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
        }

        public String getSmsVerifyPath() {
            return smsVerifyPath;
        }

        public void setSmsVerifyPath(String smsVerifyPath) {
            this.smsVerifyPath = smsVerifyPath;
        }

        public String getIamLoginPath() {
            return iamLoginPath;
        }

        public void setIamLoginPath(String iamLoginPath) {
            this.iamLoginPath = iamLoginPath;
        }

        public String getIamRefreshPath() {
            return iamRefreshPath;
        }

        public void setIamRefreshPath(String iamRefreshPath) {
            this.iamRefreshPath = iamRefreshPath;
        }

        public String getAuthHeader() {
            return authHeader;
        }

        public void setAuthHeader(String authHeader) {
            this.authHeader = authHeader;
        }

        public String getAuthToken() {
            return authToken;
        }

        public void setAuthToken(String authToken) {
            this.authToken = authToken;
        }
    }

    public static class IdentityCredential {
        private String mode = "local";
        private String baseUrl = "";
        private String issuePath = "/identity/credentials/issue";
        private String revokePath = "/identity/credentials/revoke";
        private String verifyPath = "/identity/credentials/verify";
        private String authHeader = "";
        private String authToken = "";

        public String getMode() {
            return mode;
        }

        public void setMode(String mode) {
            this.mode = mode;
        }

        public String getBaseUrl() {
            return baseUrl;
        }

        public void setBaseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
        }

        public String getIssuePath() {
            return issuePath;
        }

        public void setIssuePath(String issuePath) {
            this.issuePath = issuePath;
        }

        public String getRevokePath() {
            return revokePath;
        }

        public void setRevokePath(String revokePath) {
            this.revokePath = revokePath;
        }

        public String getVerifyPath() {
            return verifyPath;
        }

        public void setVerifyPath(String verifyPath) {
            this.verifyPath = verifyPath;
        }

        public String getAuthHeader() {
            return authHeader;
        }

        public void setAuthHeader(String authHeader) {
            this.authHeader = authHeader;
        }

        public String getAuthToken() {
            return authToken;
        }

        public void setAuthToken(String authToken) {
            this.authToken = authToken;
        }
    }
}
