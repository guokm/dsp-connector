package org.tds.market.domain.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public final class MarketModels {
    private MarketModels() {
    }

    public record PageResult<T>(List<T> records, long total) {
    }

    public record MetricCard(String label, String value, String trend, String status) {
    }

    public record Overview(
            List<MetricCard> metrics,
            List<MarketListing> hotListings,
            List<MarketOrder> recentOrders,
            List<MarketConnector> connectorHealth,
            List<AuditRecord> auditTrail) {
    }

    public record PlatformAccount(
            String accountId,
            String loginName,
            String phone,
            String email,
            String displayName,
            String accountType,
            String realNameStatus,
            String status) {
    }

    public record SubjectContext(
            String contextId,
            String subjectType,
            String subjectOrgId,
            String displayName,
            String connectorId,
            List<String> roles) {
    }

    public record Organization(
            String orgId,
            String orgName,
            String orgType,
            String did,
            String identityStatus,
            String vcStatus,
            String onboardingStatus,
            String status,
            LocalDateTime createdAt) {
    }

    public record OrganizationMembership(
            String accountId,
            String orgId,
            String memberType,
            String source,
            String status,
            LocalDateTime joinedAt) {
    }

    public record PartnerRelation(
            String enterpriseOrgId,
            String partnerOrgId,
            List<String> authorizationScope,
            String trustStatus,
            String status) {
    }

    public record MarketConnector(
            String connectorId,
            String connectorName,
            String ownerOrgId,
            String ownerOrgName,
            String participantId,
            String connectorDid,
            String protocolAddress,
            String managementBaseUrl,
            String deploymentMode,
            List<String> capabilities,
            String healthStatus,
            String trustStatus,
            String status,
            LocalDateTime lastHeartbeatAt,
            LocalDateTime lastCatalogSyncedAt) {
    }

    public record ConnectorHealthRecord(
            String connectorId,
            String checkType,
            String checkStatus,
            long latencyMs,
            String message,
            LocalDateTime checkedAt) {
    }

    public record CredentialSnapshot(
            String subjectType,
            String subjectId,
            String did,
            String credentialId,
            String credentialType,
            String issuerDid,
            String credentialStatus,
            String verifyStatus,
            LocalDateTime issuedAt,
            LocalDateTime expiresAt) {
    }

    public record MarketListing(
            String listingId,
            String globalAssetKey,
            String providerOrgId,
            String providerOrgName,
            String providerConnectorId,
            String providerDid,
            String assetId,
            String title,
            String description,
            String themeDomain,
            List<String> tags,
            String sensitivityLevel,
            String sampleSummary,
            List<Map<String, String>> fieldSummary,
            String policySummary,
            String pricingMode,
            String applyMode,
            String visibility,
            String listingStatus,
            LocalDateTime catalogSyncedAt) {
    }

    public record MarketOrder(
            String orderId,
            String listingId,
            String assetTitle,
            String providerOrgId,
            String providerConnectorId,
            String consumerSubjectType,
            String consumerOrgId,
            String consumerOrgName,
            String consumerConnectorId,
            String applicantAccountId,
            String applicantName,
            String usagePurpose,
            String deliveryMode,
            String approvalStatus,
            String trustStatus,
            String exchangeStatus,
            String billingStatus,
            String stsGrantId,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {
    }

    public record ExchangeExecution(
            String executionId,
            String orderId,
            String negotiationId,
            String contractAgreementId,
            String transferId,
            String providerConnectorId,
            String consumerConnectorId,
            String exchangeStatus,
            String errorMessage,
            LocalDateTime startedAt,
            LocalDateTime completedAt) {
    }

    public record StsGrantSnapshot(
            String grantId,
            String subjectAccountId,
            String subjectOrgId,
            String connectorId,
            String assetId,
            String listingId,
            String orderId,
            String audience,
            String scope,
            String tokenFingerprint,
            String status,
            LocalDateTime issuedAt,
            LocalDateTime expiresAt) {
    }

    public record BillingRecord(
            String billingId,
            String orderId,
            String payerSubjectType,
            String payerOrgId,
            String payerAccountId,
            String payeeOrgId,
            BigDecimal amount,
            String currency,
            String billingStatus,
            String walletSettlementId,
            LocalDateTime createdAt) {
    }

    public record AuditRecord(
            String auditId,
            String requestId,
            String accountId,
            String orgId,
            String operationType,
            String businessType,
            String businessId,
            String result,
            String detail,
            LocalDateTime createdAt) {
    }

    public record CreateOrganizationRequest(String orgName, String orgType, String applicantAccountId) {
    }

    public record RegisterAccountRequest(String loginName, String phone, String email, String displayName, String accountType) {
    }

    public record LoginRequest(String loginName) {
    }

    public record InviteMemberRequest(String accountId, String memberType, List<String> roles) {
    }

    public record CreateConnectorRequest(
            String connectorId,
            String connectorName,
            String ownerOrgId,
            String participantId,
            String connectorDid,
            String protocolAddress,
            String managementBaseUrl,
            String deploymentMode,
            List<String> capabilities) {
    }

    public record CreateOrderRequest(
            String listingId,
            String consumerSubjectType,
            String consumerOrgId,
            String consumerConnectorId,
            String applicantAccountId,
            String usagePurpose,
            String deliveryMode) {
    }

    public record IssueStsRequest(
            String subjectAccountId,
            String subjectOrgId,
            String connectorId,
            String assetId,
            String listingId,
            String orderId,
            String audience,
            String scope) {
    }
}
