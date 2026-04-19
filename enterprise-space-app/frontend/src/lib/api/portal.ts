import { request } from "@/lib/request";
import {
  ApplicationOrderSummary,
  AssetPublishSummary,
  CreateBusinessOrderRequest,
  PageResult,
  WorkflowTaskSummary
} from "@/lib/types";

/**
 * 查询资产发布单列表。
 */
export function getPublishOrderList() {
  return request<PageResult<AssetPublishSummary>>("/api/enterprise-space/assets/publish/list", {
    method: "POST",
    body: JSON.stringify({})
  });
}

/**
 * 新建资产发布单。
 */
export function createPublishOrder(payload: CreateBusinessOrderRequest) {
  return request<AssetPublishSummary>("/api/enterprise-space/assets/publish/create", {
    method: "POST",
    body: JSON.stringify(payload)
  });
}

/**
 * 查询数据申请单列表。
 */
export function getApplicationOrderList() {
  return request<PageResult<ApplicationOrderSummary>>("/api/enterprise-space/applications/list", {
    method: "POST",
    body: JSON.stringify({})
  });
}

/**
 * 新建数据申请单。
 */
export function createApplicationOrder(payload: CreateBusinessOrderRequest) {
  return request<ApplicationOrderSummary>("/api/enterprise-space/applications/create", {
    method: "POST",
    body: JSON.stringify(payload)
  });
}

/**
 * 查询审批待办列表。
 */
export function getApprovalTodoList() {
  return request<PageResult<WorkflowTaskSummary>>("/api/enterprise-space/approvals/todo/list", {
    method: "POST",
    body: JSON.stringify({})
  });
}
