package org.tds.identityservice.persistence;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.tds.identityservice.domain.IdentityProfile;

import java.util.List;

@Mapper
public interface IdentityProfileMapper {
    @Insert("""
            INSERT INTO identity_profile (
                identity_id, participant_id, did, display_name, organization_id, organization_name,
                identity_type, service_endpoint, issuer_did, identity_fields_json, credential_subject_json,
                status, create_time, update_time
            ) VALUES (
                #{identityId}, #{participantId}, #{did}, #{displayName}, #{organizationId}, #{organizationName},
                #{identityType}, #{serviceEndpoint}, #{issuerDid}, #{identityFieldsJson}, #{credentialSubjectJson},
                #{status}, #{createTime}, #{updateTime}
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(IdentityProfile record);

    @Update("""
            UPDATE identity_profile
            SET participant_id = #{participantId},
                did = #{did},
                display_name = #{displayName},
                organization_id = #{organizationId},
                organization_name = #{organizationName},
                identity_type = #{identityType},
                service_endpoint = #{serviceEndpoint},
                issuer_did = #{issuerDid},
                identity_fields_json = #{identityFieldsJson},
                credential_subject_json = #{credentialSubjectJson},
                status = #{status},
                update_time = #{updateTime}
            WHERE id = #{id}
            """)
    int updateById(IdentityProfile record);

    @Select("""
            SELECT id,
                   identity_id AS identityId,
                   participant_id AS participantId,
                   did,
                   display_name AS displayName,
                   organization_id AS organizationId,
                   organization_name AS organizationName,
                   identity_type AS identityType,
                   service_endpoint AS serviceEndpoint,
                   issuer_did AS issuerDid,
                   identity_fields_json AS identityFieldsJson,
                   credential_subject_json AS credentialSubjectJson,
                   status,
                   create_time AS createTime,
                   update_time AS updateTime
            FROM identity_profile
            WHERE identity_id = #{identityId}
            LIMIT 1
            """)
    IdentityProfile findByIdentityId(@Param("identityId") String identityId);

    @Select("""
            SELECT id,
                   identity_id AS identityId,
                   participant_id AS participantId,
                   did,
                   display_name AS displayName,
                   organization_id AS organizationId,
                   organization_name AS organizationName,
                   identity_type AS identityType,
                   service_endpoint AS serviceEndpoint,
                   issuer_did AS issuerDid,
                   identity_fields_json AS identityFieldsJson,
                   credential_subject_json AS credentialSubjectJson,
                   status,
                   create_time AS createTime,
                   update_time AS updateTime
            FROM identity_profile
            WHERE did = #{did}
            LIMIT 1
            """)
    IdentityProfile findByDid(@Param("did") String did);

    @Select("""
            SELECT id,
                   identity_id AS identityId,
                   participant_id AS participantId,
                   did,
                   display_name AS displayName,
                   organization_id AS organizationId,
                   organization_name AS organizationName,
                   identity_type AS identityType,
                   service_endpoint AS serviceEndpoint,
                   issuer_did AS issuerDid,
                   identity_fields_json AS identityFieldsJson,
                   credential_subject_json AS credentialSubjectJson,
                   status,
                   create_time AS createTime,
                   update_time AS updateTime
            FROM identity_profile
            WHERE participant_id = #{participantId}
            LIMIT 1
            """)
    IdentityProfile findByParticipantId(@Param("participantId") String participantId);

    @Select("""
            <script>
            SELECT COUNT(1)
            FROM identity_profile
            <where>
                <if test="participantId != null and participantId != ''">
                    participant_id = #{participantId}
                </if>
                <if test="did != null and did != ''">
                    AND did = #{did}
                </if>
                <if test="identityType != null and identityType != ''">
                    AND identity_type = #{identityType}
                </if>
                <if test="status != null and status != ''">
                    AND status = #{status}
                </if>
            </where>
            </script>
            """)
    int countRecent(@Param("participantId") String participantId,
            @Param("did") String did,
            @Param("identityType") String identityType,
            @Param("status") String status);

    @Select("""
            <script>
            SELECT id,
                   identity_id AS identityId,
                   participant_id AS participantId,
                   did,
                   display_name AS displayName,
                   organization_id AS organizationId,
                   organization_name AS organizationName,
                   identity_type AS identityType,
                   service_endpoint AS serviceEndpoint,
                   issuer_did AS issuerDid,
                   identity_fields_json AS identityFieldsJson,
                   credential_subject_json AS credentialSubjectJson,
                   status,
                   create_time AS createTime,
                   update_time AS updateTime
            FROM identity_profile
            <where>
                <if test="participantId != null and participantId != ''">
                    participant_id = #{participantId}
                </if>
                <if test="did != null and did != ''">
                    AND did = #{did}
                </if>
                <if test="identityType != null and identityType != ''">
                    AND identity_type = #{identityType}
                </if>
                <if test="status != null and status != ''">
                    AND status = #{status}
                </if>
            </where>
            ORDER BY update_time DESC, id DESC
            LIMIT #{limit} OFFSET #{offset}
            </script>
            """)
    List<IdentityProfile> findRecent(@Param("participantId") String participantId,
            @Param("did") String did,
            @Param("identityType") String identityType,
            @Param("status") String status,
            @Param("offset") int offset,
            @Param("limit") int limit);
}
