package org.tds.walletservice.persistence;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.tds.walletservice.domain.WalletRechargeRecord;

import java.util.List;

@Mapper
public interface WalletRechargeMapper {
    @Insert("""
            INSERT INTO wallet_recharge_ledger (
                recharge_id, wallet_user_id, wallet_name, wallet_address, wallet_did,
                connector_id, connector_did, amount, operator_id, operator_name, reason,
                source_type, status, tx_hash, create_time, update_time
            ) VALUES (
                #{rechargeId}, #{walletUserId}, #{walletName}, #{walletAddress}, #{walletDid},
                #{connectorId}, #{connectorDid}, #{amount}, #{operatorId}, #{operatorName}, #{reason},
                #{sourceType}, #{status}, #{txHash}, #{createTime}, #{updateTime}
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(WalletRechargeRecord record);

    @Update("""
            UPDATE wallet_recharge_ledger
            SET wallet_user_id = #{walletUserId},
                wallet_name = #{walletName},
                wallet_address = #{walletAddress},
                wallet_did = #{walletDid},
                connector_id = #{connectorId},
                connector_did = #{connectorDid},
                amount = #{amount},
                operator_id = #{operatorId},
                operator_name = #{operatorName},
                reason = #{reason},
                source_type = #{sourceType},
                status = #{status},
                tx_hash = #{txHash},
                update_time = #{updateTime}
            WHERE id = #{id}
            """)
    int updateById(WalletRechargeRecord record);

    @Select("""
            SELECT id,
                   recharge_id AS rechargeId,
                   wallet_user_id AS walletUserId,
                   wallet_name AS walletName,
                   wallet_address AS walletAddress,
                   wallet_did AS walletDid,
                   connector_id AS connectorId,
                   connector_did AS connectorDid,
                   amount,
                   operator_id AS operatorId,
                   operator_name AS operatorName,
                   reason,
                   source_type AS sourceType,
                   status,
                   tx_hash AS txHash,
                   create_time AS createTime,
                   update_time AS updateTime
            FROM wallet_recharge_ledger
            WHERE recharge_id = #{rechargeId}
            LIMIT 1
            """)
    WalletRechargeRecord findByRechargeId(@Param("rechargeId") String rechargeId);

    @Select("""
            <script>
            SELECT COUNT(1)
            FROM wallet_recharge_ledger
            <where>
                <if test="walletUserId != null and walletUserId != ''">
                    wallet_user_id = #{walletUserId}
                </if>
                <if test="walletDid != null and walletDid != ''">
                    <if test="walletUserId != null and walletUserId != ''">AND</if>
                    wallet_did = #{walletDid}
                </if>
                <if test="connectorId != null and connectorId != ''">
                    <if test="(walletUserId != null and walletUserId != '') or (walletDid != null and walletDid != '')">AND</if>
                    connector_id = #{connectorId}
                </if>
                <if test="connectorDid != null and connectorDid != ''">
                    <if test="(walletUserId != null and walletUserId != '') or (walletDid != null and walletDid != '') or (connectorId != null and connectorId != '')">AND</if>
                    connector_did = #{connectorDid}
                </if>
                <if test="status != null and status != ''">
                    <if test="(walletUserId != null and walletUserId != '') or (walletDid != null and walletDid != '') or (connectorId != null and connectorId != '') or (connectorDid != null and connectorDid != '')">AND</if>
                    status = #{status}
                </if>
            </where>
            </script>
            """)
    int countRecent(@Param("walletUserId") String walletUserId,
            @Param("walletDid") String walletDid,
            @Param("connectorId") String connectorId,
            @Param("connectorDid") String connectorDid,
            @Param("status") String status);

    @Select("""
            <script>
            SELECT id,
                   recharge_id AS rechargeId,
                   wallet_user_id AS walletUserId,
                   wallet_name AS walletName,
                   wallet_address AS walletAddress,
                   wallet_did AS walletDid,
                   connector_id AS connectorId,
                   connector_did AS connectorDid,
                   amount,
                   operator_id AS operatorId,
                   operator_name AS operatorName,
                   reason,
                   source_type AS sourceType,
                   status,
                   tx_hash AS txHash,
                   create_time AS createTime,
                   update_time AS updateTime
            FROM wallet_recharge_ledger
            <where>
                <if test="walletUserId != null and walletUserId != ''">
                    wallet_user_id = #{walletUserId}
                </if>
                <if test="walletDid != null and walletDid != ''">
                    <if test="walletUserId != null and walletUserId != ''">AND</if>
                    wallet_did = #{walletDid}
                </if>
                <if test="connectorId != null and connectorId != ''">
                    <if test="(walletUserId != null and walletUserId != '') or (walletDid != null and walletDid != '')">AND</if>
                    connector_id = #{connectorId}
                </if>
                <if test="connectorDid != null and connectorDid != ''">
                    <if test="(walletUserId != null and walletUserId != '') or (walletDid != null and walletDid != '') or (connectorId != null and connectorId != '')">AND</if>
                    connector_did = #{connectorDid}
                </if>
                <if test="status != null and status != ''">
                    <if test="(walletUserId != null and walletUserId != '') or (walletDid != null and walletDid != '') or (connectorId != null and connectorId != '') or (connectorDid != null and connectorDid != '')">AND</if>
                    status = #{status}
                </if>
            </where>
            ORDER BY update_time DESC, id DESC
            LIMIT #{limit} OFFSET #{offset}
            </script>
            """)
    List<WalletRechargeRecord> findRecent(@Param("walletUserId") String walletUserId,
            @Param("walletDid") String walletDid,
            @Param("connectorId") String connectorId,
            @Param("connectorDid") String connectorDid,
            @Param("status") String status,
            @Param("offset") int offset,
            @Param("limit") int limit);
}
