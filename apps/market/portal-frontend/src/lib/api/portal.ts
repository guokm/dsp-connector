import { post, request } from "@/lib/request";
import {
  BillingRecord,
  CredentialSnapshot,
  ExchangeStatusEvent,
  MarketListing,
  MarketOrder,
  WalletProjection,
  Overview,
  PageResult,
  PlatformAccount,
  PortalDraft,
  RegisterAccountRequest,
  SettlementSnapshot,
  StsGrantSnapshot,
  SubjectContext,
  WalletSnapshot
} from "@/lib/types";
import type { AuthPayload } from "@/lib/types";

export const portalApi = {
  login: (loginName: string) => post<AuthPayload>("/api/data-market/accounts/login", { loginName }),
  register: (payload: RegisterAccountRequest) => post<AuthPayload>("/api/data-market/accounts/register", payload),
  logout: () => post<{ status: string }>("/api/data-market/accounts/logout"),
  overview: () => request<Overview>("/api/data-market/public/overview"),
  listings: (keyword = "") =>
    request<PageResult<MarketListing>>(`/api/data-market/public/listings?keyword=${encodeURIComponent(keyword)}`),
  listing: (listingId: string) => request<MarketListing>(`/api/data-market/public/listings/${encodeURIComponent(listingId)}`),
  account: () => request<PlatformAccount>("/api/data-market/portal/account"),
  contexts: () => request<SubjectContext[]>("/api/data-market/portal/contexts"),
  currentContext: () => request<SubjectContext>("/api/data-market/portal/contexts/current"),
  switchContext: (contextId: string) => post<SubjectContext>("/api/data-market/portal/contexts/current", { contextId }),
  orders: (keyword = "") => request<PageResult<MarketOrder>>(`/api/data-market/portal/orders?keyword=${encodeURIComponent(keyword)}`),
  createOrder: (payload: Partial<MarketOrder>) => post<MarketOrder>("/api/data-market/portal/orders", payload),
  deliveries: () => request<MarketOrder[]>("/api/data-market/portal/deliveries"),
  exchangeEvents: (orderId: string) => request<ExchangeStatusEvent[]>(`/api/data-market/portal/orders/${encodeURIComponent(orderId)}/exchange-events`),
  settlementSnapshots: (orderId: string) => request<SettlementSnapshot[]>(`/api/data-market/portal/orders/${encodeURIComponent(orderId)}/settlement-snapshots`),
  credentials: () => request<CredentialSnapshot[]>("/api/data-market/portal/identity/credentials"),
  stsGrants: () => request<StsGrantSnapshot[]>("/api/data-market/portal/identity/sts"),
  wallet: () => request<WalletProjection[]>("/api/data-market/portal/wallet"),
  walletSnapshots: () => request<WalletSnapshot[]>("/api/data-market/portal/wallet-snapshots"),
  billing: () => request<PageResult<BillingRecord>>("/api/data-market/portal/billing"),
  drafts: () => request<PortalDraft[]>("/api/data-market/portal/drafts"),
  submitDraft: (payload: Partial<PortalDraft> & { description?: string; policySummary?: string }) =>
    post<PortalDraft>("/api/data-market/portal/drafts", payload)
};
