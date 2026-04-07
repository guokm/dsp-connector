package org.tds.notary.audit;

import com.baomidou.mybatisplus.core.MybatisSqlSessionFactoryBuilder;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.zaxxer.hikari.HikariDataSource;
import org.apache.ibatis.mapping.Environment;
import org.apache.ibatis.session.Configuration;
import org.apache.ibatis.session.SqlSession;
import org.apache.ibatis.session.SqlSessionFactory;
import org.apache.ibatis.transaction.jdbc.JdbcTransactionFactory;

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

        // 利用 MyBatis 无 Spring 环境构建 SqlSession
        Environment environment = new Environment("TDS-Audit-Env", new JdbcTransactionFactory(), dataSource);
        Configuration configuration = new Configuration(environment);
        
        // 挂载审计日志 Mapper (MyBatis Plus支持直接挂载 BaseMapper 子类)
        configuration.addMapper(AuditLogMapper.class);
        
        sqlSessionFactory = new MybatisSqlSessionFactoryBuilder().build(configuration);
        System.out.println("MyBatis-Plus MySQL 审计日志模块启动完成!");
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
            return session.getMapper(AuditLogMapper.class).selectOne(new QueryWrapper<AuditLog>()
                    .eq("transfer_id", transferId)
                    .orderByDesc("create_time")
                    .last("LIMIT 1"));
        }
    }

    public AuditLog findLatestByContractId(String contractId) {
        if (sqlSessionFactory == null || contractId == null || contractId.isBlank()) {
            return null;
        }

        try (SqlSession session = sqlSessionFactory.openSession(true)) {
            return session.getMapper(AuditLogMapper.class).selectOne(new QueryWrapper<AuditLog>()
                    .eq("contract_id", contractId)
                    .orderByDesc("create_time")
                    .last("LIMIT 1"));
        }
    }
}
