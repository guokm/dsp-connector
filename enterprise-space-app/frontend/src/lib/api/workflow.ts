import { request } from "@/lib/request";
import { PageResult, WorkflowActionRecord, WorkflowInstance } from "@/lib/types";

/**
 * 查询审批实例列表。
 */
export function getWorkflowInstanceList() {
  return request<PageResult<WorkflowInstance>>("/api/enterprise-space/workflow-instance/list", {
    method: "POST",
    body: JSON.stringify({})
  });
}

/**
 * 查询我发起的审批实例。
 */
export function getWorkflowInitiatedList() {
  return request<PageResult<WorkflowInstance>>("/api/enterprise-space/workflow-instance/initiated/list", {
    method: "POST",
    body: JSON.stringify({})
  });
}

/**
 * 查询我处理过的审批实例。
 */
export function getWorkflowCompletedList() {
  return request<PageResult<WorkflowInstance>>("/api/enterprise-space/workflow-instance/completed/list", {
    method: "POST",
    body: JSON.stringify({})
  });
}

/**
 * 查询审批实例动作轨迹。
 */
export function getWorkflowInstanceDetail(instanceId: string) {
  return request<WorkflowActionRecord[]>(
    `/api/enterprise-space/workflow-instance/getById?instanceId=${encodeURIComponent(instanceId)}`
  );
}

/**
 * 执行审批动作。
 */
export function executeWorkflowAction(
  action: "approve" | "reject" | "returnForSupplement" | "transfer" | "addSign",
  payload: { taskId: string; comment?: string; targetAssignee?: string }
) {
  return request<null>(`/api/enterprise-space/approvals/todo/${action}`, {
    method: "POST",
    body: JSON.stringify(payload)
  });
}
