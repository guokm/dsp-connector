-- TDS Market production MVP schema.
-- MySQL 8.x compatible; every column carries COMMENT metadata for deployment pages and DB consoles.

CREATE TABLE IF NOT EXISTS market_account (
  account_id VARCHAR(64) NOT NULL COMMENT '市场账号ID',
  login_name VARCHAR(128) NOT NULL COMMENT '登录名，唯一',
  phone VARCHAR(64) COMMENT '注册手机号',
  email VARCHAR(255) COMMENT '注册邮箱',
  display_name VARCHAR(128) NOT NULL COMMENT '页面展示名称',
  account_type VARCHAR(64) NOT NULL COMMENT '账号类型，PERSONAL或平台/企业类型',
  password_hash VARCHAR(255) COMMENT '密码哈希，演示场景可为空',
  real_name_status VARCHAR(64) NOT NULL DEFAULT 'UNVERIFIED' COMMENT '实名认证状态',
  status VARCHAR(64) NOT NULL DEFAULT 'ACTIVE' COMMENT '账号状态',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (account_id),
  UNIQUE KEY uk_market_account_login_name (login_name)
) COMMENT='数据市场平台账号';

CREATE TABLE IF NOT EXISTS market_session (
  session_id VARCHAR(96) NOT NULL COMMENT '会话ID',
  account_id VARCHAR(64) NOT NULL COMMENT '市场账号ID',
  token_fingerprint VARCHAR(96) NOT NULL COMMENT '会话令牌指纹',
  status VARCHAR(64) NOT NULL COMMENT '会话状态',
  issued_at DATETIME NOT NULL COMMENT '签发时间',
  expires_at DATETIME NOT NULL COMMENT '过期时间',
  PRIMARY KEY (session_id),
  INDEX idx_market_session_account (account_id)
) COMMENT='市场登录会话';

CREATE TABLE IF NOT EXISTS market_subject_context (
  context_id VARCHAR(96) NOT NULL COMMENT '主体上下文ID',
  account_id VARCHAR(64) NOT NULL COMMENT '市场账号ID',
  subject_type VARCHAR(64) NOT NULL COMMENT '主体类型，PERSONAL或ENTERPRISE',
  subject_org_id VARCHAR(96) NOT NULL COMMENT '主体组织或个人主体ID',
  display_name VARCHAR(128) NOT NULL COMMENT '主体展示名称',
  connector_id VARCHAR(96) COMMENT '主体默认Connector ID',
  roles_json JSON NOT NULL COMMENT '主体授权角色JSON数组',
  source_event_id VARCHAR(128) COMMENT '来源授权事件ID',
  status VARCHAR(64) NOT NULL DEFAULT 'ACTIVE' COMMENT '上下文状态',
  PRIMARY KEY (context_id),
  UNIQUE KEY uk_market_subject_context (account_id, subject_type, subject_org_id),
  INDEX idx_market_subject_account (account_id)
) COMMENT='账号可代表的个人或企业主体上下文';

CREATE TABLE IF NOT EXISTS market_current_subject_context (
  account_id VARCHAR(64) NOT NULL COMMENT '市场账号ID',
  context_id VARCHAR(96) NOT NULL COMMENT '当前代表主体上下文ID',
  subject_type VARCHAR(64) NOT NULL COMMENT '主体类型',
  subject_org_id VARCHAR(96) NOT NULL COMMENT '主体组织或个人主体ID',
  display_name VARCHAR(128) NOT NULL COMMENT '主体展示名称',
  connector_id VARCHAR(96) COMMENT '主体默认Connector ID',
  switched_at DATETIME NOT NULL COMMENT '切换时间',
  PRIMARY KEY (account_id)
) COMMENT='账号当前代表主体上下文';

CREATE TABLE IF NOT EXISTS market_membership (
  membership_id BIGINT NOT NULL AUTO_INCREMENT COMMENT '成员关系自增主键',
  account_id VARCHAR(64) NOT NULL COMMENT '市场账号ID',
  org_id VARCHAR(96) NOT NULL COMMENT '组织或个人主体ID',
  member_type VARCHAR(64) NOT NULL COMMENT '成员类型',
  source VARCHAR(64) NOT NULL COMMENT '成员来源',
  status VARCHAR(64) NOT NULL COMMENT '成员关系状态',
  source_event_id VARCHAR(128) COMMENT '来源授权事件ID',
  joined_at DATETIME NOT NULL COMMENT '加入时间',
  PRIMARY KEY (membership_id),
  UNIQUE KEY uk_market_membership_event (source_event_id),
  INDEX idx_market_membership_org (org_id)
) COMMENT='账号与组织的成员关系';

