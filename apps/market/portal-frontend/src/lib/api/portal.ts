import { post, request } from "@/lib/request";
import {
  BillingRecord,
  CredentialSnapshot,
  MarketListing,
  MarketOrder,
  WalletProjection,
  Overview,
  PageResult,
  PlatformAccount,
  PortalDraft,
  RegisterAccountRequest,
  StsGrantSnapshot,
  SubjectContext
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
  orders: (keyword = "") => request<PageResult<MarketOrder>>(`/api/data-market/portal/orders?keyword=${encodeURIComponent(keyword)}`),
  createOrder: (payload: Partial<MarketOrder>) => post<MarketOrder>("/api/data-market/portal/orders", payload),
  deliveries: () => request<MarketOrder[]>("/api/data-market/portal/deliveries"),
  credentials: () => request<CredentialSnapshot[]>("/api/data-market/portal/identity/credentials"),
  stsGrants: () => request<StsGrantSnapshot[]>("/api/data-market/portal/identity/sts"),
  wallet: () => request<WalletProjection[]>("/api/data-market/portal/wallet"),
  billing: () => request<PageResult<BillingRecord>>("/api/data-market/portal/billing"),
  drafts: () => request<PortalDraft[]>("/api/data-market/portal/drafts"),
  submitDraft: (payload: Partial<PortalDraft> & { description?: string; policySummary?: string }) =>
    post<PortalDraft>("/api/data-market/portal/drafts", payload)
};
