package org.tds.enterprise.foundation.integration.wallet.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.tds.enterprise.foundation.integration.wallet.persistence.entity.WalletAccountSnapshotEntity;

/**
 * 钱包账户展示快照 Mapper。
 */
@Mapper
public interface WalletAccountSnapshotMapper extends BaseMapper<WalletAccountSnapshotEntity> {
}
