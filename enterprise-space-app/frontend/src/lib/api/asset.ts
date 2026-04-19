import { request } from "@/lib/request";
import { AssetDraft, AssetPublishSummary, CatalogSyncRecord, PageResult } from "@/lib/types";

type AssetDraftPayload = {
  draftId?: string;
  tenantId: string;
  assetName: string;
  themeDomain: string;
  description: string;
  deliveryMode: string;
  ownerName: string;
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
export function submitAssetPublish(draftId: string) {
  return request<AssetPublishSummary>("/api/enterprise-space/asset-draft/submitPublish", {
    method: "POST",
    body: JSON.stringify({ draftId })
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
