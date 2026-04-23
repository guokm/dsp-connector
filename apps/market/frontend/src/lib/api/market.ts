import { post, request } from "@/lib/request";
import {
  AuditRecord,
  BillingRecord,
  CredentialSnapshot,
  MarketConnector,
  MarketListing,
  MarketOrder,
  Organization,
  Overview,
  PageResult,
  PlatformAccount,
  StsGrantSnapshot,
  SubjectContext
} from "@/lib/types";

export const marketApi = {
  overview: () => request<Overview>("/api/data-market/overview"),
  me: () => request<PlatformAccount>("/api/data-market/accounts/me"),
  contexts: (accountId = "acct-market-admin") =>
    request<SubjectContext[]>(`/api/data-market/accounts/me/contexts?accountId=${encodeURIComponent(accountId)}`),
  organizations: (keyword = "") =>
    request<PageResult<Organization>>(`/api/data-market/organizations?keyword=${encodeURIComponent(keyword)}`),
  approveOrganization: (orgId: string) => post<Organization>(`/api/data-market/organizations/${orgId}/approve`),
  suspendOrganization: (orgId: string) => post<Organization>(`/api/data-market/organizations/${orgId}/suspend`),
  connectors: (keyword = "") =>
    request<PageResult<MarketConnector>>(`/api/data-market/connectors?keyword=${encodeURIComponent(keyword)}`),
  healthCheck: (connectorId: string) => post<MarketConnector>(`/api/data-market/connectors/${connectorId}/health-check`),
  challengeConnector: (connectorId: string) => post(`/api/data-market/connectors/${connectorId}/challenge`),
  verifyChallenge: (connectorId: string) => post<MarketConnector>(`/api/data-market/connectors/${connectorId}/verify-challenge`),
  syncCatalog: (connectorId: string) => post<MarketListing[]>(`/api/data-market/connectors/${connectorId}/sync-catalog`),
  issueConnectorCredential: (connectorId: string) =>
    post<CredentialSnapshot>(`/api/data-market/connectors/${connectorId}/issue-credential`),
  activateConnector: (connectorId: string) => post<MarketConnector>(`/api/data-market/connectors/${connectorId}/activate`),
  suspendConnector: (connectorId: string) => post<MarketConnector>(`/api/data-market/connectors/${connectorId}/suspend`),
  listings: (keyword = "") => request<PageResult<MarketListing>>(`/api/data-market/listings?keyword=${encodeURIComponent(keyword)}`),
  freezeListing: (listingId: string) => post<MarketListing>(`/api/data-market/listings/${listingId}/freeze`),
  restoreListing: (listingId: string) => post<MarketListing>(`/api/data-market/listings/${listingId}/restore`),
  offlineListing: (listingId: string) => post<MarketListing>(`/api/data-market/listings/${listingId}/offline`),
  orders: (keyword = "") => request<PageResult<MarketOrder>>(`/api/data-market/orders?keyword=${encodeURIComponent(keyword)}`),
  createOrder: (payload: Partial<MarketOrder>) => post<MarketOrder>("/api/data-market/orders", payload),
  approveOrder: (orderId: string) => post<MarketOrder>(`/api/data-market/orders/${orderId}/approve`),
  rejectOrder: (orderId: string) => post<MarketOrder>(`/api/data-market/orders/${orderId}/reject`),
  issueOrderSts: (orderId: string) => post<StsGrantSnapshot>(`/api/data-market/orders/${orderId}/issue-sts`),
  startExchange: (orderId: string) => post(`/api/data-market/orders/${orderId}/start-exchange`),
  credentials: () => request<CredentialSnapshot[]>("/api/data-market/identity/credentials"),
  stsGrants: () => request<StsGrantSnapshot[]>("/api/data-market/identity/sts"),
  issueCredential: (subjectType: string, subjectId: string) =>
    post<CredentialSnapshot>("/api/data-market/identity/credentials/issue", { subjectType, subjectId }),
  revokeCredential: (credentialId: string) =>
    post<CredentialSnapshot>(`/api/data-market/identity/credentials/${credentialId}/revoke`),
  revokeSts: (grantId: string) => post<StsGrantSnapshot>(`/api/data-market/identity/sts/${grantId}/revoke`),
  billing: (keyword = "") => request<PageResult<BillingRecord>>(`/api/data-market/billing?keyword=${encodeURIComponent(keyword)}`),
  audit: (keyword = "") => request<PageResult<AuditRecord>>(`/api/data-market/audit?keyword=${encodeURIComponent(keyword)}`)
};
