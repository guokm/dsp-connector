/**
 * 后端统一返回体。
 */
export type ApiResponse<T> = {
  code: string;
  message: string;
  data: T;
  requestId: string;
};

/**
 * 通用分页结果。
 */
export type PageResult<T> = {
  records: T[];
  total: number;
  size: number;
  current: number;
  pages: number;
};

/**
 * 登录请求参数。
 */
export type LoginRequest = {
  tenantCode: string;
  username: string;
  password: string;
  userType: "INTERNAL" | "PARTNER";
  idpCode?: string;
  mfaChallengeId?: string;
  mfaCode?: string;
};

/**
 * MFA 挑战信息。
 */
export type MfaChallenge = {
  challengeId: string;
  deliveryChannel: string;
  maskedTarget: string;
  demoCode: string;
  expireAt: string;
};

/**
 * 登录返回结果。
 */
export type LoginResponse = {
  accessToken: string;
  refreshToken: string;
  userId: string;
  displayName: string;
  tenantId: string;
  orgId: string;
  userType: string;
  roleCodes: string[];
  idpCode: string | null;
  redirectPath: string;
};

/**
 * 刷新令牌请求参数。
 */
export type RefreshTokenRequest = {
  refreshToken: string;
};

/**
 * 身份源授权请求参数。
 */
export type IdentitySourceAuthorizeRequest = {
  tenantCode: string;
  idpCode: string;
  userType: "INTERNAL" | "PARTNER";
  redirectUri?: string;
};

/**
 * 身份源授权响应结果。
 */
export type IdentitySourceAuthorizeResponse = {
  ticketNo: string;
  tenantId: string;
  idpCode: string;
  idpType: string;
  loginMode: string;
  displayName: string;
  callbackPath: string;
  mockExternalUserCode: string;
  mockDisplayName: string;
  authorizationUrl?: string | null;
  expireAt: string;
};

/**
 * 身份源模拟回调请求参数。
 */
export type IdentitySourceMockCallbackRequest = {
  ticketNo: string;
  externalUserCode?: string;
  displayName?: string;
};

/**
 * 身份源真实回调请求参数。
 */
export type IdentitySourceCallbackRequest = {
  state: string;
  code?: string;
  error?: string;
  errorDescription?: string;
};

/**
 * 身份源信息。
 */
export type IdentitySource = {
  idpCode: string;
  tenantId: string;
  displayName: string;
  idpType: string;
  loginMode: string;
  enabledFlag: boolean;
  configurationSummary: string;
};

/**
 * 当前用户信息。
 */
export type MeProfile = {
  userId: string;
  username: string;
  displayName: string;
  tenantId: string;
  tenantName: string;
  orgId: string;
  orgName: string;
  userType: string;
  title: string;
  roleCodes: string[];
};

/**
 * 当前用户菜单。
 */
export type MenuItem = {
  permissionCode: string;
  permissionName: string;
  routePath: string;
  parentCode: string | null;
  sortOrder: number;
};

/**
 * 当前用户权限点。
 */
export type PermissionPoint = {
  permissionCode: string;
  permissionName: string;
  permissionType: string;
};

/**
 * 首页工作台数据结构。
 */
export type WorkspaceDashboard = {
  greeting: string;
  metricCards: Array<{ title: string; value: string; delta: string; tone: string }>;
  trendItems: Array<{ day: string; type: string; value: number }>;
  themeDistributions: Array<{ type: string; value: number }>;
  todoItems: Array<{
    key: string;
    orderNo: string;
    assetName: string;
    stage: string;
    applicant: string;
    priority: string;
  }>;
  hotAssets: Array<{
    key: string;
    assetName: string;
    provider: string;
    status: string;
    heat: string;
  }>;
  partnerStatuses: Array<{ name: string; status: string; color: string }>;
  platformSummaries: Array<{ title: string; value: string; description: string }>;
};

/**
 * 目录资产对象。
 */
export type CatalogAsset = {
  assetId: string;
  assetName: string;
  themeDomain: string;
  providerName: string;
  ownerDepartment: string;
  sensitivityLevel: string;
  status: string;
  applyStatus: string;
  governanceStatus: string;
  governanceMessage: string;
  maskingStrategy: string;
  watermarkEnabled: boolean;
  lineageSummary: string;
  qualityRuleSummary: string;
  qualityStatus: string;
  qualityScore: number | null;
  qualityCheckedAt: string;
  description: string;
  updatedAt: string;
};

