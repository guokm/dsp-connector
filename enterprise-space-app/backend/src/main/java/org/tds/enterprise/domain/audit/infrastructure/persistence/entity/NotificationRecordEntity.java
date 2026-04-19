package org.tds.enterprise.domain.audit.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 通知记录实体。
 */
@Data
@TableName("notification_record")
public class NotificationRecordEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String notificationId;
    private String recipient;
    private String title;
    private String content;
    private Boolean readFlag;
    private LocalDateTime createdAt;
}
