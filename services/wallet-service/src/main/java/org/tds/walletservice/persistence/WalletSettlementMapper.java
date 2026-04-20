package org.tds.walletservice.persistence;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.tds.walletservice.domain.WalletSettlementRecord;

import java.util.List;

@Mapper
public interface WalletSettlementMapper {
    @Insert("""
            INSERT INTO wallet_settlement_ledger (
                settlement_id, transfer_id, contract_id, asset_id, connector_id, connector_name, provider_node_did,
                publisher_user_id, publisher_org_id, owner_dept_id, requester_user_id, requester_org_id,
                wallet_user_id, wallet_name, wallet_address, wallet_did, source_reward_id, source_reward_amount,
                settlement_ratio_bps, settlement_amount, status, tx_hash, create_time, update_time
            ) VALUES (
                #{settlementId}, #{transferId}, #{contractId}, #{assetId}, #{connectorId}, #{connectorName}, #{providerNodeDid},
                #{publisherUserId}, #{publisherOrgId}, #{ownerDeptId}, #{requesterUserId}, #{requesterOrgId},
                #{walletUserId}, #{walletName}, #{walletAddress}, #{walletDid}, #{sourceRewardId}, #{sourceRewardAmount},
                #{settlementRatioBps}, #{settlementAmount}, #{status}, #{txHash}, #{createTime}, #{updateTime}
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(WalletSettlementRecord record);

    @Update("""
            UPDATE wallet_settlement_ledger
            SET transfer_id = #{transferId},
                contract_id = #{contractId},
                asset_id = #{assetId},
                connector_id = #{connectorId},
                connector_name = #{connectorName},
                provider_node_did = #{providerNodeDid},
                publisher_user_id = #{publisherUserId},
                publisher_org_id = #{publisherOrgId},
                owner_dept_id = #{ownerDeptId},
                requester_user_id = #{requesterUserId},
                requester_org_id = #{requesterOrgId},
                wallet_user_id = #{walletUserId},
                wallet_name = #{walletName},
                wallet_address = #{walletAddress},
                wallet_did = #{walletDid},
                source_reward_id = #{sourceRewardId},
                source_reward_amount = #{sourceRewardAmount},
                settlement_ratio_bps = #{settlementRatioBps},
                settlement_amount = #{settlementAmount},
                status = #{status},
                tx_hash = #{txHash},
                update_time = #{updateTime}
            WHERE id = #{id}
            """)
    int updateById(WalletSettlementRecord record);

    @Select("""
            SELECT id,
                   settlement_id AS settlementId,
                   transfer_id AS transferId,
                   contract_id AS contractId,
                   asset_id AS assetId,
                   connector_id AS connectorId,
                   connector_name AS connectorName,
                   provider_node_did AS providerNodeDid,
                   publisher_user_id AS publisherUserId,
                   publisher_org_id AS publisherOrgId,
                   owner_dept_id AS ownerDeptId,
                   requester_user_id AS requesterUserId,
                   requester_org_id AS requesterOrgId,
                   wallet_user_id AS walletUserId,
                   wallet_name AS walletName,
                   wallet_address AS walletAddress,
                   wallet_did AS walletDid,
                   source_reward_id AS sourceRewardId,
                   source_reward_amount AS sourceRewardAmount,
                   settlement_ratio_bps AS settlementRatioBps,
                   settlement_amount AS settlementAmount,
                   status,
                   tx_hash AS txHash,
                   create_time AS createTime,
                   update_time AS updateTime
            FROM wallet_settlement_ledger
            WHERE settlement_id = #{settlementId}
            LIMIT 1
            """)
    WalletSettlementRecord findBySettlementId(@Param("settlementId") String settlementId);

    @Select("""
            <script>
            SELECT COUNT(1)
            FROM wallet_settlement_ledger
            <where>
                <if test="walletUserId != null and walletUserId != ''">
                    wallet_user_id = #{walletUserId}
                </if>
                <if test="connectorId != null and connectorId != ''">
                    <if test="walletUserId != null and walletUserId != ''">AND</if>
                    connector_id = #{connectorId}
                </if>
                <if test="connectorDid != null and connectorDid != ''">
                    <if test="(walletUserId != null and walletUserId != '') or (connectorId != null and connectorId != '')">AND</if>
                    provider_node_did = #{connectorDid}
                </if>
            </where>
            </script>
            """)
    int countRecent(@Param("walletUserId") String walletUserId,
            @Param("connectorId") String connectorId,
            @Param("connectorDid") String connectorDid);

    @Select("""
            <script>
            SELECT id,
                   settlement_id AS settlementId,
                   transfer_id AS transferId,
                   contract_id AS contractId,
                   asset_id AS assetId,
                   connector_id AS connectorId,
                   connector_name AS connectorName,
                   provider_node_did AS providerNodeDid,
                   publisher_user_id AS publisherUserId,
                   publisher_org_id AS publisherOrgId,
                   owner_dept_id AS ownerDeptId,
                   requester_user_id AS requesterUserId,
                   requester_org_id AS requesterOrgId,
                   wallet_user_id AS walletUserId,
                   wallet_name AS walletName,
                   wallet_address AS walletAddress,
                   wallet_did AS walletDid,
                   source_reward_id AS sourceRewardId,
                   source_reward_amount AS sourceRewardAmount,
                   settlement_ratio_bps AS settlementRatioBps,
                   settlement_amount AS settlementAmount,
                   status,
                   tx_hash AS txHash,
                   create_time AS createTime,
                   update_time AS updateTime
            FROM wallet_settlement_ledger
            <where>
                <if test="walletUserId != null and walletUserId != ''">
                    wallet_user_id = #{walletUserId}
                </if>
                <if test="connectorId != null and connectorId != ''">
                    <if test="walletUserId != null and walletUserId != ''">AND</if>
                    connector_id = #{connectorId}
                </if>
                <if test="connectorDid != null and connectorDid != ''">
                    <if test="(walletUserId != null and walletUserId != '') or (connectorId != null and connectorId != '')">AND</if>
                    provider_node_did = #{connectorDid}
                </if>
            </where>
            ORDER BY update_time DESC, id DESC
            LIMIT #{limit} OFFSET #{offset}
            </script>
            """)
    List<WalletSettlementRecord> findRecent(@Param("walletUserId") String walletUserId,
            @Param("connectorId") String connectorId, @Param("connectorDid") String connectorDid,
            @Param("offset") int offset,
            @Param("limit") int limit);
}
