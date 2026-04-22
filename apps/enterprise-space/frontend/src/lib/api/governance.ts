import { request } from "@/lib/request";
import {
  CatalogAsset,
  CatalogGovernanceRecord,
  CatalogTemplate,
  FunctionalChecks,
  IntegrationRetryTask,
  PageResult,
  StsAccessGrant,
  StsToken,
  TrustedCredential,
  TrustedIssuer,
  WalletBillingStatement,
  WalletSettlementAppealRequest,
  WalletSettlementExportRecord,
  WalletSettlementRecord,
  WalletSettlementRule,
  WalletSettlementReviewRequest,
  WalletSettlementSummary,
  WalletSubjectView
} from "@/lib/types";

/**
 * 查询企业应用聚合功能检查。
 */
export function getFunctionalChecks() {
  return request<FunctionalChecks>("/api/enterprise-space/ops/functional-checks");
}

/**
 * 查询集成补偿任务。
 */
export function getIntegrationRetryTaskList(payload: { status?: string; keyword?: string } = {}) {
  return request<PageResult<IntegrationRetryTask>>("/api/enterprise-space/integration-retry/list", {
    method: "POST",
    body: JSON.stringify({ pageNo: 1, pageSize: 50, ...payload })
  });
}

/**
 * 将补偿任务重新放回待执行队列。
 */
export function retryIntegrationTaskNow(retryTaskId: string) {
  return request<IntegrationRetryTask>(
    `/api/enterprise-space/integration-retry/retryNow?retryTaskId=${encodeURIComponent(retryTaskId)}`,
    { method: "POST" }
  );
}

/**
 * 查询钱包结算台账。
 */
export function getWalletSettlementList(payload: { status?: string; keyword?: string } = {}) {
  return request<PageResult<WalletSettlementRecord>>("/api/enterprise-space/wallet-settlement/list", {
    method: "POST",
    body: JSON.stringify({ pageNo: 1, pageSize: 50, ...payload })
  });
}

/**
 * 查询钱包结算对账摘要。
 */
export function getWalletSettlementSummary() {
  return request<WalletSettlementSummary>("/api/enterprise-space/wallet-settlement/summary", {
    method: "POST"
  });
}

/**
 * 执行钱包结算全量对账。
 */
export function reconcileWalletSettlements() {
  return request<WalletSettlementSummary>("/api/enterprise-space/wallet-settlement/reconcileAll", {
    method: "POST"
  });
}

/**
 * 查询钱包结算复核申请。
 */
export function getWalletSettlementReviewList(payload: { status?: string; keyword?: string } = {}) {
  return request<PageResult<WalletSettlementReviewRequest>>("/api/enterprise-space/wallet-settlement/review/list", {
    method: "POST",
    body: JSON.stringify({ pageNo: 1, pageSize: 50, ...payload })
  });
}

/**
 * 处理钱包结算复核申请。
 */
export function resolveWalletSettlementReview(payload: { reviewRequestId: string; reviewResult?: string; reviewComment?: string }) {
  return request<WalletSettlementReviewRequest>("/api/enterprise-space/wallet-settlement/review/resolve", {
    method: "POST",
    body: JSON.stringify(payload)
  });
}

/**
 * 生成钱包账单。
 */
export function generateWalletStatement(payload: { partnerOrgId: string; billPeriod?: string; billCycle?: string; currency?: string }) {
  return request<WalletBillingStatement>("/api/enterprise-space/wallet-settlement/statement/generate", {
    method: "POST",
    body: JSON.stringify(payload)
  });
}

/**
 * 查询钱包账单中心。
 */
export function getWalletStatementList(payload: { status?: string; keyword?: string } = {}) {
  return request<PageResult<WalletBillingStatement>>("/api/enterprise-space/wallet-settlement/statement/list", {
    method: "POST",
    body: JSON.stringify({ pageNo: 1, pageSize: 50, ...payload })
  });
}

/**
 * 创建钱包结算导出记录。
 */
export function createWalletSettlementExport(payload: {
  exportType: string;
  statementId?: string;
  settlementRecordId?: string;
  fileFormat?: string;
}) {
  return request<WalletSettlementExportRecord>("/api/enterprise-space/wallet-settlement/export/create", {
    method: "POST",
    body: JSON.stringify(payload)
  });
}

/**
 * 查询钱包结算导出记录。
 */
