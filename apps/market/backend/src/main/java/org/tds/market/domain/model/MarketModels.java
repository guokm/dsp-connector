package org.tds.market.domain.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "数据市场 API 领域模型集合")
public final class MarketModels {
    private MarketModels() {
    }

    @Schema(description = "分页查询结果")
    public record PageResult<T>(
            @Schema(description = "当前页记录列表") List<T> records,
            @Schema(description = "符合条件的记录总数") long total) {
    }

    @Schema(description = "首页指标卡片")
    public record MetricCard(
            @Schema(description = "指标名称") String label,
            @Schema(description = "指标值") String value,
            @Schema(description = "趋势或提示文案") String trend,
            @Schema(description = "指标状态") String status) {
    }

    @Schema(description = "市场总览响应，包含指标、热门资产、近期订单、Connector 健康和审计轨迹")
    public record Overview(
            List<MetricCard> metrics,
            List<MarketListing> hotListings,
            List<MarketOrder> recentOrders,
            List<MarketConnector> connectorHealth,
            List<AuditRecord> auditTrail) {
    }

    @Schema(description = "数据市场平台账号")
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

    @Schema(description = "账号当前可代表的主体上下文")
    public record SubjectContext(
            String contextId,
            String subjectType,
            String subjectOrgId,
            String displayName,
            String connectorId,
            List<String> roles) {
    }

    @Schema(description = "入驻组织或个人主体")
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

    @Schema(description = "账号与组织的成员关系")
    public record OrganizationMembership(
            String accountId,
            String orgId,
            String memberType,
            String source,
            String status,
            LocalDateTime joinedAt) {
    }

    @Schema(description = "企业与伙伴之间的数据协作授权关系")
    public record PartnerRelation(
            String enterpriseOrgId,
            String partnerOrgId,
            List<String> authorizationScope,
            String trustStatus,
            String status) {
    }

    @Schema(description = "入驻市场的可信数据空间 Connector")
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

    @Schema(description = "Connector 健康检查记录")
    public record ConnectorHealthRecord(
            String connectorId,
            String checkType,
            String checkStatus,
            long latencyMs,
            String message,
            LocalDateTime checkedAt) {
    }

    @Schema(description = "DID/VC 凭证快照")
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

    @Schema(description = "平台授予企业的身份颁发权")
    public record OrgIssuerAuthorization(
            String authorizationId,
            String orgId,
            String issuerDid,
            List<String> credentialTypes,
            List<String> scopes,
            String status,
            String grantedBy,
            LocalDateTime grantedAt,
            LocalDateTime revokedAt) {
    }

    @Schema(description = "企业给用户或主体颁发身份后的绑定投影")
    public record SubjectCredentialBinding(
            String bindingId,
            String issuerOrgId,
            String subjectAccountId,
            String subjectOrgId,
            String subjectDid,
            String credentialId,
            String credentialType,
            String status,
            LocalDateTime issuedAt,
            LocalDateTime expiresAt) {
    }

    @Schema(description = "数据市场资产名片")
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

    @Schema(description = "Connector Catalog 原始快照")
    public record CatalogSnapshot(
            String snapshotId,
            String connectorId,
            String sourceUrl,
            String payloadHash,
            String syncStatus,
            String rawPayload,
            LocalDateTime capturedAt) {
    }

    @Schema(description = "市场资产使用订单")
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

    @Schema(description = "资产使用审批策略")
    public record OrderApprovalPolicy(
            String policyId,
            String listingId,
            String providerOrgId,
            String approvalMode,
            String identityRequirement,
            String approverType,
            String status,
            LocalDateTime updatedAt) {
    }


    @Schema(description = "市场门户资产发布草稿")
    public record PortalDraft(
            String draftId,
            String accountId,
            String subjectContextId,
            String subjectOrgId,
            String subjectType,
            String subjectDisplayName,
            String sourceConnectorId,
            String title,
            String themeDomain,
            String sensitivityLevel,
            String pricingMode,
            String detailUrl,
            String detailApi,
            String description,
            String policySummary,
            String enterpriseApprovalStatus,
            String marketReviewStatus,
            String trustedSpaceStatus,
            String detailSyncStatus,
            String draftStatus,
            String listingId,
            String externalAssetId,
            List<String> validationErrors,
            LocalDateTime updatedAt) {
    }

