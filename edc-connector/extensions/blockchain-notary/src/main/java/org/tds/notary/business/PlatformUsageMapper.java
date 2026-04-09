package org.tds.notary.business;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface PlatformUsageMapper {

    @Insert("""
            INSERT INTO platform_usage_ledger (
                transfer_id, contract_id, asset_id, publisher_user_id, publisher_org_id, owner_dept_id,
                requester_user_id, requester_org_id, approval_ticket, usage_purpose, provider_node_did,
                reward_node_address, reward_node_did, data_hash, data_size_bytes, transfer_status,
                reward_status, reward_amount, reward_tx_hash, create_time, update_time
            ) VALUES (
                #{transferId}, #{contractId}, #{assetId}, #{publisherUserId}, #{publisherOrgId}, #{ownerDeptId},
                #{requesterUserId}, #{requesterOrgId}, #{approvalTicket}, #{usagePurpose}, #{providerNodeDid},
                #{rewardNodeAddress}, #{rewardNodeDid}, #{dataHash}, #{dataSizeBytes}, #{transferStatus},
                #{rewardStatus}, #{rewardAmount}, #{rewardTxHash}, #{createTime}, #{updateTime}
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(PlatformUsageRecord record);

    @Update("""
            UPDATE platform_usage_ledger
            SET transfer_id = #{transferId},
                contract_id = #{contractId},
                asset_id = #{assetId},
                publisher_user_id = #{publisherUserId},
                publisher_org_id = #{publisherOrgId},
                owner_dept_id = #{ownerDeptId},
                requester_user_id = #{requesterUserId},
                requester_org_id = #{requesterOrgId},
                approval_ticket = #{approvalTicket},
                usage_purpose = #{usagePurpose},
                provider_node_did = #{providerNodeDid},
                reward_node_address = #{rewardNodeAddress},
                reward_node_did = #{rewardNodeDid},
                data_hash = #{dataHash},
                data_size_bytes = #{dataSizeBytes},
                transfer_status = #{transferStatus},
                reward_status = #{rewardStatus},
                reward_amount = #{rewardAmount},
                reward_tx_hash = #{rewardTxHash},
                update_time = #{updateTime}
            WHERE id = #{id}
            """)
    int updateById(PlatformUsageRecord record);

    @Select("""
            SELECT id,
                   transfer_id AS transferId,
                   contract_id AS contractId,
                   asset_id AS assetId,
                   publisher_user_id AS publisherUserId,
                   publisher_org_id AS publisherOrgId,
                   owner_dept_id AS ownerDeptId,
                   requester_user_id AS requesterUserId,
                   requester_org_id AS requesterOrgId,
                   approval_ticket AS approvalTicket,
                   usage_purpose AS usagePurpose,
                   provider_node_did AS providerNodeDid,
                   reward_node_address AS rewardNodeAddress,
                   reward_node_did AS rewardNodeDid,
                   data_hash AS dataHash,
                   data_size_bytes AS dataSizeBytes,
                   transfer_status AS transferStatus,
                   reward_status AS rewardStatus,
                   reward_amount AS rewardAmount,
                   reward_tx_hash AS rewardTxHash,
                   create_time AS createTime,
                   update_time AS updateTime
            FROM platform_usage_ledger
            WHERE transfer_id = #{transferId}
            LIMIT 1
            """)
    PlatformUsageRecord findByTransferId(@Param("transferId") String transferId);

    @Select("""
            SELECT id,
                   transfer_id AS transferId,
                   contract_id AS contractId,
                   asset_id AS assetId,
                   publisher_user_id AS publisherUserId,
                   publisher_org_id AS publisherOrgId,
                   owner_dept_id AS ownerDeptId,
                   requester_user_id AS requesterUserId,
                   requester_org_id AS requesterOrgId,
                   approval_ticket AS approvalTicket,
                   usage_purpose AS usagePurpose,
                   provider_node_did AS providerNodeDid,
                   reward_node_address AS rewardNodeAddress,
                   reward_node_did AS rewardNodeDid,
                   data_hash AS dataHash,
                   data_size_bytes AS dataSizeBytes,
                   transfer_status AS transferStatus,
                   reward_status AS rewardStatus,
                   reward_amount AS rewardAmount,
                   reward_tx_hash AS rewardTxHash,
                   create_time AS createTime,
                   update_time AS updateTime
            FROM platform_usage_ledger
            WHERE contract_id = #{contractId}
            ORDER BY id DESC
            LIMIT 1
            """)
    PlatformUsageRecord findLatestByContractId(@Param("contractId") String contractId);

    @Select("""
            <script>
            SELECT id,
                   transfer_id AS transferId,
                   contract_id AS contractId,
                   asset_id AS assetId,
                   publisher_user_id AS publisherUserId,
                   publisher_org_id AS publisherOrgId,
                   owner_dept_id AS ownerDeptId,
                   requester_user_id AS requesterUserId,
                   requester_org_id AS requesterOrgId,
                   approval_ticket AS approvalTicket,
                   usage_purpose AS usagePurpose,
                   provider_node_did AS providerNodeDid,
                   reward_node_address AS rewardNodeAddress,
                   reward_node_did AS rewardNodeDid,
                   data_hash AS dataHash,
                   data_size_bytes AS dataSizeBytes,
                   transfer_status AS transferStatus,
                   reward_status AS rewardStatus,
                   reward_amount AS rewardAmount,
                   reward_tx_hash AS rewardTxHash,
                   create_time AS createTime,
                   update_time AS updateTime
            FROM platform_usage_ledger
            <where>
                <if test="publisherUserId != null and publisherUserId != ''">
                    publisher_user_id = #{publisherUserId}
                </if>
                <if test="requesterUserId != null and requesterUserId != ''">
                    <if test="publisherUserId != null and publisherUserId != ''">AND</if>
                    requester_user_id = #{requesterUserId}
                </if>
            </where>
            ORDER BY update_time DESC, id DESC
            LIMIT ${limit}
            </script>
            """)
    List<PlatformUsageRecord> findRecent(
            @Param("publisherUserId") String publisherUserId,
            @Param("requesterUserId") String requesterUserId,
            @Param("limit") int limit);
}
