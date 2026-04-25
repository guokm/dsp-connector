import { AuthPayload, PlatformAccount } from "@/lib/types";

const TOKEN_KEY = "tds.market.portal.accessToken";
const ACCOUNT_KEY = "tds.market.portal.account";

function browserStorage() {
  return typeof window === "undefined" ? null : window.localStorage;
}

export function configuredPortalToken() {
  return process.env.NEXT_PUBLIC_MARKET_TOKEN || "";
}

export function portalAccessToken() {
  const token = browserStorage()?.getItem(TOKEN_KEY) || "";
  return token || configuredPortalToken();
}

export function hasPortalToken() {
  return Boolean(portalAccessToken());
}

export function savePortalAuth(payload: AuthPayload) {
  const storage = browserStorage();
  if (!storage) return;
  storage.setItem(TOKEN_KEY, payload.accessToken);
  storage.setItem(ACCOUNT_KEY, JSON.stringify(payload.account));
}

export function storedPortalAccount(): PlatformAccount | null {
  const raw = browserStorage()?.getItem(ACCOUNT_KEY);
  if (!raw) return null;
  try {
    return JSON.parse(raw) as PlatformAccount;
  } catch {
    return null;
  }
}

export function clearPortalAuth() {
  const storage = browserStorage();
  if (!storage) return;
  storage.removeItem(TOKEN_KEY);
  storage.removeItem(ACCOUNT_KEY);
}

export function safeNextPath(value: string | null, fallback = "/workspace") {
  if (!value || !value.startsWith("/") || value.startsWith("//")) {
    return fallback;
  }
  return value;
}
