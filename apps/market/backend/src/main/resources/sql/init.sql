-- Minimal deterministic seed. Runtime demo data is also seeded by MarketRepository for memory mode.
INSERT INTO market_account(account_id, login_name, phone, email, display_name, account_type, real_name_status, status)
VALUES ('acct-market-admin', 'market-admin', '13800000000', 'admin@tds.market', '平台运营官', 'PLATFORM_OPERATOR', 'VERIFIED', 'ACTIVE')
ON DUPLICATE KEY UPDATE display_name = VALUES(display_name), status = VALUES(status);

INSERT INTO market_account(account_id, login_name, phone, email, display_name, account_type, real_name_status, status)
VALUES ('acct-lisi', 'lisi', '13800000002', 'lisi@example.com', '李四', 'PERSONAL', 'VERIFIED', 'ACTIVE')
ON DUPLICATE KEY UPDATE display_name = VALUES(display_name), status = VALUES(status);

INSERT INTO market_subject_context(context_id, account_id, subject_type, subject_org_id, display_name, connector_id, roles_json, status)
VALUES ('ctx-lisi-personal', 'acct-lisi', 'PERSONAL', 'personal-lisi', '李四个人', 'connector-market-hosted', JSON_ARRAY('PERSONAL_DATA_CONSUMER'), 'ACTIVE')
ON DUPLICATE KEY UPDATE display_name = VALUES(display_name), roles_json = VALUES(roles_json), status = VALUES(status);

INSERT INTO market_connector(connector_id, connector_name, owner_org_id, owner_org_name, participant_id, connector_did, protocol_address, management_base_url, deployment_mode, capabilities_json, health_status, trust_status, status, last_heartbeat_at, last_catalog_synced_at)
VALUES ('connector-market-hosted', '市场托管 Consumer Connector', 'org-platform', 'TDS 数据市场平台', 'tds-market-hosted', 'did:tds:connector-market-hosted', 'https://market.example.com/api/protocol/2025-1', 'https://market.internal/api/management', 'HOSTED', JSON_ARRAY('CATALOG', 'NEGOTIATION', 'TRANSFER', 'PERSONAL_DELIVERY'), 'ONLINE', 'VALID', 'ACTIVE', NOW(), NOW())
ON DUPLICATE KEY UPDATE health_status = VALUES(health_status), trust_status = VALUES(trust_status), status = VALUES(status);
