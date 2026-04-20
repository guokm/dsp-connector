import { request } from "@/lib/request";
import { CatalogAsset, CatalogDetail, PageResult } from "@/lib/types";

export type CatalogQuery = {
  pageNo: number;
  pageSize: number;
  keyword?: string;
  themeDomain?: string;
  ownerDepartment?: string;
  sensitivityLevel?: string;
  applyStatus?: string;
  governanceStatus?: string;
  viewScope?: string;
  status?: string;
};

/**
 * 查询目录分页数据。
 */
export function getCatalogList(query: CatalogQuery) {
  return request<PageResult<CatalogAsset>>("/api/enterprise-space/catalog/list", {
    method: "POST",
    body: JSON.stringify(query)
  });
}

/**
 * 查询目录详情。
 */
export function getCatalogDetail(assetId: string) {
  return request<CatalogDetail>(`/api/enterprise-space/catalog/detail?assetId=${encodeURIComponent(assetId)}`);
}
