package org.tds.enterprise.domain.applicationform.contract.vo;

/**
 * 申请附件视图对象。
 */
public record ApplicationAttachmentVO(
        String attachmentId,
        String applicationOrderNo,
        String fileName,
        String fileUrl,
        String uploadedBy,
        String createdAt) {
}
