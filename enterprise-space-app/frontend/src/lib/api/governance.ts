import { request } from "@/lib/request";
import { IntegrationRetryTask, PageResult, WalletSettlementRecord } from "@/lib/types";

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
