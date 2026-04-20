-- =============================================================================
-- TDS 数据空间连接器 —— MySQL 一体化初始化脚本
-- 覆盖库:
--   1. tds_audit   审计、奖励、业务台账、模板、DID 缓存
--   2. tds_wallet  钱包主档、绑定关系、分账、充值
-- 执行方式:
--   mysql -u root -p < infra/sql/init.sql
-- =============================================================================

SET NAMES utf8mb4;

CREATE DATABASE IF NOT EXISTS tds_audit
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_unicode_ci;

CREATE DATABASE IF NOT EXISTS tds_wallet
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_unicode_ci;

-- =============================================================================
-- 一、tds_audit
-- =============================================================================
USE tds_audit;

-- ---------------------------------------------------------------------------
-- 表1: audit_log  —— 数据传输审计日志（对应 AuditLog.java）
-- ---------------------------------------------------------------------------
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
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COMMENT='数据传输审计日志';

-- ---------------------------------------------------------------------------
-- 表2: token_ledger  —— Token 激励台账
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS token_ledger (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '自增主键',
    reward_id VARCHAR(256) NOT NULL COMMENT '奖励业务幂等键',
    contract_id VARCHAR(256) NOT NULL COMMENT 'EDC Contract Agreement ID',
    node_address VARCHAR(64) NOT NULL DEFAULT '' COMMENT '链上节点地址（0x...）',
    node_did VARCHAR(256) NOT NULL DEFAULT '' COMMENT '节点 DID',
    reward_amount BIGINT NOT NULL DEFAULT 0 COMMENT 'TDST 奖励数量（整数，无 decimals）',
    data_size_bytes BIGINT NOT NULL DEFAULT 0 COMMENT '传输数据字节数',
    tx_hash VARCHAR(1024) NOT NULL DEFAULT '' COMMENT '链上交易 Hash / CHAIN_ERROR:{reason} / LOCAL_ONLY:CHAIN_DISABLED',
    create_time VARCHAR(64) NOT NULL DEFAULT '' COMMENT '记录创建时间（ISO-8601）',
    status VARCHAR(32) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING / CONFIRMED / LOCAL_RECORDED / FAILED',
    UNIQUE KEY uk_reward_id (reward_id),
    INDEX idx_contract_id (contract_id),
    INDEX idx_node_address (node_address),
    INDEX idx_status (status),
    INDEX idx_create_time (create_time)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COMMENT='Token 激励台账';

-- ---------------------------------------------------------------------------
-- 表3: platform_usage_ledger  —— 平台业务发布/使用/分账台账
-- ---------------------------------------------------------------------------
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
    data_size_bytes BIGINT NOT NULL DEFAULT 0 COMMENT '传输总字节数',
    transfer_status VARCHAR(32) NOT NULL DEFAULT 'REQUESTED' COMMENT 'REQUESTED / LOCAL_RECORDED / CHAIN_CONFIRMED / CHAIN_FAILED / TRANSFER_FAILED',
    reward_status VARCHAR(32) NOT NULL DEFAULT 'NOT_TRIGGERED' COMMENT 'NOT_TRIGGERED / PENDING / CONFIRMED / LOCAL_RECORDED / FAILED',
    reward_amount BIGINT NOT NULL DEFAULT 0 COMMENT '奖励数量',
    reward_tx_hash VARCHAR(1024) NOT NULL DEFAULT '' COMMENT '奖励交易 Hash / CHAIN_ERROR:{reason} / LOCAL_ONLY:CHAIN_DISABLED',
    wallet_user_id VARCHAR(128) NOT NULL DEFAULT '' COMMENT '收款钱包所属平台账号',
    wallet_name VARCHAR(128) NOT NULL DEFAULT '' COMMENT '收款钱包名称',
    wallet_address VARCHAR(128) NOT NULL DEFAULT '' COMMENT '用户钱包链上地址',
    wallet_did VARCHAR(256) NOT NULL DEFAULT '' COMMENT '用户钱包 DID',
    settlement_ratio_bps INT NOT NULL DEFAULT 0 COMMENT '分账比例，单位 basis points，10000=100%',
    settlement_status VARCHAR(32) NOT NULL DEFAULT 'NOT_TRIGGERED' COMMENT 'NOT_TRIGGERED / PENDING / ANCHORED / ANCHOR_FAILED / LOCAL_RECORDED / SKIPPED_*',
    settlement_amount BIGINT NOT NULL DEFAULT 0 COMMENT '分账数量',
    settlement_tx_hash VARCHAR(1024) NOT NULL DEFAULT '' COMMENT '分账链上交易 Hash / CHAIN_ERROR:{reason} / LOCAL_ONLY:CHAIN_DISABLED',
    create_time VARCHAR(64) NOT NULL DEFAULT '' COMMENT '创建时间（ISO-8601）',
    update_time VARCHAR(64) NOT NULL DEFAULT '' COMMENT '更新时间（ISO-8601）',
    UNIQUE KEY uk_transfer_id (transfer_id),
    INDEX idx_contract_id (contract_id),
    INDEX idx_asset_id (asset_id),
    INDEX idx_publisher_user (publisher_user_id),
    INDEX idx_requester_user (requester_user_id),
    INDEX idx_transfer_status (transfer_status),
    INDEX idx_reward_status (reward_status)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COMMENT='平台业务发布、使用与分账台账';

-- ---------------------------------------------------------------------------
-- 表4: exchange_event_log  —— 交换关键事件日志
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS exchange_event_log (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '自增主键',
    event_id VARCHAR(128) NOT NULL COMMENT '事件业务标识',
    phase VARCHAR(32) NOT NULL DEFAULT '' COMMENT 'NEGOTIATION / TRANSFER / REWARD / SETTLEMENT / BUSINESS',
    event_type VARCHAR(64) NOT NULL DEFAULT '' COMMENT '事件类型',
    state VARCHAR(64) NOT NULL DEFAULT '' COMMENT '状态快照',
    message VARCHAR(512) NOT NULL DEFAULT '' COMMENT '事件说明',
    error_detail TEXT COMMENT '错误详情',
    protocol VARCHAR(128) NOT NULL DEFAULT '' COMMENT 'DSP 协议版本',
    negotiation_id VARCHAR(256) NOT NULL DEFAULT '' COMMENT '谈判 ID',
    transfer_id VARCHAR(256) NOT NULL DEFAULT '' COMMENT '传输 ID',
    contract_id VARCHAR(256) NOT NULL DEFAULT '' COMMENT '合同 ID',
    asset_id VARCHAR(256) NOT NULL DEFAULT '' COMMENT '资产 ID',
    local_participant_id VARCHAR(256) NOT NULL DEFAULT '' COMMENT '本端 participantId',
    local_node_did VARCHAR(256) NOT NULL DEFAULT '' COMMENT '本端节点 DID',
    local_connector_role VARCHAR(32) NOT NULL DEFAULT '' COMMENT '本端在该流程中的角色 PROVIDER / CONSUMER',
    counter_party_id VARCHAR(256) NOT NULL DEFAULT '' COMMENT '对端 participantId / DID',
    counter_party_address VARCHAR(1024) NOT NULL DEFAULT '' COMMENT '对端协议地址',
    callback_address VARCHAR(1024) NOT NULL DEFAULT '' COMMENT '回调地址',
    connector_id VARCHAR(128) NOT NULL DEFAULT '' COMMENT '业务 Connector 标识',
    connector_name VARCHAR(128) NOT NULL DEFAULT '' COMMENT '业务 Connector 名称',
    publisher_user_id VARCHAR(128) NOT NULL DEFAULT '' COMMENT '发布账号 ID',
    publisher_org_id VARCHAR(128) NOT NULL DEFAULT '' COMMENT '发布机构 ID',
    owner_dept_id VARCHAR(128) NOT NULL DEFAULT '' COMMENT '归属部门 ID',
    requester_user_id VARCHAR(128) NOT NULL DEFAULT '' COMMENT '使用申请账号 ID',
    requester_org_id VARCHAR(128) NOT NULL DEFAULT '' COMMENT '使用申请机构 ID',
    approval_ticket VARCHAR(256) NOT NULL DEFAULT '' COMMENT '审批单号',
    usage_purpose VARCHAR(256) NOT NULL DEFAULT '' COMMENT '使用目的',
    create_time VARCHAR(64) NOT NULL DEFAULT '' COMMENT '创建时间（ISO-8601）',
    detail_json LONGTEXT COMMENT '补充上下文 JSON',
    UNIQUE KEY uk_event_id (event_id),
    INDEX idx_exchange_negotiation_id (negotiation_id),
    INDEX idx_exchange_transfer_id (transfer_id),
    INDEX idx_exchange_contract_id (contract_id),
    INDEX idx_exchange_asset_id (asset_id),
    INDEX idx_exchange_participant_id (local_participant_id),
    INDEX idx_exchange_phase (phase),
    INDEX idx_exchange_create_time (create_time)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COMMENT='交换关键事件日志';

-- ---------------------------------------------------------------------------
-- 表5: warehouse_query_template  —— 数仓查询模板维护表
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS warehouse_query_template (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '自增主键',
    template_id VARCHAR(128) NOT NULL COMMENT '查询模板 ID',
    display_name VARCHAR(128) NOT NULL DEFAULT '' COMMENT '模板名称',
    description VARCHAR(512) NOT NULL DEFAULT '' COMMENT '模板说明',
    mode VARCHAR(16) NOT NULL DEFAULT 'HTTP' COMMENT '执行模式: HTTP / JDBC',
    endpoint VARCHAR(1024) NOT NULL DEFAULT '' COMMENT 'HTTP URL 或 JDBC URL',
    sql_text TEXT COMMENT 'SQL 模板',
    table_name VARCHAR(256) NOT NULL DEFAULT '' COMMENT '表名白名单',
    http_method VARCHAR(16) NOT NULL DEFAULT 'GET' COMMENT 'HTTP 方法',
    body_template TEXT COMMENT 'HTTP Body 模板',
    headers_json TEXT COMMENT 'HTTP Header JSON',
    file_name VARCHAR(256) NOT NULL DEFAULT '' COMMENT '输出文件名',
    media_type VARCHAR(128) NOT NULL DEFAULT 'text/csv' COMMENT '输出 MIME Type',
    timeout_seconds INT NOT NULL DEFAULT 30 COMMENT '超时时间（秒）',
    fetch_size INT NOT NULL DEFAULT 500 COMMENT 'JDBC 抓取批次',
    node_did VARCHAR(256) NOT NULL DEFAULT '' COMMENT '模板归属节点 DID',
    transfer_type VARCHAR(16) NOT NULL DEFAULT 'OUT' COMMENT '传输方向',
    parameter_example VARCHAR(512) NOT NULL DEFAULT '' COMMENT '参数示例',
    parameter_description VARCHAR(512) NOT NULL DEFAULT '' COMMENT '参数说明',
    enabled TINYINT(1) NOT NULL DEFAULT 1 COMMENT '是否启用',
    create_time VARCHAR(64) NOT NULL DEFAULT '' COMMENT '创建时间（ISO-8601）',
    update_time VARCHAR(64) NOT NULL DEFAULT '' COMMENT '更新时间（ISO-8601）',
    UNIQUE KEY uk_template_id (template_id),
    INDEX idx_mode (mode),
    INDEX idx_enabled (enabled),
    INDEX idx_update_time (update_time)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COMMENT='数仓查询模板维护表';

-- ---------------------------------------------------------------------------
-- 表6: did_cache  —— DID 本地镜像（可选，加速链上 DID 查询）
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS did_cache (
    did VARCHAR(256) NOT NULL PRIMARY KEY COMMENT 'DID 标识符',
    public_key_b64 TEXT COMMENT 'Base64 公钥',
    service_endpoint VARCHAR(512) NOT NULL DEFAULT '' COMMENT '节点 DSP 入口',
    controller VARCHAR(256) NOT NULL DEFAULT '' COMMENT '控制者 DID',
    industry VARCHAR(128) NOT NULL DEFAULT '' COMMENT '所属行业',
    created VARCHAR(64) NOT NULL DEFAULT '' COMMENT '创建时间',
    updated VARCHAR(64) NOT NULL DEFAULT '' COMMENT '最后更新时间',
    active TINYINT(1) NOT NULL DEFAULT 1 COMMENT '是否激活',
    document_json LONGTEXT COMMENT '完整 DID 文档 JSON（含身份字段与凭证快照）',
    cached_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP COMMENT '缓存时间'
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COMMENT='链上 DID 本地镜像缓存（可选加速）';

-- =============================================================================
-- 二、tds_wallet
-- =============================================================================
USE tds_wallet;

-- ---------------------------------------------------------------------------
-- 表7: user_wallet_account  —— 钱包主档
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS user_wallet_account (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '自增主键',
    wallet_user_id VARCHAR(128) NOT NULL COMMENT '钱包所属平台账号 ID',
    wallet_name VARCHAR(128) NOT NULL DEFAULT '' COMMENT '钱包显示名称',
    publisher_user_id VARCHAR(128) NOT NULL DEFAULT '' COMMENT '发布账号 ID',
    publisher_org_id VARCHAR(128) NOT NULL DEFAULT '' COMMENT '发布机构 ID',
    owner_dept_id VARCHAR(128) NOT NULL DEFAULT '' COMMENT '归属部门 ID',
    wallet_address VARCHAR(128) NOT NULL DEFAULT '' COMMENT '链上钱包地址（0x...）',
    wallet_did VARCHAR(256) DEFAULT NULL COMMENT '钱包 DID',
    balance BIGINT NOT NULL DEFAULT 0 COMMENT '钱包累计已分账数量',
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE' COMMENT 'ACTIVE / DISABLED',
    create_time VARCHAR(64) NOT NULL DEFAULT '' COMMENT '创建时间（ISO-8601）',
    update_time VARCHAR(64) NOT NULL DEFAULT '' COMMENT '更新时间（ISO-8601）',
    UNIQUE KEY uk_wallet_user_id (wallet_user_id),
    UNIQUE KEY uk_wallet_did (wallet_did),
    INDEX idx_publisher_user (publisher_user_id),
    INDEX idx_wallet_address (wallet_address),
    INDEX idx_status (status)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COMMENT='钱包主档';

-- ---------------------------------------------------------------------------
-- 表8: wallet_connector_binding  —— 钱包与 Connector 绑定关系
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS wallet_connector_binding (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '自增主键',
    wallet_account_id BIGINT NOT NULL COMMENT '所属钱包主档 ID',
    wallet_user_id VARCHAR(128) NOT NULL COMMENT '钱包所属平台账号 ID',
    wallet_did VARCHAR(256) DEFAULT NULL COMMENT '钱包 DID',
    connector_did VARCHAR(256) DEFAULT NULL COMMENT '绑定的 Connector DID',
    connector_id VARCHAR(128) DEFAULT NULL COMMENT '绑定的 Connector 标识',
    connector_name VARCHAR(128) NOT NULL DEFAULT '' COMMENT '绑定的 Connector 名称',
    settlement_ratio_bps INT NOT NULL DEFAULT 10000 COMMENT '该钱包与该 Connector 关系下的分账比例，10000=100%',
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE' COMMENT 'ACTIVE / DISABLED',
    create_time VARCHAR(64) NOT NULL DEFAULT '' COMMENT '创建时间（ISO-8601）',
    update_time VARCHAR(64) NOT NULL DEFAULT '' COMMENT '更新时间（ISO-8601）',
    UNIQUE KEY uk_wallet_connector_did (wallet_account_id, connector_did),
    UNIQUE KEY uk_wallet_connector_id (wallet_account_id, connector_id),
    INDEX idx_wallet_account_id (wallet_account_id),
    INDEX idx_wallet_user_id (wallet_user_id),
    INDEX idx_wallet_did (wallet_did),
    INDEX idx_connector_did (connector_did),
    INDEX idx_connector_id (connector_id),
    INDEX idx_status (status)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COMMENT='钱包与 Connector 绑定关系';

-- ---------------------------------------------------------------------------
-- 表9: wallet_settlement_ledger  —— 钱包分账流水
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS wallet_settlement_ledger (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '自增主键',
    settlement_id VARCHAR(256) NOT NULL COMMENT '分账业务幂等键',
    transfer_id VARCHAR(256) NOT NULL DEFAULT '' COMMENT 'EDC TransferProcess ID',
    contract_id VARCHAR(256) NOT NULL DEFAULT '' COMMENT 'EDC Contract Agreement ID',
    asset_id VARCHAR(256) NOT NULL DEFAULT '' COMMENT '资产 ID',
    connector_id VARCHAR(128) NOT NULL DEFAULT '' COMMENT '资产发布到的 Connector 标识',
    connector_name VARCHAR(128) NOT NULL DEFAULT '' COMMENT '资产发布到的 Connector 名称',
    provider_node_did VARCHAR(256) NOT NULL DEFAULT '' COMMENT '提供方节点 DID',
    publisher_user_id VARCHAR(128) NOT NULL DEFAULT '' COMMENT '发布账号 ID',
    publisher_org_id VARCHAR(128) NOT NULL DEFAULT '' COMMENT '发布机构 ID',
    owner_dept_id VARCHAR(128) NOT NULL DEFAULT '' COMMENT '归属部门 ID',
    requester_user_id VARCHAR(128) NOT NULL DEFAULT '' COMMENT '使用申请账号 ID',
    requester_org_id VARCHAR(128) NOT NULL DEFAULT '' COMMENT '使用申请机构 ID',
    wallet_user_id VARCHAR(128) NOT NULL DEFAULT '' COMMENT '收款钱包所属平台账号',
    wallet_name VARCHAR(128) NOT NULL DEFAULT '' COMMENT '收款钱包名称',
    wallet_address VARCHAR(128) NOT NULL DEFAULT '' COMMENT '收款钱包链上地址',
    wallet_did VARCHAR(256) NOT NULL DEFAULT '' COMMENT '收款钱包 DID',
    source_reward_id VARCHAR(256) NOT NULL DEFAULT '' COMMENT '来源奖励 ID',
    source_reward_amount BIGINT NOT NULL DEFAULT 0 COMMENT '来源奖励数量',
    settlement_ratio_bps INT NOT NULL DEFAULT 0 COMMENT '分账比例，10000=100%',
    settlement_amount BIGINT NOT NULL DEFAULT 0 COMMENT '分账数量',
    status VARCHAR(32) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING / ANCHORED / ANCHOR_FAILED / LOCAL_RECORDED / SKIPPED_*',
    tx_hash VARCHAR(1024) NOT NULL DEFAULT '' COMMENT '链上分账存证交易 Hash / CHAIN_ERROR:{reason} / LOCAL_ONLY:CHAIN_DISABLED',
    create_time VARCHAR(64) NOT NULL DEFAULT '' COMMENT '创建时间（ISO-8601）',
    update_time VARCHAR(64) NOT NULL DEFAULT '' COMMENT '更新时间（ISO-8601）',
    UNIQUE KEY uk_settlement_id (settlement_id),
    INDEX idx_transfer_id (transfer_id),
    INDEX idx_contract_id (contract_id),
    INDEX idx_wallet_user (wallet_user_id),
    INDEX idx_connector_id (connector_id),
    INDEX idx_status (status)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COMMENT='钱包分账流水';

-- ---------------------------------------------------------------------------
-- 表9: wallet_recharge_ledger  —— 钱包充值流水
-- ---------------------------------------------------------------------------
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
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COMMENT='钱包充值流水';

-- =============================================================================
-- 初始化完成提示
-- =============================================================================
SELECT 'TDS MySQL databases initialized successfully: tds_audit + tds_wallet' AS status;
