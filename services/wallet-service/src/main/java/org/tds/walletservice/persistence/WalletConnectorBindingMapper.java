package org.tds.walletservice.persistence;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.tds.walletservice.domain.WalletConnectorBinding;

import java.util.List;

@Mapper
public interface WalletConnectorBindingMapper {
    @Insert("""
            INSERT INTO wallet_connector_binding (
                wallet_account_id, wallet_user_id, wallet_did, connector_did, connector_id, connector_name,
                settlement_ratio_bps, status, create_time, update_time
            ) VALUES (
                #{walletAccountId}, #{walletUserId}, #{walletDid}, #{connectorDid}, #{connectorId}, #{connectorName},
                #{settlementRatioBps}, #{status}, #{createTime}, #{updateTime}
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(WalletConnectorBinding record);

    @Update("""
            UPDATE wallet_connector_binding
            SET wallet_account_id = #{walletAccountId},
                wallet_user_id = #{walletUserId},
                wallet_did = #{walletDid},
                connector_did = #{connectorDid},
                connector_id = #{connectorId},
                connector_name = #{connectorName},
                settlement_ratio_bps = #{settlementRatioBps},
                status = #{status},
                update_time = #{updateTime}
            WHERE id = #{id}
            """)
    int updateById(WalletConnectorBinding record);

    @Select("""
            SELECT id,
                   wallet_account_id AS walletAccountId,
                   wallet_user_id AS walletUserId,
                   wallet_did AS walletDid,
                   connector_did AS connectorDid,
                   connector_id AS connectorId,
                   connector_name AS connectorName,
                   settlement_ratio_bps AS settlementRatioBps,
                   status,
                   create_time AS createTime,
                   update_time AS updateTime
            FROM wallet_connector_binding
            WHERE wallet_account_id = #{walletAccountId}
            ORDER BY update_time DESC, id DESC
            """)
    List<WalletConnectorBinding> findByWalletAccountId(@Param("walletAccountId") Long walletAccountId);

    @Select("""
            SELECT id,
                   wallet_account_id AS walletAccountId,
                   wallet_user_id AS walletUserId,
                   wallet_did AS walletDid,
                   connector_did AS connectorDid,
                   connector_id AS connectorId,
                   connector_name AS connectorName,
                   settlement_ratio_bps AS settlementRatioBps,
                   status,
                   create_time AS createTime,
                   update_time AS updateTime
            FROM wallet_connector_binding
            WHERE wallet_account_id = #{walletAccountId}
              AND connector_did = #{connectorDid}
            LIMIT 1
            """)
    WalletConnectorBinding findByWalletAccountAndConnectorDid(@Param("walletAccountId") Long walletAccountId,
            @Param("connectorDid") String connectorDid);

    @Select("""
            SELECT id,
                   wallet_account_id AS walletAccountId,
                   wallet_user_id AS walletUserId,
                   wallet_did AS walletDid,
                   connector_did AS connectorDid,
                   connector_id AS connectorId,
                   connector_name AS connectorName,
                   settlement_ratio_bps AS settlementRatioBps,
                   status,
                   create_time AS createTime,
                   update_time AS updateTime
            FROM wallet_connector_binding
            WHERE wallet_account_id = #{walletAccountId}
              AND connector_id = #{connectorId}
            LIMIT 1
            """)
    WalletConnectorBinding findByWalletAccountAndConnectorId(@Param("walletAccountId") Long walletAccountId,
            @Param("connectorId") String connectorId);

    @Select("""
            <script>
            SELECT COUNT(DISTINCT wallet_account_id)
            FROM wallet_connector_binding
            <where>
                <if test="walletUserId != null and walletUserId != ''">
                    wallet_user_id = #{walletUserId}
                </if>
                <if test="connectorDid != null and connectorDid != ''">
                    <if test="walletUserId != null and walletUserId != ''">AND</if>
                    connector_did = #{connectorDid}
                </if>
                <if test="connectorId != null and connectorId != ''">
                    <if test="(walletUserId != null and walletUserId != '') or (connectorDid != null and connectorDid != '')">AND</if>
                    connector_id = #{connectorId}
                </if>
            </where>
            </script>
            """)
    int countDistinctWalletAccounts(@Param("walletUserId") String walletUserId,
            @Param("connectorId") String connectorId,
            @Param("connectorDid") String connectorDid);

    @Select("""
            <script>
            SELECT DISTINCT wallet_account_id
            FROM wallet_connector_binding
            <where>
                <if test="walletUserId != null and walletUserId != ''">
                    wallet_user_id = #{walletUserId}
                </if>
                <if test="connectorDid != null and connectorDid != ''">
                    <if test="walletUserId != null and walletUserId != ''">AND</if>
                    connector_did = #{connectorDid}
                </if>
                <if test="connectorId != null and connectorId != ''">
                    <if test="(walletUserId != null and walletUserId != '') or (connectorDid != null and connectorDid != '')">AND</if>
                    connector_id = #{connectorId}
                </if>
            </where>
            ORDER BY wallet_account_id DESC
            LIMIT #{limit} OFFSET #{offset}
            </script>
            """)
    List<Long> findWalletAccountIds(@Param("walletUserId") String walletUserId,
            @Param("connectorId") String connectorId,
            @Param("connectorDid") String connectorDid,
            @Param("offset") int offset,
            @Param("limit") int limit);
}
