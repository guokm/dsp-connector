-- Seed tenants so the portal can boot with a realistic multi-tenant collaboration layout.
MERGE INTO tenant_info KEY (tenant_code) VALUES
('tenant-hq', '集团总部', 'INTERNAL', 'OIDC', 186, 4, 8, 'ACTIVE', TIMESTAMP '2026-04-18 08:00:00', TIMESTAMP '2026-04-18 08:00:00'),
('tenant-research', '研究院', 'INTERNAL', 'SSO', 57, 2, 4, 'ACTIVE', TIMESTAMP '2026-04-18 08:10:00', TIMESTAMP '2026-04-18 08:10:00'),
('tenant-supply', '供应链协同中心', 'INTERNAL', 'LDAP', 41, 5, 3, 'ACTIVE', TIMESTAMP '2026-04-18 08:15:00', TIMESTAMP '2026-04-18 08:15:00'),
('tenant-partner-a', '星河数据服务商', 'PARTNER', 'Local Account', 12, 1, 2, 'ONBOARDING', TIMESTAMP '2026-04-18 08:20:00', TIMESTAMP '2026-04-18 08:20:00'),
('tenant-partner-b', '云岚产业联盟', 'PARTNER', 'OAuth2', 23, 1, 2, 'ACTIVE', TIMESTAMP '2026-04-18 08:25:00', TIMESTAMP '2026-04-18 08:25:00');

-- Seed identity providers so the unified identity center can show real protocol options per tenant.
MERGE INTO identity_provider_config KEY (provider_code) VALUES
('tenant-hq-oidc', '集团 OIDC 登录', 'OIDC', 'tenant-hq', 'https://iam.example.com/realms/hq', 'enterprise-space-web', '/protocol/openid-connect/auth', 'department->tenant', 'ACTIVE', TIMESTAMP '2026-04-18 08:00:00', TIMESTAMP '2026-04-18 08:00:00'),
('tenant-research-sso', '研究院 SSO', 'SSO', 'tenant-research', 'https://sso.example.com/research', 'enterprise-space-research', '/oauth2/authorize', 'lab->tenant', 'ACTIVE', TIMESTAMP '2026-04-18 08:05:00', TIMESTAMP '2026-04-18 08:05:00'),
('tenant-supply-ldap', '供应链 LDAP', 'LDAP', 'tenant-supply', 'ldap://ldap.example.com:389/ou=supply,dc=example,dc=com', 'ldap-sync', '/bind', 'group->role', 'ACTIVE', TIMESTAMP '2026-04-18 08:10:00', TIMESTAMP '2026-04-18 08:10:00'),
('tenant-partner-a-local', '伙伴本地账号', 'Local Account', 'tenant-partner-a', 'local://tenant-partner-a', 'partner-local', '/local/login', 'manual', 'ACTIVE', TIMESTAMP '2026-04-18 08:15:00', TIMESTAMP '2026-04-18 08:15:00'),
('tenant-partner-b-oauth2', '伙伴 OAuth2', 'OAuth2', 'tenant-partner-b', 'https://partner.example.com/oauth2', 'partner-collab', '/authorize', 'partnerOrg->tenant', 'ACTIVE', TIMESTAMP '2026-04-18 08:20:00', TIMESTAMP '2026-04-18 08:20:00');

