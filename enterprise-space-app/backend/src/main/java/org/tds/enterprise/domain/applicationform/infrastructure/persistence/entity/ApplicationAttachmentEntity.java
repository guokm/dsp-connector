package org.tds.enterprise.domain.applicationform.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 申请附件实体。
 */
@Data
@TableName("application_attachment")
public class ApplicationAttachmentEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String attachmentId;
    private String applicationOrderNo;
    private String fileName;
    private String fileUrl;
    private String uploadedBy;
    private LocalDateTime createdAt;
}
