package org.tds.enterprise.foundation.integration.wallet.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.tds.enterprise.foundation.integration.wallet.persistence.entity.WalletSettlementRecordEntity;

/**
 * 钱包结算台账 Mapper。
 */
@Mapper
public interface WalletSettlementRecordMapper extends BaseMapper<WalletSettlementRecordEntity> {
}
