import { request } from "@/lib/request";
import {
  DepartmentRecord,
  EmployeeRecord,
  IdentitySource,
  PageResult,
  RoleRecord,
  TenantApplicationBinding,
  TenantRecord
} from "@/lib/types";

/**
 * 查询租户列表。
 */
export function getTenantList() {
  return request<PageResult<TenantRecord>>("/api/enterprise-space/tenant/list", {
    method: "POST",
    body: JSON.stringify({})
  });
}

/**
 * 查询部门列表。
 */
export function getDepartmentList() {
  return request<PageResult<DepartmentRecord>>("/api/enterprise-space/department/list", {
    method: "POST",
    body: JSON.stringify({})
  });
}

/**
 * 查询员工列表。
 */
export function getEmployeeList() {
  return request<PageResult<EmployeeRecord>>("/api/enterprise-space/employee-user/list", {
    method: "POST",
    body: JSON.stringify({})
  });
}

/**
 * 查询角色列表。
 */
export function getRoleList() {
  return request<PageResult<RoleRecord>>("/api/enterprise-space/role/list", {
    method: "POST",
    body: JSON.stringify({})
  });
}

/**
 * 查询身份源列表。
 */
export function getIdentitySourceConfigList() {
  return request<PageResult<IdentitySource>>("/api/enterprise-space/identity-source/list", {
    method: "POST",
    body: JSON.stringify({})
  });
}

/**
 * 查询租户应用绑定列表。
 */
export function getTenantApplicationBindingList() {
  return request<PageResult<TenantApplicationBinding>>("/api/enterprise-space/tenant-application/list", {
    method: "POST",
    body: JSON.stringify({})
  });
}

/**
 * 新增租户。
 */
export function saveTenant(payload: Partial<TenantRecord>) {
  return request<TenantRecord>("/api/enterprise-space/tenant/save", {
    method: "POST",
    body: JSON.stringify(payload)
  });
}

/**
 * 更新租户。
 */
export function updateTenant(payload: Partial<TenantRecord>) {
  return request<TenantRecord>("/api/enterprise-space/tenant/update", {
    method: "PUT",
    body: JSON.stringify(payload)
  });
}

/**
 * 启用租户。
 */
export function enableTenant(tenantId: string) {
  return request<null>(`/api/enterprise-space/tenant/enable?tenantId=${encodeURIComponent(tenantId)}`, {
    method: "POST"
  });
}

/**
 * 停用租户。
 */
export function disableTenant(tenantId: string) {
  return request<null>(`/api/enterprise-space/tenant/disable?tenantId=${encodeURIComponent(tenantId)}`, {
    method: "POST"
  });
}

/**
 * 删除租户。
 */
export function deleteTenant(tenantId: string) {
  return request<null>(`/api/enterprise-space/tenant/delete?tenantId=${encodeURIComponent(tenantId)}`, {
    method: "DELETE"
  });
}

/**
 * 新增部门。
 */
export function saveDepartment(payload: Partial<DepartmentRecord>) {
  return request<DepartmentRecord>("/api/enterprise-space/department/save", {
    method: "POST",
    body: JSON.stringify(payload)
  });
}

/**
 * 更新部门。
 */
export function updateDepartment(payload: Partial<DepartmentRecord>) {
  return request<DepartmentRecord>("/api/enterprise-space/department/update", {
    method: "PUT",
    body: JSON.stringify(payload)
  });
}

/**
 * 删除部门。
 */
export function deleteDepartment(departmentId: string) {
  return request<null>(`/api/enterprise-space/department/delete?departmentId=${encodeURIComponent(departmentId)}`, {
    method: "DELETE"
  });
}

/**
 * 新增员工。
 */
export function saveEmployee(payload: Partial<EmployeeRecord> & { password: string }) {
  return request<EmployeeRecord>("/api/enterprise-space/employee-user/save", {
    method: "POST",
    body: JSON.stringify(payload)
  });
}

/**
 * 更新员工。
 */
export function updateEmployee(payload: Partial<EmployeeRecord> & { password: string }) {
  return request<EmployeeRecord>("/api/enterprise-space/employee-user/update", {
    method: "PUT",
    body: JSON.stringify(payload)
  });
}

/**
 * 删除员工。
 */
export function deleteEmployee(userId: string) {
  return request<null>(`/api/enterprise-space/employee-user/delete?userId=${encodeURIComponent(userId)}`, {
    method: "DELETE"
  });
}

/**
 * 新增角色。
 */
export function saveRole(payload: Partial<RoleRecord>) {
  return request<RoleRecord>("/api/enterprise-space/role/save", {
    method: "POST",
    body: JSON.stringify(payload)
  });
}

/**
 * 更新角色。
 */
export function updateRole(payload: Partial<RoleRecord>) {
  return request<RoleRecord>("/api/enterprise-space/role/update", {
    method: "PUT",
    body: JSON.stringify(payload)
  });
}

/**
 * 删除角色。
 */
export function deleteRole(roleId: string) {
  return request<null>(`/api/enterprise-space/role/delete?roleId=${encodeURIComponent(roleId)}`, {
    method: "DELETE"
  });
}

/**
 * 新增身份源。
 */
export function saveIdentitySource(payload: Partial<IdentitySource>) {
  return request<IdentitySource>("/api/enterprise-space/identity-source/save", {
    method: "POST",
    body: JSON.stringify(payload)
  });
}

/**
 * 更新身份源。
 */
export function updateIdentitySource(payload: Partial<IdentitySource>) {
  return request<IdentitySource>("/api/enterprise-space/identity-source/update", {
    method: "PUT",
    body: JSON.stringify(payload)
  });
}

/**
 * 新增租户应用绑定。
 */
export function saveTenantApplicationBinding(payload: Partial<TenantApplicationBinding>) {
  return request<TenantApplicationBinding>("/api/enterprise-space/tenant-application/save", {
    method: "POST",
    body: JSON.stringify(payload)
  });
}

/**
 * 更新租户应用绑定。
 */
export function updateTenantApplicationBinding(payload: Partial<TenantApplicationBinding>) {
  return request<TenantApplicationBinding>("/api/enterprise-space/tenant-application/update", {
    method: "PUT",
    body: JSON.stringify(payload)
  });
}
