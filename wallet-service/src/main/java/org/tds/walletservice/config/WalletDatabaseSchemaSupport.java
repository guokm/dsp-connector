package org.tds.walletservice.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.SQLException;

/**
 * Keeps wallet tables forward-compatible for local upgrades without manual SQL.
 */
@Component
public class WalletDatabaseSchemaSupport implements ApplicationRunner {
    private final DataSource dataSource;

    public WalletDatabaseSchemaSupport(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void run(ApplicationArguments args) {
        ensureSchema(dataSource);
    }

    static void ensureSchema(DataSource dataSource) {
        try (var connection = dataSource.getConnection();
             var statement = connection.createStatement()) {
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS wallet_recharge_ledger (
                        id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '自增主键',
                        recharge_id VARCHAR(256) NOT NULL COMMENT '充值幂等键',
                        wallet_user_id VARCHAR(128) NOT NULL DEFAULT '' COMMENT '钱包所属平台账号 ID',
                        wallet_name VARCHAR(128) NOT NULL DEFAULT '' COMMENT '钱包显示名称',
                        wallet_address VARCHAR(128) NOT NULL DEFAULT '' COMMENT '链上钱包地址（0x...）',
                        wallet_did VARCHAR(256) NOT NULL DEFAULT '' COMMENT '钱包 DID',
                        connector_id VARCHAR(128) NOT NULL DEFAULT '' COMMENT '关联的 Connector 标识',
                        connector_did VARCHAR(256) NOT NULL DEFAULT '' COMMENT '关联的 Connector DID',
                        amount BIGINT NOT NULL DEFAULT 0 COMMENT '充值数量（整数 TDST）',
                        operator_id VARCHAR(128) NOT NULL DEFAULT '' COMMENT '操作人 ID',
                        operator_name VARCHAR(128) NOT NULL DEFAULT '' COMMENT '操作人名称',
                        reason VARCHAR(512) NOT NULL DEFAULT '' COMMENT '充值原因',
                        source_type VARCHAR(64) NOT NULL DEFAULT 'MANUAL_TOPUP' COMMENT '充值来源类型',
                        status VARCHAR(32) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING / CONFIRMED / LOCAL_RECORDED / FAILED',
                        tx_hash VARCHAR(1024) NOT NULL DEFAULT '' COMMENT '链上充值交易 Hash / CHAIN_ERROR:{reason} / LOCAL_ONLY:CHAIN_DISABLED',
                        create_time VARCHAR(64) NOT NULL DEFAULT '' COMMENT '创建时间（ISO-8601）',
                        update_time VARCHAR(64) NOT NULL DEFAULT '' COMMENT '更新时间（ISO-8601）',
                        UNIQUE KEY uk_recharge_id (recharge_id),
                        INDEX idx_wallet_user (wallet_user_id),
                        INDEX idx_wallet_did (wallet_did),
                        INDEX idx_connector_id (connector_id),
                        INDEX idx_connector_did (connector_did),
                        INDEX idx_status (status)
                    )
                    """);
            statement.executeUpdate("""
                    ALTER TABLE wallet_settlement_ledger
                    MODIFY COLUMN tx_hash VARCHAR(1024) NOT NULL DEFAULT '' COMMENT '链上分账存证交易 Hash / CHAIN_ERROR:{reason} / LOCAL_ONLY:CHAIN_DISABLED'
                    """);
            statement.executeUpdate("""
                    ALTER TABLE wallet_recharge_ledger
                    MODIFY COLUMN tx_hash VARCHAR(1024) NOT NULL DEFAULT '' COMMENT '链上充值交易 Hash / CHAIN_ERROR:{reason} / LOCAL_ONLY:CHAIN_DISABLED'
                    """);
            statement.executeUpdate("""
                    ALTER TABLE wallet_settlement_ledger
                    MODIFY COLUMN status VARCHAR(32) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING / ANCHORED / ANCHOR_FAILED / LOCAL_RECORDED / SKIPPED_*'
                    """);
            statement.executeUpdate("""
                    ALTER TABLE wallet_recharge_ledger
                    MODIFY COLUMN status VARCHAR(32) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING / CONFIRMED / LOCAL_RECORDED / FAILED'
                    """);
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to ensure wallet database schema", exception);
        }
    }
}