CREATE TABLE IF NOT EXISTS market_connector (
  connector_id VARCHAR(96) NOT NULL COMMENT 'Connector ID',
  connector_name VARCHAR(255) NOT NULL COMMENT 'Connector名称',
  owner_org_id VARCHAR(96) NOT NULL COMMENT '所属组织ID',
  owner_org_name VARCHAR(255) NOT NULL COMMENT '所属组织名称',
  participant_id VARCHAR(128) NOT NULL COMMENT '数据空间参与方ID',
  connector_did VARCHAR(255) NOT NULL COMMENT 'Connector DID',
  protocol_address VARCHAR(512) COMMENT 'DSP协议地址',
  management_base_url VARCHAR(512) COMMENT '管理面基础地址',
  deployment_mode VARCHAR(64) NOT NULL COMMENT '部署模式',
  capabilities_json JSON NOT NULL COMMENT '能力标签JSON数组',
  health_status VARCHAR(64) NOT NULL COMMENT '健康状态',
  trust_status VARCHAR(64) NOT NULL COMMENT '可信验证状态',
  status VARCHAR(64) NOT NULL COMMENT '业务状态',
  last_heartbeat_at DATETIME COMMENT '最近心跳时间',
  last_catalog_synced_at DATETIME COMMENT '最近Catalog同步时间',
  PRIMARY KEY (connector_id)
) COMMENT='入驻市场的可信数据空间Connector';

CREATE TABLE IF NOT EXISTS market_listing (
  listing_id VARCHAR(96) NOT NULL COMMENT '市场资产ID',
  source_system VARCHAR(64) NOT NULL DEFAULT 'enterprise-space' COMMENT '来源系统',
  source_tenant_id VARCHAR(96) COMMENT '来源租户ID',
  source_org_id VARCHAR(96) COMMENT '来源组织ID',
  source_asset_draft_id VARCHAR(128) COMMENT '来源资产草稿ID',
  source_publish_order_id VARCHAR(128) COMMENT '来源发布审批单ID',
  asset_version INT NOT NULL DEFAULT 1 COMMENT '资产版本号',
  payload_hash VARCHAR(96) COMMENT '同步载荷哈希',
  global_asset_key VARCHAR(255) NOT NULL COMMENT '全局资产键',
  provider_org_id VARCHAR(96) NOT NULL COMMENT '供给方组织ID',
  provider_org_name VARCHAR(255) NOT NULL COMMENT '供给方组织名称',
  provider_connector_id VARCHAR(96) NOT NULL COMMENT '供给方Connector ID',
  provider_did VARCHAR(255) NOT NULL COMMENT '供给方DID',
  asset_id VARCHAR(128) NOT NULL COMMENT '底座或来源资产ID',
  title VARCHAR(255) NOT NULL COMMENT '资产标题',
  description TEXT COMMENT '资产描述',
  theme_domain VARCHAR(128) COMMENT '主题领域',
  tags_json JSON NOT NULL COMMENT '资产标签JSON数组',
  sensitivity_level VARCHAR(32) COMMENT '敏感级别',
  sample_summary TEXT COMMENT '样例摘要',
  field_summary_json JSON NOT NULL COMMENT '字段摘要JSON数组',
  policy_summary TEXT COMMENT '策略摘要',
  pricing_mode VARCHAR(64) NOT NULL COMMENT '计价模式',
  apply_mode VARCHAR(64) NOT NULL COMMENT '申请模式',
  visibility VARCHAR(64) NOT NULL COMMENT '可见性',
  listing_status VARCHAR(64) NOT NULL COMMENT '资产上架状态',
  catalog_synced_at DATETIME NOT NULL COMMENT 'Catalog同步时间',
  PRIMARY KEY (listing_id),
  UNIQUE KEY uk_market_listing_source_version (source_system, source_asset_draft_id, asset_version),
  INDEX idx_market_listing_public (visibility, listing_status)
) COMMENT='数据市场资产名片';