/**
 * 目录字段信息。
 */
export type CatalogField = {
  fieldId: string;
  fieldName: string;
  fieldType: string;
  classificationLevel: string;
  nullableFlag: boolean;
  description: string;
};

/**
 * 目录策略视图。
 */
export type CatalogPolicyView = {
  policyName: string;
  policyValue: string;
  policyDescription: string;
};

/**
 * 目录详情信息。
 */
export type CatalogDetail = CatalogAsset & {
  lastGovernedBy: string;
  lastGovernedAt: string;
  fields: CatalogField[];
  policyViews: CatalogPolicyView[];
};

/**
 * 目录治理动作记录。
 */
export type CatalogGovernanceRecord = {
  recordId: string;
  assetId: string;
  assetName: string;
  operation: string;
  fromStatus: string;
  toStatus: string;
  reason: string;
  operator: string;
  operatedAt: string;
};

/**
 * 策略或合同模板。
 */
export type CatalogTemplate = {
  templateId: string;
  templateType: string;
  templateCode: string;
  templateName: string;
  description: string;
  templateContent: string;
  status: string;
  createdBy: string;
  updatedAt: string;
};

/**
 * 资产发布摘要。
 */
export type AssetPublishSummary = {
  publishOrderNo: string;
  draftId: string | null;
  assetId: string | null;
  assetName: string;
  submitter: string;
  status: string;
  publishStatus: string;
  policyTemplateCode: string | null;
  contractTemplateCode: string | null;
  policyId: string | null;
  contractDefinitionIds: string | null;
  updatedAt: string;
};

/**
 * 数据申请摘要。
 */
export type ApplicationOrderSummary = {
  applicationOrderNo: string;
  assetId: string | null;
  assetName: string;
  applicant: string;
  approvalStatus: string;
  executionStatus: string;
  updatedAt: string;
};

/**
 * 申请项信息。
 */
export type ApplicationItem = {
  itemId: string;
  applicationOrderNo: string;
  assetName: string;
  purpose: string;
  useDuration: string;
  targetSystem: string;
  approvalTicket: string | null;
  dataScope: string | null;
  useStartDate: string;
  useEndDate: string;
};

/**
 * 申请附件信息。
 */
export type ApplicationAttachment = {
  attachmentId: string;
  applicationOrderNo: string;
  fileName: string;
  fileUrl: string;
  uploadedBy: string;
  createdAt: string;
};

/**
 * 申请执行记录。
 */
export type ApplicationExecutionRecord = {
  executionId: string;
  applicationOrderNo: string;
  executionType: string;
  status: string;
  receiptSummary: string;
  errorMessage: string | null;
  lastSyncAt: string;
  updatedAt: string;
};

/**
 * 申请详情信息。
 */
export type ApplicationDetail = {
  applicationOrderNo: string;
  assetId: string | null;
  assetName: string;
  applicant: string;
  approvalStatus: string;
  executionStatus: string;
  executionType: string | null;
  negotiationId: string | null;
  contractId: string | null;
  transferId: string | null;
  subscriptionTaskId: string | null;
  subscriptionEndpointId: string | null;
  subscriptionScheduleExpression: string | null;
  approvalTicket: string | null;
  useStartDate: string;
  useEndDate: string;
  dataScope: string | null;
  executionMessage: string | null;
  trustedCredentialId: string | null;
  stsGrantId: string | null;
  trustStatus: string | null;
  updatedAt: string;
  items: ApplicationItem[];
  attachments: ApplicationAttachment[];
  executions: ApplicationExecutionRecord[];
};

/**
 * 租户信息。
 */
export type TenantRecord = {
  tenantId: string;
  tenantCode: string;
  tenantName: string;
  status: string;
  contactName: string;
  contactPhone: string;
  description: string;
};

/**
 * 部门信息。
 */
export type DepartmentRecord = {
  departmentId: string;
  tenantId: string;
  orgId: string;
  departmentName: string;
  parentId: string | null;
  leaderName: string | null;
  status: string;
};

/**
 * 员工信息。
 */
export type EmployeeRecord = {
  userId: string;
  tenantId: string;
  tenantName: string;
  orgId: string;
  orgName: string;
  username: string;
  displayName: string;
  title: string;
  roleCodes: string[];
  status: string;
};

/**
 * 角色信息。
 */
export type RoleRecord = {
  roleId: string;
  tenantId: string;
  roleCode: string;
  roleName: string;
  dataScope: string;
  permissionCodes: string[];
  status: string;
};

