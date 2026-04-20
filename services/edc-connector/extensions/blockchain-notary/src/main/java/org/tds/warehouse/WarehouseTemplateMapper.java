package org.tds.warehouse;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface WarehouseTemplateMapper {

    @Insert("""
            INSERT INTO warehouse_query_template (
                template_id, display_name, description, mode, endpoint, sql_text, table_name, http_method, body_template,
                headers_json, file_name, media_type, timeout_seconds, fetch_size, node_did, transfer_type,
                parameter_example, parameter_description, enabled, create_time, update_time
            ) VALUES (
                #{templateId}, #{name}, #{description}, #{mode}, #{endpoint}, #{sqlText}, #{tableName}, #{httpMethod}, #{bodyTemplate},
                #{headersJson}, #{fileName}, #{mediaType}, #{timeoutSeconds}, #{fetchSize}, #{nodeDid}, #{transferType},
                #{parameterExample}, #{parameterDescription}, #{enabled}, #{createTime}, #{updateTime}
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(WarehouseTemplateRecord record);

    @Update("""
            UPDATE warehouse_query_template
            SET template_id = #{templateId},
                display_name = #{name},
                description = #{description},
                mode = #{mode},
                endpoint = #{endpoint},
                sql_text = #{sqlText},
                table_name = #{tableName},
                http_method = #{httpMethod},
                body_template = #{bodyTemplate},
                headers_json = #{headersJson},
                file_name = #{fileName},
                media_type = #{mediaType},
                timeout_seconds = #{timeoutSeconds},
                fetch_size = #{fetchSize},
                node_did = #{nodeDid},
                transfer_type = #{transferType},
                parameter_example = #{parameterExample},
                parameter_description = #{parameterDescription},
                enabled = #{enabled},
                update_time = #{updateTime}
            WHERE id = #{id}
            """)
    int updateById(WarehouseTemplateRecord record);

    @Select("""
            SELECT id,
                   template_id AS templateId,
                   display_name AS name,
                   description,
                   mode,
                   endpoint,
                   sql_text AS sqlText,
                   table_name AS tableName,
                   http_method AS httpMethod,
                   body_template AS bodyTemplate,
                   headers_json AS headersJson,
                   file_name AS fileName,
                   media_type AS mediaType,
                   timeout_seconds AS timeoutSeconds,
                   fetch_size AS fetchSize,
                   node_did AS nodeDid,
                   transfer_type AS transferType,
                   parameter_example AS parameterExample,
                   parameter_description AS parameterDescription,
                   enabled,
                   create_time AS createTime,
                   update_time AS updateTime
            FROM warehouse_query_template
            WHERE template_id = #{templateId}
            LIMIT 1
            """)
    WarehouseTemplateRecord findByTemplateId(@Param("templateId") String templateId);

    @Select("""
            SELECT id,
                   template_id AS templateId,
                   display_name AS name,
                   description,
                   mode,
                   endpoint,
                   sql_text AS sqlText,
                   table_name AS tableName,
                   http_method AS httpMethod,
                   body_template AS bodyTemplate,
                   headers_json AS headersJson,
                   file_name AS fileName,
                   media_type AS mediaType,
                   timeout_seconds AS timeoutSeconds,
                   fetch_size AS fetchSize,
                   node_did AS nodeDid,
                   transfer_type AS transferType,
                   parameter_example AS parameterExample,
                   parameter_description AS parameterDescription,
                   enabled,
                   create_time AS createTime,
                   update_time AS updateTime
            FROM warehouse_query_template
            WHERE template_id = #{templateId}
              AND enabled = 1
            LIMIT 1
            """)
    WarehouseTemplateRecord findActiveByTemplateId(@Param("templateId") String templateId);

    @Select("""
            <script>
            SELECT id,
                   template_id AS templateId,
                   display_name AS name,
                   description,
                   mode,
                   endpoint,
                   sql_text AS sqlText,
                   table_name AS tableName,
                   http_method AS httpMethod,
                   body_template AS bodyTemplate,
                   headers_json AS headersJson,
                   file_name AS fileName,
                   media_type AS mediaType,
                   timeout_seconds AS timeoutSeconds,
                   fetch_size AS fetchSize,
                   node_did AS nodeDid,
                   transfer_type AS transferType,
                   parameter_example AS parameterExample,
                   parameter_description AS parameterDescription,
                   enabled,
                   create_time AS createTime,
                   update_time AS updateTime
            FROM warehouse_query_template
            <where>
                <if test="keyword != null and keyword != ''">
                    (
                        template_id LIKE CONCAT('%', #{keyword}, '%')
                        OR display_name LIKE CONCAT('%', #{keyword}, '%')
                        OR endpoint LIKE CONCAT('%', #{keyword}, '%')
                        OR description LIKE CONCAT('%', #{keyword}, '%')
                    )
                </if>
                <if test="includeDisabled == false">
                    <if test="keyword != null and keyword != ''">AND</if>
                    enabled = 1
                </if>
            </where>
            ORDER BY update_time DESC, id DESC
            LIMIT ${limit}
            </script>
            """)
    List<WarehouseTemplateRecord> findTemplates(
            @Param("keyword") String keyword,
            @Param("includeDisabled") boolean includeDisabled,
            @Param("limit") int limit);

    @Select("SELECT COUNT(1) FROM warehouse_query_template")
    int countTemplates();

    @Delete("DELETE FROM warehouse_query_template WHERE template_id = #{templateId}")
    int deleteByTemplateId(@Param("templateId") String templateId);
}
