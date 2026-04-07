package org.tds.token;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;

/**
 * Token 激励台账 MyBatis Plus Mapper
 * <p>
 * 继承 {@link BaseMapper} 自动获得 insert/selectById/updateById 等基础操作。
 * 后续可在此扩展自定义 SQL（按节点汇总余额等）。
 */
public interface TokenLedgerMapper extends BaseMapper<TokenLedgerRecord> {
    // 基础 CRUD 由 MyBatis Plus 自动生成
    // 如需自定义查询，在此添加 @Select 注解方法
}