    @Schema(description = "资产详情脱敏快照")
    public record AssetDetailSnapshot(
            String listingId,
            String detailUrl,
            String detailApi,
            String syncStatus,
            List<Map<String, Object>> sanitizedSections,
            List<String> sanitizerWarnings,
            String errorMessage,
            LocalDateTime updatedAt) {
    }

    @Schema(description = "市场发布审核与可信空间流程快照")
    public record ListingPublishWorkflow(
            String listingId,
            String draftId,
            String sourcePublishOrderId,
            Integer assetVersion,
            String enterpriseApprovalStatus,
            String approvalProof,
            String marketReviewStatus,
            String marketReviewComment,
            String trustedSpaceStatus,
            String trustedSpaceAssetId,
            String detailSyncStatus,
            String detailUrl,
            String detailApi,
            List<String> sanitizerWarnings,
            LocalDateTime updatedAt) {
    }

    @Schema(description = "可信数据空间交换执行记录")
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

    @Schema(description = "可信空间交换状态事件投影")
    public record ExchangeStatusEvent(
            String eventId,
            String orderId,
            String negotiationId,
            String contractAgreementId,
            String transferId,
            String exchangeStatus,
            String traceId,
            String signatureVerified,
            String errorMessage,
            LocalDateTime eventTime) {
    }

    @Schema(description = "STS 授权令牌签发快照")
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

    @Schema(description = "市场账单镜像记录")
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


    @Schema(description = "钱包服务投影视图")
    public record WalletProjection(
            String projectionId,
            String subjectType,
            String subjectId,
            String walletId,
            String walletStatus,
            String balance,
            String currency,
            String settlementStatus,
            String projectionSource,
            LocalDateTime updatedAt) {
    }

    @Schema(description = "可信数据空间底座钱包状态快照")
    public record WalletSnapshot(
            String snapshotId,
            String subjectType,
            String subjectId,
            String walletId,
            String walletDid,
            String balance,
            String currency,
            String status,
            String traceId,
            String signatureVerified,
            LocalDateTime capturedAt) {
    }

    @Schema(description = "wallet-service 结算快照")
    public record SettlementSnapshot(
            String snapshotId,
            String orderId,
            String settlementId,
            String walletId,
            String amount,
            String currency,
            String status,
            String traceId,
            String signatureVerified,
            LocalDateTime capturedAt) {
    }

    @Schema(description = "审计不可篡改归档记录")
    public record AuditArchiveRecord(
            String archiveId,
            String auditId,
            String previousHash,
            String currentHash,
            String archiveStatus,
            LocalDateTime archivedAt) {
    }

    @Schema(description = "市场审计记录")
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

    @Schema(description = "组织入驻申请请求")
    public record CreateOrganizationRequest(
            @Schema(description = "组织名称") String orgName,
            @Schema(description = "组织类型，例如 ENTERPRISE") String orgType,
            @Schema(description = "申请人平台账号 ID") String applicantAccountId) {
    }

    @Schema(description = "用户注册请求，手机验证码默认使用当前日期 yyMMdd")
    public record RegisterAccountRequest(
            @Schema(description = "登录名，注册后生成 acct-{loginName} 账号 ID", example = "lisi") String loginName,
            @Schema(description = "手机号，用于接收验证码", example = "13800000000") String phone,
            @Schema(description = "邮箱地址", example = "lisi@example.com") String email,
            @Schema(description = "页面展示名称", example = "李四") String displayName,
            @Schema(description = "账号类型，默认 PERSONAL", example = "PERSONAL") String accountType,
            @Schema(description = "手机验证码；演示默认值为当天 yyMMdd，例如 2026-04-24 为 260424", example = "260424") String verificationCode,
            @Schema(description = "注册密码；本地模式用于后续登录，生产环境由 IAM/账号中心保存") String password) {
        public RegisterAccountRequest(String loginName, String phone, String email, String displayName, String accountType,
                String verificationCode) {
            this(loginName, phone, email, displayName, accountType, verificationCode, null);
        }

        public RegisterAccountRequest(String loginName, String phone, String email, String displayName, String accountType) {
            this(loginName, phone, email, displayName, accountType, null, null);
        }
    }

