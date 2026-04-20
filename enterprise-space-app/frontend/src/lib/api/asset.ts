import { request } from "@/lib/request";
import { AssetDraft, AssetDraftField, AssetPublishSummary, CatalogSyncRecord, PageResult } from "@/lib/types";

type AssetDraftPayload = {
  draftId?: string;
  tenantId: string;
  assetName: string;
  themeDomain: string;
  description: string;
  deliveryMode: string;
  ownerName: string;
};

type AssetDraftFieldPayload = {
  fieldId?: string;
  draftId: string;
  fieldName: string;
  fieldType: string;
  classificationLevel: string;
  nullableFlag: boolean;
  description?: string;
  sortOrder?: number;
};

/**
 * 查询资产草稿列表。
 */
export function getAssetDraftList() {
  return request<PageResult<AssetDraft>>("/api/enterprise-space/asset-draft/list", {
    method: "POST",
    body: JSON.stringify({})
  });
}

/**
 * 新增资产草稿。
 */
export function saveAssetDraft(payload: AssetDraftPayload) {
  return request<AssetDraft>("/api/enterprise-space/asset-draft/save", {
    method: "POST",
    body: JSON.stringify(payload)
  });
}

/**
 * 更新资产草稿。
 */
export function updateAssetDraft(payload: AssetDraftPayload & { draftId: string }) {
  return request<AssetDraft>("/api/enterprise-space/asset-draft/update", {
    method: "PUT",
    body: JSON.stringify(payload)
  });
}

/**
 * 删除资产草稿。
 */
export function deleteAssetDraft(draftId: string) {
  return request<null>(`/api/enterprise-space/asset-draft/delete?draftId=${encodeURIComponent(draftId)}`, {
    method: "DELETE"
  });
}

/**
 * 提交资产发布。
 */
export function submitAssetPublish(
  draftId: string,
  template?: { policyTemplateCode?: string; contractTemplateCode?: string }
) {
  return request<AssetPublishSummary>("/api/enterprise-space/asset-draft/submitPublish", {
    method: "POST",
    body: JSON.stringify({ draftId, ...template })
  });
}

/**
 * 同步目录。
 */
export function syncCatalog(syncType = "INCREMENT") {
  return request<CatalogSyncRecord>("/api/enterprise-space/asset-draft/syncCatalog", {
    method: "POST",
    body: JSON.stringify({ syncType })
  });
}

/**
 * 撤回发布单。
 */
export function withdrawPublishOrder(publishOrderNo: string) {
  return request<null>(`/api/enterprise-space/assets/publish/withdraw?publishOrderNo=${encodeURIComponent(publishOrderNo)}`, {
    method: "POST"
  });
}

/**
 * 重新发起发布单。
 */
export function republishOrder(publishOrderNo: string) {
  return request<AssetPublishSummary>(`/api/enterprise-space/assets/publish/republish?publishOrderNo=${encodeURIComponent(publishOrderNo)}`, {
    method: "POST"
  });
}

/**
 * 查询资产草稿字段列表。
 */
export function getAssetDraftFieldList(draftId: string) {
  return request<AssetDraftField[]>(`/api/enterprise-space/asset-draft/field/list?draftId=${encodeURIComponent(draftId)}`);
}

/**
 * 新增草稿字段。
 */
export function saveAssetDraftField(payload: AssetDraftFieldPayload) {
  return request<AssetDraftField>("/api/enterprise-space/asset-draft/field/save", {
    method: "POST",
    body: JSON.stringify(payload)
  });
}

/**
 * 更新草稿字段。
 */
export function updateAssetDraftField(payload: AssetDraftFieldPayload & { fieldId: string }) {
  return request<AssetDraftField>("/api/enterprise-space/asset-draft/field/update", {
    method: "PUT",
    body: JSON.stringify(payload)
  });
}

/**
 * 删除草稿字段。
 */
export function deleteAssetDraftField(fieldId: string) {
  return request<null>(`/api/enterprise-space/asset-draft/field/delete?fieldId=${encodeURIComponent(fieldId)}`, {
    method: "DELETE"
  });
}
