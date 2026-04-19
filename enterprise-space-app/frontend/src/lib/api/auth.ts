import { request } from "@/lib/request";
import {
  IdentitySource,
  LoginRequest,
  LoginResponse,
  MeProfile,
  MenuItem,
  PermissionPoint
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
export function getIdentitySources(tenantId: string) {
  return request<IdentitySource[]>(`/api/enterprise-space/iam/idp/list?tenantId=${encodeURIComponent(tenantId)}`, {
    method: "POST"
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
