-- Tenant registry for internal business units and external partner tenants.
CREATE TABLE IF NOT EXISTS tenant_info (
    tenant_code VARCHAR(64) PRIMARY KEY,
    tenant_name VARCHAR(128) NOT NULL,
    tenant_type VARCHAR(32) NOT NULL,
    identity_source VARCHAR(32) NOT NULL,
    user_count INT NOT NULL DEFAULT 0,
    partner_org_count INT NOT NULL DEFAULT 0,
    active_application_count INT NOT NULL DEFAULT 0,
    status VARCHAR(32) NOT NULL,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL
);

-- Identity providers configured for different tenants and protocols.
CREATE TABLE IF NOT EXISTS identity_provider_config (
    provider_code VARCHAR(64) PRIMARY KEY,
    provider_name VARCHAR(128) NOT NULL,
    protocol_type VARCHAR(32) NOT NULL,
    tenant_code VARCHAR(64) NOT NULL,
    issuer_uri VARCHAR(255),
    client_id VARCHAR(128),
    authorize_path VARCHAR(255),
    user_mapping_rule VARCHAR(128),
    status VARCHAR(32) NOT NULL,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL
);

-- Unified user directory that can represent internal employees and partner users.
CREATE TABLE IF NOT EXISTS user_account (
    user_code VARCHAR(64) PRIMARY KEY,
    username VARCHAR(64) NOT NULL,
    display_name VARCHAR(128) NOT NULL,
    password VARCHAR(128) NOT NULL,
    identity_type VARCHAR(32) NOT NULL,
    default_provider_code VARCHAR(64),
    email VARCHAR(128),
    status VARCHAR(32) NOT NULL,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL
);

-- Tenant membership and role binding table used for strong tenant-level authorization.
CREATE TABLE IF NOT EXISTS user_tenant_membership (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_code VARCHAR(64) NOT NULL,
    tenant_code VARCHAR(64) NOT NULL,
    role_code VARCHAR(64) NOT NULL,
    status VARCHAR(32) NOT NULL,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL
);

-- Session table for portal access tokens so every request can be validated against tenant scope and roles.
CREATE TABLE IF NOT EXISTS portal_login_session (
    session_token VARCHAR(128) PRIMARY KEY,
    user_code VARCHAR(64) NOT NULL,
    username VARCHAR(64) NOT NULL,
    tenant_code VARCHAR(64) NOT NULL,
    provider_code VARCHAR(64) NOT NULL,
    identity_type VARCHAR(32) NOT NULL,
    display_name VARCHAR(128) NOT NULL,
    roles_csv VARCHAR(255) NOT NULL,
    expires_at TIMESTAMP NOT NULL,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL
);

-- Partner organization master data after invitation and onboarding.
CREATE TABLE IF NOT EXISTS partner_org_info (
    org_code VARCHAR(64) PRIMARY KEY,
    tenant_code VARCHAR(64) NOT NULL,
    org_name VARCHAR(128) NOT NULL,
    onboarding_stage VARCHAR(32) NOT NULL,
    trusted_identity_status VARCHAR(32) NOT NULL,
    can_publish_asset BOOLEAN NOT NULL DEFAULT FALSE,
    active_users INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL
);

-- Invitation records used to onboard external partner organizations and admins.
CREATE TABLE IF NOT EXISTS partner_invitation (
    invitation_code VARCHAR(64) PRIMARY KEY,
    tenant_code VARCHAR(64) NOT NULL,
    org_name VARCHAR(128) NOT NULL,
    contact_name VARCHAR(64) NOT NULL,
    contact_email VARCHAR(128) NOT NULL,
    role_code VARCHAR(64) NOT NULL,
    invitation_status VARCHAR(32) NOT NULL,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL
);

-- Asset publishing work orders submitted by internal teams or external partners.
CREATE TABLE IF NOT EXISTS asset_publish_order (
    asset_code VARCHAR(64) PRIMARY KEY,
    tenant_code VARCHAR(64) NOT NULL,
    asset_name VARCHAR(128) NOT NULL,
    asset_type VARCHAR(64) NOT NULL,
    owner_org VARCHAR(128) NOT NULL,
    owner_type VARCHAR(32) NOT NULL,
    delivery_mode VARCHAR(64) NOT NULL,
    consumer_scope VARCHAR(128) NOT NULL,
    description CLOB,
    publish_status VARCHAR(32) NOT NULL,
    approval_status VARCHAR(32) NOT NULL,
    integration_status VARCHAR(64) NOT NULL,
    reviewer VARCHAR(64),
    review_comment VARCHAR(255),
    submitted_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL
);

-- Internal data access requests initiated from the portal.
CREATE TABLE IF NOT EXISTS access_request_order (
    request_code VARCHAR(64) PRIMARY KEY,
    tenant_code VARCHAR(64) NOT NULL,
    asset_name VARCHAR(128) NOT NULL,
    applicant VARCHAR(64) NOT NULL,
    applicant_org VARCHAR(128) NOT NULL,
    usage_purpose VARCHAR(255) NOT NULL,
    approval_status VARCHAR(32) NOT NULL,
    next_action VARCHAR(128) NOT NULL,
    submitted_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL
);

-- Append-only audit events for identity, onboarding, publishing and approval actions.
CREATE TABLE IF NOT EXISTS audit_event (
    event_code VARCHAR(64) PRIMARY KEY,
    tenant_code VARCHAR(64) NOT NULL,
    actor VARCHAR(64) NOT NULL,
    action_name VARCHAR(64) NOT NULL,
    target_type VARCHAR(64) NOT NULL,
    target_code VARCHAR(64) NOT NULL,
    result_status VARCHAR(32) NOT NULL,
    event_time TIMESTAMP NOT NULL
);

-- TDS integration logs to trace approved assets being pushed into the V1.0 trusted data space base.
CREATE TABLE IF NOT EXISTS tds_integration_log (
    integration_code VARCHAR(64) PRIMARY KEY,
    asset_code VARCHAR(64) NOT NULL,
    tenant_code VARCHAR(64) NOT NULL,
    integration_type VARCHAR(32) NOT NULL,
    target_system VARCHAR(64) NOT NULL,
    request_payload CLOB,
    response_payload CLOB,
    integration_status VARCHAR(64) NOT NULL,
    error_message VARCHAR(255),
    integrated_asset_id VARCHAR(128),
    integrated_policy_id VARCHAR(128),
    integrated_contract_id VARCHAR(128),
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL
);
