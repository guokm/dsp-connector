import { request } from "@/lib/request";
import { PageResult, SubscriptionCallbackLog, SubscriptionEndpoint, SubscriptionTask, UsageRecord } from "@/lib/types";

/**
 * 查询订阅任务列表。
 */
export function getSubscriptionTaskList() {
  return request<PageResult<SubscriptionTask>>("/api/enterprise-space/subscription-task/list", {
    method: "POST",
    body: JSON.stringify({})
  });
}

/**
 * 新增订阅任务。
 */
export function saveSubscriptionTask(payload: {
  applicationOrderNo: string;
  assetName: string;
  endpointId: string;
  scheduleExpression: string;
}) {
  return request<SubscriptionTask>("/api/enterprise-space/subscription-task/save", {
    method: "POST",
    body: JSON.stringify(payload)
  });
}

/**
 * 立即执行订阅。
 */
export function executeSubscriptionNow(subscriptionTaskId: string) {
  return request<SubscriptionCallbackLog>(
    `/api/enterprise-space/subscription-task/executeNow?subscriptionTaskId=${encodeURIComponent(subscriptionTaskId)}`,
    { method: "POST" }
  );
}

/**
 * 暂停订阅。
 */
export function pauseSubscription(subscriptionTaskId: string) {
  return request<SubscriptionTask>(
    `/api/enterprise-space/subscription-task/pause?subscriptionTaskId=${encodeURIComponent(subscriptionTaskId)}`,
    { method: "POST" }
  );
}

/**
 * 恢复订阅。
 */
export function resumeSubscription(subscriptionTaskId: string) {
  return request<SubscriptionTask>(
    `/api/enterprise-space/subscription-task/resume?subscriptionTaskId=${encodeURIComponent(subscriptionTaskId)}`,
    { method: "POST" }
  );
}

/**
 * 查询回调日志。
 */
export function getCallbackLogList() {
  return request<PageResult<SubscriptionCallbackLog>>("/api/enterprise-space/callback-log/list", {
    method: "POST",
    body: JSON.stringify({})
  });
}

/**
 * 查询回调端点。
 */
export function getSubscriptionEndpointList() {
  return request<PageResult<SubscriptionEndpoint>>("/api/enterprise-space/subscription-endpoint/list", {
    method: "POST",
    body: JSON.stringify({})
  });
}

/**
 * 新增回调端点。
 */
export function saveSubscriptionEndpoint(payload: {
  endpointName: string;
  callbackUrl: string;
  secretKey?: string;
  status?: string;
}) {
  return request<SubscriptionEndpoint>("/api/enterprise-space/subscription-endpoint/save", {
    method: "POST",
    body: JSON.stringify(payload)
  });
}

/**
 * 更新回调端点。
 */
export function updateSubscriptionEndpoint(payload: {
  endpointId: string;
  endpointName: string;
  callbackUrl: string;
  secretKey?: string;
  status?: string;
}) {
  return request<SubscriptionEndpoint>("/api/enterprise-space/subscription-endpoint/update", {
    method: "PUT",
    body: JSON.stringify(payload)
  });
}

/**
 * 删除回调端点。
 */
export function deleteSubscriptionEndpoint(endpointId: string) {
  return request<void>(`/api/enterprise-space/subscription-endpoint/delete?endpointId=${encodeURIComponent(endpointId)}`, {
    method: "DELETE"
  });
}

/**
 * 重试回调。
 */
export function retryCallbackLog(callbackLogId: string) {
  return request<SubscriptionCallbackLog>("/api/enterprise-space/callback-log/retry", {
    method: "POST",
    body: JSON.stringify({ callbackLogId })
  });
}

/**
 * 查询使用记录。
 */
export function getUsageRecordList() {
  return request<UsageRecord[]>("/api/enterprise-space/usage-record/list");
}
