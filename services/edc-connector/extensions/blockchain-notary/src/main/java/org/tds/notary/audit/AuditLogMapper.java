package org.tds.notary.audit;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * Runtime-safe mapper for audit_log.
 * Uses explicit SQL so the connector does not depend on MyBatis-Plus SQL injector wiring.
 */
@Mapper
public interface AuditLogMapper {

    @Insert("""
            INSERT INTO audit_log (
                transfer_id, contract_id, asset_id, transfer_type, node_did,
                connector_id, connector_name,
                publisher_user_id, publisher_org_id, owner_dept_id, requester_user_id, requester_org_id,
                approval_ticket, usage_purpose, block_hash, create_time,
                data_hash, data_size_bytes, status, error_detail, reward_node_address, reward_node_did, raw_query
            ) VALUES (
                #{transferId}, #{contractId}, #{assetId}, #{transferType}, #{nodeDid},
                #{connectorId}, #{connectorName},
                #{publisherUserId}, #{publisherOrgId}, #{ownerDeptId}, #{requesterUserId}, #{requesterOrgId},
                #{approvalTicket}, #{usagePurpose}, #{blockHash}, #{createTime},
                #{dataHash}, #{dataSizeBytes}, #{status}, #{errorDetail}, #{rewardNodeAddress}, #{rewardNodeDid}, #{rawQuery}
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(AuditLog log);

    @Update("""
            UPDATE audit_log
            SET transfer_id = #{transferId},
                contract_id = #{contractId},
                asset_id = #{assetId},
                transfer_type = #{transferType},
                node_did = #{nodeDid},
                connector_id = #{connectorId},
                connector_name = #{connectorName},
                publisher_user_id = #{publisherUserId},
                publisher_org_id = #{publisherOrgId},
                owner_dept_id = #{ownerDeptId},
                requester_user_id = #{requesterUserId},
                requester_org_id = #{requesterOrgId},
                approval_ticket = #{approvalTicket},
                usage_purpose = #{usagePurpose},
                block_hash = #{blockHash},
                create_time = #{createTime},
                data_hash = #{dataHash},
                data_size_bytes = #{dataSizeBytes},
                status = #{status},
                error_detail = #{errorDetail},
                reward_node_address = #{rewardNodeAddress},
                reward_node_did = #{rewardNodeDid},
                raw_query = #{rawQuery}
            WHERE id = #{id}
            """)
    int updateById(AuditLog log);

    @Select("""
            SELECT id,
                   transfer_id AS transferId,
                   contract_id AS contractId,
                   asset_id AS assetId,
                   transfer_type AS transferType,
                   node_did AS nodeDid,
                   connector_id AS connectorId,
                   connector_name AS connectorName,
                   publisher_user_id AS publisherUserId,
                   publisher_org_id AS publisherOrgId,
                   owner_dept_id AS ownerDeptId,
                   requester_user_id AS requesterUserId,
                   requester_org_id AS requesterOrgId,
                   approval_ticket AS approvalTicket,
                   usage_purpose AS usagePurpose,
                   block_hash AS blockHash,
                   create_time AS createTime,
                   data_hash AS dataHash,
                   data_size_bytes AS dataSizeBytes,
                   status,
                   error_detail AS errorDetail,
                   reward_node_address AS rewardNodeAddress,
                   reward_node_did AS rewardNodeDid,
                   raw_query AS rawQuery
            FROM audit_log
            WHERE transfer_id = #{transferId}
            ORDER BY id DESC
            LIMIT 1
            """)
    AuditLog findLatestByTransferId(@Param("transferId") String transferId);

    @Select("""
            SELECT id,
                   transfer_id AS transferId,
                   contract_id AS contractId,
                   asset_id AS assetId,
                   transfer_type AS transferType,
                   node_did AS nodeDid,
                   connector_id AS connectorId,
                   connector_name AS connectorName,
                   publisher_user_id AS publisherUserId,
                   publisher_org_id AS publisherOrgId,
                   owner_dept_id AS ownerDeptId,
                   requester_user_id AS requesterUserId,
                   requester_org_id AS requesterOrgId,
                   approval_ticket AS approvalTicket,
                   usage_purpose AS usagePurpose,
                   block_hash AS blockHash,
                   create_time AS createTime,
                   data_hash AS dataHash,
                   data_size_bytes AS dataSizeBytes,
                   status,
                   error_detail AS errorDetail,
                   reward_node_address AS rewardNodeAddress,
                   reward_node_did AS rewardNodeDid,
                   raw_query AS rawQuery
            FROM audit_log
            WHERE contract_id = #{contractId}
            ORDER BY id DESC
            LIMIT 1
            """)
    AuditLog findLatestByContractId(@Param("contractId") String contractId);

    @Select("""
            SELECT id,
                   transfer_id AS transferId,
                   contract_id AS contractId,
                   asset_id AS assetId,
                   transfer_type AS transferType,
                   node_did AS nodeDid,
                   connector_id AS connectorId,
                   connector_name AS connectorName,
                   publisher_user_id AS publisherUserId,
                   publisher_org_id AS publisherOrgId,
                   owner_dept_id AS ownerDeptId,
                   requester_user_id AS requesterUserId,
                   requester_org_id AS requesterOrgId,
                   approval_ticket AS approvalTicket,
                   usage_purpose AS usagePurpose,
                   block_hash AS blockHash,
                   create_time AS createTime,
                   data_hash AS dataHash,
                   data_size_bytes AS dataSizeBytes,
                   status,
                   error_detail AS errorDetail,
                   reward_node_address AS rewardNodeAddress,
                   reward_node_did AS rewardNodeDid,
                   raw_query AS rawQuery
            FROM audit_log
            WHERE asset_id = #{assetId}
            ORDER BY id DESC
            LIMIT 1
            """)
    AuditLog findLatestByAssetId(@Param("assetId") String assetId);
}
