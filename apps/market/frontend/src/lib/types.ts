export type ApiResponse<T> = {
  code: string;
  message: string;
  data: T;
};

export type PageResult<T> = {
  records: T[];
  total: number;
};

export type MetricCard = {
  label: string;
  value: string;
  trend: string;
  status: string;
};

export type PlatformAccount = {
  accountId: string;
  loginName: string;
  phone?: string;
  email?: string;
  displayName: string;
  accountType: string;
  realNameStatus: string;
  status: string;
};

export type AuthSession = {
  sessionId: string;
  accountId: string;
  tokenFingerprint: string;
  status: string;
  issuedAt: string;
  expiresAt: string;
};

export type AuthPayload = {
  account: PlatformAccount;
  session: AuthSession;
  accessToken: string;
};

export type LoginRequest = {
  loginName: string;
  password?: string;
  verificationCode?: string;
  loginChannel?: "ADMIN" | "PORTAL";
};

export type RegisterAccountRequest = {
  loginName: string;
  phone: string;
  email?: string;
  displayName: string;
  accountType?: "PERSONAL" | "PLATFORM_OPERATOR";
  verificationCode: string;
  password?: string;
};

export type SubjectContext = {
  contextId: string;
  subjectType: string;
  subjectOrgId: string;
  displayName: string;
  connectorId: string;
  roles: string[];
};

export type Organization = {
  orgId: string;
  orgName: string;
  orgType: string;
  did: string;
  identityStatus: string;
  vcStatus: string;
  onboardingStatus: string;
  status: string;
  createdAt: string;
};

export type MarketConnector = {
  connectorId: string;
  connectorName: string;
  ownerOrgId: string;
  ownerOrgName: string;
  participantId: string;
  connectorDid: string;
  protocolAddress: string;
  managementBaseUrl: string;
  deploymentMode: string;
  capabilities: string[];
  healthStatus: string;
  trustStatus: string;
  status: string;
  lastHeartbeatAt: string | null;
  lastCatalogSyncedAt: string | null;
};

export type MarketListing = {
  listingId: string;
  providerOrgName: string;
  providerConnectorId: string;
  assetId: string;
  title: string;
  description: string;
  themeDomain: string;
  tags: string[];
  sensitivityLevel: string;
  sampleSummary: string;
  fieldSummary: Array<Record<string, string>>;
  policySummary: string;
  pricingMode: string;
  applyMode: string;
  visibility: string;
  listingStatus: string;
  catalogSyncedAt: string;
};

export type CatalogSnapshot = {
  snapshotId: string;
  connectorId: string;
  sourceUrl: string;
  payloadHash: string;
  syncStatus: string;
  rawPayload: string;
  capturedAt: string;
};

export type OrderApprovalPolicy = {
  policyId: string;
  listingId: string;
  providerOrgId: string;
  approvalMode: string;
  identityRequirement: string;
  approverType: string;
  status: string;
  updatedAt: string;
};


export type AssetDetailSnapshot = {
  listingId: string;
  detailUrl: string;
  detailApi: string;
  syncStatus: string;
  sanitizedSections: Array<Record<string, unknown>>;
  sanitizerWarnings: string[];
  errorMessage?: string | null;
  updatedAt: string;
};

export type ListingPublishWorkflow = {
  listingId: string;
  draftId?: string | null;
  sourcePublishOrderId?: string | null;
  assetVersion?: number | null;
  enterpriseApprovalStatus: string;
  approvalProof?: string | null;
  marketReviewStatus: string;
  marketReviewComment?: string | null;
  trustedSpaceStatus: string;
  trustedSpaceAssetId?: string | null;
  detailSyncStatus: string;
  detailUrl?: string | null;
  detailApi?: string | null;
  sanitizerWarnings: string[];
  updatedAt: string;
  detailSnapshot?: AssetDetailSnapshot | null;
};

export type WalletProjection = {
  projectionId: string;
  subjectType: string;
  subjectId: string;
  walletId: string;
  walletStatus: string;
  balance: string;
  currency: string;
  settlementStatus: string;
  projectionSource: string;
  updatedAt: string;
};

