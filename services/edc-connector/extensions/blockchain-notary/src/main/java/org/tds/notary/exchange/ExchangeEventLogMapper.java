package org.tds.notary.exchange;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.tds.exchange.ExchangeEventRecord;

import java.util.List;

@Mapper
public interface ExchangeEventLogMapper {

    @Insert("""
            INSERT INTO exchange_event_log (
                event_id, phase, event_type, state, message, error_detail, protocol,
                negotiation_id, transfer_id, contract_id, asset_id,
                local_participant_id, local_node_did, local_connector_role,
                counter_party_id, counter_party_address, callback_address,
                connector_id, connector_name,
                publisher_user_id, publisher_org_id, owner_dept_id,
                requester_user_id, requester_org_id, approval_ticket, usage_purpose,
                create_time, detail_json
            ) VALUES (
                #{eventId}, #{phase}, #{eventType}, #{state}, #{message}, #{errorDetail}, #{protocol},
                #{negotiationId}, #{transferId}, #{contractId}, #{assetId},
                #{localParticipantId}, #{localNodeDid}, #{localConnectorRole},
                #{counterPartyId}, #{counterPartyAddress}, #{callbackAddress},
                #{connectorId}, #{connectorName},
                #{publisherUserId}, #{publisherOrgId}, #{ownerDeptId},
                #{requesterUserId}, #{requesterOrgId}, #{approvalTicket}, #{usagePurpose},
                #{createTime}, #{detailJson}
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(ExchangeEventRecord record);

    @Select("""
            SELECT id,
                   event_id AS eventId,
                   phase,
                   event_type AS eventType,
                   state,
                   message,
                   error_detail AS errorDetail,
                   protocol,
                   negotiation_id AS negotiationId,
                   transfer_id AS transferId,
                   contract_id AS contractId,
                   asset_id AS assetId,
                   local_participant_id AS localParticipantId,
                   local_node_did AS localNodeDid,
                   local_connector_role AS localConnectorRole,
                   counter_party_id AS counterPartyId,
                   counter_party_address AS counterPartyAddress,
                   callback_address AS callbackAddress,
                   connector_id AS connectorId,
                   connector_name AS connectorName,
                   publisher_user_id AS publisherUserId,
                   publisher_org_id AS publisherOrgId,
                   owner_dept_id AS ownerDeptId,
                   requester_user_id AS requesterUserId,
                   requester_org_id AS requesterOrgId,
                   approval_ticket AS approvalTicket,
                   usage_purpose AS usagePurpose,
                   create_time AS createTime,
                   detail_json AS detailJson
            FROM exchange_event_log
            WHERE event_id = #{eventId}
            LIMIT 1
            """)
    ExchangeEventRecord findByEventId(@Param("eventId") String eventId);

    @Select("""
            <script>
            SELECT COUNT(1)
            FROM exchange_event_log
            <where>
                <if test="localParticipantId != null and localParticipantId != ''">
                    AND local_participant_id = #{localParticipantId}
                </if>
                <if test="negotiationId != null and negotiationId != ''">
                    AND negotiation_id = #{negotiationId}
                </if>
                <if test="transferId != null and transferId != ''">
                    AND transfer_id = #{transferId}
                </if>
                <if test="contractId != null and contractId != ''">
                    AND contract_id = #{contractId}
                </if>
                <if test="assetId != null and assetId != ''">
                    AND asset_id = #{assetId}
                </if>
            </where>
            </script>
            """)
    int countEvents(@Param("localParticipantId") String localParticipantId,
            @Param("negotiationId") String negotiationId,
            @Param("transferId") String transferId,
            @Param("contractId") String contractId,
            @Param("assetId") String assetId);

    @Select("""
            <script>
            SELECT id,
                   event_id AS eventId,
                   phase,
                   event_type AS eventType,
                   state,
                   message,
                   error_detail AS errorDetail,
                   protocol,
                   negotiation_id AS negotiationId,
                   transfer_id AS transferId,
                   contract_id AS contractId,
                   asset_id AS assetId,
                   local_participant_id AS localParticipantId,
                   local_node_did AS localNodeDid,
                   local_connector_role AS localConnectorRole,
                   counter_party_id AS counterPartyId,
                   counter_party_address AS counterPartyAddress,
                   callback_address AS callbackAddress,
                   connector_id AS connectorId,
                   connector_name AS connectorName,
                   publisher_user_id AS publisherUserId,
                   publisher_org_id AS publisherOrgId,
                   owner_dept_id AS ownerDeptId,
                   requester_user_id AS requesterUserId,
                   requester_org_id AS requesterOrgId,
                   approval_ticket AS approvalTicket,
                   usage_purpose AS usagePurpose,
                   create_time AS createTime,
                   detail_json AS detailJson
            FROM exchange_event_log
            <where>
                <if test="localParticipantId != null and localParticipantId != ''">
                    AND local_participant_id = #{localParticipantId}
                </if>
                <if test="negotiationId != null and negotiationId != ''">
                    AND negotiation_id = #{negotiationId}
                </if>
                <if test="transferId != null and transferId != ''">
                    AND transfer_id = #{transferId}
                </if>
                <if test="contractId != null and contractId != ''">
                    AND contract_id = #{contractId}
                </if>
                <if test="assetId != null and assetId != ''">
                    AND asset_id = #{assetId}
                </if>
            </where>
            ORDER BY create_time ASC, id ASC
            LIMIT #{limit} OFFSET #{offset}
            </script>
            """)
    List<ExchangeEventRecord> findEvents(@Param("localParticipantId") String localParticipantId,
            @Param("negotiationId") String negotiationId,
            @Param("transferId") String transferId,
            @Param("contractId") String contractId,
            @Param("assetId") String assetId,
            @Param("offset") int offset,
            @Param("limit") int limit);
}