    @Schema(description = "用户登录请求")
    public record LoginRequest(
            @Schema(description = "登录名") String loginName,
            @Schema(description = "密码；生产环境由 IAM 校验，开发环境使用 spring.security.user.password") String password,
            @Schema(description = "验证码；开发环境默认当前日期 yyMMdd，生产环境由 IAM/验证码服务校验") String verificationCode,
            @Schema(description = "登录入口，例如 ADMIN 或 PORTAL") String loginChannel) {
        public LoginRequest(String loginName) {
            this(loginName, null, null, null);
        }
    }

    @Schema(description = "邀请组织成员请求")
    public record InviteMemberRequest(
            @Schema(description = "被邀请账号 ID") String accountId,
            @Schema(description = "成员类型，例如 EMPLOYEE") String memberType,
            @Schema(description = "授权角色列表") List<String> roles) {
    }

    @Schema(description = "创建或登记 Connector 请求")
    public record CreateConnectorRequest(
            @Schema(description = "Connector ID") String connectorId,
            @Schema(description = "Connector 名称") String connectorName,
            @Schema(description = "所属组织 ID") String ownerOrgId,
            @Schema(description = "数据空间参与方 ID") String participantId,
            @Schema(description = "Connector DID") String connectorDid,
            @Schema(description = "DSP 协议地址") String protocolAddress,
            @Schema(description = "管理面基础地址") String managementBaseUrl,
            @Schema(description = "部署模式") String deploymentMode,
            @Schema(description = "能力标签列表") List<String> capabilities) {
    }

    @Schema(description = "创建资产使用订单请求")
    public record CreateOrderRequest(
            @Schema(description = "市场资产 listingId") String listingId,
            @Schema(description = "消费主体类型，PERSONAL 或 ENTERPRISE") String consumerSubjectType,
            @Schema(description = "消费主体组织或个人主体 ID") String consumerOrgId,
            @Schema(description = "消费侧 Connector ID") String consumerConnectorId,
            @Schema(description = "申请人账号 ID；服务端会按登录态防冒充") String applicantAccountId,
            @Schema(description = "资产使用目的") String usagePurpose,
            @Schema(description = "交付模式，例如 MARKET_WORKSPACE") String deliveryMode) {
    }


    @Schema(description = "资产交付记录")
    public record DeliveryRecord(
            String deliveryId,
            String deliveryNo,
            String orderId,
            String listingId,
            String deliveryMode,
            String deliveryStatus,
            String workspaceUrl,
            String commandKey,
            LocalDateTime createdAt) {
    }

    @Schema(description = "企业协同空间资产同步到市场的记录")
    public record ListingSyncRecord(
            String syncRecordId,
            String sourceEventId,
            String schemaVersion,
            String sourceSystem,
            String sourceTenantId,
            String sourceAssetDraftId,
            String sourcePublishOrderId,
            Integer assetVersion,
            String listingId,
            String payloadHash,
            String syncStatus,
            String errorMessage,
            LocalDateTime receivedAt,
            LocalDateTime processedAt) {
    }

