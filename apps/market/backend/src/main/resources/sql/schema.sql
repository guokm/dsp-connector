-- TDS Market production MVP schema.
-- MySQL 8.x compatible; each table stores first-slice projection/order state with JSON extension columns.

CREATE TABLE IF NOT EXISTS market_account (
  account_id VARCHAR(64) PRIMARY KEY,
  login_name VARCHAR(128) NOT NULL UNIQUE,
  phone VARCHAR(64),
  email VARCHAR(255),
  display_name VARCHAR(128) NOT NULL,
  account_type VARCHAR(64) NOT NULL,
  password_hash VARCHAR(255),
  real_name_status VARCHAR(64) NOT NULL DEFAULT 'UNVERIFIED',
  status VARCHAR(64) NOT NULL DEFAULT 'ACTIVE',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS market_session (
  session_id VARCHAR(96) PRIMARY KEY,
  account_id VARCHAR(64) NOT NULL,
  token_fingerprint VARCHAR(96) NOT NULL,
  status VARCHAR(64) NOT NULL,
  issued_at DATETIME NOT NULL,
  expires_at DATETIME NOT NULL,
  INDEX idx_market_session_account (account_id)
);

CREATE TABLE IF NOT EXISTS market_subject_context (
  context_id VARCHAR(96) PRIMARY KEY,
  account_id VARCHAR(64) NOT NULL,
  subject_type VARCHAR(64) NOT NULL,
  subject_org_id VARCHAR(96) NOT NULL,
  display_name VARCHAR(128) NOT NULL,
  connector_id VARCHAR(96),
  roles_json JSON NOT NULL,
  source_event_id VARCHAR(128),
  status VARCHAR(64) NOT NULL DEFAULT 'ACTIVE',
  UNIQUE KEY uk_market_subject_context (account_id, subject_type, subject_org_id),
  INDEX idx_market_subject_account (account_id)
);

CREATE TABLE IF NOT EXISTS market_membership (
  membership_id BIGINT PRIMARY KEY AUTO_INCREMENT,
  account_id VARCHAR(64) NOT NULL,
  org_id VARCHAR(96) NOT NULL,
  member_type VARCHAR(64) NOT NULL,
  source VARCHAR(64) NOT NULL,
  status VARCHAR(64) NOT NULL,
  source_event_id VARCHAR(128),
  joined_at DATETIME NOT NULL,
  UNIQUE KEY uk_market_membership_event (source_event_id),
  INDEX idx_market_membership_org (org_id)
);

CREATE TABLE IF NOT EXISTS market_connector (
  connector_id VARCHAR(96) PRIMARY KEY,
  connector_name VARCHAR(255) NOT NULL,
  owner_org_id VARCHAR(96) NOT NULL,
  owner_org_name VARCHAR(255) NOT NULL,
  participant_id VARCHAR(128) NOT NULL,
  connector_did VARCHAR(255) NOT NULL,
  protocol_address VARCHAR(512),
  management_base_url VARCHAR(512),
  deployment_mode VARCHAR(64) NOT NULL,
  capabilities_json JSON NOT NULL,
  health_status VARCHAR(64) NOT NULL,
  trust_status VARCHAR(64) NOT NULL,
  status VARCHAR(64) NOT NULL,
  last_heartbeat_at DATETIME,
  last_catalog_synced_at DATETIME
);

CREATE TABLE IF NOT EXISTS market_listing (
  listing_id VARCHAR(96) PRIMARY KEY,
  source_system VARCHAR(64) NOT NULL DEFAULT 'enterprise-space',
  source_tenant_id VARCHAR(96),
  source_org_id VARCHAR(96),
  source_asset_draft_id VARCHAR(128),
  source_publish_order_id VARCHAR(128),
  asset_version INT NOT NULL DEFAULT 1,
  payload_hash VARCHAR(96),
  global_asset_key VARCHAR(255) NOT NULL,
  provider_org_id VARCHAR(96) NOT NULL,
  provider_org_name VARCHAR(255) NOT NULL,
  provider_connector_id VARCHAR(96) NOT NULL,
  provider_did VARCHAR(255) NOT NULL,
  asset_id VARCHAR(128) NOT NULL,
  title VARCHAR(255) NOT NULL,
  description TEXT,
  theme_domain VARCHAR(128),
  tags_json JSON NOT NULL,
  sensitivity_level VARCHAR(32),
  sample_summary TEXT,
  field_summary_json JSON NOT NULL,
  policy_summary TEXT,
  pricing_mode VARCHAR(64) NOT NULL,
  apply_mode VARCHAR(64) NOT NULL,
  visibility VARCHAR(64) NOT NULL,
  listing_status VARCHAR(64) NOT NULL,
  catalog_synced_at DATETIME NOT NULL,
  UNIQUE KEY uk_market_listing_source_version (source_system, source_asset_draft_id, asset_version),
  INDEX idx_market_listing_public (visibility, listing_status)
);

CREATE TABLE IF NOT EXISTS market_listing_sync_record (
  sync_record_id VARCHAR(96) PRIMARY KEY,
  source_event_id VARCHAR(128) NOT NULL UNIQUE,
  schema_version VARCHAR(128) NOT NULL,
  source_system VARCHAR(64) NOT NULL,
  source_tenant_id VARCHAR(96) NOT NULL,
  source_asset_draft_id VARCHAR(128),
  source_publish_order_id VARCHAR(128),
  asset_version INT,
  listing_id VARCHAR(96),
  payload_hash VARCHAR(96),
  sync_status VARCHAR(64) NOT NULL,
  error_message TEXT,
  received_at DATETIME NOT NULL,
  processed_at DATETIME
);

CREATE TABLE IF NOT EXISTS market_order (
  order_id VARCHAR(96) PRIMARY KEY,
  listing_id VARCHAR(96) NOT NULL,
  asset_title VARCHAR(255) NOT NULL,
  provider_org_id VARCHAR(96) NOT NULL,
  provider_connector_id VARCHAR(96) NOT NULL,
  consumer_subject_type VARCHAR(64) NOT NULL,
  consumer_org_id VARCHAR(96) NOT NULL,
  consumer_org_name VARCHAR(255) NOT NULL,
  consumer_connector_id VARCHAR(96) NOT NULL,
  applicant_account_id VARCHAR(64) NOT NULL,
  applicant_name VARCHAR(128) NOT NULL,
  usage_purpose TEXT,
  delivery_mode VARCHAR(64) NOT NULL,
  approval_status VARCHAR(64) NOT NULL,
  trust_status VARCHAR(64) NOT NULL,
  exchange_status VARCHAR(64) NOT NULL,
  billing_status VARCHAR(64) NOT NULL,
  sts_grant_id VARCHAR(96),
  order_request_id VARCHAR(128),
  created_at DATETIME NOT NULL,
  updated_at DATETIME NOT NULL,
  UNIQUE KEY uk_market_order_request (order_request_id),
  INDEX idx_market_order_account (applicant_account_id)
);

CREATE TABLE IF NOT EXISTS market_exchange_execution (
  execution_id VARCHAR(96) PRIMARY KEY,
  order_id VARCHAR(96) NOT NULL UNIQUE,
  command_key VARCHAR(128) NOT NULL UNIQUE,
  negotiation_id VARCHAR(128),
  contract_agreement_id VARCHAR(128),
  transfer_id VARCHAR(128),
  provider_connector_id VARCHAR(96) NOT NULL,
  consumer_connector_id VARCHAR(96) NOT NULL,
  exchange_status VARCHAR(64) NOT NULL,
  error_message TEXT,
  started_at DATETIME,
  completed_at DATETIME
);

CREATE TABLE IF NOT EXISTS market_delivery_record (
  delivery_id VARCHAR(96) PRIMARY KEY,
  delivery_no VARCHAR(96) NOT NULL UNIQUE,
  order_id VARCHAR(96) NOT NULL,
  listing_id VARCHAR(96) NOT NULL,
  delivery_mode VARCHAR(64) NOT NULL,
  delivery_status VARCHAR(64) NOT NULL,
  workspace_url VARCHAR(512),
  command_key VARCHAR(128) NOT NULL UNIQUE,
  created_at DATETIME NOT NULL
);

CREATE TABLE IF NOT EXISTS market_credential_snapshot (
  credential_id VARCHAR(128) PRIMARY KEY,
  subject_type VARCHAR(64) NOT NULL,
  subject_id VARCHAR(96) NOT NULL,
  did VARCHAR(255) NOT NULL,
  credential_type VARCHAR(128) NOT NULL,
  issuer_did VARCHAR(255) NOT NULL,
  credential_status VARCHAR(64) NOT NULL,
  verify_status VARCHAR(64) NOT NULL,
  issued_at DATETIME NOT NULL,
  expires_at DATETIME
);

CREATE TABLE IF NOT EXISTS market_sts_grant (
  grant_id VARCHAR(96) PRIMARY KEY,
  external_grant_id VARCHAR(128),
  subject_account_id VARCHAR(64) NOT NULL,
  subject_org_id VARCHAR(96),
  connector_id VARCHAR(96),
  asset_id VARCHAR(128),
  listing_id VARCHAR(96),
  order_id VARCHAR(96),
  audience VARCHAR(255) NOT NULL,
  scope VARCHAR(255) NOT NULL,
  token_fingerprint VARCHAR(96) NOT NULL,
  command_key VARCHAR(128) UNIQUE,
  status VARCHAR(64) NOT NULL,
  issued_at DATETIME NOT NULL,
  expires_at DATETIME NOT NULL
);

CREATE TABLE IF NOT EXISTS market_billing_record (
  billing_id VARCHAR(96) PRIMARY KEY,
  ledger_no VARCHAR(96) NOT NULL UNIQUE,
  order_id VARCHAR(96) NOT NULL,
  payer_subject_type VARCHAR(64) NOT NULL,
  payer_org_id VARCHAR(96) NOT NULL,
  payer_account_id VARCHAR(64) NOT NULL,
  payee_org_id VARCHAR(96) NOT NULL,
  amount DECIMAL(18,2) NOT NULL,
  currency VARCHAR(16) NOT NULL,
  billing_status VARCHAR(64) NOT NULL,
  wallet_settlement_id VARCHAR(128),
  command_key VARCHAR(128) NOT NULL UNIQUE,
  created_at DATETIME NOT NULL
);

CREATE TABLE IF NOT EXISTS market_audit_record (
  audit_id VARCHAR(96) PRIMARY KEY,
  request_id VARCHAR(96) NOT NULL,
  account_id VARCHAR(64) NOT NULL,
  org_id VARCHAR(96),
  operation_type VARCHAR(128) NOT NULL,
  business_type VARCHAR(128) NOT NULL,
  business_id VARCHAR(128) NOT NULL,
  result VARCHAR(64) NOT NULL,
  detail TEXT,
  created_at DATETIME NOT NULL,
  INDEX idx_market_audit_business (business_type, business_id),
  INDEX idx_market_audit_actor (account_id, org_id)
);

CREATE TABLE IF NOT EXISTS market_outbox_event (
  event_id VARCHAR(96) PRIMARY KEY,
  event_type VARCHAR(128) NOT NULL,
  aggregate_type VARCHAR(128) NOT NULL,
  aggregate_id VARCHAR(128) NOT NULL,
  command_key VARCHAR(128) NOT NULL UNIQUE,
  payload_json JSON NOT NULL,
  status VARCHAR(64) NOT NULL,
  retry_count INT NOT NULL DEFAULT 0,
  next_retry_at DATETIME,
  error_message TEXT,
  created_at DATETIME NOT NULL,
  updated_at DATETIME NOT NULL
);

CREATE TABLE IF NOT EXISTS market_retry_task (
  retry_task_id VARCHAR(96) PRIMARY KEY,
  event_id VARCHAR(96) NOT NULL,
  command_key VARCHAR(128) NOT NULL,
  task_type VARCHAR(128) NOT NULL,
  retry_status VARCHAR(64) NOT NULL,
  retry_count INT NOT NULL DEFAULT 0,
  error_message TEXT,
  created_at DATETIME NOT NULL,
  next_retry_at DATETIME
);

CREATE TABLE IF NOT EXISTS market_idempotency_record (
  idempotency_key VARCHAR(160) PRIMARY KEY,
  business_type VARCHAR(128) NOT NULL,
  business_id VARCHAR(128),
  payload_hash VARCHAR(96),
  result_json JSON,
  status VARCHAR(64) NOT NULL,
  created_at DATETIME NOT NULL,
  updated_at DATETIME NOT NULL
);
