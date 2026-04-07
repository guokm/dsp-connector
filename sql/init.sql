-- =============================================================================
-- TDS 数据空间连接器 —— MySQL 初始化脚本
-- 数据库: tds_audit
-- 执行方式: mysql -u root -p < sql/init.sql
-- =============================================================================

CREATE DATABASE IF NOT EXISTS tds_audit
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_unicode_ci;

USE tds_audit;

-- ---------------------------------------------------------------------------
-- 表1: audit_log  —— 数据传输审计日志（对应 AuditLog.java）
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS audit_log (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '自增主键',
    transfer_id   VARCHAR(256) NOT NULL DEFAULT ''  COMMENT '数据面/传输过程标识',
    contract_id   VARCHAR(256) NOT NULL            COMMENT 'EDC Contract Agreement ID',
    transfer_type VARCHAR(64)  NOT NULL DEFAULT ''  COMMENT '传输方向: OUT/IN',
    node_did      VARCHAR(256) NOT NULL DEFAULT ''  COMMENT '数仓节点 DID',
    block_hash    VARCHAR(128) NOT NULL DEFAULT ''  COMMENT '链上交易 Hash（completeTransfer）',
    create_time   VARCHAR(64)  NOT NULL DEFAULT ''  COMMENT '记录创建时间（ISO-8601）',
    data_hash     VARCHAR(128) NOT NULL DEFAULT ''  COMMENT '数据载荷 SHA-256',
    data_size_bytes BIGINT     NOT NULL DEFAULT 0   COMMENT '传输总字节数',
    status        VARCHAR(32)  NOT NULL DEFAULT 'LOCAL_RECORDED' COMMENT 'LOCAL_RECORDED / CHAIN_CONFIRMED / CHAIN_FAILED / TRANSFER_FAILED',
    error_detail  TEXT                              COMMENT '链上或传输失败原因',
    reward_node_address VARCHAR(128) NOT NULL DEFAULT '' COMMENT '奖励接收链上地址',
    reward_node_did VARCHAR(256) NOT NULL DEFAULT '' COMMENT '奖励接收节点 DID',
    raw_query     TEXT                             COMMENT '原始查询语句 + sha256= 数据哈希',
    INDEX idx_transfer_id (transfer_id),
    INDEX idx_contract_id (contract_id),
    INDEX idx_status (status),
    INDEX idx_create_time (create_time)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COMMENT='数据传输审计日志';

-- ---------------------------------------------------------------------------
-- 表2: token_ledger  —— Token 激励台账（对应 TokenLedgerRecord.java）
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS token_ledger (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '自增主键',
    reward_id       VARCHAR(256) NOT NULL             COMMENT '奖励业务幂等键',
    contract_id     VARCHAR(256) NOT NULL             COMMENT 'EDC Contract Agreement ID',
    node_address    VARCHAR(64)  NOT NULL DEFAULT ''   COMMENT '链上节点地址（0x...）',
    node_did        VARCHAR(256) NOT NULL DEFAULT ''   COMMENT '节点 DID',
    reward_amount   BIGINT       NOT NULL DEFAULT 0    COMMENT 'TDST 奖励数量（整数，无 decimals）',
    data_size_bytes BIGINT       NOT NULL DEFAULT 0    COMMENT '传输数据字节数',
    tx_hash         VARCHAR(128) NOT NULL DEFAULT ''   COMMENT '链上交易 Hash / CHAIN_ERROR:{reason}',
    create_time     VARCHAR(64)  NOT NULL DEFAULT ''   COMMENT '记录创建时间（ISO-8601）',
    status          VARCHAR(32)  NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING / CONFIRMED / FAILED',
    UNIQUE KEY uk_reward_id (reward_id),
    INDEX idx_contract_id   (contract_id),
    INDEX idx_node_address  (node_address),
    INDEX idx_status        (status),
    INDEX idx_create_time   (create_time)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COMMENT='Token 激励台账';

-- ---------------------------------------------------------------------------
-- 表3: did_cache  —— DID 本地镜像（可选，加速链上 DID 查询）
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS did_cache (
    did             VARCHAR(256) NOT NULL PRIMARY KEY COMMENT 'DID 标识符',
    public_key_b64  TEXT                              COMMENT 'Base64 公钥',
    service_endpoint VARCHAR(512) NOT NULL DEFAULT '' COMMENT '节点 DSP 入口',
    controller      VARCHAR(256) NOT NULL DEFAULT ''  COMMENT '控制者 DID',
    created         VARCHAR(64)  NOT NULL DEFAULT ''  COMMENT '创建时间',
    updated         VARCHAR(64)  NOT NULL DEFAULT ''  COMMENT '最后更新时间',
    active          TINYINT(1)   NOT NULL DEFAULT 1   COMMENT '是否激活',
    cached_at       TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
                                 ON UPDATE CURRENT_TIMESTAMP COMMENT '缓存时间'
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COMMENT='链上 DID 本地镜像缓存（可选加速）';

-- ---------------------------------------------------------------------------
-- 初始化完成提示
-- ---------------------------------------------------------------------------
SELECT 'TDS tds_audit database initialized successfully.' AS status;