CREATE TABLE IF NOT EXISTS market_listing_sync_record (
  sync_record_id VARCHAR(96) NOT NULL COMMENT '同步记录ID',
  source_event_id VARCHAR(128) NOT NULL COMMENT '来源事件ID',
  schema_version VARCHAR(128) NOT NULL COMMENT '事件协议版本',
  source_system VARCHAR(64) NOT NULL COMMENT '来源系统',
  source_tenant_id VARCHAR(96) NOT NULL COMMENT '来源租户ID',
  source_asset_draft_id VARCHAR(128) COMMENT '来源资产草稿ID',
  source_publish_order_id VARCHAR(128) COMMENT '来源发布审批单ID',
  asset_version INT COMMENT '资产版本号',
  listing_id VARCHAR(96) COMMENT '市场资产ID',
  payload_hash VARCHAR(96) COMMENT '同步载荷哈希',
  sync_status VARCHAR(64) NOT NULL COMMENT '同步处理状态',
  error_message TEXT COMMENT '错误信息',
  received_at DATETIME NOT NULL COMMENT '接收时间',
  processed_at DATETIME COMMENT '处理完成时间',
  PRIMARY KEY (sync_record_id),
  UNIQUE KEY uk_market_listing_sync_event (source_event_id)
) COMMENT='企业协同空间资产同步记录';

CREATE TABLE IF NOT EXISTS market_catalog_snapshot (
  snapshot_id VARCHAR(96) NOT NULL COMMENT 'Catalog快照ID',
  connector_id VARCHAR(96) NOT NULL COMMENT 'Connector ID',
  source_url VARCHAR(512) COMMENT 'Catalog来源URL',
  payload_hash VARCHAR(96) NOT NULL COMMENT 'Catalog载荷哈希',
  sync_status VARCHAR(64) NOT NULL COMMENT '同步状态',
  raw_payload JSON NOT NULL COMMENT 'Catalog原始载荷',
  captured_at DATETIME NOT NULL COMMENT '抓取时间',
  PRIMARY KEY (snapshot_id),
  INDEX idx_market_catalog_snapshot_connector (connector_id, captured_at)
) COMMENT='Connector Catalog原始快照';

CREATE TABLE IF NOT EXISTS market_asset_detail_snapshot (
  listing_id VARCHAR(96) NOT NULL COMMENT '市场资产ID',
  detail_url VARCHAR(512) COMMENT '企业详情页URL',
  detail_api VARCHAR(512) COMMENT '企业详情API',
  sync_status VARCHAR(64) NOT NULL COMMENT '详情同步状态',
  sanitized_sections_json JSON NOT NULL COMMENT '脱敏后的公开详情区块',
  sanitizer_warnings_json JSON NOT NULL COMMENT '脱敏告警',
  error_message TEXT COMMENT '同步失败原因',
  updated_at DATETIME NOT NULL COMMENT '更新时间',
  PRIMARY KEY (listing_id)
) COMMENT='企业资产详情脱敏快照';

CREATE TABLE IF NOT EXISTS market_order (
  order_id VARCHAR(96) NOT NULL COMMENT '市场订单ID',
  listing_id VARCHAR(96) NOT NULL COMMENT '市场资产ID',
  asset_title VARCHAR(255) NOT NULL COMMENT '资产标题快照',
  provider_org_id VARCHAR(96) NOT NULL COMMENT '供给方组织ID',
  provider_connector_id VARCHAR(96) NOT NULL COMMENT '供给方Connector ID',
  consumer_subject_type VARCHAR(64) NOT NULL COMMENT '消费主体类型',
  consumer_org_id VARCHAR(96) NOT NULL COMMENT '消费主体组织或个人主体ID',
  consumer_org_name VARCHAR(255) NOT NULL COMMENT '消费主体名称',
  consumer_connector_id VARCHAR(96) NOT NULL COMMENT '消费方Connector ID',
  applicant_account_id VARCHAR(64) NOT NULL COMMENT '申请人账号ID',
  applicant_name VARCHAR(128) NOT NULL COMMENT '申请人名称',
  usage_purpose TEXT COMMENT '使用目的',
  delivery_mode VARCHAR(64) NOT NULL COMMENT '交付模式',
  approval_status VARCHAR(64) NOT NULL COMMENT '审批状态',
  trust_status VARCHAR(64) NOT NULL COMMENT '可信授权状态',
  exchange_status VARCHAR(64) NOT NULL COMMENT '交换状态',
  billing_status VARCHAR(64) NOT NULL COMMENT '账单状态',
  sts_grant_id VARCHAR(96) COMMENT 'STS授权ID',
  order_request_id VARCHAR(128) COMMENT '订单请求幂等ID',
  created_at DATETIME NOT NULL COMMENT '创建时间',
  updated_at DATETIME NOT NULL COMMENT '更新时间',
  PRIMARY KEY (order_id),
  UNIQUE KEY uk_market_order_request (order_request_id),
  INDEX idx_market_order_account (applicant_account_id)
) COMMENT='市场资产使用订单';