/**
 * 租户应用绑定。
 */
export type TenantApplicationBinding = {
  bindingId: string;
  tenantId: string;
  appCode: string;
  appName: string;
  enabledFlag: boolean;
};

/**
 * 伙伴机构信息。
 */
export type PartnerOrganization = {
  partnerOrgId: string;
  name: string;
  status: string;
  color: string;
  certificationStatus: string;
  participantId: string | null;
  did: string | null;
  identityStatus: string | null;
  credentialId: string | null;
  issuerDid: string | null;
  walletUserId: string | null;
  walletStatus: string | null;
  settlementRatioBps: number | null;
  lastSyncTime: string;
};

/**
 * 伙伴邀请信息。
 */
export type PartnerInvitation = {
  invitationCode: string;
  partnerOrgId: string;
  invitedEmail: string;
  invitedBy: string;
  status: string;
  expireAt: string;
  acceptedAt: string;
};

/**
 * 伙伴用户信息。
 */
export type PartnerUser = {
  partnerUserId: string;
  partnerOrgId: string;
  tenantId: string;
  username: string;
  displayName: string;
  roleCodes: string[];
  status: string;
};

/**
 * 资产草稿信息。
 */
export type AssetDraft = {
  draftId: string;
  tenantId: string;
  assetName: string;
  themeDomain: string;
  description: string;
  deliveryMode: string;
  ownerName: string;
  status: string;
  creator: string;
  fieldCount: number;
  updatedAt: string;
};

/**
 * 资产草稿字段。
 */
export type AssetDraftField = {
  fieldId: string;
  draftId: string;
  fieldName: string;
  fieldType: string;
  classificationLevel: string;
  nullableFlag: boolean;
  description: string;
  sortOrder: number;
};

/**
 * 目录同步记录。
 */
export type CatalogSyncRecord = {
  syncId: string;
  syncType: string;
  syncStatus: string;
  message: string;
  startedAt: string;
  finishedAt: string;
};

/**
 * 审批待办摘要。
 */
export type WorkflowTaskSummary = {
  taskId: string;
  orderNo: string;
  assetName: string;
  stage: string;
  assignee: string;
  priority: string;
  createdAt: string;
};

/**
 * 审批实例信息。
 */
export type WorkflowInstance = {
  instanceId: string;
  businessType: string;
  businessId: string;
  templateCode: string;
  currentStage: string;
  status: string;
  initiator: string;
  startedAt: string;
  finishedAt: string;
};

/**
 * 审批动作记录。
 */
export type WorkflowActionRecord = {
  actionId: string;
  instanceId: string;
  taskId: string;
  actionType: string;
  operatorName: string;
  actionComment: string;
  targetAssignee: string | null;
  createdAt: string;
};

/**
 * 订阅任务信息。
 */
export type SubscriptionTask = {
  subscriptionTaskId: string;
  applicationOrderNo: string;
  assetName: string;
  endpointId: string;
  scheduleExpression: string;
  status: string;
  creator: string;
  settlementId: string | null;
  rewardStatus: string | null;
  lastExecutionAt: string;
};

/**
 * 订阅回调端点。
 */
export type SubscriptionEndpoint = {
  endpointId: string;
  endpointName: string;
  callbackUrl: string;
  status: string;
  creator: string;
  updatedAt: string;
};

/**
 * 订阅回调日志。
 */
export type SubscriptionCallbackLog = {
  callbackLogId: string;
  subscriptionTaskId: string;
  endpointId: string;
  callbackUrl: string;
  callbackStatus: string;
  retryCount: number;
  responseSummary: string;
  eventId: string;
  idempotencyKey: string;
  signatureAlgorithm: string;
  signatureValue: string;
  requestHeadersSummary: string;
  nextRetryAt: string;
  createdAt: string;
};

/**
 * 使用记录。
 */
export type UsageRecord = {
  recordId: string;
  businessType: string;
  businessId: string;
  assetName: string;
  status: string;
  summary: string;
  updatedAt: string;
};

/**
 * 集成补偿任务。
 */
export type IntegrationRetryTask = {
  retryTaskId: string;
  outboxEventId: string | null;
  taskType: string;
  businessType: string;
  businessId: string;
  taskStatus: string;
  retryCount: number;
  maxRetryCount: number;
  nextRetryAt: string;
  lastErrorMessage: string | null;
  deadLetterReason: string | null;
  deadLetterAt: string;
  updatedAt: string;
};

/**
 * 钱包结算台账。
 */
