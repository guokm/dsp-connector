package org.tds.enterprise.domain.applicationform.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDate;
import lombok.Data;

/**
 * 数据申请项实体。
 */
@Data
@TableName("data_application_item")
public class DataApplicationItemEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String itemId;
    private String applicationOrderNo;
    private String assetName;
    private String purpose;
    private String useDuration;
    private String targetSystem;
    private String approvalTicket;
    private String dataScope;
    private LocalDate useStartDate;
    private LocalDate useEndDate;
}
