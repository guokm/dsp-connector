import { ApiResponse } from "@/lib/types";
import { clearSession, getAccessToken, getRefreshToken, replaceSessionToken } from "@/lib/session";

const API_BASE_URL = process.env.NEXT_PUBLIC_API_BASE_URL || "http://localhost:8096";
let refreshPromise: Promise<boolean> | null = null;

/**
 * 统一请求封装。
 */
export async function request<T>(path: string, init: RequestInit = {}, hasRetried = false): Promise<T> {
  const headers = new Headers(init.headers || {});
  if (!headers.has("Content-Type")) {
    headers.set("Content-Type", "application/json");
  }

  const token = getAccessToken();
  if (token) {
    headers.set("Authorization", `Bearer ${token}`);
  }

  const response = await fetch(`${API_BASE_URL}${path}`, {
    ...init,
    headers,
    cache: "no-store"
  });

  const payload = (await response.json()) as ApiResponse<T>;
  if (payload.code !== "0") {
    if (payload.code === "401" && !hasRetried && path !== "/api/enterprise-space/iam/refreshToken") {
      const refreshed = await refreshCurrentSession();
      if (refreshed) {
        return request<T>(path, init, true);
      }
    }
    if (payload.code === "401") {
      clearSession();
    }
    throw new Error(payload.message || "请求失败");
  }
  return payload.data;
}

/**
 * 当前会话失效后尝试自动续期一次，减少用户被动重新登录的频率。
 */
async function refreshCurrentSession() {
  const refreshToken = getRefreshToken();
  if (!refreshToken) {
    return false;
  }
  if (!refreshPromise) {
    refreshPromise = doRefreshSession(refreshToken).finally(() => {
      refreshPromise = null;
    });
  }
  return refreshPromise;
}

async function doRefreshSession(refreshToken: string) {
  const response = await fetch(`${API_BASE_URL}/api/enterprise-space/iam/refreshToken`, {
    method: "POST",
    headers: {
      "Content-Type": "application/json"
    },
    body: JSON.stringify({ refreshToken }),
    cache: "no-store"
  });
  const payload = (await response.json()) as ApiResponse<{
    accessToken: string;
    refreshToken: string;
  }>;
  if (payload.code !== "0" || !payload.data?.accessToken || !payload.data?.refreshToken) {
    clearSession();
    return false;
  }
  replaceSessionToken({
    ...payload.data,
    userId: "",
    displayName: "",
    tenantId: "",
    orgId: "",
    userType: "",
    roleCodes: [],
    idpCode: null,
    redirectPath: "/home"
  });
  return true;
}