export type MarketOrder = {
  orderId: string;
  listingId: string;
  assetTitle: string;
  providerOrgId: string;
  providerConnectorId: string;
  consumerSubjectType: string;
  consumerOrgId: string;
  consumerOrgName: string;
  consumerConnectorId: string;
  applicantAccountId: string;
  applicantName: string;
  usagePurpose: string;
  deliveryMode: string;
  approvalStatus: string;
  trustStatus: string;
  exchangeStatus: string;
  billingStatus: string;
  stsGrantId: string | null;
  createdAt: string;
  updatedAt: string;
};

export type ExchangeStatusEvent = {
  eventId: string;
  orderId: string;
  negotiationId?: string | null;
  contractAgreementId?: string | null;
  transferId?: string | null;
  exchangeStatus: string;
  traceId?: string | null;
  signatureVerified: string;
  errorMessage?: string | null;
  eventTime: string;
};

export type CredentialSnapshot = {
  subjectType: string;
  subjectId: string;
  did: string;
  credentialId: string;
  credentialType: string;
  issuerDid: string;
  credentialStatus: string;
  verifyStatus: string;
  issuedAt: string;
  expiresAt: string;
};

export type OrgIssuerAuthorization = {
  authorizationId: string;
  orgId: string;
  issuerDid: string;
  credentialTypes: string[];
  scopes: string[];
  status: string;
  grantedBy: string;
  grantedAt: string;
  revokedAt?: string | null;
};

export type SubjectCredentialBinding = {
  bindingId: string;
  issuerOrgId: string;
  subjectAccountId: string;
  subjectOrgId: string;
  subjectDid: string;
  credentialId: string;
  credentialType: string;
  status: string;
  issuedAt: string;
  expiresAt?: string | null;
};

export type StsGrantSnapshot = {
  grantId: string;
  subjectAccountId: string;
  subjectOrgId: string;
  connectorId: string;
  assetId: string;
  listingId: string;
  orderId: string;
  audience: string;
  scope: string;
  tokenFingerprint: string;
  status: string;
  issuedAt: string;
  expiresAt: string;
};

export type WalletSnapshot = {
  snapshotId: string;
  subjectType: string;
  subjectId: string;
  walletId: string;
  walletDid?: string | null;
  balance: string;
  currency: string;
  status: string;
  traceId?: string | null;
  signatureVerified: string;
  capturedAt: string;
};

export type SettlementSnapshot = {
  snapshotId: string;
  orderId: string;
  settlementId: string;
  walletId?: string | null;
  amount: string;
  currency: string;
  status: string;
  traceId?: string | null;
  signatureVerified: string;
  capturedAt: string;
};

export type BillingRecord = {
  billingId: string;
  orderId: string;
  payerSubjectType: string;
  payerOrgId: string;
  payerAccountId: string;
  payeeOrgId: string;
  amount: number;
  currency: string;
  billingStatus: string;
  walletSettlementId: string;
  createdAt: string;
};

export type AuditRecord = {
  auditId: string;
  accountId: string;
  orgId: string;
  operationType: string;
  businessType: string;
  businessId: string;
  result: string;
  detail: string;
  createdAt: string;
};

export type AuditArchiveRecord = {
  archiveId: string;
  auditId: string;
  previousHash: string;
  currentHash: string;
  archiveStatus: string;
  archivedAt: string;
};

export type ProductionCapability = {
  capabilityCode: string;
  capabilityName: string;
  status: string;
  evidence: string;
  nextAction: string;
  envKey?: string;
  remediationHint?: string;
};

export type Overview = {
  metrics: MetricCard[];
  hotListings: MarketListing[];
  recentOrders: MarketOrder[];
  connectorHealth: MarketConnector[];
  auditTrail: AuditRecord[];
};

export type ProductionReadiness = {
  architectureDocument: string;
  summary: string;
  persistenceMode: string;
  ssoStatus: string;
  accountCollaborationStatus: string;
  connectorGovernanceStatus: string;
  identityIssuanceStatus: string;
  walletSettlementStatus: string;
  trustedSpaceAdapterStatus: string;
  linuxImagePublishStatus: string;
  walletAuthorityStatus?: string;
  lastProbeTime?: string;
  statusLegend?: Record<string, string>;
  capabilities: ProductionCapability[];
  gaps: ProductionCapability[];
  counts: Record<string, number | string>;
};
