package org.tds.token;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * Runtime-safe mapper for token_ledger.
 */
@Mapper
public interface TokenLedgerMapper {

    @Insert("""
            INSERT INTO token_ledger (
                reward_id, contract_id, node_address, node_did, reward_amount,
                data_size_bytes, tx_hash, create_time, status
            ) VALUES (
                #{rewardId}, #{contractId}, #{nodeAddress}, #{nodeDid}, #{rewardAmount},
                #{dataSizeBytes}, #{txHash}, #{createTime}, #{status}
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(TokenLedgerRecord record);

    @Update("""
            UPDATE token_ledger
            SET reward_id = #{rewardId},
                contract_id = #{contractId},
                node_address = #{nodeAddress},
                node_did = #{nodeDid},
                reward_amount = #{rewardAmount},
                data_size_bytes = #{dataSizeBytes},
                tx_hash = #{txHash},
                create_time = #{createTime},
                status = #{status}
            WHERE id = #{id}
            """)
    int updateById(TokenLedgerRecord record);

    @Select("""
            SELECT id,
                   reward_id AS rewardId,
                   contract_id AS contractId,
                   node_address AS nodeAddress,
                   node_did AS nodeDid,
                   reward_amount AS rewardAmount,
                   data_size_bytes AS dataSizeBytes,
                   tx_hash AS txHash,
                   create_time AS createTime,
                   status
            FROM token_ledger
            WHERE reward_id = #{rewardId}
            ORDER BY id DESC
            LIMIT 1
            """)
    TokenLedgerRecord findByRewardId(@Param("rewardId") String rewardId);

    @Select("""
            <script>
            SELECT COUNT(1)
            FROM token_ledger
            <if test="nodeAddress != null and nodeAddress != ''">
                WHERE node_address = #{nodeAddress}
            </if>
            </script>
            """)
    int countRecentRewards(@Param("nodeAddress") String nodeAddress);

    @Select("""
            <script>
            SELECT id,
                   reward_id AS rewardId,
                   contract_id AS contractId,
                   node_address AS nodeAddress,
                   node_did AS nodeDid,
                   reward_amount AS rewardAmount,
                   data_size_bytes AS dataSizeBytes,
                   tx_hash AS txHash,
                   create_time AS createTime,
                   status
            FROM token_ledger
            <if test="nodeAddress != null and nodeAddress != ''">
                WHERE node_address = #{nodeAddress}
            </if>
            ORDER BY id DESC
            LIMIT #{limit} OFFSET #{offset}
            </script>
            """)
    List<TokenLedgerRecord> findRecentRewards(@Param("nodeAddress") String nodeAddress,
            @Param("offset") int offset,
            @Param("limit") int limit);
}
