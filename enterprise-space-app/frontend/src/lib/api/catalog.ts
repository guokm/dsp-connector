import { request } from "@/lib/request";
import { CatalogAsset, PageResult } from "@/lib/types";

export type CatalogQuery = {
  pageNo: number;
  pageSize: number;
  keyword?: string;
  themeDomain?: string;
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
