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

export type RegisterAccountRequest = {
  loginName: string;
  phone: string;
  email: string;
  displayName: string;
  accountType?: "PERSONAL";
  verificationCode: string;
};

export type SubjectContext = {
  contextId: string;
  subjectType: string;
  subjectOrgId: string;
  displayName: string;
  connectorId: string;
  roles: string[];
};

export type MarketListing = {
  listingId: string;
  globalAssetKey: string;
  providerOrgId: string;
  providerOrgName: string;
  providerConnectorId: string;
  providerDid: string;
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

export type Overview = {
  metrics: MetricCard[];
  hotListings: MarketListing[];
  recentOrders: MarketOrder[];
};

export type PortalDraft = {
  draftId: string;
  title: string;
  themeDomain: string;
  sensitivityLevel: string;
  pricingMode: string;
  draftStatus: string;
  updatedAt: string;
};