export type WalletSettlementRecord = {
  settlementRecordId: string;
  businessType: string;
  businessId: string;
  partnerOrgId: string;
  walletUserId: string | null;
  settlementId: string | null;
  settlementStatus: string;
  rewardStatus: string | null;
  amount: number | null;
  currency: string;
  billPeriod: string | null;
  reconciliationStatus: string;
  reconciliationMessage: string | null;
  reconciledAt: string;
  errorMessage: string | null;
  updatedAt: string;
};

/**
 * 钱包结算对账摘要。
 */
export type WalletSettlementSummary = {
  totalRecords: number;
  reconciledRecords: number;
  exceptionRecords: number;
  totalAmount: number;
  statusCounts: Record<string, number>;
};

/**
 * 钱包结算复核申请。
 */
export type WalletSettlementReviewRequest = {
  reviewRequestId: string;
  settlementRecordId: string | null;
  partnerOrgId: string | null;
  requesterName: string;
  requesterType: string;
  reason: string | null;
  reviewStatus: string;
  reviewerName: string | null;
  reviewResult: string | null;
  reviewComment: string | null;
  resolvedAt: string | null;
  createdAt: string;
};

/**
 * 钱包账单。
 */
export type WalletBillingStatement = {
  statementId: string;
  statementNo: string;
  partnerOrgId: string;
  walletUserId: string | null;
  subjectType: string;
  billPeriod: string;
  billCycle: string;
  currency: string;
  recordCount: number;
  totalAmount: number;
  settledAmount: number;
  pendingAmount: number;
  exceptionAmount: number;
  statementStatus: string;
  generatedBy: string;
  generatedAt: string;
  updatedAt: string;
};

/**
 * 钱包结算导出记录。
 */
export type WalletSettlementExportRecord = {
  exportId: string;
  exportType: string;
  statementId: string | null;
  settlementRecordId: string | null;
  partnerOrgId: string | null;
  billPeriod: string | null;
  currency: string | null;
  fileName: string;
  fileFormat: string;
  exportStatus: string;
  downloadUrl: string | null;
  requesterName: string;
  generatedAt: string;
  createdAt: string;
};

/**
 * 钱包结算异常申诉。
 */
export type WalletSettlementAppealRequest = {
  appealRequestId: string;
  settlementRecordId: string | null;
  statementId: string | null;
  partnerOrgId: string | null;
  requesterName: string;
  requesterType: string;
  reason: string | null;
  appealStatus: string;
  resolverName: string | null;
  appealResult: string | null;
  appealComment: string | null;
  resolvedAt: string | null;
  createdAt: string;
};

/**
 * 钱包结算规则。
 */
export type WalletSettlementRule = {
  ruleId: string;
  partnerOrgId: string | null;
  subjectType: string;
  currency: string;
  billCycle: string;
  settlementRatioBps: number;
  minSettlementAmount: number;
  autoReconcileFlag: boolean;
  multiCurrencyFlag: boolean;
  status: string;
  effectiveFrom: string | null;
  effectiveTo: string | null;
  updatedBy: string;
  updatedAt: string;
};

/**
 * 机构、用户、应用三级钱包视图。
 */
export type WalletSubjectView = {
  subjectId: string;
  subjectType: string;
  subjectName: string;
  partnerOrgId: string | null;
  walletUserId: string | null;
  walletStatus: string | null;
  currency: string;
  balanceAmount: number;
  pendingAmount: number;
  exceptionAmount: number;
  recordCount: number;
  ledgerSource: string;
  lastSyncTime: string;
};

/**
 * 可信签发方。
 */
export type TrustedIssuer = {
  issuerId: string;
  issuerDid: string;
  issuerName: string;
  trustStatus: string;
  supportedCredentialTypes: string | null;
  lastCheckStatus: string | null;
  lastCheckMessage: string | null;
  lastCheckedAt: string;
  updatedAt: string;
};

/**
 * 可信身份凭证。
 */
export type TrustedCredential = {
  credentialId: string;
  identityId: string;
  partnerOrgId: string;
  participantId: string | null;
  did: string;
  issuerDid: string | null;
  issuerName: string | null;
  credentialType: string;
  vcFormat: string;
  credentialStatus: string;
  credentialHash: string | null;
  issuedAt: string | null;
  expirationDate: string | null;
  revokedAt: string | null;
  revocationReason: string | null;
  verifyStatus: string | null;
  lastVerifiedAt: string;
  rawSummary: string | null;
  updatedAt: string;
};