export function getWalletSettlementExportList(payload: { status?: string; keyword?: string } = {}) {
  return request<PageResult<WalletSettlementExportRecord>>("/api/enterprise-space/wallet-settlement/export/list", {
    method: "POST",
    body: JSON.stringify({ pageNo: 1, pageSize: 50, ...payload })
  });
}

/**
 * 查询钱包结算异常申诉。
 */
export function getWalletSettlementAppealList(payload: { status?: string; keyword?: string } = {}) {
  return request<PageResult<WalletSettlementAppealRequest>>("/api/enterprise-space/wallet-settlement/appeal/list", {
    method: "POST",
    body: JSON.stringify({ pageNo: 1, pageSize: 50, ...payload })
  });
}

/**
 * 处理钱包结算异常申诉。
 */
export function resolveWalletSettlementAppeal(payload: { appealRequestId: string; appealResult?: string; appealComment?: string }) {
  return request<WalletSettlementAppealRequest>("/api/enterprise-space/wallet-settlement/appeal/resolve", {
    method: "POST",
    body: JSON.stringify(payload)
  });
}

/**
 * 保存钱包结算规则。
 */
export function saveWalletSettlementRule(payload: {
  ruleId?: string;
  partnerOrgId?: string;
  subjectType?: string;
  currency?: string;
  billCycle?: string;
  settlementRatioBps?: number;
  minSettlementAmount?: number;
  autoReconcileFlag?: boolean;
  multiCurrencyFlag?: boolean;
  status?: string;
  effectiveFrom?: string;
  effectiveTo?: string;
}) {
  return request<WalletSettlementRule>("/api/enterprise-space/wallet-settlement/rule/save", {
    method: "POST",
    body: JSON.stringify(payload)
  });
}

/**
 * 查询钱包结算规则。
 */
export function getWalletSettlementRuleList(payload: { status?: string; keyword?: string } = {}) {
  return request<PageResult<WalletSettlementRule>>("/api/enterprise-space/wallet-settlement/rule/list", {
    method: "POST",
    body: JSON.stringify({ pageNo: 1, pageSize: 50, ...payload })
  });
}

/**
 * 查询机构、用户、应用三级钱包视图。
 */
export function getWalletSubjectViews(payload: { keyword?: string } = {}) {
  return request<WalletSubjectView[]>("/api/enterprise-space/wallet-settlement/subject-wallets", {
    method: "POST",
    body: JSON.stringify({ pageNo: 1, pageSize: 100, ...payload })
  });
}

/**
 * 查询可信签发方列表。
 */
export function getTrustedIssuerList(payload: { status?: string; keyword?: string } = {}) {
  return request<PageResult<TrustedIssuer>>("/api/enterprise-space/trust/issuer/list", {
    method: "POST",
    body: JSON.stringify({ pageNo: 1, pageSize: 50, ...payload })
  });
}

/**
 * 刷新底座身份签发服务状态，并同步可信签发方。
 */
export function refreshTrustedIssuerStatus() {
  return request("/api/enterprise-space/trust/issuer/status");
}

/**
 * 查询可信身份凭证列表。
 */
export function getTrustedCredentialList(payload: { status?: string; keyword?: string } = {}) {
  return request<PageResult<TrustedCredential>>("/api/enterprise-space/trust/credential/list", {
    method: "POST",
    body: JSON.stringify({ pageNo: 1, pageSize: 50, ...payload })
  });
}

/**
 * 为伙伴机构签发可信身份凭证。
 */
export function issueTrustedCredential(payload: {
  partnerOrgId: string;
  credentialType?: string;
  vcFormat?: string;
  issuerDid?: string;
  expirationDate?: string;
  claimSummary?: string;
}) {
  return request<TrustedCredential>("/api/enterprise-space/trust/credential/issue", {
    method: "POST",
    body: JSON.stringify(payload)
  });
}

/**
 * 校验可信身份凭证。
 */
export function verifyTrustedCredential(credentialId: string) {
  return request<TrustedCredential>(
    `/api/enterprise-space/trust/credential/verify?credentialId=${encodeURIComponent(credentialId)}`,
    { method: "POST" }
  );
}

/**
 * 扫描即将过期的可信身份凭证。
 */
export function scanExpiringTrustedCredentials(days = 30) {
  return request<{ scanDays: number; matchedCredentials: number }>(
    `/api/enterprise-space/trust/credential/expiry-scan?days=${encodeURIComponent(String(days))}`,
    { method: "POST" }
  );
}