CREATE TABLE IF NOT EXISTS market_order_approval_policy (
  policy_id VARCHAR(96) NOT NULL COMMENT '审批策略ID',
  listing_id VARCHAR(96) NOT NULL COMMENT '市场资产ID',
  provider_org_id VARCHAR(96) NOT NULL COMMENT '供给方组织ID',
  approval_mode VARCHAR(64) NOT NULL COMMENT '审批模式，OPEN或APPROVAL_REQUIRED',
  identity_requirement VARCHAR(128) NOT NULL COMMENT '身份要求',
  approver_type VARCHAR(64) NOT NULL COMMENT '审批方类型',
  status VARCHAR(64) NOT NULL COMMENT '策略状态',
  updated_at DATETIME NOT NULL COMMENT '更新时间',
  PRIMARY KEY (policy_id),
  UNIQUE KEY uk_market_order_policy_listing (listing_id)
) COMMENT='资产使用审批策略';

CREATE TABLE IF NOT EXISTS market_exchange_execution (
  execution_id VARCHAR(96) NOT NULL COMMENT '交换执行ID',
  order_id VARCHAR(96) NOT NULL COMMENT '市场订单ID',
  command_key VARCHAR(128) NOT NULL COMMENT '交换命令幂等键',
  negotiation_id VARCHAR(128) COMMENT '合同协商ID',
  contract_agreement_id VARCHAR(128) COMMENT '合同协议ID',
  transfer_id VARCHAR(128) COMMENT '传输ID',
  provider_connector_id VARCHAR(96) NOT NULL COMMENT '供给方Connector ID',
  consumer_connector_id VARCHAR(96) NOT NULL COMMENT '消费方Connector ID',
  exchange_status VARCHAR(64) NOT NULL COMMENT '交换状态',
  error_message TEXT COMMENT '错误信息',
  started_at DATETIME COMMENT '开始时间',
  completed_at DATETIME COMMENT '完成时间',
  PRIMARY KEY (execution_id),
  UNIQUE KEY uk_market_exchange_order (order_id),
  UNIQUE KEY uk_market_exchange_command (command_key)
) COMMENT='可信数据空间交换执行记录';

CREATE TABLE IF NOT EXISTS market_exchange_status_event (
  event_id VARCHAR(96) NOT NULL COMMENT '交换状态事件ID',
  order_id VARCHAR(96) NOT NULL COMMENT '市场订单ID',
  negotiation_id VARCHAR(128) COMMENT '合同协商ID',
  contract_agreement_id VARCHAR(128) COMMENT '合同协议ID',
  transfer_id VARCHAR(128) COMMENT '传输ID',
  exchange_status VARCHAR(64) NOT NULL COMMENT '交换状态',
  trace_id VARCHAR(128) COMMENT '底座追踪ID',
  signature_verified VARCHAR(32) NOT NULL COMMENT '回调签名校验状态',
  error_message TEXT COMMENT '失败原因',
  event_time DATETIME NOT NULL COMMENT '事件时间',
  PRIMARY KEY (event_id),
  INDEX idx_market_exchange_status_order (order_id, event_time)
) COMMENT='可信空间交换状态事件投影';

CREATE TABLE IF NOT EXISTS market_delivery_record (
  delivery_id VARCHAR(96) NOT NULL COMMENT '交付记录ID',
  delivery_no VARCHAR(96) NOT NULL COMMENT '交付单号',
  order_id VARCHAR(96) NOT NULL COMMENT '市场订单ID',
  listing_id VARCHAR(96) NOT NULL COMMENT '市场资产ID',
  delivery_mode VARCHAR(64) NOT NULL COMMENT '交付模式',
  delivery_status VARCHAR(64) NOT NULL COMMENT '交付状态',
  workspace_url VARCHAR(512) COMMENT '交付工作区入口',
  command_key VARCHAR(128) NOT NULL COMMENT '交付命令幂等键',
  created_at DATETIME NOT NULL COMMENT '创建时间',
  PRIMARY KEY (delivery_id),
  UNIQUE KEY uk_market_delivery_no (delivery_no),
  UNIQUE KEY uk_market_delivery_command (command_key)
) COMMENT='资产交付记录';

