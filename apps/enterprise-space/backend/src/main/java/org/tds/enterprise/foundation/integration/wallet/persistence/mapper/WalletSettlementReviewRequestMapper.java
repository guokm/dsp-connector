package org.tds.enterprise.foundation.integration.wallet.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.tds.enterprise.foundation.integration.wallet.persistence.entity.WalletSettlementReviewRequestEntity;

/**
 * 钱包结算复核申请 Mapper。
 */
@Mapper
public interface WalletSettlementReviewRequestMapper extends BaseMapper<WalletSettlementReviewRequestEntity> {
}