-- Seed users for internal staff, operators and external partner publishers.
MERGE INTO user_account KEY (user_code) VALUES
('user-hq-admin', 'employee.admin', '总部平台管理员', 'mock-password', 'EMPLOYEE', 'tenant-hq-oidc', 'admin@tds.example.com', 'ACTIVE', TIMESTAMP '2026-04-18 08:20:00', TIMESTAMP '2026-04-18 08:20:00'),
('user-research-analyst', 'employee.user', '研究院分析师', 'mock-password', 'EMPLOYEE', 'tenant-research-sso', 'analyst@tds.example.com', 'ACTIVE', TIMESTAMP '2026-04-18 08:25:00', TIMESTAMP '2026-04-18 08:25:00'),
('user-partner-publisher', 'partner.publisher', '外部伙伴发布人', 'mock-password', 'PARTNER', 'tenant-partner-a-local', 'publisher@partner-a.example.com', 'ACTIVE', TIMESTAMP '2026-04-18 08:30:00', TIMESTAMP '2026-04-18 08:30:00'),
('user-supply-ops', 'supply.operator', '供应链运营', 'mock-password', 'EMPLOYEE', 'tenant-supply-ldap', 'supply@tds.example.com', 'ACTIVE', TIMESTAMP '2026-04-18 08:35:00', TIMESTAMP '2026-04-18 08:35:00');

-- Seed tenant memberships and roles to enforce tenant-aware access control.
MERGE INTO user_tenant_membership KEY (id) VALUES
(1, 'user-hq-admin', 'tenant-hq', 'PLATFORM_OPERATOR', 'ACTIVE', TIMESTAMP '2026-04-18 08:40:00', TIMESTAMP '2026-04-18 08:40:00'),
(2, 'user-hq-admin', 'tenant-hq', 'ASSET_REVIEWER', 'ACTIVE', TIMESTAMP '2026-04-18 08:40:00', TIMESTAMP '2026-04-18 08:40:00'),
(3, 'user-hq-admin', 'tenant-hq', 'TENANT_ADMIN', 'ACTIVE', TIMESTAMP '2026-04-18 08:40:00', TIMESTAMP '2026-04-18 08:40:00'),
(4, 'user-research-analyst', 'tenant-research', 'EMPLOYEE_USER', 'ACTIVE', TIMESTAMP '2026-04-18 08:45:00', TIMESTAMP '2026-04-18 08:45:00'),
(5, 'user-research-analyst', 'tenant-research', 'ACCESS_REQUESTOR', 'ACTIVE', TIMESTAMP '2026-04-18 08:45:00', TIMESTAMP '2026-04-18 08:45:00'),
(6, 'user-partner-publisher', 'tenant-partner-a', 'PARTNER_PUBLISHER', 'ACTIVE', TIMESTAMP '2026-04-18 08:50:00', TIMESTAMP '2026-04-18 08:50:00'),
(7, 'user-partner-publisher', 'tenant-partner-a', 'PARTNER_ADMIN', 'ACTIVE', TIMESTAMP '2026-04-18 08:50:00', TIMESTAMP '2026-04-18 08:50:00'),
(8, 'user-supply-ops', 'tenant-supply', 'TENANT_ADMIN', 'ACTIVE', TIMESTAMP '2026-04-18 08:55:00', TIMESTAMP '2026-04-18 08:55:00'),
(9, 'user-supply-ops', 'tenant-supply', 'INTERNAL_PUBLISHER', 'ACTIVE', TIMESTAMP '2026-04-18 08:55:00', TIMESTAMP '2026-04-18 08:55:00');

-- Seed partner organizations to cover invited, onboarding and active collaboration states.
MERGE INTO partner_org_info KEY (org_code) VALUES
('partner-org-a', 'tenant-partner-a', '星河数据服务商', '资料审核中', 'VC_PENDING', TRUE, 12, TIMESTAMP '2026-04-18 09:00:00', TIMESTAMP '2026-04-18 09:00:00'),
('partner-org-b', 'tenant-partner-b', '云岚产业联盟', '已完成入驻', 'ACTIVE', TRUE, 23, TIMESTAMP '2026-04-18 09:10:00', TIMESTAMP '2026-04-18 09:10:00'),
('partner-org-c', 'tenant-hq', '北城运营中心', '待发起邀请', 'NOT_STARTED', FALSE, 0, TIMESTAMP '2026-04-18 09:20:00', TIMESTAMP '2026-04-18 09:20:00');