CREATE TABLE IF NOT EXISTS market_credential_snapshot (
  credential_id VARCHAR(128) NOT NULL COMMENT '凭证ID',
  subject_type VARCHAR(64) NOT NULL COMMENT '主体类型',
  subject_id VARCHAR(96) NOT NULL COMMENT '主体ID',
  did VARCHAR(255) NOT NULL COMMENT '主体DID',
  credential_type VARCHAR(128) NOT NULL COMMENT '凭证类型',
  issuer_did VARCHAR(255) NOT NULL COMMENT '签发方DID',
  credential_status VARCHAR(64) NOT NULL COMMENT '凭证状态',
  verify_status VARCHAR(64) NOT NULL COMMENT '验证状态',
  issued_at DATETIME NOT NULL COMMENT '签发时间',
  expires_at DATETIME COMMENT '过期时间',
  PRIMARY KEY (credential_id)
) COMMENT='DID/VC凭证快照';

CREATE TABLE IF NOT EXISTS market_org_issuer_authorization (
  authorization_id VARCHAR(96) NOT NULL COMMENT '企业身份颁发授权ID',
  org_id VARCHAR(96) NOT NULL COMMENT '被授权企业组织ID',
  issuer_did VARCHAR(255) NOT NULL COMMENT '企业签发方DID',
  credential_types_json JSON NOT NULL COMMENT '允许签发的凭证类型',
  scopes_json JSON NOT NULL COMMENT '授权范围',
  status VARCHAR(64) NOT NULL COMMENT '授权状态',
  granted_by VARCHAR(64) NOT NULL COMMENT '授权平台账号',
  granted_at DATETIME NOT NULL COMMENT '授权时间',
  revoked_at DATETIME COMMENT '撤销时间',
  PRIMARY KEY (authorization_id),
  UNIQUE KEY uk_market_org_issuer_active (org_id, issuer_did)
) COMMENT='平台授予企业的身份颁发权';

CREATE TABLE IF NOT EXISTS market_subject_credential_binding (
  binding_id VARCHAR(96) NOT NULL COMMENT '主体凭证绑定ID',
  issuer_org_id VARCHAR(96) NOT NULL COMMENT '签发企业组织ID',
  subject_account_id VARCHAR(64) NOT NULL COMMENT '被签发账号ID',
  subject_org_id VARCHAR(96) NOT NULL COMMENT '被签发主体ID',
  subject_did VARCHAR(255) NOT NULL COMMENT '被签发主体DID',
  credential_id VARCHAR(128) NOT NULL COMMENT 'identity-service凭证ID',
  credential_type VARCHAR(128) NOT NULL COMMENT '凭证类型',
  status VARCHAR(64) NOT NULL COMMENT '绑定状态',
  issued_at DATETIME NOT NULL COMMENT '签发时间',
  expires_at DATETIME COMMENT '过期时间',
  PRIMARY KEY (binding_id),
  UNIQUE KEY uk_market_subject_credential (credential_id),
  INDEX idx_market_subject_credential_subject (subject_account_id, subject_org_id)
) COMMENT='企业给用户或主体颁发身份后的绑定投影';

CREATE TABLE IF NOT EXISTS market_sts_grant (
  grant_id VARCHAR(96) NOT NULL COMMENT '市场STS授权ID',
  external_grant_id VARCHAR(128) COMMENT '外部STS授权ID',
  subject_account_id VARCHAR(64) NOT NULL COMMENT '主体账号ID',
  subject_org_id VARCHAR(96) COMMENT '主体组织或个人主体ID',
  connector_id VARCHAR(96) COMMENT '目标Connector ID',
  asset_id VARCHAR(128) COMMENT '资产ID',
  listing_id VARCHAR(96) COMMENT '市场资产ID',
  order_id VARCHAR(96) COMMENT '市场订单ID',
  audience VARCHAR(255) NOT NULL COMMENT '令牌受众',
  scope VARCHAR(255) NOT NULL COMMENT '授权范围',
  token_fingerprint VARCHAR(96) NOT NULL COMMENT '令牌指纹',
  command_key VARCHAR(128) COMMENT '签发命令幂等键',
  status VARCHAR(64) NOT NULL COMMENT '授权状态',
  issued_at DATETIME NOT NULL COMMENT '签发时间',
  expires_at DATETIME NOT NULL COMMENT '过期时间',
  PRIMARY KEY (grant_id),
  UNIQUE KEY uk_market_sts_command (command_key)
) COMMENT='STS授权令牌快照';

