import { request } from "@/lib/request";
import {
  IdentityWalletOperation,
  MyWallet,
  PageResult,
  StsAccessGrant,
  TrustProfile,
  WalletSettlementRecord
} from "@/lib/types";

/**
 * 查询我的可信身份。
 */
export function getMyTrustProfile() {
  return request<TrustProfile>("/api/enterprise-space/me/trust-profile");
}

/**
 * 刷新我的可信身份。
 */
export function refreshMyTrustProfile() {
  return request<TrustProfile>("/api/enterprise-space/me/trust-profile/refresh", {
    method: "POST"
  });
}

/**
 * 校验我的可信身份凭证。
 */
export function verifyMyCredential(credentialId: string) {
  return request(`/api/enterprise-space/me/credential/verify?credentialId=${encodeURIComponent(credentialId)}`, {
    method: "POST"
  });
}

/**
 * 发起我的可信身份凭证续期申请。
 */
export function requestMyCredentialRenewal(credentialId: string) {
  return request<IdentityWalletOperation>(
    `/api/enterprise-space/me/credential/renew-request?credentialId=${encodeURIComponent(credentialId)}`,
    { method: "POST" }
  );
}

/**
 * 查询我的 STS 授权。
 */
export function getMyStsGrants() {
  return request<PageResult<StsAccessGrant>>("/api/enterprise-space/me/sts-grants");
}

/**
 * 查询我的钱包。
 */
export function getMyWallet() {
  return request<MyWallet>("/api/enterprise-space/me/wallet");
}

/**
 * 同步我的钱包。
 */
export function syncMyWallet() {
  return request<MyWallet>("/api/enterprise-space/me/wallet/sync", {
    method: "POST"
  });
}

/**
 * 记录我的钱包导出动作。
 */
export function exportMyWalletAudit() {
  return request<IdentityWalletOperation>("/api/enterprise-space/me/wallet/export", {
    method: "POST"
  });
}

/**
 * 查询我的钱包流水。
 */
export function getMyWalletSettlements(payload: { status?: string; keyword?: string } = {}) {
  return request<PageResult<WalletSettlementRecord>>("/api/enterprise-space/me/wallet/settlements/list", {
    method: "POST",
    body: JSON.stringify({ pageNo: 1, pageSize: 50, ...payload })
  });
}

/**
 * 发起结算复核。
 */
export function requestMySettlementReview(payload: { settlementRecordId?: string; reason?: string }) {
  return request<IdentityWalletOperation>("/api/enterprise-space/me/wallet/settlements/review-request", {
    method: "POST",
    body: JSON.stringify(payload)
  });
}

/**
 * 查询伙伴机构可信身份。
 */
export function getPartnerTrustProfile(partnerOrgId: string) {
  return request<TrustProfile>(`/api/enterprise-space/partner-organization/${encodeURIComponent(partnerOrgId)}/trust-profile`);
}

/**
 * 同步伙伴机构可信身份。
 */
export function syncPartnerTrustProfile(partnerOrgId: string) {
  return request<TrustProfile>(
    `/api/enterprise-space/partner-organization/${encodeURIComponent(partnerOrgId)}/trust-profile/sync`,
    { method: "POST" }
  );
}

/**
 * 签发伙伴机构可信身份凭证。
 */
export function issuePartnerCredential(partnerOrgId: string) {
  return request<TrustProfile>(
    `/api/enterprise-space/partner-organization/${encodeURIComponent(partnerOrgId)}/credential/issue`,
    {
      method: "POST",
      body: JSON.stringify({
        credentialType: "PartnerOrganizationCredential",
        vcFormat: "JWT_VC"
      })
    }
  );
}

/**
 * 查询伙伴机构钱包。
 */
export function getPartnerWallet(partnerOrgId: string) {
  return request<MyWallet>(`/api/enterprise-space/partner-organization/${encodeURIComponent(partnerOrgId)}/wallet`);
}

/**
 * 同步伙伴机构钱包。
 */
export function syncPartnerWallet(partnerOrgId: string) {
  return request<MyWallet>(`/api/enterprise-space/partner-organization/${encodeURIComponent(partnerOrgId)}/wallet/sync`, {
    method: "POST"
  });
}

/**
 * 记录伙伴机构钱包导出动作。
 */
export function exportPartnerWalletAudit(partnerOrgId: string) {
  return request<IdentityWalletOperation>(
    `/api/enterprise-space/partner-organization/${encodeURIComponent(partnerOrgId)}/wallet/export`,
    { method: "POST" }
  );
}

/**
 * 调整伙伴机构钱包分账比例。
 */
export function updatePartnerWalletSettlementRatio(partnerOrgId: string, settlementRatioBps: number) {
  return request<MyWallet>(
    `/api/enterprise-space/partner-organization/${encodeURIComponent(partnerOrgId)}/wallet/settlement-ratio`,
    {
      method: "POST",
      body: JSON.stringify({ settlementRatioBps })
    }
  );
}
