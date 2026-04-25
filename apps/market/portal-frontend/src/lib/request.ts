import { ApiResponse } from "@/lib/types";
import { portalAccessToken } from "@/lib/auth";

const API_BASE_URL = process.env.NEXT_PUBLIC_API_BASE_URL ?? "";

export class PortalRequestError extends Error {
  status: number;

  constructor(message: string, status: number) {
    super(message);
    this.status = status;
  }
}

export async function request<T>(path: string, init: RequestInit = {}): Promise<T> {
  const headers = new Headers(init.headers || {});
  if (!headers.has("Content-Type")) {
    headers.set("Content-Type", "application/json");
  }
  const token = portalAccessToken();
  if (token && !headers.has("Authorization")) {
    headers.set("Authorization", `Bearer ${token}`);
  }
  const response = await fetch(`${API_BASE_URL}${path}`, {
    ...init,
    headers,
    cache: "no-store"
  });
  const payload = (await response.json().catch(() => ({
    code: String(response.status),
    message: response.statusText,
    data: null
  }))) as ApiResponse<T>;
  if (!response.ok || payload.code !== "0") {
    throw new PortalRequestError(payload.message || "数据资产市场请求失败", response.status);
  }
  return payload.data;
}

export function post<T>(path: string, body: unknown = {}) {
  return request<T>(path, {
    method: "POST",
    body: JSON.stringify(body)
  });
}
