package org.tds.identity;

import org.eclipse.edc.spi.monitor.Monitor;
import org.eclipse.edc.spi.result.ServiceResult;
import org.tds.identity.model.DidDocument;
import org.tds.identity.model.DidDocumentCodec;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * DID 服务的本地数据库实现。
 * <p>
 * 当区块链总开关关闭时，使用 MySQL `did_cache` 表替代链上 DIDRegistry，
 * 让 DID 注册、解析、列表查询和停用仍然可以继续工作。
 */
public class LocalDidService implements DidService {
    private final Monitor monitor;
    private final String jdbcUrl;
    private final String user;
    private final String pass;
    private final boolean initialized;

    public LocalDidService(Monitor monitor, String jdbcUrl, String user, String pass) {
        this.monitor = monitor;
        this.jdbcUrl = jdbcUrl;
        this.user = user;
        this.pass = pass;
        this.initialized = ensureSchema();
    }

    @Override
    public ServiceResult<DidDocument> register(DidDocument doc) {
        if (doc == null) {
            return ServiceResult.badRequest("DID document is required");
        }
        if (!isReady()) {
            return ServiceResult.unexpected("Local DID database is not ready");
        }

        var now = Instant.now().toString();
        var existing = findDocument(doc.getDid(), true);
        var persisted = new DidDocument(
                doc.getDid(),
                defaultBlank(doc.getPublicKeyBase64()),
                defaultBlank(doc.getServiceEndpoint()),
                firstNonBlank(doc.getController(), doc.getDid()),
                defaultBlank(doc.getIndustry()),
                firstNonBlank(doc.getParticipantId(), existing == null ? null : existing.getParticipantId()),
                firstNonBlank(doc.getDisplayName(), existing == null ? null : existing.getDisplayName()),
                firstNonBlank(doc.getOrganizationId(), existing == null ? null : existing.getOrganizationId()),
                firstNonBlank(doc.getOrganizationName(), existing == null ? null : existing.getOrganizationName()),
                firstNonBlank(doc.getIdentityType(), existing == null ? null : existing.getIdentityType()),
                firstNonBlank(doc.getIssuerDid(), existing == null ? null : existing.getIssuerDid()),
                firstNonBlank(doc.getIdentityStatus(), existing == null ? null : existing.getIdentityStatus()),
                firstNonBlank(doc.getCredentialId(), existing == null ? null : existing.getCredentialId()),
                firstNonBlank(doc.getCredentialType(), existing == null ? null : existing.getCredentialType()),
                firstNonBlank(doc.getCredentialStatus(), existing == null ? null : existing.getCredentialStatus()),
                firstNonBlank(doc.getCredentialHash(), existing == null ? null : existing.getCredentialHash()),
                firstNonBlank(doc.getCredentialIssuedAt(), existing == null ? null : existing.getCredentialIssuedAt()),
                mergedIdentityFields(existing, doc),
                existing == null ? firstNonBlank(doc.getCreated(), now) : firstNonBlank(existing.getCreated(), doc.getCreated(), now),
                now,
                true);

        try (var connection = openConnection();
             var statement = connection.prepareStatement("""
                     INSERT INTO did_cache (
                         did, public_key_b64, service_endpoint, controller, industry, created, updated, active, document_json, cached_at
                     ) VALUES (
                         ?, ?, ?, ?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP
                     )
                     ON DUPLICATE KEY UPDATE
                         public_key_b64 = VALUES(public_key_b64),
                         service_endpoint = VALUES(service_endpoint),
                         controller = VALUES(controller),
                         industry = VALUES(industry),
                         created = VALUES(created),
                         updated = VALUES(updated),
                         active = VALUES(active),
                         document_json = VALUES(document_json),
                         cached_at = CURRENT_TIMESTAMP
                     """)) {
            statement.setString(1, persisted.getDid());
            statement.setString(2, persisted.getPublicKeyBase64());
            statement.setString(3, persisted.getServiceEndpoint());
            statement.setString(4, persisted.getController());
            statement.setString(5, persisted.getIndustry());
            statement.setString(6, persisted.getCreated());
            statement.setString(7, persisted.getUpdated());
            statement.setBoolean(8, persisted.isActive());
            statement.setString(9, DidDocumentCodec.toJson(persisted));
            statement.executeUpdate();
            monitor.info("[Identity][local-db] DID stored in did_cache: " + persisted.getDid());
            return ServiceResult.success(persisted);
        } catch (SQLException exception) {
            monitor.warning("[Identity][local-db] register exception: " + exception.getMessage());
            return ServiceResult.unexpected("Failed to persist DID locally: " + exception.getMessage());
        }
    }

