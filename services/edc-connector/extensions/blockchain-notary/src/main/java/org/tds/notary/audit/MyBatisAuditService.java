package org.tds.notary.audit;

import com.baomidou.mybatisplus.core.MybatisSqlSessionFactoryBuilder;
import com.zaxxer.hikari.HikariDataSource;
import org.apache.ibatis.mapping.Environment;
import org.apache.ibatis.session.Configuration;
import org.apache.ibatis.session.SqlSession;
import org.apache.ibatis.session.SqlSessionFactory;
import org.apache.ibatis.transaction.jdbc.JdbcTransactionFactory;
import org.tds.exchange.ExchangeEventRecord;
import org.tds.directory.NodeDirectoryMapper;
import org.tds.directory.NodeDirectoryRecord;
import org.tds.notary.business.PlatformUsageMapper;
import org.tds.notary.business.PlatformUsageRecord;
import org.tds.notary.exchange.ExchangeEventLogMapper;
import org.tds.warehouse.WarehouseTemplateMapper;
import org.tds.warehouse.WarehouseTemplateRecord;

/**
 * 纯 Java EDC 环境下使用 MyBatis Plus 持久化的配置与单例启动器
 */
public class MyBatisAuditService {
    private SqlSessionFactory sqlSessionFactory;

    public void init(String url, String user, String pass) {
        HikariDataSource dataSource = new HikariDataSource();
        dataSource.setJdbcUrl(url);
        dataSource.setUsername(user);
        dataSource.setPassword(pass);
        AuditDatabaseSchemaSupport.ensureSchema(dataSource);

        // 利用 MyBatis 无 Spring 环境构建 SqlSession
        Environment environment = new Environment("TDS-Audit-Env", new JdbcTransactionFactory(), dataSource);
        Configuration configuration = new Configuration(environment);
        configuration.setMapUnderscoreToCamelCase(true);

        // 显式 SQL 映射，避免运行时依赖 MyBatis-Plus SQL 注入器。
        configuration.addMapper(AuditLogMapper.class);
        configuration.addMapper(PlatformUsageMapper.class);
        configuration.addMapper(ExchangeEventLogMapper.class);
        configuration.addMapper(WarehouseTemplateMapper.class);
        configuration.addMapper(NodeDirectoryMapper.class);

        sqlSessionFactory = new MybatisSqlSessionFactoryBuilder().build(configuration);
        System.out.println("MyBatis-Plus MySQL 审计日志模块启动完成!");
    }

    public boolean isInitialized() {
        return sqlSessionFactory != null;
    }

    // 提供给外部拦截器的保存操作
    public void insertLog(AuditLog log) {
        if (sqlSessionFactory == null) {
            throw new IllegalStateException("Audit service has not been initialized.");
        }

        try (SqlSession session = sqlSessionFactory.openSession(true)) {
            AuditLogMapper mapper = session.getMapper(AuditLogMapper.class);
            mapper.insert(log);
        }
    }

    public void updateLog(AuditLog log) {
        if (sqlSessionFactory == null) {
            throw new IllegalStateException("Audit service has not been initialized.");
        }

        try (SqlSession session = sqlSessionFactory.openSession(true)) {
            session.getMapper(AuditLogMapper.class).updateById(log);
        }
    }

    public AuditLog findLatestByTransferId(String transferId) {
        if (sqlSessionFactory == null || transferId == null || transferId.isBlank()) {
            return null;
        }

        try (SqlSession session = sqlSessionFactory.openSession(true)) {
            return session.getMapper(AuditLogMapper.class).findLatestByTransferId(transferId);
        }
    }

    public AuditLog findLatestByContractId(String contractId) {
        if (sqlSessionFactory == null || contractId == null || contractId.isBlank()) {
            return null;
        }

        try (SqlSession session = sqlSessionFactory.openSession(true)) {
            return session.getMapper(AuditLogMapper.class).findLatestByContractId(contractId);
        }
    }

