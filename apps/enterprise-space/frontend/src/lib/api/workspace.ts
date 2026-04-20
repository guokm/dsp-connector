import { request } from "@/lib/request";
import { WorkspaceDashboard } from "@/lib/types";

/**
 * 查询首页工作台数据。
 */
export function getWorkspaceDashboard() {
  return request<WorkspaceDashboard>("/api/enterprise-space/workspace/dashboard");
}
