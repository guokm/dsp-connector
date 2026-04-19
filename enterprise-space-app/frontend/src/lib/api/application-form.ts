import { request } from "@/lib/request";
import { ApplicationAttachment, ApplicationDetail, ApplicationItem } from "@/lib/types";

/**
 * 查询申请详情。
 */
export function getApplicationDetail(applicationOrderNo: string) {
  return request<ApplicationDetail>(
    `/api/enterprise-space/application-form/detail?applicationOrderNo=${encodeURIComponent(applicationOrderNo)}`
  );
}

/**
 * 新增申请项。
 */
export function saveApplicationItem(payload: {
  applicationOrderNo: string;
  assetName: string;
  purpose: string;
  useDuration: string;
  targetSystem: string;
}) {
  return request<ApplicationItem>("/api/enterprise-space/application-form/item/save", {
    method: "POST",
    body: JSON.stringify(payload)
  });
}

/**
 * 更新申请项。
 */
export function updateApplicationItem(payload: {
  itemId: string;
  applicationOrderNo: string;
  assetName: string;
  purpose: string;
  useDuration: string;
  targetSystem: string;
}) {
  return request<ApplicationItem>("/api/enterprise-space/application-form/item/update", {
    method: "PUT",
    body: JSON.stringify(payload)
  });
}

/**
 * 删除申请项。
 */
export function deleteApplicationItem(itemId: string) {
  return request<null>(`/api/enterprise-space/application-form/item/delete?itemId=${encodeURIComponent(itemId)}`, {
    method: "DELETE"
  });
}

/**
 * 新增申请附件。
 */
export function saveApplicationAttachment(payload: {
  applicationOrderNo: string;
  fileName: string;
  fileUrl: string;
}) {
  return request<ApplicationAttachment>("/api/enterprise-space/application-form/attachment/save", {
    method: "POST",
    body: JSON.stringify(payload)
  });
}

/**
 * 更新申请附件。
 */
export function updateApplicationAttachment(payload: {
  attachmentId: string;
  applicationOrderNo: string;
  fileName: string;
  fileUrl: string;
}) {
  return request<ApplicationAttachment>("/api/enterprise-space/application-form/attachment/update", {
    method: "PUT",
    body: JSON.stringify(payload)
  });
}

/**
 * 删除申请附件。
 */
export function deleteApplicationAttachment(attachmentId: string) {
  return request<null>(
    `/api/enterprise-space/application-form/attachment/delete?attachmentId=${encodeURIComponent(attachmentId)}`,
    {
      method: "DELETE"
    }
  );
}