    @Schema(description = "市场发送到底座可信数据空间或外部系统的 Outbox 事件")
    public record OutboxEvent(
            String eventId,
            String eventType,
            String aggregateType,
            String aggregateId,
            String commandKey,
            Map<String, Object> payload,
            String status,
            int retryCount,
            LocalDateTime nextRetryAt,
            String errorMessage,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {
    }

    @Schema(description = "失败事件重试任务")
    public record RetryTask(
            String retryTaskId,
            String eventId,
            String commandKey,
            String taskType,
            String retryStatus,
            int retryCount,
            String errorMessage,
            LocalDateTime createdAt,
            LocalDateTime nextRetryAt) {
    }

    @Schema(description = "幂等处理记录")
    public record IdempotencyRecord(
            String idempotencyKey,
            String businessType,
            String businessId,
            String payloadHash,
            String status,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {
    }

    @Schema(description = "企业协同空间资产发布事件，市场据此上架或下架资产")
    public record EnterpriseAssetPublishedEvent(
            @Schema(description = "事件协议版本，固定 market.enterprise.asset-published.v1") String schemaVersion,
            @Schema(description = "企业协同空间事件 ID，用于幂等") String sourceEventId,
            @Schema(description = "事件发生时间，ISO-8601 字符串") String eventTime,
            @Schema(description = "来源租户 ID") String sourceTenantId,
            @Schema(description = "来源企业组织 ID") String sourceOrgId,
            @Schema(description = "来源资产草稿 ID") String sourceAssetDraftId,
            @Schema(description = "来源发布审批单 ID") String sourcePublishOrderId,
            @Schema(description = "资产版本号") Integer assetVersion,
            @Schema(description = "操作类型，UPSERT 或 DELETE") String operation,
            @Schema(description = "市场资产名片载荷，包含 title、summary、category、tags、visibility、connectorId 等") Map<String, Object> listing) {
    }

    @Schema(description = "企业协同空间成员授权事件，市场据此创建企业代表上下文")
    public record EnterpriseMembershipAuthorizedEvent(
            @Schema(description = "事件协议版本，固定 market.enterprise.membership-authorized.v1") String schemaVersion,
            @Schema(description = "企业协同空间事件 ID，用于幂等") String sourceEventId,
            @Schema(description = "事件发生时间，ISO-8601 字符串") String eventTime,
            @Schema(description = "来源租户 ID") String sourceTenantId,
            @Schema(description = "授权企业组织 ID") String sourceOrgId,
            @Schema(description = "授权主体类型，例如 ENTERPRISE_MEMBER") String subjectType,
            @Schema(description = "来源用户 ID") String sourceUserId,
            @Schema(description = "市场账号 ID") String marketAccountId,
            @Schema(description = "市场侧授权角色") List<String> roles,
            @Schema(description = "操作类型，UPSERT 或 DELETE") String operation,
            @Schema(description = "授权生效时间") String validFrom,
            @Schema(description = "授权失效时间") String validTo) {
    }

    @Schema(description = "企业协同空间同步处理结果")
    public record EnterpriseSyncResult(
            String sourceEventId,
            String status,
            String listingId,
            String syncRecordId,
            String message) {
    }

    @Schema(description = "市场登录会话")
    public record AuthSession(
            String sessionId,
            String accountId,
            String tokenFingerprint,
            String status,
            LocalDateTime issuedAt,
            LocalDateTime expiresAt) {
    }

    @Schema(description = "生产级数据市场能力项")
    public record ProductionCapability(
            @Schema(description = "能力编码") String capabilityCode,
            @Schema(description = "能力名称") String capabilityName,
            @Schema(description = "生产状态：PASS / WARN / BLOCKED / EXTERNAL_REQUIRED") String status,
            @Schema(description = "当前代码或运行时证据") String evidence,
            @Schema(description = "生产补齐或运维动作") String nextAction,
            @Schema(description = "相关配置键，多个用逗号分隔") String envKey,
            @Schema(description = "可执行整改提示") String remediationHint) {
    }

    @Schema(description = "市场后端功能检查结果")
    public record FunctionalChecks(
            @Schema(description = "持久化模式") String persistenceMode,
            @Schema(description = "数据库 schema 初始化状态") String schemaStatus,
            @Schema(description = "种子数据状态") String seedStatus,
            @Schema(description = "认证和授权护栏状态") String authStatus,
            @Schema(description = "全系统 SSO 接入状态") String ssoStatus,
            @Schema(description = "账号协同状态") String accountCollaborationStatus,
            @Schema(description = "多企业 Connector 治理状态") String connectorGovernanceStatus,
            @Schema(description = "身份签发状态") String identityIssuanceStatus,
            @Schema(description = "企业协同空间同步状态") String enterpriseSyncStatus,
            @Schema(description = "可信数据空间适配状态") String trustedSpaceAdapterStatus,
            @Schema(description = "Outbox 和重试状态") String outboxStatus,
            @Schema(description = "生产能力清单") List<ProductionCapability> productionCapabilities,
            @Schema(description = "仍需生产接入的缺口清单") List<ProductionCapability> productionGaps,
            @Schema(description = "核心表和业务记录数量") Map<String, Object> counts) {
    }

    @Schema(description = "向可信数据空间签发 STS 的请求")
    public record IssueStsRequest(
            @Schema(description = "主体账号 ID") String subjectAccountId,
            @Schema(description = "主体组织或个人主体 ID") String subjectOrgId,
            @Schema(description = "目标 Connector ID") String connectorId,
            @Schema(description = "资产 ID") String assetId,
            @Schema(description = "市场 listingId") String listingId,
            @Schema(description = "市场订单 ID") String orderId,
            @Schema(description = "令牌受众") String audience,
            @Schema(description = "令牌授权范围") String scope) {
    }
}