    public AuditLog findLatestByAssetId(String assetId) {
        if (sqlSessionFactory == null || assetId == null || assetId.isBlank()) {
            return null;
        }

        try (SqlSession session = sqlSessionFactory.openSession(true)) {
            return session.getMapper(AuditLogMapper.class).findLatestByAssetId(assetId);
        }
    }

    public void insertUsage(PlatformUsageRecord record) {
        if (sqlSessionFactory == null) {
            throw new IllegalStateException("Audit service has not been initialized.");
        }

        try (SqlSession session = sqlSessionFactory.openSession(true)) {
            session.getMapper(PlatformUsageMapper.class).insert(record);
        }
    }

    public void updateUsage(PlatformUsageRecord record) {
        if (sqlSessionFactory == null) {
            throw new IllegalStateException("Audit service has not been initialized.");
        }

        try (SqlSession session = sqlSessionFactory.openSession(true)) {
            session.getMapper(PlatformUsageMapper.class).updateById(record);
        }
    }

    public PlatformUsageRecord findUsageByTransferId(String transferId) {
        if (sqlSessionFactory == null || transferId == null || transferId.isBlank()) {
            return null;
        }

        try (SqlSession session = sqlSessionFactory.openSession(true)) {
            return session.getMapper(PlatformUsageMapper.class).findByTransferId(transferId);
        }
    }

    public PlatformUsageRecord findLatestUsageByContractId(String contractId) {
        if (sqlSessionFactory == null || contractId == null || contractId.isBlank()) {
            return null;
        }

        try (SqlSession session = sqlSessionFactory.openSession(true)) {
            return session.getMapper(PlatformUsageMapper.class).findLatestByContractId(contractId);
        }
    }

    public PlatformUsageRecord findLatestUsageByAssetId(String assetId) {
        if (sqlSessionFactory == null || assetId == null || assetId.isBlank()) {
            return null;
        }

        try (SqlSession session = sqlSessionFactory.openSession(true)) {
            return session.getMapper(PlatformUsageMapper.class).findLatestByAssetId(assetId);
        }
    }

    public java.util.List<PlatformUsageRecord> findRecentUsages(String publisherUserId, String requesterUserId, int limit) {
        if (sqlSessionFactory == null) {
            return java.util.List.of();
        }

        try (SqlSession session = sqlSessionFactory.openSession(true)) {
            return session.getMapper(PlatformUsageMapper.class).findRecent(publisherUserId, requesterUserId, Math.max(1, limit));
        }
    }

    public void insertExchangeEvent(ExchangeEventRecord record) {
        if (sqlSessionFactory == null) {
            throw new IllegalStateException("Audit service has not been initialized.");
        }

        try (SqlSession session = sqlSessionFactory.openSession(true)) {
            session.getMapper(ExchangeEventLogMapper.class).insert(record);
        }
    }

    public ExchangeEventRecord findExchangeEventByEventId(String eventId) {
        if (sqlSessionFactory == null || eventId == null || eventId.isBlank()) {
            return null;
        }

        try (SqlSession session = sqlSessionFactory.openSession(true)) {
            return session.getMapper(ExchangeEventLogMapper.class).findByEventId(eventId);
        }
    }

    public int countExchangeEvents(String localParticipantId, String negotiationId,
            String transferId, String contractId, String assetId) {
        if (sqlSessionFactory == null) {
            return 0;
        }

        try (SqlSession session = sqlSessionFactory.openSession(true)) {
            return session.getMapper(ExchangeEventLogMapper.class)
                    .countEvents(localParticipantId, negotiationId, transferId, contractId, assetId);
        }
    }

    public java.util.List<ExchangeEventRecord> findExchangeEvents(String localParticipantId, String negotiationId,
            String transferId, String contractId, String assetId, int offset, int limit) {
        if (sqlSessionFactory == null) {
            return java.util.List.of();
        }

        try (SqlSession session = sqlSessionFactory.openSession(true)) {
            return session.getMapper(ExchangeEventLogMapper.class)
                    .findEvents(localParticipantId, negotiationId, transferId, contractId, assetId,
                            Math.max(0, offset), Math.max(1, limit));
        }
    }