    @Override
    public ServiceResult<DidDocument> resolve(String did) {
        if (did == null || did.isBlank()) {
            return ServiceResult.badRequest("DID must not be blank");
        }
        if (!isReady()) {
            return ServiceResult.unexpected("Local DID database is not ready");
        }

        var document = findDocument(did, false);
        if (document == null || !document.isActive()) {
            return ServiceResult.notFound("DID not found in local registry: " + did);
        }
        return ServiceResult.success(document);
    }

    @Override
    public ServiceResult<List<DidDocument>> listDocuments(int offset, int limit, boolean includeInactive) {
        if (!isReady()) {
            return ServiceResult.unexpected("Local DID database is not ready");
        }

        var safeOffset = Math.max(0, offset);
        var safeLimit = Math.max(1, limit);
        var sql = includeInactive
                ? """
                SELECT did, public_key_b64, service_endpoint, controller, industry, created, updated, active, document_json
                FROM did_cache
                ORDER BY updated DESC, did ASC
                LIMIT ? OFFSET ?
                """
                : """
                SELECT did, public_key_b64, service_endpoint, controller, industry, created, updated, active, document_json
                FROM did_cache
                WHERE active = 1
                ORDER BY updated DESC, did ASC
                LIMIT ? OFFSET ?
                """;

        try (var connection = openConnection();
             var statement = connection.prepareStatement(sql)) {
            statement.setInt(1, safeLimit);
            statement.setInt(2, safeOffset);
            try (var resultSet = statement.executeQuery()) {
                var items = new ArrayList<DidDocument>();
                while (resultSet.next()) {
                    items.add(mapDocument(resultSet));
                }
                return ServiceResult.success(List.copyOf(items));
            }
        } catch (SQLException exception) {
            monitor.warning("[Identity][local-db] listDocuments exception: " + exception.getMessage());
            return ServiceResult.unexpected("Failed to list local DID documents: " + exception.getMessage());
        }
    }

    @Override
    public boolean verify(String did) {
        if (!isReady() || did == null || did.isBlank()) {
            return false;
        }

        var document = findDocument(did, false);
        return document != null && document.isActive();
    }

    @Override
    public boolean isReady() {
        return initialized;
    }

    @Override
    public ServiceResult<Void> deactivate(String did) {
        if (did == null || did.isBlank()) {
            return ServiceResult.badRequest("DID must not be blank");
        }
        if (!isReady()) {
            return ServiceResult.unexpected("Local DID database is not ready");
        }

        var existing = findDocument(did, true);
        if (existing == null) {
            return ServiceResult.notFound("DID not found in local registry: " + did);
        }

        try (var connection = openConnection();
             var statement = connection.prepareStatement("""
                     UPDATE did_cache
                     SET active = 0,
                         updated = ?,
                         cached_at = CURRENT_TIMESTAMP
                     WHERE did = ?
                     """)) {
            statement.setString(1, Instant.now().toString());
            statement.setString(2, did);
            statement.executeUpdate();
            monitor.info("[Identity][local-db] DID deactivated in did_cache: " + did);
            return ServiceResult.success(null);
        } catch (SQLException exception) {
            monitor.warning("[Identity][local-db] deactivate exception: " + exception.getMessage());
            return ServiceResult.unexpected("Failed to deactivate DID locally: " + exception.getMessage());
        }
    }