-- Seed invitation history for partner onboarding demonstration.
MERGE INTO partner_invitation KEY (invitation_code) VALUES
('invite-001', 'tenant-hq', '北城运营中心', '周峻', 'zhoujun@example.com', 'PARTNER_ADMIN', 'PENDING', TIMESTAMP '2026-04-18 09:20:00', TIMESTAMP '2026-04-18 09:20:00');

-- Seed publishing work orders across multiple tenants.
MERGE INTO asset_publish_order KEY (asset_code) VALUES
('asset-001', 'tenant-hq', '工业设备运行画像', '结构化数据', '集团总部', 'EMPLOYEE', 'API', '内部可申请', '已上链锚定', 'PUBLISHED', 'APPROVED', 'TDS_REGISTERED', '平台运营', '已上链锚定', TIMESTAMP '2026-04-18 09:30:00', TIMESTAMP '2026-04-18 09:30:00'),
('asset-002', 'tenant-partner-b', '供应链履约监测日报', '报表数据', '云岚产业联盟', 'PARTNER', '离线包', '指定合作方', '待运营复核', 'APPROVAL_PENDING', 'UNDER_REVIEW', 'TDS_INTEGRATION_PENDING', '平台运营', '待运营复核', TIMESTAMP '2026-04-19 10:00:00', TIMESTAMP '2026-04-19 10:00:00'),
('asset-003', 'tenant-partner-a', '碳排放审计明细', '主题数据集', '星河数据服务商', 'PARTNER', 'SQL 模板', '平台运营审核后开放', '待提交审批', 'DRAFT', 'PENDING_APPROVAL', 'TDS_INTEGRATION_PENDING', '租户管理员', '待提交审批', TIMESTAMP '2026-04-17 15:20:00', TIMESTAMP '2026-04-17 15:20:00');

-- Seed internal access requests for approval and consumption scenarios.
MERGE INTO access_request_order KEY (request_code) VALUES
('req-1001', 'tenant-hq', '工业设备运行画像', '李晓峰', '集团总部', '设备预测性维护分析', 'APPROVED', '等待底座发起协商', TIMESTAMP '2026-04-18 09:20:00', TIMESTAMP '2026-04-18 09:20:00'),
('req-1002', 'tenant-research', '供应链履约监测日报', '王雨晴', '研究院', '供应链韧性研究', 'UNDER_REVIEW', '部门审批人处理', TIMESTAMP '2026-04-19 10:05:00', TIMESTAMP '2026-04-19 10:05:00'),
('req-1003', 'tenant-partner-a', '碳排放审计明细', '赵璟', '星河数据服务商', '联合治理试点', 'NEED_MORE_INFO', '补充用途与数据范围', TIMESTAMP '2026-04-19 11:45:00', TIMESTAMP '2026-04-19 11:45:00');

-- Seed initial audit events so the audit center is non-empty on first boot.
MERGE INTO audit_event KEY (event_code) VALUES
('evt-001', 'tenant-hq', '平台管理员', 'TENANT_BOOTSTRAP', 'TENANT', 'tenant-hq', 'SUCCESS', TIMESTAMP '2026-04-18 08:30:00'),
('evt-002', 'tenant-partner-a', '租户管理员', 'ASSET_DRAFT_CREATED', 'ASSET', 'asset-003', 'SUCCESS', TIMESTAMP '2026-04-17 15:20:00');

-- Seed an integration log entry so the TDS integration center has history even before new approvals happen.
MERGE INTO tds_integration_log KEY (integration_code) VALUES
('itg-001', 'asset-001', 'tenant-hq', 'ASSET_PUBLISH', 'TDS_BASE', '{"assetCode":"asset-001"}', '{"integrationStatus":"TDS_REGISTERED"}', 'TDS_REGISTERED', '', 'asset-asset-001', 'policy-asset-001', 'contract-asset-001', TIMESTAMP '2026-04-18 09:35:00', TIMESTAMP '2026-04-18 09:35:00');