    public void insertWarehouseTemplate(WarehouseTemplateRecord record) {
        if (sqlSessionFactory == null) {
            throw new IllegalStateException("Audit service has not been initialized.");
        }

        try (SqlSession session = sqlSessionFactory.openSession(true)) {
            session.getMapper(WarehouseTemplateMapper.class).insert(record);
        }
    }

    public void updateWarehouseTemplate(WarehouseTemplateRecord record) {
        if (sqlSessionFactory == null) {
            throw new IllegalStateException("Audit service has not been initialized.");
        }

        try (SqlSession session = sqlSessionFactory.openSession(true)) {
            session.getMapper(WarehouseTemplateMapper.class).updateById(record);
        }
    }

    public WarehouseTemplateRecord findWarehouseTemplate(String templateId) {
        if (sqlSessionFactory == null || templateId == null || templateId.isBlank()) {
            return null;
        }

        try (SqlSession session = sqlSessionFactory.openSession(true)) {
            return session.getMapper(WarehouseTemplateMapper.class).findByTemplateId(templateId);
        }
    }

    public WarehouseTemplateRecord findActiveWarehouseTemplate(String templateId) {
        if (sqlSessionFactory == null || templateId == null || templateId.isBlank()) {
            return null;
        }

        try (SqlSession session = sqlSessionFactory.openSession(true)) {
            return session.getMapper(WarehouseTemplateMapper.class).findActiveByTemplateId(templateId);
        }
    }

    public java.util.List<WarehouseTemplateRecord> findWarehouseTemplates(String keyword, boolean includeDisabled, int limit) {
        if (sqlSessionFactory == null) {
            return java.util.List.of();
        }

        try (SqlSession session = sqlSessionFactory.openSession(true)) {
            return session.getMapper(WarehouseTemplateMapper.class)
                    .findTemplates(keyword, includeDisabled, Math.max(1, limit));
        }
    }

    public int countWarehouseTemplates() {
        if (sqlSessionFactory == null) {
            return 0;
        }

        try (SqlSession session = sqlSessionFactory.openSession(true)) {
            return session.getMapper(WarehouseTemplateMapper.class).countTemplates();
        }
    }

    public int deleteWarehouseTemplate(String templateId) {
        if (sqlSessionFactory == null || templateId == null || templateId.isBlank()) {
            return 0;
        }

        try (SqlSession session = sqlSessionFactory.openSession(true)) {
            return session.getMapper(WarehouseTemplateMapper.class).deleteByTemplateId(templateId);
        }
    }

    public void upsertNodeDirectory(NodeDirectoryRecord record) {
        if (sqlSessionFactory == null) {
            throw new IllegalStateException("Audit service has not been initialized.");
        }

        try (SqlSession session = sqlSessionFactory.openSession(true)) {
            session.getMapper(NodeDirectoryMapper.class).upsert(record);
        }
    }

    public NodeDirectoryRecord findNodeDirectory(String did) {
        if (sqlSessionFactory == null || did == null || did.isBlank()) {
            return null;
        }

        try (SqlSession session = sqlSessionFactory.openSession(true)) {
            return session.getMapper(NodeDirectoryMapper.class).findByDid(did);
        }
    }

    public int countNodeDirectories(String keyword, boolean includeInactive) {
        if (sqlSessionFactory == null) {
            return 0;
        }

        try (SqlSession session = sqlSessionFactory.openSession(true)) {
            return session.getMapper(NodeDirectoryMapper.class).countNodes(keyword, includeInactive);
        }
    }

    public java.util.List<NodeDirectoryRecord> findNodeDirectories(String keyword, boolean includeInactive, int offset, int limit) {
        if (sqlSessionFactory == null) {
            return java.util.List.of();
        }

        try (SqlSession session = sqlSessionFactory.openSession(true)) {
            return session.getMapper(NodeDirectoryMapper.class)
                    .findNodes(keyword, includeInactive, Math.max(0, offset), Math.max(1, limit));
        }
    }
}
