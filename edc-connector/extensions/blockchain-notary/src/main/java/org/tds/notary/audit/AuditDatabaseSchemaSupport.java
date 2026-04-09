package org.tds.notary.audit;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

/**
 * Ensures the audit database contains the tables and additive columns required by the connector.
 * The schema changes are intentionally additive so existing environments can upgrade in place.
 */
public final class AuditDatabaseSchemaSupport {
    private static final int DUPLICATE_COLUMN = 1060;
    private static final int DUPLICATE_KEY = 1061;

    private AuditDatabaseSchemaSupport() {
    }

    public static void ensureSchema(DataSource dataSource) {
        if (dataSource == null) {
            throw new IllegalArgumentException("DataSource must not be null");
        }

        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement()) {
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS audit_log (
                        id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '自增主键',
                        transfer_id VARCHAR(256) NOT NULL DEFAULT '' COMMENT '数据面/传输过程标识',
                        contract_id VARCHAR(256) NOT NULL DEFAULT '' COMMENT 'EDC Contract Agreement ID',
                        asset_id VARCHAR(256) NOT NULL DEFAULT '' COMMENT '资产 ID',
                        transfer_type VARCHAR(64) NOT NULL DEFAULT '' COMMENT '传输方向: OUT/IN',
                        node_did VARCHAR(256) NOT NULL DEFAULT '' COMMENT '数仓节点 DID',
                        connector_id VARCHAR(128) NOT NULL DEFAULT '' COMMENT '资产发布到的 Connector 标识',
                        connector_name VARCHAR(128) NOT NULL DEFAULT '' COMMENT '资产发布到的 Connector 名称',
                        publisher_user_id VARCHAR(128) NOT NULL DEFAULT '' COMMENT '发布账号 ID',
                        publisher_org_id VARCHAR(128) NOT NULL DEFAULT '' COMMENT '发布机构 ID',
                        owner_dept_id VARCHAR(128) NOT NULL DEFAULT '' COMMENT '归属部门 ID',
                        requester_user_id VARCHAR(128) NOT NULL DEFAULT '' COMMENT '使用申请账号 ID',
                        requester_org_id VARCHAR(128) NOT NULL DEFAULT '' COMMENT '使用申请机构 ID',
                        approval_ticket VARCHAR(256) NOT NULL DEFAULT '' COMMENT '审批单号',
                        usage_purpose VARCHAR(256) NOT NULL DEFAULT '' COMMENT '使用目的',
                        block_hash VARCHAR(128) NOT NULL DEFAULT '' COMMENT '链上交易 Hash（completeTransfer）',
                        create_time VARCHAR(64) NOT NULL DEFAULT '' COMMENT '记录创建时间（ISO-8601）',
                        data_hash VARCHAR(128) NOT NULL DEFAULT '' COMMENT '数据载荷 SHA-256',
                        data_size_bytes BIGINT NOT NULL DEFAULT 0 COMMENT '传输总字节数',
                        status VARCHAR(32) NOT NULL DEFAULT 'LOCAL_RECORDED' COMMENT 'LOCAL_RECORDED / CHAIN_CONFIRMED / CHAIN_FAILED / TRANSFER_FAILED',
                        error_detail TEXT COMMENT '链上或传输失败原因',
                        reward_node_address VARCHAR(128) NOT NULL DEFAULT '' COMMENT '奖励接收链上地址',
                        reward_node_did VARCHAR(256) NOT NULL DEFAULT '' COMMENT '奖励接收节点 DID',
                        raw_query TEXT COMMENT '原始查询语句 + sha256= 数据哈希',
                        INDEX idx_transfer_id (transfer_id),
                        INDEX idx_contract_id (contract_id),
                        INDEX idx_asset_id (asset_id),
                        INDEX idx_status (status),
                        INDEX idx_create_time (create_time)
                    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='数据传输审计日志'
                    """);

            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS token_ledger (
                        id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '自增主键',
                        reward_id VARCHAR(256) NOT NULL COMMENT '奖励业务幂等键',
                        contract_id VARCHAR(256) NOT NULL COMMENT 'EDC Contract Agreement ID',
                        node_address VARCHAR(64) NOT NULL DEFAULT '' COMMENT '链上节点地址（0x...）',
                        node_did VARCHAR(256) NOT NULL DEFAULT '' COMMENT '节点 DID',
                        reward_amount BIGINT NOT NULL DEFAULT 0 COMMENT 'TDST 奖励数量（整数，无 decimals）',
                        data_size_bytes BIGINT NOT NULL DEFAULT 0 COMMENT '传输数据字节数',
                        tx_hash VARCHAR(128) NOT NULL DEFAULT '' COMMENT '链上交易 Hash / CHAIN_ERROR:{reason}',
                        create_time VARCHAR(64) NOT NULL DEFAULT '' COMMENT '记录创建时间（ISO-8601）',
                        status VARCHAR(32) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING / CONFIRMED / FAILED',
                        UNIQUE KEY uk_reward_id (reward_id),
                        INDEX idx_contract_id (contract_id),
                        INDEX idx_node_address (node_address),
                        INDEX idx_status (status),
                        INDEX idx_create_time (create_time)
                    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Token 激励台账'
                    """);

            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS platform_usage_ledger (
                        id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '自增主键',
                        transfer_id VARCHAR(256) NOT NULL COMMENT 'EDC TransferProcess ID',
                        contract_id VARCHAR(256) NOT NULL DEFAULT '' COMMENT 'EDC Contract Agreement ID',
                        asset_id VARCHAR(256) NOT NULL DEFAULT '' COMMENT '资产 ID',
                        connector_id VARCHAR(128) NOT NULL DEFAULT '' COMMENT '资产发布到的 Connector 标识',
                        connector_name VARCHAR(128) NOT NULL DEFAULT '' COMMENT '资产发布到的 Connector 名称',
                        publisher_user_id VARCHAR(128) NOT NULL DEFAULT '' COMMENT '发布账号 ID',
                        publisher_org_id VARCHAR(128) NOT NULL DEFAULT '' COMMENT '发布机构 ID',
                        owner_dept_id VARCHAR(128) NOT NULL DEFAULT '' COMMENT '归属部门 ID',
                        requester_user_id VARCHAR(128) NOT NULL DEFAULT '' COMMENT '使用申请账号 ID',
                        requester_org_id VARCHAR(128) NOT NULL DEFAULT '' COMMENT '使用申请机构 ID',
                        approval_ticket VARCHAR(256) NOT NULL DEFAULT '' COMMENT '审批单号',
                        usage_purpose VARCHAR(256) NOT NULL DEFAULT '' COMMENT '使用目的',
                        provider_node_did VARCHAR(256) NOT NULL DEFAULT '' COMMENT '发布节点 DID',
                        reward_node_address VARCHAR(128) NOT NULL DEFAULT '' COMMENT '奖励节点地址',
                        reward_node_did VARCHAR(256) NOT NULL DEFAULT '' COMMENT '奖励节点 DID',
                        data_hash VARCHAR(128) NOT NULL DEFAULT '' COMMENT '数据哈希',
                        data_size_bytes BIGINT NOT NULL DEFAULT 0 COMMENT '传输数据量',
                        transfer_status VARCHAR(32) NOT NULL DEFAULT 'REQUESTED' COMMENT 'REQUESTED / LOCAL_RECORDED / CHAIN_CONFIRMED / CHAIN_FAILED / TRANSFER_FAILED',
                        reward_status VARCHAR(32) NOT NULL DEFAULT 'NOT_TRIGGERED' COMMENT 'NOT_TRIGGERED / PENDING / CONFIRMED / FAILED',
                        reward_amount BIGINT NOT NULL DEFAULT 0 COMMENT '奖励数量',
                        reward_tx_hash VARCHAR(128) NOT NULL DEFAULT '' COMMENT '奖励交易 Hash',
                        wallet_user_id VARCHAR(128) NOT NULL DEFAULT '' COMMENT '收款钱包所属平台账号',
                        wallet_name VARCHAR(128) NOT NULL DEFAULT '' COMMENT '收款钱包名称',
                        wallet_address VARCHAR(128) NOT NULL DEFAULT '' COMMENT '用户钱包链上地址',
                        wallet_did VARCHAR(256) NOT NULL DEFAULT '' COMMENT '用户钱包 DID',
                        settlement_ratio_bps INT NOT NULL DEFAULT 0 COMMENT '分账比例，单位 basis points，10000=100%',
                        settlement_status VARCHAR(32) NOT NULL DEFAULT 'NOT_TRIGGERED' COMMENT 'NOT_TRIGGERED / PENDING / ANCHORED / ANCHOR_FAILED / SKIPPED_*',
                        settlement_amount BIGINT NOT NULL DEFAULT 0 COMMENT '分账数量',
                        settlement_tx_hash VARCHAR(128) NOT NULL DEFAULT '' COMMENT '分账链上交易 Hash',
                        create_time VARCHAR(64) NOT NULL DEFAULT '' COMMENT '创建时间',
                        update_time VARCHAR(64) NOT NULL DEFAULT '' COMMENT '更新时间',
                        UNIQUE KEY uk_transfer_id (transfer_id),
                        INDEX idx_contract_id (contract_id),
                        INDEX idx_asset_id (asset_id),
                        INDEX idx_publisher_user (publisher_user_id),
                        INDEX idx_requester_user (requester_user_id),
                        INDEX idx_transfer_status (transfer_status),
                        INDEX idx_reward_status (reward_status)
                    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='业务发布、使用与分账台账'
                    """);

            var auditAlterStatements = List.of(
                    "ALTER TABLE audit_log ADD COLUMN asset_id VARCHAR(256) NOT NULL DEFAULT '' COMMENT '资产 ID' AFTER contract_id",
                    "ALTER TABLE audit_log ADD COLUMN connector_id VARCHAR(128) NOT NULL DEFAULT '' COMMENT '资产发布到的 Connector 标识' AFTER node_did",
                    "ALTER TABLE audit_log ADD COLUMN connector_name VARCHAR(128) NOT NULL DEFAULT '' COMMENT '资产发布到的 Connector 名称' AFTER connector_id",
                    "ALTER TABLE audit_log ADD COLUMN publisher_user_id VARCHAR(128) NOT NULL DEFAULT '' COMMENT '发布账号 ID' AFTER node_did",
                    "ALTER TABLE audit_log ADD COLUMN publisher_org_id VARCHAR(128) NOT NULL DEFAULT '' COMMENT '发布机构 ID' AFTER publisher_user_id",
                    "ALTER TABLE audit_log ADD COLUMN owner_dept_id VARCHAR(128) NOT NULL DEFAULT '' COMMENT '归属部门 ID' AFTER publisher_org_id",
                    "ALTER TABLE audit_log ADD COLUMN requester_user_id VARCHAR(128) NOT NULL DEFAULT '' COMMENT '使用申请账号 ID' AFTER owner_dept_id",
                    "ALTER TABLE audit_log ADD COLUMN requester_org_id VARCHAR(128) NOT NULL DEFAULT '' COMMENT '使用申请机构 ID' AFTER requester_user_id",
                    "ALTER TABLE audit_log ADD COLUMN approval_ticket VARCHAR(256) NOT NULL DEFAULT '' COMMENT '审批单号' AFTER requester_org_id",
                    "ALTER TABLE audit_log ADD COLUMN usage_purpose VARCHAR(256) NOT NULL DEFAULT '' COMMENT '使用目的' AFTER approval_ticket",
                    "CREATE INDEX idx_asset_id ON audit_log (asset_id)",
                    "CREATE INDEX idx_connector_id ON audit_log (connector_id)",
                    "ALTER TABLE platform_usage_ledger ADD COLUMN connector_id VARCHAR(128) NOT NULL DEFAULT '' COMMENT '资产发布到的 Connector 标识' AFTER asset_id",
                    "ALTER TABLE platform_usage_ledger ADD COLUMN connector_name VARCHAR(128) NOT NULL DEFAULT '' COMMENT '资产发布到的 Connector 名称' AFTER connector_id",
                    "ALTER TABLE platform_usage_ledger ADD COLUMN wallet_user_id VARCHAR(128) NOT NULL DEFAULT '' COMMENT '收款钱包所属平台账号' AFTER reward_tx_hash",
                    "ALTER TABLE platform_usage_ledger ADD COLUMN wallet_name VARCHAR(128) NOT NULL DEFAULT '' COMMENT '收款钱包名称' AFTER wallet_user_id",
                    "ALTER TABLE platform_usage_ledger ADD COLUMN wallet_address VARCHAR(128) NOT NULL DEFAULT '' COMMENT '用户钱包链上地址' AFTER wallet_name",
                    "ALTER TABLE platform_usage_ledger ADD COLUMN wallet_did VARCHAR(256) NOT NULL DEFAULT '' COMMENT '用户钱包 DID' AFTER wallet_address",
                    "ALTER TABLE platform_usage_ledger ADD COLUMN settlement_ratio_bps INT NOT NULL DEFAULT 0 COMMENT '分账比例，单位 basis points，10000=100%' AFTER wallet_did",
                    "ALTER TABLE platform_usage_ledger ADD COLUMN settlement_status VARCHAR(32) NOT NULL DEFAULT 'NOT_TRIGGERED' COMMENT '分账状态' AFTER settlement_ratio_bps",
                    "ALTER TABLE platform_usage_ledger ADD COLUMN settlement_amount BIGINT NOT NULL DEFAULT 0 COMMENT '分账数量' AFTER settlement_status",
                    "ALTER TABLE platform_usage_ledger ADD COLUMN settlement_tx_hash VARCHAR(128) NOT NULL DEFAULT '' COMMENT '分账链上交易 Hash' AFTER settlement_amount",
                    "CREATE INDEX idx_connector_id ON platform_usage_ledger (connector_id)",
                    "CREATE INDEX idx_wallet_user_id ON platform_usage_ledger (wallet_user_id)",
                    "CREATE INDEX idx_settlement_status ON platform_usage_ledger (settlement_status)");

            for (var sql : auditAlterStatements) {
                executeIgnoreDuplicate(statement, sql);
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to ensure audit database schema", exception);
        }
    }

    private static void executeIgnoreDuplicate(Statement statement, String sql) throws SQLException {
        try {
            statement.executeUpdate(sql);
        } catch (SQLException exception) {
            if (exception.getErrorCode() != DUPLICATE_COLUMN && exception.getErrorCode() != DUPLICATE_KEY) {
                throw exception;
            }
        }
    }
}
