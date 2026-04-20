import { request } from "@/lib/request";
import {
  IdentitySourceAuthorizeRequest,
  IdentitySourceAuthorizeResponse,
  IdentitySourceCallbackRequest,
  IdentitySourceMockCallbackRequest,
  IdentitySource,
  LoginRequest,
  LoginResponse,
  MeProfile,
  MenuItem,
  MfaChallenge,
  PermissionPoint,
  RefreshTokenRequest
} from "@/lib/types";

/**
 * 登录接口。
 */
export function login(data: LoginRequest) {
  return request<LoginResponse>("/api/enterprise-space/iam/login", {
    method: "POST",
    body: JSON.stringify(data)
  });
}

/**
 * 创建 MFA 校验挑战。
 */
export function createMfaChallenge(data: {
  tenantCode: string;
  username: string;
  userType: "INTERNAL" | "PARTNER";
}) {
  return request<MfaChallenge>("/api/enterprise-space/iam/mfa/challenge", {
    method: "POST",
    body: JSON.stringify(data)
  });
}

/**
 * 刷新访问令牌接口。
 */
export function refreshAccessToken(data: RefreshTokenRequest) {
  return request<LoginResponse>("/api/enterprise-space/iam/refreshToken", {
    method: "POST",
    body: JSON.stringify(data)
  });
}

/**
 * 登出接口。
 */
export function logout() {
  return request<null>("/api/enterprise-space/iam/logout", {
    method: "POST"
  });
}

/**
 * 当前用户信息接口。
 */
export function getMeProfile() {
  return request<MeProfile>("/api/enterprise-space/me/profile");
}

/**
 * 查询租户身份源列表。
 */
export function getIdentitySources(tenantCode: string) {
  return request<IdentitySource[]>(`/api/enterprise-space/iam/idp/list?tenantCode=${encodeURIComponent(tenantCode)}`, {
    method: "POST"
  });
}

/**
 * 发起外部身份源授权。
 */
export function authorizeIdentitySource(data: IdentitySourceAuthorizeRequest) {
  return request<IdentitySourceAuthorizeResponse>("/api/enterprise-space/iam/idp/authorize", {
    method: "POST",
    body: JSON.stringify(data)
  });
}

/**
 * 完成模拟身份源回调。
 */
export function completeIdentitySourceMockCallback(data: IdentitySourceMockCallbackRequest) {
  return request<LoginResponse>("/api/enterprise-space/iam/idp/mockCallback", {
    method: "POST",
    body: JSON.stringify(data)
  });
}

/**
 * 完成真实 OIDC / OAuth2 身份源回调。
 */
export function completeIdentitySourceCallback(data: IdentitySourceCallbackRequest) {
  return request<LoginResponse>("/api/enterprise-space/iam/idp/callback", {
    method: "POST",
    body: JSON.stringify(data)
  });
}

/**
 * 查询当前用户菜单。
 */
export function getMeMenus() {
  return request<MenuItem[]>("/api/enterprise-space/me/menu/list", {
    method: "POST",
    body: JSON.stringify({})
  });
}

/**
 * 查询当前用户权限点。
 */
export function getMePermissions() {
  return request<PermissionPoint[]>("/api/enterprise-space/me/permission/list", {
    method: "POST",
    body: JSON.stringify({})
  });
}
