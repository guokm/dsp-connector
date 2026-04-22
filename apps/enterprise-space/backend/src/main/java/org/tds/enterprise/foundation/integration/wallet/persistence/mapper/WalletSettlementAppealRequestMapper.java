package org.tds.enterprise.foundation.integration.wallet.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.tds.enterprise.foundation.integration.wallet.persistence.entity.WalletSettlementAppealRequestEntity;

/**
 * 钱包结算异常申诉 Mapper。
 */
@Mapper
public interface WalletSettlementAppealRequestMapper extends BaseMapper<WalletSettlementAppealRequestEntity> {
}