    private DidDocument findDocument(String did, boolean includeInactive) {
        var sql = includeInactive
                ? """
                SELECT did, public_key_b64, service_endpoint, controller, industry, created, updated, active, document_json
                FROM did_cache
                WHERE did = ?
                LIMIT 1
                """
                : """
                SELECT did, public_key_b64, service_endpoint, controller, industry, created, updated, active, document_json
                FROM did_cache
                WHERE did = ? AND active = 1
                LIMIT 1
                """;
        try (var connection = openConnection();
             var statement = connection.prepareStatement(sql)) {
            statement.setString(1, did);
            try (var resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return null;
                }
                return mapDocument(resultSet);
            }
        } catch (SQLException exception) {
            monitor.warning("[Identity][local-db] resolve exception for " + did + ": " + exception.getMessage());
            return null;
        }
    }

    private DidDocument mapDocument(ResultSet resultSet) throws SQLException {
        var documentJson = resultSet.getString("document_json");
        if (documentJson != null && !documentJson.isBlank()) {
            return DidDocumentCodec.fromJson(documentJson);
        }
        var did = resultSet.getString("did");
        var created = firstNonBlank(resultSet.getString("created"), Instant.now().toString());
        var updated = firstNonBlank(resultSet.getString("updated"), created);
        return new DidDocument(
                did,
                defaultBlank(resultSet.getString("public_key_b64")),
                defaultBlank(resultSet.getString("service_endpoint")),
                firstNonBlank(resultSet.getString("controller"), did),
                defaultBlank(resultSet.getString("industry")),
                created,
                updated,
                resultSet.getBoolean("active"));
    }

    private java.util.Map<String, Object> mergedIdentityFields(DidDocument existing, DidDocument current) {
        var merged = new java.util.LinkedHashMap<String, Object>();
        if (existing != null && existing.getIdentityFields() != null) {
            merged.putAll(existing.getIdentityFields());
        }
        if (current != null && current.getIdentityFields() != null) {
            merged.putAll(current.getIdentityFields());
        }
        return merged;
    }

    private boolean ensureSchema() {
        if (jdbcUrl == null || jdbcUrl.isBlank()) {
            monitor.warning("[Identity][local-db] Audit JDBC URL is blank, local DID fallback disabled.");
            return false;
        }

        try (var connection = openConnection();
             var statement = connection.createStatement()) {
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS did_cache (
                        did VARCHAR(256) NOT NULL COMMENT 'DID 标识',
                        public_key_b64 TEXT COMMENT 'Base64 公钥',
                        service_endpoint VARCHAR(512) NOT NULL DEFAULT '' COMMENT '节点 DSP 入口',
                        controller VARCHAR(256) NOT NULL DEFAULT '' COMMENT '控制者 DID',
                        industry VARCHAR(128) NOT NULL DEFAULT '' COMMENT '所属行业',
                        created VARCHAR(64) NOT NULL DEFAULT '' COMMENT '创建时间',
                        updated VARCHAR(64) NOT NULL DEFAULT '' COMMENT '最后更新时间',
                        active TINYINT(1) NOT NULL DEFAULT 1 COMMENT '是否激活',
                        document_json LONGTEXT COMMENT '完整 DID 文档 JSON',
                        cached_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '缓存时间',
                        PRIMARY KEY (did)
                    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='DID 本地注册缓存'
                    """);
            monitor.info("[Identity][local-db] Local DID registry is ready on did_cache.");
            return true;
        } catch (SQLException exception) {
            monitor.warning("[Identity][local-db] Failed to initialize did_cache schema: " + exception.getMessage());
            return false;
        }
    }

    private Connection openConnection() throws SQLException {
        return DriverManager.getConnection(jdbcUrl, user, pass);
    }

    private String defaultBlank(String value) {
        return value == null ? "" : value;
    }

    private String firstNonBlank(String... values) {
        for (var value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return "";
    }
}
