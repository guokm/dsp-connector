package org.tds.identityservice.persistence;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.tds.identityservice.domain.StsAccessGrantRecord;

import java.util.List;

@Mapper
public interface StsAccessGrantMapper {
    @Insert("""
            INSERT INTO sts_access_grant (
                grant_id, credential_id, identity_id, participant_id, subject_did, issuer_did,
                partner_org_id, subject_org_id, requester_user_id, requester_org_id,
                audience, scope, token_type, token_hash, token_fingerprint,
                business_ref_type, business_ref_id, metadata_json, status,
                issued_at, expires_at, revoked_at, revocation_reason, create_time, update_time
            ) VALUES (
                #{grantId}, #{credentialId}, #{identityId}, #{participantId}, #{subjectDid}, #{issuerDid},
                #{partnerOrgId}, #{subjectOrgId}, #{requesterUserId}, #{requesterOrgId},
                #{audience}, #{scope}, #{tokenType}, #{tokenHash}, #{tokenFingerprint},
                #{businessRefType}, #{businessRefId}, #{metadataJson}, #{status},
                #{issuedAt}, #{expiresAt}, #{revokedAt}, #{revocationReason}, #{createTime}, #{updateTime}
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(StsAccessGrantRecord record);

    @Update("""
            UPDATE sts_access_grant
            SET status = #{status},
                revoked_at = #{revokedAt},
                revocation_reason = #{revocationReason},
                update_time = #{updateTime}
            WHERE grant_id = #{grantId}
            """)
    int updateStatusByGrantId(@Param("grantId") String grantId,
            @Param("status") String status,
            @Param("revokedAt") String revokedAt,
            @Param("revocationReason") String revocationReason,
            @Param("updateTime") String updateTime);

    @Select("""
            SELECT id,
                   grant_id AS grantId,
                   credential_id AS credentialId,
                   identity_id AS identityId,
                   participant_id AS participantId,
                   subject_did AS subjectDid,
                   issuer_did AS issuerDid,
                   partner_org_id AS partnerOrgId,
                   subject_org_id AS subjectOrgId,
                   requester_user_id AS requesterUserId,
                   requester_org_id AS requesterOrgId,
                   audience,
                   scope,
                   token_type AS tokenType,
                   token_hash AS tokenHash,
                   token_fingerprint AS tokenFingerprint,
                   business_ref_type AS businessRefType,
                   business_ref_id AS businessRefId,
                   metadata_json AS metadataJson,
                   status,
                   issued_at AS issuedAt,
                   expires_at AS expiresAt,
                   revoked_at AS revokedAt,
                   revocation_reason AS revocationReason,
                   create_time AS createTime,
                   update_time AS updateTime
            FROM sts_access_grant
            WHERE grant_id = #{grantId}
            LIMIT 1
            """)
    StsAccessGrantRecord findByGrantId(@Param("grantId") String grantId);

    @Select("""
            SELECT id,
                   grant_id AS grantId,
                   credential_id AS credentialId,
                   identity_id AS identityId,
                   participant_id AS participantId,
                   subject_did AS subjectDid,
                   issuer_did AS issuerDid,
                   partner_org_id AS partnerOrgId,
                   subject_org_id AS subjectOrgId,
                   requester_user_id AS requesterUserId,
                   requester_org_id AS requesterOrgId,
                   audience,
                   scope,
                   token_type AS tokenType,
                   token_hash AS tokenHash,
                   token_fingerprint AS tokenFingerprint,
                   business_ref_type AS businessRefType,
                   business_ref_id AS businessRefId,
                   metadata_json AS metadataJson,
                   status,
                   issued_at AS issuedAt,
                   expires_at AS expiresAt,
                   revoked_at AS revokedAt,
                   revocation_reason AS revocationReason,
                   create_time AS createTime,
                   update_time AS updateTime
            FROM sts_access_grant
            WHERE token_hash = #{tokenHash}
            LIMIT 1
            """)
    StsAccessGrantRecord findByTokenHash(@Param("tokenHash") String tokenHash);

    @Select("""
            <script>
            SELECT COUNT(1)
            FROM sts_access_grant
            <where>
                <if test="partnerOrgId != null and partnerOrgId != ''">
                    partner_org_id = #{partnerOrgId}
                </if>
                <if test="credentialId != null and credentialId != ''">
                    AND credential_id = #{credentialId}
                </if>
                <if test="subjectDid != null and subjectDid != ''">
                    AND subject_did = #{subjectDid}
                </if>
                <if test="status != null and status != ''">
                    AND status = #{status}
                </if>
                <if test="businessRefId != null and businessRefId != ''">
                    AND business_ref_id = #{businessRefId}
                </if>
            </where>
            </script>
            """)
    int countRecent(@Param("partnerOrgId") String partnerOrgId,
            @Param("credentialId") String credentialId,
            @Param("subjectDid") String subjectDid,
            @Param("status") String status,
            @Param("businessRefId") String businessRefId);

    @Select("""
            <script>
            SELECT id,
                   grant_id AS grantId,
                   credential_id AS credentialId,
                   identity_id AS identityId,
                   participant_id AS participantId,
                   subject_did AS subjectDid,
                   issuer_did AS issuerDid,
                   partner_org_id AS partnerOrgId,
                   subject_org_id AS subjectOrgId,
                   requester_user_id AS requesterUserId,
                   requester_org_id AS requesterOrgId,
                   audience,
                   scope,
                   token_type AS tokenType,
                   token_hash AS tokenHash,
                   token_fingerprint AS tokenFingerprint,
                   business_ref_type AS businessRefType,
                   business_ref_id AS businessRefId,
                   metadata_json AS metadataJson,
                   status,
                   issued_at AS issuedAt,
                   expires_at AS expiresAt,
                   revoked_at AS revokedAt,
                   revocation_reason AS revocationReason,
                   create_time AS createTime,
                   update_time AS updateTime
            FROM sts_access_grant
            <where>
                <if test="partnerOrgId != null and partnerOrgId != ''">
                    partner_org_id = #{partnerOrgId}
                </if>
                <if test="credentialId != null and credentialId != ''">
                    AND credential_id = #{credentialId}
                </if>
                <if test="subjectDid != null and subjectDid != ''">
                    AND subject_did = #{subjectDid}
                </if>
                <if test="status != null and status != ''">
                    AND status = #{status}
                </if>
                <if test="businessRefId != null and businessRefId != ''">
                    AND business_ref_id = #{businessRefId}
                </if>
            </where>
            ORDER BY issued_at DESC, id DESC
            LIMIT #{limit} OFFSET #{offset}
            </script>
            """)
    List<StsAccessGrantRecord> findRecent(@Param("partnerOrgId") String partnerOrgId,
            @Param("credentialId") String credentialId,
            @Param("subjectDid") String subjectDid,
            @Param("status") String status,
            @Param("businessRefId") String businessRefId,
            @Param("offset") int offset,
            @Param("limit") int limit);
}
