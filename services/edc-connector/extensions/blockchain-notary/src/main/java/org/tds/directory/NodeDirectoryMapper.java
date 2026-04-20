package org.tds.directory;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface NodeDirectoryMapper {

    @Insert("""
            INSERT INTO did_cache (
                did, public_key_b64, service_endpoint, controller, industry, created, updated, active, cached_at
            ) VALUES (
                #{did}, #{publicKeyBase64}, #{serviceEndpoint}, #{controller}, #{industry}, #{created}, #{updated}, #{active}, CURRENT_TIMESTAMP
            )
            ON DUPLICATE KEY UPDATE
                public_key_b64 = VALUES(public_key_b64),
                service_endpoint = VALUES(service_endpoint),
                controller = VALUES(controller),
                industry = VALUES(industry),
                created = VALUES(created),
                updated = VALUES(updated),
                active = VALUES(active),
                cached_at = CURRENT_TIMESTAMP
            """)
    int upsert(NodeDirectoryRecord record);

    @Select("""
            SELECT did,
                   public_key_b64 AS publicKeyBase64,
                   service_endpoint AS serviceEndpoint,
                   controller,
                   industry,
                   created,
                   updated,
                   active,
                   cached_at AS cachedAt
            FROM did_cache
            WHERE did = #{did}
            LIMIT 1
            """)
    NodeDirectoryRecord findByDid(@Param("did") String did);

    @Select("""
            <script>
            SELECT COUNT(1)
            FROM did_cache
            <where>
                <if test="keyword != null and keyword != ''">
                    (
                        did LIKE CONCAT('%', #{keyword}, '%')
                        OR controller LIKE CONCAT('%', #{keyword}, '%')
                        OR service_endpoint LIKE CONCAT('%', #{keyword}, '%')
                    )
                </if>
                <if test="includeInactive == false">
                    <if test="keyword != null and keyword != ''">AND</if>
                    active = 1
                </if>
            </where>
            </script>
            """)
    int countNodes(
            @Param("keyword") String keyword,
            @Param("includeInactive") boolean includeInactive);

    @Select("""
            <script>
            SELECT did,
                   public_key_b64 AS publicKeyBase64,
                   service_endpoint AS serviceEndpoint,
                   controller,
                   industry,
                   created,
                   updated,
                   active,
                   cached_at AS cachedAt
            FROM did_cache
            <where>
                <if test="keyword != null and keyword != ''">
                    (
                        did LIKE CONCAT('%', #{keyword}, '%')
                        OR controller LIKE CONCAT('%', #{keyword}, '%')
                        OR service_endpoint LIKE CONCAT('%', #{keyword}, '%')
                    )
                </if>
                <if test="includeInactive == false">
                    <if test="keyword != null and keyword != ''">AND</if>
                    active = 1
                </if>
            </where>
            ORDER BY cached_at DESC, did ASC
            LIMIT #{limit} OFFSET #{offset}
            </script>
            """)
    List<NodeDirectoryRecord> findNodes(
            @Param("keyword") String keyword,
            @Param("includeInactive") boolean includeInactive,
            @Param("offset") int offset,
            @Param("limit") int limit);
}
