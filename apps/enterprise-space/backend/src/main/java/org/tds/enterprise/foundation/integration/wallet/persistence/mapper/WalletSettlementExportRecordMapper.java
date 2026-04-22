package org.tds.enterprise.foundation.integration.wallet.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.tds.enterprise.foundation.integration.wallet.persistence.entity.WalletSettlementExportRecordEntity;

/**
 * 钱包结算导出记录 Mapper。
 */
@Mapper
public interface WalletSettlementExportRecordMapper extends BaseMapper<WalletSettlementExportRecordEntity> {
}
