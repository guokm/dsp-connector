import { LoginResponse, MeProfile } from "@/lib/types";

const TOKEN_KEY = "enterprise-space-token";
const REFRESH_TOKEN_KEY = "enterprise-space-refresh-token";
const USER_KEY = "enterprise-space-user";

/**
 * 读取当前 token。
 */
export function getAccessToken() {
  if (typeof window === "undefined") {
    return null;
  }
  return window.localStorage.getItem(TOKEN_KEY);
}

/**
 * 读取当前刷新令牌。
 */
export function getRefreshToken() {
  if (typeof window === "undefined") {
    return null;
  }
  return window.localStorage.getItem(REFRESH_TOKEN_KEY);
}

/**
 * 写入会话。
 */
export function saveSession(session: LoginResponse) {
  if (typeof window === "undefined") {
    return;
  }
  window.localStorage.setItem(TOKEN_KEY, session.accessToken);
  window.localStorage.setItem(REFRESH_TOKEN_KEY, session.refreshToken);
}

/**
 * 仅更新访问令牌与刷新令牌，避免重新覆盖其它本地态。
 */
export function replaceSessionToken(session: LoginResponse) {
  if (typeof window === "undefined") {
    return;
  }
  window.localStorage.setItem(TOKEN_KEY, session.accessToken);
  window.localStorage.setItem(REFRESH_TOKEN_KEY, session.refreshToken);
}

/**
 * 保存当前用户资料。
 */
export function saveProfile(profile: MeProfile) {
  if (typeof window === "undefined") {
    return;
  }
  window.localStorage.setItem(USER_KEY, JSON.stringify(profile));
}

/**
 * 读取当前用户资料。
 */
export function getProfile() {
  if (typeof window === "undefined") {
    return null;
  }
  const raw = window.localStorage.getItem(USER_KEY);
  if (!raw) {
    return null;
  }
  try {
    return JSON.parse(raw) as MeProfile;
  } catch {
    window.localStorage.removeItem(USER_KEY);
    return null;
  }
}

/**
 * 清理会话。
 */
export function clearSession() {
  if (typeof window === "undefined") {
    return;
  }
  window.localStorage.removeItem(TOKEN_KEY);
  window.localStorage.removeItem(REFRESH_TOKEN_KEY);
  window.localStorage.removeItem(USER_KEY);
}
