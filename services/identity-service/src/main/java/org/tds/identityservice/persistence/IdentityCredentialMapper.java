package org.tds.identityservice.persistence;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.tds.identityservice.domain.IdentityCredentialRecord;

import java.util.List;

@Mapper
public interface IdentityCredentialMapper {
    @Insert("""
            INSERT INTO identity_credential_record (
                credential_id, identity_id, participant_id, did, issuer_did, issuer_name,
                credential_type, vc_format, credential_status, identity_fields_json,
                subject_json, credential_json, credential_hash, issued_at, expiration_date,
                revoked_at, revocation_reason, create_time, update_time
            ) VALUES (
                #{credentialId}, #{identityId}, #{participantId}, #{did}, #{issuerDid}, #{issuerName},
                #{credentialType}, #{vcFormat}, #{credentialStatus}, #{identityFieldsJson},
                #{subjectJson}, #{credentialJson}, #{credentialHash}, #{issuedAt}, #{expirationDate},
                #{revokedAt}, #{revocationReason}, #{createTime}, #{updateTime}
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(IdentityCredentialRecord record);

    @Update("""
            UPDATE identity_credential_record
            SET credential_status = #{credentialStatus},
                revoked_at = #{revokedAt},
                revocation_reason = #{revocationReason},
                update_time = #{updateTime}
            WHERE credential_id = #{credentialId}
            """)
    int updateStatus(@Param("credentialId") String credentialId,
            @Param("credentialStatus") String credentialStatus,
            @Param("revokedAt") String revokedAt,
            @Param("revocationReason") String revocationReason,
            @Param("updateTime") String updateTime);

    @Select("""
            SELECT id,
                   credential_id AS credentialId,
                   identity_id AS identityId,
                   participant_id AS participantId,
                   did,
                   issuer_did AS issuerDid,
                   issuer_name AS issuerName,
                   credential_type AS credentialType,
                   vc_format AS vcFormat,
                   credential_status AS credentialStatus,
                   identity_fields_json AS identityFieldsJson,
                   subject_json AS subjectJson,
                   credential_json AS credentialJson,
                   credential_hash AS credentialHash,
                   issued_at AS issuedAt,
                   expiration_date AS expirationDate,
                   revoked_at AS revokedAt,
                   revocation_reason AS revocationReason,
                   create_time AS createTime,
                   update_time AS updateTime
            FROM identity_credential_record
            WHERE credential_id = #{credentialId}
            LIMIT 1
            """)
    IdentityCredentialRecord findByCredentialId(@Param("credentialId") String credentialId);

    @Select("""
            SELECT id,
                   credential_id AS credentialId,
                   identity_id AS identityId,
                   participant_id AS participantId,
                   did,
                   issuer_did AS issuerDid,
                   issuer_name AS issuerName,
                   credential_type AS credentialType,
                   vc_format AS vcFormat,
                   credential_status AS credentialStatus,
                   identity_fields_json AS identityFieldsJson,
                   subject_json AS subjectJson,
                   credential_json AS credentialJson,
                   credential_hash AS credentialHash,
                   issued_at AS issuedAt,
                   expiration_date AS expirationDate,
                   revoked_at AS revokedAt,
                   revocation_reason AS revocationReason,
                   create_time AS createTime,
                   update_time AS updateTime
            FROM identity_credential_record
            WHERE credential_status = 'ISSUED'
              AND ((#{did} != '' AND did = #{did}) OR (#{participantId} != '' AND participant_id = #{participantId}))
            ORDER BY issued_at DESC, id DESC
            LIMIT 1
            """)
    IdentityCredentialRecord findLatestActive(@Param("did") String did, @Param("participantId") String participantId);

    @Select("""
            <script>
            SELECT COUNT(1)
            FROM identity_credential_record
            <where>
                <if test="identityId != null and identityId != ''">
                    identity_id = #{identityId}
                </if>
                <if test="participantId != null and participantId != ''">
                    AND participant_id = #{participantId}
                </if>
                <if test="did != null and did != ''">
                    AND did = #{did}
                </if>
                <if test="credentialStatus != null and credentialStatus != ''">
                    AND credential_status = #{credentialStatus}
                </if>
            </where>
            </script>
            """)
    int countRecent(@Param("identityId") String identityId,
            @Param("participantId") String participantId,
            @Param("did") String did,
            @Param("credentialStatus") String credentialStatus);

    @Select("""
            <script>
            SELECT id,
                   credential_id AS credentialId,
                   identity_id AS identityId,
                   participant_id AS participantId,
                   did,
                   issuer_did AS issuerDid,
                   issuer_name AS issuerName,
                   credential_type AS credentialType,
                   vc_format AS vcFormat,
                   credential_status AS credentialStatus,
                   identity_fields_json AS identityFieldsJson,
                   subject_json AS subjectJson,
                   credential_json AS credentialJson,
                   credential_hash AS credentialHash,
                   issued_at AS issuedAt,
                   expiration_date AS expirationDate,
                   revoked_at AS revokedAt,
                   revocation_reason AS revocationReason,
                   create_time AS createTime,
                   update_time AS updateTime
            FROM identity_credential_record
            <where>
                <if test="identityId != null and identityId != ''">
                    identity_id = #{identityId}
                </if>
                <if test="participantId != null and participantId != ''">
                    AND participant_id = #{participantId}
                </if>
                <if test="did != null and did != ''">
                    AND did = #{did}
                </if>
                <if test="credentialStatus != null and credentialStatus != ''">
                    AND credential_status = #{credentialStatus}
                </if>
            </where>
            ORDER BY issued_at DESC, id DESC
            LIMIT #{limit} OFFSET #{offset}
            </script>
            """)
    List<IdentityCredentialRecord> findRecent(@Param("identityId") String identityId,
            @Param("participantId") String participantId,
            @Param("did") String did,
            @Param("credentialStatus") String credentialStatus,
            @Param("offset") int offset,
            @Param("limit") int limit);
}