/**
 * 撤销可信身份凭证。
 */
export function revokeTrustedCredential(payload: { credentialId: string; reason: string }) {
  return request<TrustedCredential>("/api/enterprise-space/trust/credential/revoke", {
    method: "POST",
    body: JSON.stringify(payload)
  });
}

/**
 * 查询 STS 访问授权。
 */
export function getStsGrantList(payload: { status?: string; keyword?: string } = {}) {
  return request<PageResult<StsAccessGrant>>("/api/enterprise-space/trust/sts/list", {
    method: "POST",
    body: JSON.stringify({ pageNo: 1, pageSize: 50, ...payload })
  });
}

/**
 * 基于可信身份凭证签发 STS 临时票据。
 */
export function issueStsToken(payload: {
  partnerOrgId: string;
  credentialId?: string;
  audience: string;
  scope?: string;
  ttlMinutes?: number;
}) {
  return request<StsToken>("/api/enterprise-space/trust/sts/issue", {
    method: "POST",
    body: JSON.stringify(payload)
  });
}

/**
 * 冻结目录资产。
 */
export function freezeCatalogAsset(payload: { assetId: string; reason?: string }) {
  return request<CatalogAsset>("/api/enterprise-space/catalog-governance/freeze", {
    method: "POST",
    body: JSON.stringify(payload)
  });
}

/**
 * 下线目录资产。
 */
export function offlineCatalogAsset(payload: { assetId: string; reason?: string }) {
  return request<CatalogAsset>("/api/enterprise-space/catalog-governance/offline", {
    method: "POST",
    body: JSON.stringify(payload)
  });
}

/**
 * 恢复目录资产。
 */
export function restoreCatalogAsset(payload: { assetId: string; reason?: string }) {
  return request<CatalogAsset>("/api/enterprise-space/catalog-governance/restore", {
    method: "POST",
    body: JSON.stringify(payload)
  });
}

/**
 * 保存数据执行治理规则。
 */
export function saveCatalogExecutionRule(payload: {
  assetId: string;
  maskingStrategy?: string;
  watermarkEnabled?: boolean;
  lineageSummary?: string;
  qualityRuleSummary?: string;
  reason?: string;
}) {
  return request<CatalogAsset>("/api/enterprise-space/catalog-governance/execution-rule/save", {
    method: "POST",
    body: JSON.stringify(payload)
  });
}

/**
 * 执行目录资产质量检查。
 */
export function runCatalogQualityCheck(assetId: string) {
  return request<CatalogAsset>(
    `/api/enterprise-space/catalog-governance/quality/check?assetId=${encodeURIComponent(assetId)}`,
    { method: "POST" }
  );
}

/**
 * 查询目录治理记录。
 */
export function getCatalogGovernanceRecordList(payload: { status?: string; keyword?: string } = {}) {
  return request<PageResult<CatalogGovernanceRecord>>("/api/enterprise-space/catalog-governance/records/list", {
    method: "POST",
    body: JSON.stringify({ pageNo: 1, pageSize: 50, ...payload })
  });
}

/**
 * 查询策略合同模板。
 */
export function getCatalogTemplateList(payload: { status?: string; keyword?: string } = {}) {
  return request<PageResult<CatalogTemplate>>("/api/enterprise-space/catalog-governance/template/list", {
    method: "POST",
    body: JSON.stringify({ pageNo: 1, pageSize: 50, ...payload })
  });
}

/**
 * 新增或更新策略合同模板。
 */
export function saveCatalogTemplate(payload: {
  templateId?: string;
  templateType: string;
  templateCode: string;
  templateName: string;
  description?: string;
  templateContent: string;
}) {
  return request<CatalogTemplate>("/api/enterprise-space/catalog-governance/template/save", {
    method: "POST",
    body: JSON.stringify(payload)
  });
}

/**
 * 启用策略合同模板。
 */
export function enableCatalogTemplate(templateId: string) {
  return request<CatalogTemplate>(
    `/api/enterprise-space/catalog-governance/template/enable?templateId=${encodeURIComponent(templateId)}`,
    { method: "POST" }
  );
}

/**
 * 停用策略合同模板。
 */
export function disableCatalogTemplate(templateId: string) {
  return request<CatalogTemplate>(
    `/api/enterprise-space/catalog-governance/template/disable?templateId=${encodeURIComponent(templateId)}`,
    { method: "POST" }
  );
}