CREATE TABLE IF NOT EXISTS market_billing_record (
  billing_id VARCHAR(96) NOT NULL COMMENT '账单记录ID',
  ledger_no VARCHAR(96) NOT NULL COMMENT '账单流水号',
  order_id VARCHAR(96) NOT NULL COMMENT '市场订单ID',
  payer_subject_type VARCHAR(64) NOT NULL COMMENT '付款主体类型',
  payer_org_id VARCHAR(96) NOT NULL COMMENT '付款主体组织或个人主体ID',
  payer_account_id VARCHAR(64) NOT NULL COMMENT '付款账号ID',
  payee_org_id VARCHAR(96) NOT NULL COMMENT '收款组织ID',
  amount DECIMAL(18,2) NOT NULL COMMENT '账单金额',
  currency VARCHAR(16) NOT NULL COMMENT '币种',
  billing_status VARCHAR(64) NOT NULL COMMENT '账单状态',
  wallet_settlement_id VARCHAR(128) COMMENT '钱包结算ID',
  command_key VARCHAR(128) NOT NULL COMMENT '账单命令幂等键',
  created_at DATETIME NOT NULL COMMENT '创建时间',
  PRIMARY KEY (billing_id),
  UNIQUE KEY uk_market_billing_ledger (ledger_no),
  UNIQUE KEY uk_market_billing_command (command_key)
) COMMENT='市场账单镜像';

CREATE TABLE IF NOT EXISTS market_wallet_snapshot (
  snapshot_id VARCHAR(96) NOT NULL COMMENT '钱包快照ID',
  subject_type VARCHAR(64) NOT NULL COMMENT '主体类型',
  subject_id VARCHAR(96) NOT NULL COMMENT '主体ID',
  wallet_id VARCHAR(128) NOT NULL COMMENT '钱包ID',
  wallet_did VARCHAR(255) COMMENT '钱包DID',
  balance VARCHAR(64) NOT NULL COMMENT '余额快照',
  currency VARCHAR(16) NOT NULL COMMENT '币种',
  status VARCHAR(64) NOT NULL COMMENT '钱包状态',
  trace_id VARCHAR(128) COMMENT '底座追踪ID',
  signature_verified VARCHAR(32) NOT NULL COMMENT '签名校验状态',
  captured_at DATETIME NOT NULL COMMENT '快照时间',
  PRIMARY KEY (snapshot_id),
  INDEX idx_market_wallet_snapshot_subject (subject_type, subject_id, captured_at)
) COMMENT='wallet-service钱包快照';

CREATE TABLE IF NOT EXISTS market_settlement_snapshot (
  snapshot_id VARCHAR(96) NOT NULL COMMENT '结算快照ID',
  order_id VARCHAR(96) NOT NULL COMMENT '市场订单ID',
  settlement_id VARCHAR(128) NOT NULL COMMENT 'wallet-service结算ID',
  wallet_id VARCHAR(128) COMMENT '钱包ID',
  amount VARCHAR(64) NOT NULL COMMENT '结算金额',
  currency VARCHAR(16) NOT NULL COMMENT '币种',
  status VARCHAR(64) NOT NULL COMMENT '结算状态',
  trace_id VARCHAR(128) COMMENT '底座追踪ID',
  signature_verified VARCHAR(32) NOT NULL COMMENT '签名校验状态',
  captured_at DATETIME NOT NULL COMMENT '快照时间',
  PRIMARY KEY (snapshot_id),
  INDEX idx_market_settlement_snapshot_order (order_id, captured_at)
) COMMENT='wallet-service结算快照';

