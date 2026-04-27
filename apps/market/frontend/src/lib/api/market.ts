import { post, request } from "@/lib/request";
import {
  AuditRecord,
  AuditArchiveRecord,
  BillingRecord,
  CatalogSnapshot,
  CredentialSnapshot,
  ExchangeStatusEvent,
  MarketConnector,
  MarketListing,
  ListingPublishWorkflow,
  LoginRequest,
  MarketOrder,
  OrderApprovalPolicy,
  Organization,
  OrgIssuerAuthorization,
  Overview,
  PageResult,
  PlatformAccount,
  ProductionReadiness,
  RegisterAccountRequest,
  SettlementSnapshot,
  StsGrantSnapshot,
  SubjectCredentialBinding,
  SubjectContext,
  WalletProjection,
  WalletSnapshot
} from "@/lib/types";
import type { AuthPayload } from "@/lib/types";

export const marketApi = {
  login: (payload: string | LoginRequest) =>
    post<AuthPayload>("/api/data-market/accounts/login", typeof payload === "string" ? { loginName: payload } : payload),
  registerAdmin: (payload: RegisterAccountRequest) => post<AuthPayload>("/api/data-market/accounts/admin/register", payload),
  logout: () => post<{ status: string }>("/api/data-market/accounts/logout"),
  overview: () => request<Overview>("/api/data-market/admin/overview"),
  productionReadiness: () => request<ProductionReadiness>("/api/data-market/admin/production-readiness"),
  me: () => request<PlatformAccount>("/api/data-market/accounts/me"),
  contexts: () => request<SubjectContext[]>("/api/data-market/accounts/me/contexts"),
  organizations: (keyword = "") =>
    request<PageResult<Organization>>(`/api/data-market/admin/organizations?keyword=${encodeURIComponent(keyword)}`),
  approveOrganization: (orgId: string) => post<Organization>(`/api/data-market/organizations/${orgId}/approve`),
  suspendOrganization: (orgId: string) => post<Organization>(`/api/data-market/organizations/${orgId}/suspend`),
  connectors: (keyword = "") =>
    request<PageResult<MarketConnector>>(`/api/data-market/admin/connectors?keyword=${encodeURIComponent(keyword)}`),
  healthCheck: (connectorId: string) => post<MarketConnector>(`/api/data-market/connectors/${connectorId}/health-check`),
  challengeConnector: (connectorId: string) => post(`/api/data-market/connectors/${connectorId}/challenge`),
  verifyChallenge: (connectorId: string) => post<MarketConnector>(`/api/data-market/connectors/${connectorId}/verify-challenge`),
  syncCatalog: (connectorId: string) => post<MarketListing[]>(`/api/data-market/connectors/${connectorId}/sync-catalog`),
  catalogSnapshots: (connectorId = "") =>
    request<CatalogSnapshot[]>(`/api/data-market/connectors/catalog-snapshots?connectorId=${encodeURIComponent(connectorId)}`),
  issueConnectorCredential: (connectorId: string) =>
    post<CredentialSnapshot>(`/api/data-market/connectors/${connectorId}/issue-credential`),
  activateConnector: (connectorId: string) => post<MarketConnector>(`/api/data-market/connectors/${connectorId}/activate`),
  suspendConnector: (connectorId: string) => post<MarketConnector>(`/api/data-market/connectors/${connectorId}/suspend`),
  listings: (keyword = "") => request<PageResult<MarketListing>>(`/api/data-market/admin/listings?keyword=${encodeURIComponent(keyword)}`),
  listingReviews: () => request<ListingPublishWorkflow[]>("/api/data-market/admin/listings/reviews"),
  approveListing: (listingId: string, comment = "市场审核通过") =>
    post<ListingPublishWorkflow>(`/api/data-market/admin/listings/${listingId}/approve`, { comment }),
  rejectListing: (listingId: string, comment = "市场审核驳回") =>
    post<ListingPublishWorkflow>(`/api/data-market/admin/listings/${listingId}/reject`, { comment }),
  approvalPolicies: () => request<OrderApprovalPolicy[]>("/api/data-market/listings/approval-policies"),
  upsertApprovalPolicy: (listingId: string, approvalMode: "OPEN" | "APPROVAL_REQUIRED") =>
    post<OrderApprovalPolicy>(`/api/data-market/listings/${listingId}/approval-policy`, {
      approvalMode,
      identityRequirement: "VALID_SUBJECT_CREDENTIAL",
      approverType: approvalMode === "OPEN" ? "SYSTEM" : "PROVIDER_OR_PLATFORM"
    }),
  retryCreateAsset: (listingId: string) => post<ListingPublishWorkflow>(`/api/data-market/admin/listings/${listingId}/retry-create-asset`),
  retryDetailSync: (listingId: string) => post<ListingPublishWorkflow>(`/api/data-market/admin/listings/${listingId}/retry-detail-sync`),
  freezeListing: (listingId: string) => post<MarketListing>(`/api/data-market/listings/${listingId}/freeze`),
  restoreListing: (listingId: string) => post<MarketListing>(`/api/data-market/listings/${listingId}/restore`),
  offlineListing: (listingId: string) => post<MarketListing>(`/api/data-market/listings/${listingId}/offline`),
  orders: (keyword = "") => request<PageResult<MarketOrder>>(`/api/data-market/admin/orders?keyword=${encodeURIComponent(keyword)}`),
  createOrder: (payload: Partial<MarketOrder>) => post<MarketOrder>("/api/data-market/orders", payload),
  approveOrder: (orderId: string) => post<MarketOrder>(`/api/data-market/orders/${orderId}/approve`),
  rejectOrder: (orderId: string) => post<MarketOrder>(`/api/data-market/orders/${orderId}/reject`),
  issueOrderSts: (orderId: string) => post<StsGrantSnapshot>(`/api/data-market/orders/${orderId}/issue-sts`),
  startExchange: (orderId: string) => post(`/api/data-market/orders/${orderId}/start-exchange`),
  exchangeEvents: (orderId: string) => request<ExchangeStatusEvent[]>(`/api/data-market/orders/${orderId}/exchange-events`),
  credentials: () => request<CredentialSnapshot[]>("/api/data-market/admin/identity/credentials"),
  stsGrants: () => request<StsGrantSnapshot[]>("/api/data-market/admin/identity/sts"),
  issuerAuthorizations: () => request<OrgIssuerAuthorization[]>("/api/data-market/identity/issuer-authorizations"),
  grantIssuerAuthorization: (orgId: string) =>
    post<OrgIssuerAuthorization>(`/api/data-market/identity/issuer-authorizations/${orgId}/grant`, {
      credentialTypes: ["ENTERPRISE_MEMBER", "DATA_CONSUMER"],
      scopes: ["identity:issue", "identity:revoke"]
    }),
  revokeIssuerAuthorization: (authorizationId: string) =>
    post<OrgIssuerAuthorization>(`/api/data-market/identity/issuer-authorizations/${authorizationId}/revoke`),
  subjectBindings: (accountId = "") =>
    request<SubjectCredentialBinding[]>(`/api/data-market/identity/subject-bindings?accountId=${encodeURIComponent(accountId)}`),
  issueSubjectBinding: (issuerOrgId = "org-b", subjectAccountId = "acct-zhangsan", subjectOrgId = "org-b") =>
    post<SubjectCredentialBinding>("/api/data-market/identity/subject-bindings/issue", {
      issuerOrgId,
      subjectAccountId,
      subjectOrgId,
      credentialType: "ENTERPRISE_MEMBER"
    }),
  revokeSubjectBinding: (bindingId: string) => post<SubjectCredentialBinding>(`/api/data-market/identity/subject-bindings/${bindingId}/revoke`),
  issueCredential: (subjectType: string, subjectId: string) =>
    post<CredentialSnapshot>("/api/data-market/identity/credentials/issue", { subjectType, subjectId }),
  revokeCredential: (credentialId: string) =>
    post<CredentialSnapshot>(`/api/data-market/identity/credentials/${credentialId}/revoke`),
  revokeSts: (grantId: string) => post<StsGrantSnapshot>(`/api/data-market/identity/sts/${grantId}/revoke`),
  wallet: () => request<WalletProjection[]>("/api/data-market/admin/wallet"),
  walletSnapshots: () => request<WalletSnapshot[]>("/api/data-market/billing/wallet-snapshots"),
  settlementSnapshots: () => request<SettlementSnapshot[]>("/api/data-market/billing/settlement-snapshots"),
  billing: (keyword = "") => request<PageResult<BillingRecord>>(`/api/data-market/admin/billing?keyword=${encodeURIComponent(keyword)}`),
  audit: (keyword = "") => request<PageResult<AuditRecord>>(`/api/data-market/admin/audit?keyword=${encodeURIComponent(keyword)}`),
  auditArchives: () => request<AuditArchiveRecord[]>("/api/data-market/audit/archives"),
  archiveAuditTrail: () => post<AuditArchiveRecord[]>("/api/data-market/audit/archive")
};
