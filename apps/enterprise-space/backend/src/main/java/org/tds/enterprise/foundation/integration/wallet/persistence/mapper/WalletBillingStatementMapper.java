package org.tds.enterprise.foundation.integration.wallet.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.tds.enterprise.foundation.integration.wallet.persistence.entity.WalletBillingStatementEntity;

/**
 * 钱包账单 Mapper。
 */
@Mapper
public interface WalletBillingStatementMapper extends BaseMapper<WalletBillingStatementEntity> {
}
