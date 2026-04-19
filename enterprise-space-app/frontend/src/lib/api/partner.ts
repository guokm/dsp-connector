import { request } from "@/lib/request";
import { PageResult, PartnerInvitation, PartnerOrganization, PartnerUser } from "@/lib/types";

/**
 * 查询伙伴机构列表。
 */
export function getPartnerOrganizationList() {
  return request<PageResult<PartnerOrganization>>("/api/enterprise-space/partner-organization/list", {
    method: "POST",
    body: JSON.stringify({})
  });
}

/**
 * 查询伙伴邀请列表。
 */
export function getPartnerInvitationList() {
  return request<PageResult<PartnerInvitation>>("/api/enterprise-space/partner-invitation/list", {
    method: "POST",
    body: JSON.stringify({})
  });
}

/**
 * 查询伙伴用户列表。
 */
export function getPartnerUserList() {
  return request<PageResult<PartnerUser>>("/api/enterprise-space/partner-user/list", {
    method: "POST",
    body: JSON.stringify({})
  });
}

/**
 * 新增伙伴机构。
 */
export function savePartnerOrganization(payload: Partial<PartnerOrganization>) {
  return request<PartnerOrganization>("/api/enterprise-space/partner-organization/save", {
    method: "POST",
    body: JSON.stringify(payload)
  });
}

/**
 * 更新伙伴机构。
 */
export function updatePartnerOrganization(payload: Partial<PartnerOrganization>) {
  return request<PartnerOrganization>("/api/enterprise-space/partner-organization/update", {
    method: "PUT",
    body: JSON.stringify(payload)
  });
}

/**
 * 发起伙伴邀请。
 */
export function invitePartner(payload: { partnerOrgId: string; invitedEmail: string }) {
  return request<PartnerInvitation>("/api/enterprise-space/partner-invitation/invite", {
    method: "POST",
    body: JSON.stringify(payload)
  });
}

/**
 * 接受伙伴邀请。
 */
export function acceptPartnerInvite(payload: {
  invitationCode: string;
  username: string;
  displayName: string;
  password: string;
}) {
  return request<PartnerInvitation>("/api/enterprise-space/partner-invitation/acceptInvite", {
    method: "POST",
    body: JSON.stringify(payload)
  });
}

/**
 * 完成伙伴认证。
 */
export function completePartnerCertification(payload: {
  partnerOrgId: string;
  creditCode: string;
  legalPerson: string;
  auditRemark?: string;
}) {
  return request<PartnerOrganization>("/api/enterprise-space/partner-organization/completeCertification", {
    method: "POST",
    body: JSON.stringify(payload)
  });
}

/**
 * 新增伙伴用户。
 */
export function savePartnerUser(payload: {
  partnerOrgId: string;
  tenantId: string;
  username: string;
  password: string;
  displayName: string;
  roleCodes: string[];
}) {
  return request<PartnerUser>("/api/enterprise-space/partner-user/save", {
    method: "POST",
    body: JSON.stringify(payload)
  });
}

/**
 * 更新伙伴用户。
 */
export function updatePartnerUser(payload: {
  partnerUserId: string;
  partnerOrgId: string;
  tenantId: string;
  username: string;
  password: string;
  displayName: string;
  roleCodes: string[];
}) {
  return request<PartnerUser>("/api/enterprise-space/partner-user/update", {
    method: "PUT",
    body: JSON.stringify(payload)
  });
}

/**
 * 删除伙伴用户。
 */
export function deletePartnerUser(partnerUserId: string) {
  return request<null>(`/api/enterprise-space/partner-user/delete?partnerUserId=${encodeURIComponent(partnerUserId)}`, {
    method: "DELETE"
  });
}

/**
 * 重置伙伴用户密码。
 */
export function resetPartnerUserPassword(partnerUserId: string, password: string) {
  return request<null>(
    `/api/enterprise-space/partner-user/resetPassword?partnerUserId=${encodeURIComponent(partnerUserId)}&password=${encodeURIComponent(password)}`,
    {
      method: "POST"
    }
  );
}
