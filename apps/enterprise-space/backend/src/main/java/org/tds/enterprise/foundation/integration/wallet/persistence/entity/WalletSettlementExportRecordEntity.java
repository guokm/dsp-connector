package org.tds.enterprise.foundation.integration.wallet.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 钱包结算导出记录实体。
 */
@Data
@TableName("wallet_settlement_export_record")
public class WalletSettlementExportRecordEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String exportId;
    private String exportType;
    private String statementId;
    private String settlementRecordId;
    private String partnerOrgId;
    private String billPeriod;
    private String currency;
    private String fileName;
    private String fileFormat;
    private String exportStatus;
    private String downloadUrl;
    private String requesterUserId;
    private String requesterName;
    private LocalDateTime generatedAt;
    private LocalDateTime createdAt;
}