CREATE TABLE IF NOT EXISTS market_audit_record (
  audit_id VARCHAR(96) NOT NULL COMMENT '审计记录ID',
  request_id VARCHAR(96) NOT NULL COMMENT '请求ID',
  account_id VARCHAR(64) NOT NULL COMMENT '操作账号ID',
  org_id VARCHAR(96) COMMENT '操作组织或主体ID',
  operation_type VARCHAR(128) NOT NULL COMMENT '操作类型',
  business_type VARCHAR(128) NOT NULL COMMENT '业务类型',
  business_id VARCHAR(128) NOT NULL COMMENT '业务ID',
  result VARCHAR(64) NOT NULL COMMENT '操作结果',
  detail TEXT COMMENT '审计详情',
  created_at DATETIME NOT NULL COMMENT '创建时间',
  PRIMARY KEY (audit_id),
  INDEX idx_market_audit_business (business_type, business_id),
  INDEX idx_market_audit_actor (account_id, org_id)
) COMMENT='市场关键动作审计记录';

CREATE TABLE IF NOT EXISTS market_audit_archive (
  archive_id VARCHAR(96) NOT NULL COMMENT '审计归档ID',
  audit_id VARCHAR(96) NOT NULL COMMENT '审计记录ID',
  previous_hash VARCHAR(128) COMMENT '上一条归档哈希',
  current_hash VARCHAR(128) NOT NULL COMMENT '当前归档哈希',
  archive_status VARCHAR(64) NOT NULL COMMENT '归档状态',
  archived_at DATETIME NOT NULL COMMENT '归档时间',
  PRIMARY KEY (archive_id),
  UNIQUE KEY uk_market_audit_archive_audit (audit_id)
) COMMENT='审计哈希链归档';

CREATE TABLE IF NOT EXISTS market_outbox_event (
  event_id VARCHAR(96) NOT NULL COMMENT 'Outbox事件ID',
  event_type VARCHAR(128) NOT NULL COMMENT '事件类型',
  aggregate_type VARCHAR(128) NOT NULL COMMENT '聚合类型',
  aggregate_id VARCHAR(128) NOT NULL COMMENT '聚合ID',
  command_key VARCHAR(128) NOT NULL COMMENT '命令幂等键',
  payload_json JSON NOT NULL COMMENT '事件载荷JSON',
  status VARCHAR(64) NOT NULL COMMENT '事件状态',
  retry_count INT NOT NULL DEFAULT 0 COMMENT '已重试次数',
  next_retry_at DATETIME COMMENT '下次重试时间',
  error_message TEXT COMMENT '错误信息',
  created_at DATETIME NOT NULL COMMENT '创建时间',
  updated_at DATETIME NOT NULL COMMENT '更新时间',
  PRIMARY KEY (event_id),
  UNIQUE KEY uk_market_outbox_command (command_key)
) COMMENT='市场Outbox事件';

CREATE TABLE IF NOT EXISTS market_retry_task (
  retry_task_id VARCHAR(96) NOT NULL COMMENT '重试任务ID',
  event_id VARCHAR(96) NOT NULL COMMENT '关联事件ID',
  command_key VARCHAR(128) NOT NULL COMMENT '命令幂等键',
  task_type VARCHAR(128) NOT NULL COMMENT '任务类型',
  retry_status VARCHAR(64) NOT NULL COMMENT '重试状态',
  retry_count INT NOT NULL DEFAULT 0 COMMENT '已重试次数',
  error_message TEXT COMMENT '错误信息',
  created_at DATETIME NOT NULL COMMENT '创建时间',
  next_retry_at DATETIME COMMENT '下次重试时间',
  PRIMARY KEY (retry_task_id)
) COMMENT='失败事件重试任务';

CREATE TABLE IF NOT EXISTS market_idempotency_record (
  idempotency_key VARCHAR(160) NOT NULL COMMENT '幂等键',
  business_type VARCHAR(128) NOT NULL COMMENT '业务类型',
  business_id VARCHAR(128) COMMENT '业务ID',
  payload_hash VARCHAR(96) COMMENT '请求载荷哈希',
  result_json JSON COMMENT '处理结果JSON',
  status VARCHAR(64) NOT NULL COMMENT '处理状态',
  created_at DATETIME NOT NULL COMMENT '创建时间',
  updated_at DATETIME NOT NULL COMMENT '更新时间',
  PRIMARY KEY (idempotency_key)
) COMMENT='幂等处理记录';