/**
 * STS 访问授权。
 */
export type StsAccessGrant = {
  grantId: string;
  partnerOrgId: string;
  credentialId: string;
  subjectDid: string;
  audience: string;
  scope: string;
  tokenFingerprint: string;
  dcpProofId: string | null;
  dcpProofStatus: string | null;
  dcpProofSummary: string | null;
  status: string;
  issuedAt: string;
  expiresAt: string;
};

/**
 * STS 票据签发结果。
 */
export type StsToken = {
  grantId: string;
  accessToken: string;
  tokenFingerprint: string;
  tokenType: string;
  audience: string;
  scope: string;
  issuedAt: string;
  expiresAt: string;
};

/**
 * 当前主体可信身份聚合视图。
 */
export type TrustProfile = {
  subjectType: string;
  tenantId: string;
  orgId: string;
  orgName: string;
  userId: string;
  displayName: string;
  partnerOrgId: string | null;
  participantId: string | null;
  did: string | null;
  identityStatus: string | null;
  certificationStatus: string | null;
  credentialId: string | null;
  issuerDid: string | null;
  walletUserId: string | null;
  walletStatus: string | null;
  settlementRatioBps: number | null;
  lastSyncTime: string;
  ledgerSource: string;
  statusMessage: string;
  credentials: TrustedCredential[];
  stsGrants: StsAccessGrant[];
};

/**
 * 当前主体钱包聚合视图。
 */
export type MyWallet = {
  subjectType: string;
  tenantId: string;
  orgId: string;
  orgName: string;
  partnerOrgId: string | null;
  organizationName: string | null;
  walletUserId: string | null;
  walletStatus: string | null;
  settlementRatioBps: number | null;
  ledgerSource: string;
  ledgerSourceMessage: string;
  balanceAmount: number;
  totalAmount: number;
  settledAmount: number;
  pendingAmount: number;
  exceptionAmount: number;
  currency: string;
  totalRecords: number;
  reconciledRecords: number;
  exceptionRecords: number;
  statusCounts: Record<string, number>;
  recentRecords: WalletSettlementRecord[];
  lastSyncTime: string;
};

/**
 * 身份钱包操作结果。
 */
export type IdentityWalletOperation = {
  operationId: string;
  operationType: string;
  subjectId: string;
  status: string;
  message: string;
  operatedAt: string;
};

/**
 * 单项运维健康检查。
 */
export type OperationalCheck = {
  code: string;
  name: string;
  status: "PASS" | "WARN" | "FAIL" | string;
  summary: string;
  detail: string;
};

/**
 * 企业应用聚合功能检查。
 */
export type FunctionalChecks = {
  status: "PASS" | "WARN" | "FAIL" | string;
  ready: boolean;
  checkedAt: string;
  counters: Record<string, number>;
  checks: OperationalCheck[];
  recommendations: string[];
};

/**
 * 审计通知记录。
 */
export type NotificationRecord = {
  notificationId: string;
  recipient: string;
  title: string;
  content: string;
  readFlag: boolean;
  createdAt: string;
};

/**
 * 登录审计记录。
 */
export type LoginAuditRecord = {
  id: number;
  tenantId: string;
  username: string;
  userType: string;
  successFlag: boolean;
  failureReasonCode: string | null;
  errorMessage: string | null;
  lockedUntil: string | null;
  createdAt: string;
};

/**
 * 操作审计记录。
 */
export type OperationAuditRecord = {
  id: number;
  operationId: string;
  businessType: string;
  businessId: string;
  operationName: string;
  operatorName: string;
  resultStatus: string;
  detailSummary: string;
  createdAt: string;
};

/**
 * 集成审计记录。
 */
export type IntegrationAuditRecord = {
  id: number;
  requestId: string;
  tenantId: string;
  orgId: string;
  userId: string;
  businessType: string;
  businessId: string;
  integrationTarget: string;
  operationName: string;
  requestSummary: string;
  responseSummary: string;
  successFlag: boolean;
  errorMessage: string | null;
  durationMs: number;
  createdAt: string;
};

/**
 * 新建业务单据请求参数。
 */
export type CreateBusinessOrderRequest = {
  draftId?: string;
  assetId?: string;
  assetName?: string;
  policyTemplateCode?: string;
  contractTemplateCode?: string;
  executionType?: "EXCHANGE" | "SUBSCRIPTION";
  subscriptionEndpointId?: string;
  subscriptionScheduleExpression?: string;
};
