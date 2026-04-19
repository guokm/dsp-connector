import { ApiResponse } from "@/lib/types";
import { clearSession, getAccessToken } from "@/lib/session";

const API_BASE_URL = process.env.NEXT_PUBLIC_API_BASE_URL || "http://localhost:8096";

/**
 * 统一请求封装。
 */
export async function request<T>(path: string, init: RequestInit = {}) {
  const headers = new Headers(init.headers || {});
  headers.set("Content-Type", "application/json");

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
    if (payload.code === "401") {
      clearSession();
    }
    throw new Error(payload.message || "请求失败");
  }
  return payload.data;
}
