import { request } from "@/lib/request";
import {
  IntegrationAuditRecord,
  LoginAuditRecord,
  NotificationRecord,
  OperationAuditRecord,
  PageResult
} from "@/lib/types";

/**
 * 查询登录审计。
 */
export function getLoginAuditList() {
  return request<PageResult<LoginAuditRecord>>("/api/enterprise-space/audit/login/list", {
    method: "POST",
    body: JSON.stringify({})
  });
}

/**
 * 查询操作审计。
 */
export function getOperationAuditList() {
  return request<PageResult<OperationAuditRecord>>("/api/enterprise-space/audit/operation/list", {
    method: "POST",
    body: JSON.stringify({})
  });
}

/**
 * 查询集成审计。
 */
export function getIntegrationAuditList() {
  return request<PageResult<IntegrationAuditRecord>>("/api/enterprise-space/audit/integration/list", {
    method: "POST",
    body: JSON.stringify({})
  });
}

/**
 * 查询通知记录。
 */
export function getNotificationList() {
  return request<PageResult<NotificationRecord>>("/api/enterprise-space/audit/notification/list", {
    method: "POST",
    body: JSON.stringify({})
  });
}

/**
 * 标记通知已读。
 */
export function markNotificationRead(notificationId: string) {
  return request<null>(`/api/enterprise-space/audit/notification/markRead?notificationId=${encodeURIComponent(notificationId)}`, {
    method: "POST"
  });
}
