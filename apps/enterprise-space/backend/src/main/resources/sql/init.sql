-- 初始化演示数据。
-- 使用 insert ignore 保证重复启动时不会重复写入。

insert ignore into employee_user (
    user_id, tenant_id, tenant_name, org_id, org_name, username, password, display_name, user_type, title, role_codes, status
) values
    ('u-admin-001', 'tenant-platform', '平台租户', 'org-ops', '平台运营中心', 'admin', '123456', '平台管理员', 'INTERNAL', '平台管理员', 'ROLE_PLATFORM_ADMIN,ROLE_APPROVER', 'ACTIVE'),
    ('u-partner-001', 'tenant-partner-a', '伙伴租户 A', 'org-partner-a', '华东供应商联盟', 'partner.admin', '123456', '伙伴管理员', 'PARTNER', '伙伴运营经理', 'ROLE_PARTNER_ADMIN,ROLE_ASSET_PUBLISHER', 'ACTIVE'),
    ('u-applicant-001', 'tenant-platform', '平台租户', 'org-ops', '平台运营中心', 'applicant.xu', '123456', '徐航', 'INTERNAL', '数据申请人', 'ROLE_DATA_APPLICANT', 'ACTIVE');

insert ignore into catalog_asset_cache (
    asset_id, asset_name, theme_domain, provider_name, owner_department, sensitivity_level, status, apply_status, governance_status, description, heat, updated_at
) values
    ('asset-risk-001', '客户经营评分标签', '经营分析', '经营分析中心', '经营分析中心', 'L2-内部敏感', '可申请', 'OPEN', 'ACTIVE', '覆盖客户分层、经营稳定性和复购倾向的综合标签。', 1286, '2026-04-19 09:20:00'),
    ('asset-supply-002', '供应商账期表现', '供应链协同', '供应链运营部', '供应链运营部', 'L2-内部敏感', '审批中', 'APPROVAL_REQUIRED', 'ACTIVE', '按月沉淀供应商账期表现、延迟风险与履约趋势。', 942, '2026-04-18 17:45:00'),
    ('asset-retail-003', '门店交易时段分布', '经营分析', '零售数据中台', '零售数据中台', 'L1-普通', '可申请', 'OPEN', 'ACTIVE', '按门店、时段和渠道统计交易峰谷分布，用于选品与排班分析。', 865, '2026-04-18 16:10:00'),
    ('asset-fraud-004', '联合风控命中画像', '风险控制', '联合风控实验室', '联合风控实验室', 'L3-严格控制', '可申请', 'OPEN', 'ACTIVE', '沉淀黑名单命中、设备异常和团伙关联风险特征。', 753, '2026-04-17 11:30:00');

insert ignore into catalog_asset_field (
    field_id, asset_id, field_name, field_type, classification_level, nullable_flag, description, sort_order
) values
    ('field-risk-001', 'asset-risk-001', 'customer_id', 'VARCHAR(64)', 'L2-内部敏感', 0, '客户唯一标识', 1),
    ('field-risk-002', 'asset-risk-001', 'risk_score', 'DECIMAL(10,2)', 'L2-内部敏感', 0, '综合经营风险评分', 2),
    ('field-risk-003', 'asset-risk-001', 'risk_level', 'VARCHAR(16)', 'L2-内部敏感', 0, '风险等级标签', 3),
    ('field-supply-001', 'asset-supply-002', 'supplier_code', 'VARCHAR(64)', 'L2-内部敏感', 0, '供应商编码', 1),
    ('field-supply-002', 'asset-supply-002', 'payment_days', 'INT', 'L2-内部敏感', 1, '平均账期天数', 2),
    ('field-supply-003', 'asset-supply-002', 'delay_ratio', 'DECIMAL(8,4)', 'L2-内部敏感', 1, '延期履约比例', 3),
    ('field-retail-001', 'asset-retail-003', 'store_id', 'VARCHAR(64)', 'L1-普通', 0, '门店编号', 1),
    ('field-retail-002', 'asset-retail-003', 'trade_hour', 'INT', 'L1-普通', 0, '交易时段', 2),
    ('field-retail-003', 'asset-retail-003', 'trade_amount', 'DECIMAL(18,2)', 'L1-普通', 1, '交易金额', 3),
    ('field-fraud-001', 'asset-fraud-004', 'device_fingerprint', 'VARCHAR(128)', 'L3-严格控制', 0, '设备指纹摘要', 1),
    ('field-fraud-002', 'asset-fraud-004', 'blacklist_hit', 'BOOLEAN', 'L3-严格控制', 0, '黑名单命中标记', 2),
    ('field-fraud-003', 'asset-fraud-004', 'group_association_score', 'DECIMAL(10,2)', 'L3-严格控制', 1, '团伙关联评分', 3);

insert ignore into catalog_policy_contract_template (
    template_id, template_type, template_code, template_name, description, template_content, status, created_by, created_at, updated_at
) values
    ('tpl-policy-standard-internal', 'POLICY', 'POLICY_STANDARD_INTERNAL', '内部授权标准策略', '适用于 L1/L2 目录资产的内部授权和用途约束。', '{"permission":"use","constraint":[{"leftOperand":"purpose","operator":"eq","rightOperand":"authorized-business"}]}', 'ENABLED', '系统初始化', '2026-04-19 09:00:00', '2026-04-19 09:00:00'),
    ('tpl-policy-strict-control', 'POLICY', 'POLICY_STRICT_CONTROL', '严格控制策略', '适用于 L3 高敏资产，要求安全合规终审和短期授权。', '{"permission":"use","constraint":[{"leftOperand":"securityLevel","operator":"eq","rightOperand":"L3"},{"leftOperand":"duration","operator":"lteq","rightOperand":"30d"}]}', 'ENABLED', '系统初始化', '2026-04-19 09:00:00', '2026-04-19 09:00:00'),
    ('tpl-contract-exchange', 'CONTRACT', 'CONTRACT_EXCHANGE_DEFAULT', '一次性交换合同模板', '审批通过后发起合同协商和一次性数据传输。', '{"contractType":"EXCHANGE","policyRef":"POLICY_STANDARD_INTERNAL","transferMode":"PULL"}', 'ENABLED', '系统初始化', '2026-04-19 09:00:00', '2026-04-19 09:00:00'),
    ('tpl-contract-subscription', 'CONTRACT', 'CONTRACT_SUBSCRIPTION_DEFAULT', '周期订阅合同模板', '面向订阅场景，绑定回调端点、调度表达式和重试策略。', '{"contractType":"SUBSCRIPTION","callbackRequired":true,"retryPolicy":"DEFAULT"}', 'ENABLED', '系统初始化', '2026-04-19 09:00:00', '2026-04-19 09:00:00');

update catalog_asset_cache
set owner_department = ifnull(owner_department, provider_name),
    apply_status = ifnull(apply_status, case when status = '可申请' then 'OPEN' when status = '审批中' then 'APPROVAL_REQUIRED' else 'CLOSED' end),
    governance_status = ifnull(governance_status, 'ACTIVE')
where asset_id is not null;

insert ignore into partner_org_info (
    partner_org_id, name, status, color, last_sync_time
) values
    ('partner-org-001', '华东供应商联盟', '身份已校验', '#52C41A', '2026-04-19 09:30:00'),
    ('partner-org-002', '远海物流网络', '待补充资质', '#FAAD14', '2026-04-19 09:30:00'),
    ('partner-org-003', '联合风控实验室', '待发布资产', '#1677FF', '2026-04-19 09:30:00');

update partner_org_info
set tenant_id = 'tenant-partner-a'
where tenant_id is null or tenant_id = '';

insert ignore into asset_publish_order (
    publish_order_no, asset_name, submitter, approval_status, publish_status, updated_at
) values
    ('PUB-20260419-001', '客户经营评分标签', '伙伴管理员', '审批中', '未发布', '2026-04-19 10:30:00'),
    ('PUB-20260418-002', '供应商账期表现', '平台运营', '已通过', '已发布', '2026-04-18 18:20:00'),
    ('PUB-20260417-003', '门店交易时段分布', '平台运营', '已通过', '已发布', '2026-04-17 14:05:00'),
    ('PUB-20260416-004', '联合风控命中画像', '伙伴管理员', '驳回', '未发布', '2026-04-16 16:50:00');

insert ignore into data_application_order (
    application_order_no, asset_name, applicant, approval_status, execution_status, updated_at
) values
    ('APP-20260413-010', '门店交易时段分布', '周敏', '已通过', '交换成功', '2026-04-13 16:00:00'),
    ('APP-20260414-011', '联合风控命中画像', '赵新', '审批中', '未执行', '2026-04-14 15:20:00'),
    ('APP-20260415-012', '供应商账期表现', '王越', '已通过', '交换成功', '2026-04-15 18:35:00'),
    ('APP-20260416-013', '客户经营评分标签', '陈晓岚', '已通过', '交换成功', '2026-04-16 14:50:00'),
    ('APP-20260417-014', '区域销量快照', '李元洲', '补充材料中', '未执行', '2026-04-17 11:40:00'),
    ('APP-20260418-015', '联合风控命中画像', '徐航', '已通过', '交换成功', '2026-04-18 10:25:00'),
    ('APP-20260419-001', '供应商履约画像', '陈晓岚', '审批中', '未执行', '2026-04-19 11:00:00'),
    ('APP-20260418-002', '客户经营评分标签', '李元洲', '已通过', '交换成功', '2026-04-18 17:30:00'),
    ('APP-20260419-003', '区域销量快照', '王越', '补充材料中', '未执行', '2026-04-19 10:40:00');

insert ignore into workflow_task (
    task_id, order_no, asset_name, stage, assignee, priority, created_at
) values
    ('TASK-010', 'APP-20260414-011', '联合风控命中画像', '数据运营审批', '平台管理员', '高', '2026-04-14 15:30:00'),
    ('TASK-011', 'APP-20260417-014', '区域销量快照', '合规补充材料', '平台管理员', '中', '2026-04-17 11:45:00'),
    ('TASK-001', 'APP-20260419-001', '供应商履约画像', '数据运营审批', '平台管理员', '高', '2026-04-19 11:10:00'),
    ('TASK-002', 'APP-20260419-003', '区域销量快照', '合规补充材料', '平台管理员', '中', '2026-04-19 10:40:00');

insert ignore into tenant_info (
    tenant_id, tenant_code, tenant_name, status, contact_name, contact_phone, description
) values
    ('tenant-platform', 'platform', '平台租户', 'ENABLED', '平台管理员', '13800000001', '平台侧统一运营租户'),
    ('tenant-partner-a', 'partner-a', '伙伴租户 A', 'ENABLED', '伙伴管理员', '13800000002', '伙伴机构标准接入租户'),
    ('tenant-research', 'research', '研究院租户', 'DISABLED', '研究院联络人', '13800000003', '预留试点租户');

insert ignore into tenant_department (
    department_id, tenant_id, org_id, department_name, parent_id, leader_name, status
) values
    ('dept-ops-001', 'tenant-platform', 'org-ops', '平台运营部', null, '平台管理员', 'ENABLED'),
    ('dept-risk-001', 'tenant-platform', 'org-ops', '合规风控部', 'dept-ops-001', '赵合规', 'ENABLED'),
    ('dept-partner-001', 'tenant-partner-a', 'org-partner-a', '伙伴经营部', null, '伙伴管理员', 'ENABLED');

insert ignore into role_info (
    role_id, tenant_id, role_code, role_name, data_scope, permission_codes, status
) values
    ('role-001', 'tenant-platform', 'ROLE_PLATFORM_ADMIN', '平台管理员', 'TENANT',
     'MENU_HOME,MENU_CATALOG,MENU_APPLICATION,MENU_PUBLISH,MENU_APPROVAL,MENU_TENANT,MENU_PARTNER,MENU_IDENTITY,MENU_WALLET,MENU_SUBSCRIPTION,MENU_GOVERNANCE,MENU_AUDIT,ACTION_TENANT_MANAGE,ACTION_WORKFLOW_APPROVE,ACTION_WORKFLOW_REJECT,ACTION_WORKFLOW_RETURN,ACTION_WORKFLOW_TRANSFER,ACTION_WORKFLOW_ADDSIGN,ACTION_PARTNER_INVITE,ACTION_PARTNER_MANAGE,ACTION_ASSET_PUBLISH,ACTION_CATALOG_APPLY,ACTION_SUBSCRIPTION_EXECUTE,ACTION_GOVERNANCE_MANAGE,ACTION_TRUST_MANAGE,ACTION_AUDIT_VIEW,ACTION_IDENTITY_REFRESH,ACTION_CREDENTIAL_RENEW,ACTION_WALLET_SYNC,ACTION_WALLET_RECONCILE,ACTION_WALLET_EXPORT,ACTION_SETTLEMENT_REVIEW',
     'ENABLED'),
    ('role-002', 'tenant-platform', 'ROLE_APPROVER', '审批人', 'ORG',
     'MENU_HOME,MENU_APPLICATION,MENU_APPROVAL,MENU_AUDIT,ACTION_WORKFLOW_APPROVE,ACTION_WORKFLOW_REJECT,ACTION_WORKFLOW_RETURN,ACTION_WORKFLOW_TRANSFER,ACTION_WORKFLOW_ADDSIGN,ACTION_AUDIT_VIEW',
     'ENABLED'),
    ('role-003', 'tenant-partner-a', 'ROLE_PARTNER_ADMIN', '伙伴管理员', 'ORG',
     'MENU_HOME,MENU_CATALOG,MENU_APPLICATION,MENU_PUBLISH,MENU_PARTNER,MENU_IDENTITY,MENU_WALLET,MENU_SUBSCRIPTION,ACTION_PARTNER_MANAGE,ACTION_ASSET_PUBLISH,ACTION_CATALOG_APPLY,ACTION_SUBSCRIPTION_EXECUTE,ACTION_IDENTITY_REFRESH,ACTION_CREDENTIAL_RENEW,ACTION_WALLET_SYNC,ACTION_WALLET_RECONCILE,ACTION_WALLET_EXPORT,ACTION_SETTLEMENT_REVIEW',
     'ENABLED'),
    ('role-004', 'tenant-partner-a', 'ROLE_ASSET_PUBLISHER', '资产发布员', 'SELF',
     'MENU_HOME,MENU_PUBLISH,MENU_CATALOG,MENU_IDENTITY,MENU_WALLET,ACTION_ASSET_PUBLISH,ACTION_IDENTITY_REFRESH,ACTION_CREDENTIAL_RENEW,ACTION_WALLET_EXPORT,ACTION_SETTLEMENT_REVIEW',
     'ENABLED'),
    ('role-005', 'tenant-platform', 'ROLE_TENANT_ADMIN', '租户管理员', 'TENANT',
     'MENU_HOME,MENU_TENANT,MENU_AUDIT,ACTION_TENANT_MANAGE,ACTION_AUDIT_VIEW',
     'ENABLED'),
    ('role-006', 'tenant-platform', 'ROLE_DATA_APPLICANT', '数据申请人', 'SELF',
     'MENU_HOME,MENU_CATALOG,MENU_APPLICATION,MENU_IDENTITY,MENU_WALLET,ACTION_CATALOG_APPLY,ACTION_WALLET_EXPORT,ACTION_SETTLEMENT_REVIEW',
     'ENABLED'),
    ('role-007', 'tenant-platform', 'ROLE_GOVERNANCE_MANAGER', '数据治理管理员', 'TENANT',
     'MENU_HOME,MENU_CATALOG,MENU_PUBLISH,MENU_WALLET,MENU_GOVERNANCE,MENU_AUDIT,ACTION_GOVERNANCE_MANAGE,ACTION_ASSET_PUBLISH,ACTION_WALLET_RECONCILE,ACTION_SETTLEMENT_REVIEW,ACTION_AUDIT_VIEW',
     'ENABLED'),
    ('role-008', 'tenant-platform', 'ROLE_TRUST_MANAGER', '可信身份管理员', 'TENANT',
     'MENU_HOME,MENU_PARTNER,MENU_IDENTITY,MENU_GOVERNANCE,MENU_AUDIT,ACTION_TRUST_MANAGE,ACTION_PARTNER_MANAGE,ACTION_IDENTITY_REFRESH,ACTION_CREDENTIAL_RENEW,ACTION_AUDIT_VIEW',
     'ENABLED'),
    ('role-009', 'tenant-platform', 'ROLE_SUBSCRIPTION_OPERATOR', '订阅运营员', 'ORG',
     'MENU_HOME,MENU_CATALOG,MENU_SUBSCRIPTION,MENU_AUDIT,ACTION_SUBSCRIPTION_EXECUTE,ACTION_AUDIT_VIEW',
     'ENABLED'),
    ('role-010', 'tenant-platform', 'ROLE_AUDITOR', '审计员', 'TENANT',
     'MENU_HOME,MENU_IDENTITY,MENU_WALLET,MENU_AUDIT,ACTION_AUDIT_VIEW',
     'ENABLED'),
    ('role-011', 'tenant-platform', 'ROLE_WALLET_MANAGER', '钱包运营管理员', 'TENANT',
     'MENU_HOME,MENU_PARTNER,MENU_WALLET,MENU_AUDIT,ACTION_PARTNER_MANAGE,ACTION_WALLET_SYNC,ACTION_WALLET_RECONCILE,ACTION_WALLET_EXPORT,ACTION_SETTLEMENT_REVIEW,ACTION_AUDIT_VIEW',
     'ENABLED'),
    ('role-012', 'tenant-platform', 'ROLE_FINANCE_OPERATOR', '财务结算员', 'TENANT',
     'MENU_HOME,MENU_WALLET,MENU_AUDIT,ACTION_WALLET_RECONCILE,ACTION_WALLET_EXPORT,ACTION_SETTLEMENT_REVIEW,ACTION_AUDIT_VIEW',
     'ENABLED');

insert ignore into permission_point (
    permission_code, permission_name, permission_type, route_path, parent_code, sort_order, status
) values
    ('MENU_HOME', '首页工作台', 'MENU', '/home', null, 1, 'ENABLED'),
    ('MENU_CATALOG', '数据目录', 'MENU', '/catalog', null, 2, 'ENABLED'),
    ('MENU_APPLICATION', '数据申请', 'MENU', '/applications', null, 3, 'ENABLED'),
    ('MENU_PUBLISH', '资产发布', 'MENU', '/publish', null, 4, 'ENABLED'),
    ('MENU_APPROVAL', '待我审批', 'MENU', '/approvals', null, 5, 'ENABLED'),
    ('MENU_TENANT', '租户组织', 'MENU', '/tenant', null, 6, 'ENABLED'),
    ('MENU_PARTNER', '伙伴接入', 'MENU', '/partners', null, 7, 'ENABLED'),
    ('MENU_IDENTITY', '我的可信身份', 'MENU', '/identity', null, 8, 'ENABLED'),
    ('MENU_WALLET', '我的钱包', 'MENU', '/wallet', null, 9, 'ENABLED'),
    ('MENU_SUBSCRIPTION', '订阅管理', 'MENU', '/subscriptions', null, 10, 'ENABLED'),
    ('MENU_GOVERNANCE', '治理中心', 'MENU', '/governance', null, 11, 'ENABLED'),
    ('MENU_AUDIT', '审计中心', 'MENU', '/audit', null, 12, 'ENABLED'),
    ('ACTION_TENANT_MANAGE', '维护租户组织', 'BUTTON', null, 'MENU_TENANT', 100, 'ENABLED'),
    ('ACTION_WORKFLOW_APPROVE', '审批通过', 'BUTTON', null, 'MENU_APPROVAL', 101, 'ENABLED'),
    ('ACTION_WORKFLOW_REJECT', '审批驳回', 'BUTTON', null, 'MENU_APPROVAL', 102, 'ENABLED'),
    ('ACTION_WORKFLOW_RETURN', '补充材料', 'BUTTON', null, 'MENU_APPROVAL', 103, 'ENABLED'),
    ('ACTION_WORKFLOW_TRANSFER', '转办任务', 'BUTTON', null, 'MENU_APPROVAL', 104, 'ENABLED'),
    ('ACTION_WORKFLOW_ADDSIGN', '加签任务', 'BUTTON', null, 'MENU_APPROVAL', 105, 'ENABLED'),
    ('ACTION_PARTNER_INVITE', '发起伙伴邀请', 'BUTTON', null, 'MENU_PARTNER', 106, 'ENABLED'),
    ('ACTION_SUBSCRIPTION_EXECUTE', '立即执行订阅', 'BUTTON', null, 'MENU_SUBSCRIPTION', 107, 'ENABLED'),
    ('ACTION_PARTNER_MANAGE', '维护伙伴信息', 'BUTTON', null, 'MENU_PARTNER', 108, 'ENABLED'),
    ('ACTION_ASSET_PUBLISH', '提交资产发布', 'BUTTON', null, 'MENU_PUBLISH', 109, 'ENABLED'),
    ('ACTION_CATALOG_APPLY', '提交数据申请', 'BUTTON', null, 'MENU_APPLICATION', 110, 'ENABLED'),
    ('ACTION_GOVERNANCE_MANAGE', '维护目录治理', 'BUTTON', null, 'MENU_GOVERNANCE', 111, 'ENABLED'),
    ('ACTION_TRUST_MANAGE', '维护可信身份', 'BUTTON', null, 'MENU_GOVERNANCE', 112, 'ENABLED'),
    ('ACTION_AUDIT_VIEW', '查看审计记录', 'BUTTON', null, 'MENU_AUDIT', 113, 'ENABLED'),
    ('ACTION_IDENTITY_REFRESH', '刷新可信身份', 'BUTTON', null, 'MENU_IDENTITY', 114, 'ENABLED'),
    ('ACTION_CREDENTIAL_RENEW', '申请凭证续期', 'BUTTON', null, 'MENU_IDENTITY', 115, 'ENABLED'),
    ('ACTION_WALLET_SYNC', '同步钱包', 'BUTTON', null, 'MENU_WALLET', 116, 'ENABLED'),
    ('ACTION_WALLET_RECONCILE', '执行钱包对账', 'BUTTON', null, 'MENU_WALLET', 117, 'ENABLED'),
    ('ACTION_WALLET_EXPORT', '导出钱包台账', 'BUTTON', null, 'MENU_WALLET', 118, 'ENABLED'),
    ('ACTION_SETTLEMENT_REVIEW', '申请结算复核', 'BUTTON', null, 'MENU_WALLET', 119, 'ENABLED'),
    ('ACTION_WALLET_STATEMENT', '生成钱包账单', 'BUTTON', null, 'MENU_WALLET', 120, 'ENABLED'),
    ('ACTION_WALLET_APPEAL', '处理结算申诉', 'BUTTON', null, 'MENU_WALLET', 121, 'ENABLED'),
    ('ACTION_WALLET_RULE', '维护结算规则', 'BUTTON', null, 'MENU_WALLET', 122, 'ENABLED');

update role_info
set permission_codes = case role_code
    when 'ROLE_PLATFORM_ADMIN' then 'MENU_HOME,MENU_CATALOG,MENU_APPLICATION,MENU_PUBLISH,MENU_APPROVAL,MENU_TENANT,MENU_PARTNER,MENU_IDENTITY,MENU_WALLET,MENU_SUBSCRIPTION,MENU_GOVERNANCE,MENU_AUDIT,ACTION_TENANT_MANAGE,ACTION_WORKFLOW_APPROVE,ACTION_WORKFLOW_REJECT,ACTION_WORKFLOW_RETURN,ACTION_WORKFLOW_TRANSFER,ACTION_WORKFLOW_ADDSIGN,ACTION_PARTNER_INVITE,ACTION_PARTNER_MANAGE,ACTION_ASSET_PUBLISH,ACTION_CATALOG_APPLY,ACTION_SUBSCRIPTION_EXECUTE,ACTION_GOVERNANCE_MANAGE,ACTION_TRUST_MANAGE,ACTION_AUDIT_VIEW,ACTION_IDENTITY_REFRESH,ACTION_CREDENTIAL_RENEW,ACTION_WALLET_SYNC,ACTION_WALLET_RECONCILE,ACTION_WALLET_EXPORT,ACTION_SETTLEMENT_REVIEW'
    when 'ROLE_APPROVER' then 'MENU_HOME,MENU_APPLICATION,MENU_APPROVAL,MENU_AUDIT,ACTION_WORKFLOW_APPROVE,ACTION_WORKFLOW_REJECT,ACTION_WORKFLOW_RETURN,ACTION_WORKFLOW_TRANSFER,ACTION_WORKFLOW_ADDSIGN,ACTION_AUDIT_VIEW'
    when 'ROLE_PARTNER_ADMIN' then 'MENU_HOME,MENU_CATALOG,MENU_APPLICATION,MENU_PUBLISH,MENU_PARTNER,MENU_IDENTITY,MENU_WALLET,MENU_SUBSCRIPTION,ACTION_PARTNER_MANAGE,ACTION_ASSET_PUBLISH,ACTION_CATALOG_APPLY,ACTION_SUBSCRIPTION_EXECUTE,ACTION_IDENTITY_REFRESH,ACTION_CREDENTIAL_RENEW,ACTION_WALLET_SYNC,ACTION_WALLET_RECONCILE,ACTION_WALLET_EXPORT,ACTION_SETTLEMENT_REVIEW'
    when 'ROLE_ASSET_PUBLISHER' then 'MENU_HOME,MENU_PUBLISH,MENU_CATALOG,MENU_IDENTITY,MENU_WALLET,ACTION_ASSET_PUBLISH,ACTION_IDENTITY_REFRESH,ACTION_CREDENTIAL_RENEW,ACTION_WALLET_EXPORT,ACTION_SETTLEMENT_REVIEW'
    when 'ROLE_TENANT_ADMIN' then 'MENU_HOME,MENU_TENANT,MENU_AUDIT,ACTION_TENANT_MANAGE,ACTION_AUDIT_VIEW'
    when 'ROLE_DATA_APPLICANT' then 'MENU_HOME,MENU_CATALOG,MENU_APPLICATION,MENU_IDENTITY,MENU_WALLET,ACTION_CATALOG_APPLY,ACTION_WALLET_EXPORT,ACTION_SETTLEMENT_REVIEW'
    when 'ROLE_GOVERNANCE_MANAGER' then 'MENU_HOME,MENU_CATALOG,MENU_PUBLISH,MENU_WALLET,MENU_GOVERNANCE,MENU_AUDIT,ACTION_GOVERNANCE_MANAGE,ACTION_ASSET_PUBLISH,ACTION_WALLET_RECONCILE,ACTION_SETTLEMENT_REVIEW,ACTION_AUDIT_VIEW'
    when 'ROLE_TRUST_MANAGER' then 'MENU_HOME,MENU_PARTNER,MENU_IDENTITY,MENU_GOVERNANCE,MENU_AUDIT,ACTION_TRUST_MANAGE,ACTION_PARTNER_MANAGE,ACTION_IDENTITY_REFRESH,ACTION_CREDENTIAL_RENEW,ACTION_AUDIT_VIEW'
    when 'ROLE_SUBSCRIPTION_OPERATOR' then 'MENU_HOME,MENU_CATALOG,MENU_SUBSCRIPTION,MENU_AUDIT,ACTION_SUBSCRIPTION_EXECUTE,ACTION_AUDIT_VIEW'
    when 'ROLE_AUDITOR' then 'MENU_HOME,MENU_IDENTITY,MENU_WALLET,MENU_AUDIT,ACTION_AUDIT_VIEW'
    when 'ROLE_WALLET_MANAGER' then 'MENU_HOME,MENU_PARTNER,MENU_WALLET,MENU_AUDIT,ACTION_PARTNER_MANAGE,ACTION_WALLET_SYNC,ACTION_WALLET_RECONCILE,ACTION_WALLET_EXPORT,ACTION_SETTLEMENT_REVIEW,ACTION_AUDIT_VIEW'
    when 'ROLE_FINANCE_OPERATOR' then 'MENU_HOME,MENU_WALLET,MENU_AUDIT,ACTION_WALLET_RECONCILE,ACTION_WALLET_EXPORT,ACTION_SETTLEMENT_REVIEW,ACTION_AUDIT_VIEW'
    else permission_codes
end
where role_code in (
    'ROLE_PLATFORM_ADMIN',
    'ROLE_APPROVER',
    'ROLE_PARTNER_ADMIN',
    'ROLE_ASSET_PUBLISHER',
    'ROLE_TENANT_ADMIN',
    'ROLE_DATA_APPLICANT',
    'ROLE_GOVERNANCE_MANAGER',
    'ROLE_TRUST_MANAGER',
    'ROLE_SUBSCRIPTION_OPERATOR',
    'ROLE_AUDITOR',
    'ROLE_WALLET_MANAGER',
    'ROLE_FINANCE_OPERATOR'
);

update role_info
set permission_codes = case
    when locate('ACTION_WALLET_STATEMENT', permission_codes) > 0 then permission_codes
    else concat(permission_codes, ',ACTION_WALLET_STATEMENT,ACTION_WALLET_APPEAL,ACTION_WALLET_RULE')
end
where role_code in ('ROLE_PLATFORM_ADMIN', 'ROLE_PARTNER_ADMIN', 'ROLE_GOVERNANCE_MANAGER', 'ROLE_WALLET_MANAGER', 'ROLE_FINANCE_OPERATOR');

update permission_point
set sort_order = 12
where permission_code = 'MENU_AUDIT';

update permission_point
set sort_order = case permission_code
    when 'MENU_IDENTITY' then 8
    when 'MENU_WALLET' then 9
    when 'MENU_SUBSCRIPTION' then 10
    when 'MENU_GOVERNANCE' then 11
    when 'MENU_AUDIT' then 12
    else sort_order
end
where permission_code in ('MENU_IDENTITY', 'MENU_WALLET', 'MENU_SUBSCRIPTION', 'MENU_GOVERNANCE', 'MENU_AUDIT');

insert ignore into user_role_rel (
    user_id, role_code
) values
    ('u-admin-001', 'ROLE_PLATFORM_ADMIN'),
    ('u-admin-001', 'ROLE_APPROVER'),
    ('u-applicant-001', 'ROLE_DATA_APPLICANT'),
    ('u-partner-001', 'ROLE_PARTNER_ADMIN'),
    ('u-partner-001', 'ROLE_ASSET_PUBLISHER');

insert ignore into tenant_idp_config (
    idp_code, tenant_id, display_name, idp_type, login_mode, enabled_flag, configuration_summary
) values
    ('idp-local-platform', 'tenant-platform', '平台本地账号', 'LOCAL', 'PASSWORD', 1, '本地账号密码登录'),
    ('idp-oidc-platform', 'tenant-platform', '平台 OIDC', 'OIDC', 'REDIRECT', 1, 'issuer=https://sso.example.com;authorizeUrl=https://sso.example.com/oauth2/v1/authorize;tokenUrl=https://sso.example.com/oauth2/v1/token;userInfoUrl=https://sso.example.com/oauth2/v1/userinfo;clientId=enterprise-space-web;clientSecret=change-me;scope=openid profile email;redirectUri=http://localhost:3000/login/callback'),
    ('idp-oauth-platform', 'tenant-platform', '平台 OAuth2', 'OAUTH2', 'REDIRECT', 1, 'authorizeUrl=https://oauth.example.com/authorize;tokenUrl=https://oauth.example.com/token;userInfoUrl=https://oauth.example.com/userinfo;clientId=enterprise-space-web;clientSecret=change-me;scope=profile email;redirectUri=http://localhost:3000/login/callback'),
    ('idp-ldap-platform', 'tenant-platform', '平台 LDAP', 'LDAP', 'PASSWORD', 0, 'url=ldap://ldap.example.com:389;baseDn=dc=example,dc=com;userDnPattern=uid={username},ou=people,dc=example,dc=com'),
    ('idp-local-partner-a', 'tenant-partner-a', '伙伴本地账号', 'LOCAL', 'PASSWORD', 1, '伙伴租户本地账号登录');

update tenant_idp_config
set configuration_summary = 'issuer=https://sso.example.com;authorizeUrl=https://sso.example.com/oauth2/v1/authorize;tokenUrl=https://sso.example.com/oauth2/v1/token;userInfoUrl=https://sso.example.com/oauth2/v1/userinfo;clientId=enterprise-space-web;clientSecret=change-me;scope=openid profile email;redirectUri=http://localhost:3000/login/callback'
where idp_code = 'idp-oidc-platform';

update tenant_idp_config
set configuration_summary = 'authorizeUrl=https://oauth.example.com/authorize;tokenUrl=https://oauth.example.com/token;userInfoUrl=https://oauth.example.com/userinfo;clientId=enterprise-space-web;clientSecret=change-me;scope=profile email;redirectUri=http://localhost:3000/login/callback'
where idp_code = 'idp-oauth-platform';

update tenant_idp_config
set configuration_summary = 'url=ldap://ldap.example.com:389;baseDn=dc=example,dc=com;userDnPattern=uid={username},ou=people,dc=example,dc=com'
where idp_code = 'idp-ldap-platform';

insert ignore into tenant_application_binding (
    binding_id, tenant_id, app_code, app_name, enabled_flag
) values
    ('app-bind-001', 'tenant-platform', 'enterprise-space', '企业协同空间', 1),
    ('app-bind-002', 'tenant-partner-a', 'enterprise-space', '企业协同空间', 1);

insert ignore into partner_org_certification (
    certification_id, partner_org_id, credit_code, legal_person, certification_status, audit_remark
) values
    ('cert-001', 'partner-org-001', '91310000123456789A', '陈供应', 'APPROVED', '基础资质已校验'),
    ('cert-002', 'partner-org-002', '91310000987654321B', '刘物流', 'PENDING', '待补充物流许可'),
    ('cert-003', 'partner-org-003', '91310000111222333C', '周风控', 'DRAFT', '待提交认证资料');

insert ignore into partner_invitation_record (
    invitation_code, partner_org_id, invited_email, invited_by, status, expire_at, accepted_at
) values
    ('invite-001', 'partner-org-001', 'partner-admin@east.example.com', '平台管理员', 'ACCEPTED', '2026-04-30 23:59:59', '2026-04-16 09:20:00'),
    ('invite-002', 'partner-org-002', 'ops@ocean.example.com', '平台管理员', 'SENT', '2026-04-30 23:59:59', null);

update partner_invitation_record
set tenant_id = 'tenant-partner-a'
where tenant_id is null or tenant_id = '';

insert ignore into partner_user_account (
    partner_user_id, partner_org_id, tenant_id, username, password, display_name, role_codes, status
) values
    ('pu-001', 'partner-org-001', 'tenant-partner-a', 'partner.admin', '123456', '伙伴管理员', 'ROLE_PARTNER_ADMIN,ROLE_ASSET_PUBLISHER', 'ACTIVE'),
    ('pu-002', 'partner-org-001', 'tenant-partner-a', 'partner.ops', '123456', '伙伴运营', 'ROLE_ASSET_PUBLISHER', 'ACTIVE');

insert ignore into catalog_sync_record (
    sync_id, sync_type, sync_status, message, started_at, finished_at
) values
    ('sync-001', 'FULL', 'SUCCESS', '凌晨全量目录同步完成', '2026-04-19 09:18:00', '2026-04-19 09:20:00'),
    ('sync-002', 'INCREMENT', 'SUCCESS', '午间增量同步完成', '2026-04-19 12:00:00', '2026-04-19 12:02:00');

insert ignore into asset_draft (
    draft_id, tenant_id, asset_name, theme_domain, description, delivery_mode, owner_name, status, creator
) values
    ('draft-001', 'tenant-partner-a', '联合补货预测画像', '供应链协同', '结合库存、订单和履约预测下周补货需求。', 'API', '伙伴管理员', 'DRAFT', '伙伴管理员'),
    ('draft-002', 'tenant-platform', '区域销量趋势月报', '经营分析', '沉淀区域维度月报及趋势分析。', 'FILE', '平台管理员', 'PUBLISHED', '平台管理员');

insert ignore into asset_draft_field (
    field_id, draft_id, field_name, field_type, classification_level, nullable_flag, description, sort_order
) values
    ('draft-field-001', 'draft-001', 'sku_code', 'VARCHAR(64)', 'L1-普通', 0, '商品编码', 1),
    ('draft-field-002', 'draft-001', 'predicted_replenishment_qty', 'INT', 'L2-内部敏感', 0, '预测补货数量', 2),
    ('draft-field-003', 'draft-001', 'warehouse_pressure_level', 'VARCHAR(16)', 'L2-内部敏感', 1, '仓储压力等级', 3),
    ('draft-field-004', 'draft-002', 'region_code', 'VARCHAR(32)', 'L1-普通', 0, '区域编码', 1),
    ('draft-field-005', 'draft-002', 'monthly_sales_amount', 'DECIMAL(18,2)', 'L1-普通', 0, '月销量金额', 2),
    ('draft-field-006', 'draft-002', 'month_over_month_ratio', 'DECIMAL(8,4)', 'L1-普通', 1, '环比变化比例', 3);

insert ignore into asset_publish_snapshot (
    snapshot_id, publish_order_no, snapshot_content
) values
    ('snapshot-001', 'PUB-20260419-001', '{"assetName":"客户经营评分标签","themeDomain":"经营分析"}'),
    ('snapshot-002', 'PUB-20260418-002', '{"assetName":"供应商账期表现","themeDomain":"供应链协同"}');

insert ignore into asset_delivery_config (
    config_id, publish_order_no, delivery_type, callback_url, schedule_expression
) values
    ('delivery-001', 'PUB-20260419-001', 'API', 'https://callback.example.com/publish', null),
    ('delivery-002', 'PUB-20260418-002', 'FILE', null, '0 0 * * *');

insert ignore into data_application_item (
    item_id, application_order_no, asset_name, purpose, use_duration, target_system
) values
    ('item-001', 'APP-20260419-001', '供应商履约画像', '供应商履约风险评估', '30天', '供应链风控系统'),
    ('item-002', 'APP-20260418-002', '客户经营评分标签', '客户经营分析', '90天', '经营分析驾驶舱'),
    ('item-003', 'APP-20260419-003', '区域销量快照', '区域销量监控', '7天', '区域经营平台');

insert ignore into application_attachment (
    attachment_id, application_order_no, file_name, file_url, uploaded_by
) values
    ('att-001', 'APP-20260419-001', '履约评估说明.pdf', 'https://files.example.com/att-001.pdf', '陈晓岚'),
    ('att-002', 'APP-20260419-003', '补充材料清单.docx', 'https://files.example.com/att-002.docx', '王越');

insert ignore into application_execution_record (
    execution_id, application_order_no, execution_type, status, receipt_summary, error_message
) values
    ('exec-001', 'APP-20260418-002', 'EXCHANGE', 'SUCCESS', '交换任务已完成，回执编号 receipt-001', null),
    ('exec-002', 'APP-20260418-015', 'EXCHANGE', 'SUCCESS', '交换任务已完成，回执编号 receipt-002', null),
    ('exec-003', 'APP-20260419-001', 'EXCHANGE', 'PENDING', '等待审批结束后发起交换', null);

insert ignore into workflow_template (
    template_code, business_type, template_name, node_definition, status
) values
    ('WF-ASSET-PUBLISH', 'ASSET_PUBLISH', '资产发布审批模板', '资产发布审批', 'ENABLED'),
    ('WF-DATA-APPLICATION', 'DATA_APPLICATION', '数据申请审批模板', '数据运营审批>合规审批', 'ENABLED');

insert ignore into workflow_instance (
    instance_id, business_type, business_id, template_code, current_stage, status, initiator, started_at, finished_at
) values
    ('wf-001', 'DATA_APPLICATION', 'APP-20260419-001', 'WF-DATA-APPLICATION', '数据运营审批', 'IN_PROGRESS', '陈晓岚', '2026-04-19 11:00:00', null),
    ('wf-002', 'ASSET_PUBLISH', 'PUB-20260419-001', 'WF-ASSET-PUBLISH', '资产发布审批', 'IN_PROGRESS', '伙伴管理员', '2026-04-19 10:30:00', null),
    ('wf-003', 'DATA_APPLICATION', 'APP-20260418-002', 'WF-DATA-APPLICATION', '完成', 'APPROVED', '李元洲', '2026-04-18 16:50:00', '2026-04-18 17:20:00');

insert ignore into workflow_action_record (
    action_id, instance_id, task_id, action_type, operator_name, action_comment, target_assignee
) values
    ('action-001', 'wf-003', 'TASK-HIS-001', 'APPROVE', '平台管理员', '审批通过，允许发起交换', null),
    ('action-002', 'wf-003', 'TASK-HIS-002', 'APPROVE', '赵合规', '合规校验完成', null);

insert ignore into subscription_endpoint (
    endpoint_id, endpoint_name, callback_url, secret_key, status
) values
    ('endpoint-001', '经营分析回调', 'https://callback.example.com/analysis', 'secret-001', 'ENABLED'),
    ('endpoint-002', '风控系统回调', 'https://callback.example.com/risk', 'secret-002', 'ENABLED');

insert ignore into subscription_task (
    subscription_task_id, application_order_no, asset_name, endpoint_id, schedule_expression, status, creator, last_execution_at
) values
    ('sub-001', 'APP-20260418-002', '客户经营评分标签', 'endpoint-001', '0 0 * * *', 'RUNNING', '李元洲', '2026-04-19 08:00:00'),
    ('sub-002', 'APP-20260418-015', '联合风控命中画像', 'endpoint-002', '0 */6 * * *', 'PAUSED', '徐航', '2026-04-18 18:00:00');

insert ignore into subscription_delivery_record (
    delivery_id, subscription_task_id, delivery_status, payload_summary, delivered_at
) values
    ('delivery-log-001', 'sub-001', 'SUCCESS', '已推送客户经营评分标签增量数据', '2026-04-19 08:00:00'),
    ('delivery-log-002', 'sub-002', 'FAILED', '风控画像推送失败，等待重试', '2026-04-18 18:00:00');

insert ignore into subscription_callback_log (
    callback_log_id, subscription_task_id, endpoint_id, callback_status, retry_count, response_summary
) values
    ('callback-001', 'sub-001', 'endpoint-001', 'SUCCESS', 0, 'HTTP 200'),
    ('callback-002', 'sub-002', 'endpoint-002', 'FAILED', 1, 'HTTP 500');

insert ignore into login_audit_log (
    tenant_id, username, user_type, success_flag, error_message
) values
    ('tenant-platform', 'admin', 'INTERNAL', 1, null),
    ('tenant-partner-a', 'partner.admin', 'PARTNER', 1, null),
    ('tenant-platform', 'ghost', 'INTERNAL', 0, '账号不存在');

insert ignore into operation_audit_log (
    operation_id, business_type, business_id, operation_name, operator_name, result_status, detail_summary
) values
    ('op-001', 'ASSET_PUBLISH', 'PUB-20260419-001', '提交发布单', '伙伴管理员', 'SUCCESS', '发布单已提交审批'),
    ('op-002', 'DATA_APPLICATION', 'APP-20260419-001', '提交申请单', '陈晓岚', 'SUCCESS', '申请单已进入审批'),
    ('op-003', 'SUBSCRIPTION', 'sub-002', '暂停订阅', '徐航', 'SUCCESS', '订阅已暂停');

insert ignore into integration_audit_log (
    request_id, tenant_id, org_id, user_id, business_type, business_id, integration_target, operation_name, request_summary, response_summary, success_flag, error_message, duration_ms
) values
    ('request-001', 'tenant-platform', 'org-ops', 'u-admin-001', 'CATALOG_SYNC', 'sync-001', 'TDS', 'requestCatalog', 'providerDid=did:tds:provider-a', 'datasetCount=4', 1, null, 821),
    ('request-002', 'tenant-platform', 'org-ops', 'u-admin-001', 'APPLICATION_EXCHANGE', 'APP-20260418-002', 'TDS', 'startDataExchange', 'assetId=asset-risk-001', 'transferId=transfer-001', 1, null, 1052);

insert ignore into notification_record (
    notification_id, recipient, title, content, read_flag
) values
    ('notice-001', '平台管理员', '新的审批待办', '申请单 APP-20260419-001 已进入数据运营审批。', 0),
    ('notice-002', '伙伴管理员', '发布审批处理中', '发布单 PUB-20260419-001 正在等待平台审核。', 0);

-- 回填详细设计新增字段，保证老库升级后也能继续使用。
update asset_publish_order
set tenant_id = case
        when publish_order_no in ('PUB-20260419-001', 'PUB-20260416-004') then 'tenant-partner-a'
        else 'tenant-platform'
    end,
    org_id = case
        when publish_order_no in ('PUB-20260419-001', 'PUB-20260416-004') then 'org-partner-a'
        else 'org-ops'
    end,
    draft_id = case
        when publish_order_no = 'PUB-20260419-001' then 'draft-001'
        when publish_order_no = 'PUB-20260418-002' then 'draft-002'
        else draft_id
    end,
    asset_id = case
        when publish_order_no = 'PUB-20260418-002' then 'asset-supply-002'
        when publish_order_no = 'PUB-20260417-003' then 'asset-retail-003'
        else asset_id
    end,
    policy_id = case
        when publish_order_no = 'PUB-20260418-002' then 'policy-supply-002'
        when publish_order_no = 'PUB-20260417-003' then 'policy-retail-003'
        else policy_id
    end,
    policy_template_id = ifnull(policy_template_id, case
        when asset_name like '%风控%' then 'tpl-policy-strict-control'
        else 'tpl-policy-standard-internal'
    end),
    policy_template_code = ifnull(policy_template_code, case
        when asset_name like '%风控%' then 'POLICY_STRICT_CONTROL'
        else 'POLICY_STANDARD_INTERNAL'
    end),
    contract_template_id = ifnull(contract_template_id, 'tpl-contract-exchange'),
    contract_template_code = ifnull(contract_template_code, 'CONTRACT_EXCHANGE_DEFAULT'),
    contract_definition_ids = case
        when publish_order_no = 'PUB-20260418-002' then '["contract-supply-002"]'
        when publish_order_no = 'PUB-20260417-003' then '["contract-retail-003"]'
        else contract_definition_ids
    end,
    integration_status = case
        when publish_status = '已发布' then 'SUCCESS'
        when approval_status = '驳回' then 'NOT_REQUIRED'
        else 'PENDING'
    end,
    publish_error_message = case
        when publish_order_no = 'PUB-20260416-004' then '审批驳回，未触发底座发布'
        else publish_error_message
    end
where tenant_id is null
   or org_id is null
   or integration_status is null;

update data_application_order
set tenant_id = 'tenant-platform',
    org_id = 'org-ops',
    asset_id = case
        when asset_name like '%经营评分%' then 'asset-risk-001'
        when asset_name like '%账期表现%' then 'asset-supply-002'
        when asset_name like '%销量%' then 'asset-retail-003'
        when asset_name like '%风控%' then 'asset-fraud-004'
        else asset_id
    end,
    execution_type = case
        when application_order_no in ('APP-20260418-002', 'APP-20260418-015') then 'SUBSCRIPTION'
        else ifnull(execution_type, 'EXCHANGE')
    end,
    negotiation_id = case
        when application_order_no in ('APP-20260418-002', 'APP-20260415-012', 'APP-20260416-013', 'APP-20260418-015') then concat('neg-', lower(replace(application_order_no, 'APP-', '')))
        else negotiation_id
    end,
    contract_id = case
        when application_order_no in ('APP-20260418-002', 'APP-20260415-012', 'APP-20260416-013', 'APP-20260418-015') then concat('contract-', lower(replace(application_order_no, 'APP-', '')))
        else contract_id
    end,
    transfer_id = case
        when application_order_no in ('APP-20260418-002', 'APP-20260415-012', 'APP-20260416-013', 'APP-20260418-015') then concat('transfer-', lower(replace(application_order_no, 'APP-', '')))
        else transfer_id
    end,
    subscription_endpoint_id = case
        when application_order_no = 'APP-20260418-002' then 'endpoint-001'
        when application_order_no = 'APP-20260418-015' then 'endpoint-002'
        else subscription_endpoint_id
    end,
    subscription_schedule_expression = case
        when application_order_no = 'APP-20260418-002' then '0 0 * * *'
        when application_order_no = 'APP-20260418-015' then '0 */6 * * *'
        else subscription_schedule_expression
    end,
    subscription_task_id = case
        when application_order_no = 'APP-20260418-002' then 'sub-001'
        when application_order_no = 'APP-20260418-015' then 'sub-002'
        else subscription_task_id
    end,
    trusted_credential_id = case
        when tenant_id = 'tenant-partner-a' then ifnull(trusted_credential_id, 'cred-partner-org-001')
        else trusted_credential_id
    end,
    sts_grant_id = sts_grant_id,
    trust_status = case
        when tenant_id = 'tenant-partner-a' then ifnull(trust_status, 'TRUSTED')
        else ifnull(trust_status, 'IAM_TRUSTED')
    end,
    approval_ticket = case
        when approval_ticket is null then concat('TICKET-', replace(application_order_no, 'APP-', ''))
        else approval_ticket
    end,
    use_start_date = ifnull(use_start_date, '2026-04-01'),
    use_end_date = ifnull(use_end_date, '2026-04-30'),
    data_scope = ifnull(data_scope, '申请资产全量主题字段'),
    execution_message = case
        when execution_status = '交换成功' then '底座交换已完成'
        when execution_status = '未执行' then '等待审批结束后执行'
        else '等待补充材料后继续'
    end
where tenant_id is null
   or execution_type is null
   or approval_ticket is null;

update data_application_item
set approval_ticket = ifnull(approval_ticket, concat('TICKET-', replace(application_order_no, 'APP-', ''))),
    data_scope = ifnull(data_scope, concat(asset_name, ' 核心分析字段')),
    use_start_date = ifnull(use_start_date, '2026-04-01'),
    use_end_date = ifnull(use_end_date, '2026-04-30')
where approval_ticket is null
   or data_scope is null;

update employee_user
set password_algorithm = ifnull(password_algorithm, 'LEGACY_PLAIN'),
    failed_login_count = ifnull(failed_login_count, 0)
where password_algorithm is null
   or failed_login_count is null;

update partner_user_account
set password_algorithm = ifnull(password_algorithm, 'LEGACY_PLAIN'),
    failed_login_count = ifnull(failed_login_count, 0)
where password_algorithm is null
   or failed_login_count is null;

update application_execution_record
set last_sync_at = ifnull(last_sync_at, updated_at)
where last_sync_at is null;

update workflow_task task
join data_application_order app on app.application_order_no = task.order_no
set task.tenant_id = app.tenant_id
where task.order_no like 'APP-%'
  and task.tenant_id is null;

update workflow_task task
join asset_publish_order publish_order on publish_order.publish_order_no = task.order_no
set task.tenant_id = publish_order.tenant_id
where task.order_no like 'PUB-%'
  and task.tenant_id is null;

update workflow_instance instance_table
join data_application_order app on app.application_order_no = instance_table.business_id
set instance_table.tenant_id = app.tenant_id
where instance_table.business_type = 'DATA_APPLICATION'
  and instance_table.tenant_id is null;

update workflow_instance instance_table
join asset_publish_order publish_order on publish_order.publish_order_no = instance_table.business_id
set instance_table.tenant_id = publish_order.tenant_id
where instance_table.business_type = 'ASSET_PUBLISH'
  and instance_table.tenant_id is null;

update subscription_endpoint
set tenant_id = ifnull(tenant_id, 'tenant-platform'),
    creator = ifnull(creator, '平台管理员')
where tenant_id is null
   or creator is null;

update subscription_task task
join data_application_order app on app.application_order_no = task.application_order_no
set task.tenant_id = app.tenant_id
where task.tenant_id is null;

update subscription_delivery_record delivery
join subscription_task task on task.subscription_task_id = delivery.subscription_task_id
set delivery.tenant_id = task.tenant_id,
    delivery.endpoint_id = task.endpoint_id
where delivery.tenant_id is null
   or delivery.endpoint_id is null;

update subscription_callback_log callback_log
join subscription_task task on task.subscription_task_id = callback_log.subscription_task_id
join subscription_endpoint endpoint on endpoint.endpoint_id = callback_log.endpoint_id
set callback_log.tenant_id = task.tenant_id,
    callback_log.callback_url = endpoint.callback_url,
    callback_log.event_id = case
        when callback_log.event_id is null or callback_log.signature_algorithm = 'LEGACY-SEED'
            then concat('event-', left(sha2(callback_log.callback_log_id, 256), 8))
        else callback_log.event_id
    end,
    callback_log.idempotency_key = case
        when callback_log.idempotency_key is null or callback_log.signature_algorithm = 'LEGACY-SEED'
            then concat('sub-callback-', left(sha2(concat(callback_log.callback_log_id, ':', callback_log.subscription_task_id), 256), 24))
        else callback_log.idempotency_key
    end,
    callback_log.signature_algorithm = ifnull(callback_log.signature_algorithm, 'LEGACY-SEED'),
    callback_log.signature_value = case
        when callback_log.signature_value is null or callback_log.signature_algorithm = 'LEGACY-SEED'
            then left(sha2(concat(callback_log.callback_log_id, ':', ifnull(endpoint.secret_key, '')), 256), 64)
        else callback_log.signature_value
    end,
    callback_log.request_headers_summary = case
        when callback_log.request_headers_summary is null or callback_log.signature_algorithm = 'LEGACY-SEED'
            then concat('eventId=', concat('event-', left(sha2(callback_log.callback_log_id, 256), 8)), '; idempotencyKey=', concat('sub-callback-', left(sha2(concat(callback_log.callback_log_id, ':', callback_log.subscription_task_id), 256), 24)), '; algorithm=LEGACY-SEED')
        else callback_log.request_headers_summary
    end,
    callback_log.updated_at = callback_log.created_at,
    callback_log.last_retry_at = case
        when callback_log.retry_count > 0 then callback_log.created_at
        else callback_log.last_retry_at
    end,
    callback_log.next_retry_at = case
        when callback_log.callback_status = 'FAILED' then date_add(callback_log.created_at, interval 5 minute)
        else callback_log.next_retry_at
    end
where callback_log.tenant_id is null
   or callback_log.callback_url is null
   or callback_log.event_id is null
   or callback_log.idempotency_key is null
   or callback_log.signature_algorithm = 'LEGACY-SEED';

update partner_org_info
set participant_id = case partner_org_id
        when 'partner-org-001' then 'participant-partner-org-001'
        else participant_id
    end,
    did = case partner_org_id
        when 'partner-org-001' then 'did:tds:partner-org-001'
        else did
    end,
    identity_status = case partner_org_id
        when 'partner-org-001' then 'SYNCED'
        when 'partner-org-002' then 'PENDING'
        when 'partner-org-003' then 'PENDING'
        else identity_status
    end,
    wallet_user_id = case partner_org_id
        when 'partner-org-001' then 'wallet-partner-org-001'
        else wallet_user_id
    end,
    wallet_status = case partner_org_id
        when 'partner-org-001' then 'READY'
        when 'partner-org-002' then 'PENDING'
        when 'partner-org-003' then 'PENDING'
        else wallet_status
    end,
    settlement_ratio_bps = ifnull(settlement_ratio_bps, 10000)
where partner_org_id in ('partner-org-001', 'partner-org-002', 'partner-org-003');

update partner_org_certification
set credential_id = case partner_org_id
        when 'partner-org-001' then 'cred-partner-org-001'
        else credential_id
    end,
    issuer_did = case partner_org_id
        when 'partner-org-001' then 'did:tds:provider-node'
        else issuer_did
    end
where partner_org_id in ('partner-org-001', 'partner-org-002', 'partner-org-003');

insert ignore into trusted_issuer_registry (
    issuer_id, issuer_did, issuer_name, trust_status, supported_credential_types, last_check_status, last_check_message, last_checked_at
) values
    ('issuer-provider-node', 'did:tds:provider-node', 'TDS Identity Issuer', 'TRUSTED', 'PartnerOrganizationCredential,DataSpaceParticipantCredential', 'READY', '初始化可信签发方', now());

insert ignore into trusted_identity_credential (
    credential_id, identity_id, partner_org_id, participant_id, did, issuer_did, issuer_name,
    credential_type, vc_format, credential_status, credential_hash, issued_at, expiration_date,
    verify_status, raw_summary
) values
    ('cred-partner-org-001', 'identity-partner-org-001', 'partner-org-001', 'participant-partner-org-001',
     'did:tds:partner-org-001', 'did:tds:provider-node', 'TDS Identity Issuer',
     'PartnerOrganizationCredential', 'JWT_VC', 'ACTIVE', 'init-hash-partner-org-001',
     '2026-04-20T00:00:00', '2027-04-20T00:00:00', 'VALID', '初始化伙伴可信身份凭证');

-- 回填数据执行治理、质量检查和血缘摘要，保证目录资产从“能看”升级到“能管、能验、能追溯”。
update catalog_asset_cache
set masking_strategy = case
        when sensitivity_level like '%L3%' then ifnull(masking_strategy, 'MASK_STRICT')
        when sensitivity_level like '%L2%' then ifnull(masking_strategy, 'MASK_SENSITIVE')
        else ifnull(masking_strategy, 'NONE')
    end,
    watermark_enabled = case
        when watermark_enabled is null or watermark_enabled = 0 then 1
        else watermark_enabled
    end,
    lineage_summary = ifnull(lineage_summary, concat(provider_name, ' -> 企业协同空间 -> 业务申请/订阅执行')),
    quality_rule_summary = ifnull(quality_rule_summary, '字段完整率>=95%;敏感字段需脱敏;交换结果需水印追踪'),
    quality_status = ifnull(quality_status, 'PASS'),
    quality_score = ifnull(quality_score, case when sensitivity_level like '%L3%' then 90 else 96 end),
    quality_checked_at = ifnull(quality_checked_at, now()),
    governance_message = ifnull(governance_message, '生产基线治理规则已初始化')
where asset_id is not null;

insert ignore into sts_access_grant (
    grant_id, partner_org_id, credential_id, subject_did, audience, scope,
    token_hash, token_fingerprint, dcp_proof_id, dcp_proof_status, dcp_proof_summary,
    status, issued_at, expires_at
) values
    ('grant-demo-001', 'partner-org-001', 'cred-partner-org-001', 'did:tds:partner-org-001',
     'tds-catalog-api', 'catalog:read application:create',
     left(sha2('grant-demo-001-token', 256), 128), left(sha2('grant-demo-001-token', 256), 16),
     'dcp-demo-001', 'BOUND', 'credential=cred-partner-org-001;subjectDid=did:tds:partner-org-001;audience=tds-catalog-api',
     'ACTIVE', now(), date_add(now(), interval 1 hour));

update sts_access_grant
set dcp_proof_id = ifnull(dcp_proof_id, concat('dcp-', left(sha2(concat(credential_id, ':', grant_id), 256), 12))),
    dcp_proof_status = ifnull(dcp_proof_status, 'BOUND'),
    dcp_proof_summary = ifnull(dcp_proof_summary, concat('credential=', credential_id, ';subjectDid=', subject_did, ';audience=', audience))
where grant_id is not null;

insert ignore into wallet_settlement_record (
    settlement_record_id, business_type, business_id, partner_org_id, wallet_user_id,
    settlement_id, settlement_status, reward_status, amount, currency,
    bill_period, reconciliation_status, reconciliation_message, reconciled_at, error_message
) values
    ('settle-demo-001', 'SUBSCRIPTION', 'sub-001', 'partner-org-001', 'wallet-partner-org-001',
     'wallet-settle-001', 'SETTLED', 'REWARDED', 1200.00, 'POINT',
     date_format(now(), '%Y%m'), 'MATCHED', '初始化台账与钱包状态一致', now(), null),
    ('settle-demo-002', 'APPLICATION_EXCHANGE', 'APP-20260418-015', 'partner-org-001', 'wallet-partner-org-001',
     'wallet-settle-002', 'FAILED', 'PENDING_RETRY', 300.00, 'POINT',
     date_format(now(), '%Y%m'), 'EXCEPTION', '初始化异常样例，用于对账复核演示', now(), '钱包奖励接口返回超时');

update wallet_settlement_record
set bill_period = ifnull(bill_period, date_format(ifnull(updated_at, now()), '%Y%m')),
    reconciliation_status = ifnull(reconciliation_status, case
        when settlement_status in ('SETTLED', 'SUCCESS', 'RECORDED') then 'MATCHED'
        else 'EXCEPTION'
    end),
    reconciliation_message = ifnull(reconciliation_message, case
        when settlement_status in ('SETTLED', 'SUCCESS', 'RECORDED') then '本地台账与钱包状态一致'
        else concat('结算状态异常，需人工复核：', ifnull(error_message, '-'))
    end),
    reconciled_at = ifnull(reconciled_at, updated_at)
where settlement_record_id is not null;

insert ignore into wallet_settlement_rule (
    rule_id, partner_org_id, subject_type, currency, bill_cycle,
    settlement_ratio_bps, min_settlement_amount, auto_reconcile_flag, multi_currency_flag,
    status, effective_from, effective_to, updated_by
) values
    ('rule-demo-point-monthly', 'partner-org-001', 'PARTNER_ORG', 'POINT', 'MONTHLY',
     10000, 0.00, 1, 0, 'ENABLED', date_format(now(), '%Y-%m-01'), null, '系统初始化');

insert ignore into wallet_billing_statement (
    statement_id, statement_no, partner_org_id, wallet_user_id, subject_type,
    bill_period, bill_cycle, currency, record_count, total_amount,
    settled_amount, pending_amount, exception_amount, statement_status,
    generated_by, generated_at
) values
    ('stmt-demo-001', concat('BILL-', date_format(now(), '%Y%m'), '-DEMO'), 'partner-org-001', 'wallet-partner-org-001', 'PARTNER_ORG',
     date_format(now(), '%Y%m'), 'MONTHLY', 'POINT', 2, 1500.00,
     1200.00, 0.00, 300.00, 'NEEDS_REVIEW',
     '系统初始化', now());

insert ignore into integration_retry_task (
    retry_task_id, task_type, business_type, business_id, request_payload,
    outbox_event_id, task_status, retry_count, max_retry_count, next_retry_at,
    last_error_message, dead_letter_reason, dead_letter_at
) values
    ('retry-demo-001', 'WALLET_SETTLEMENT_REWARD', 'SUBSCRIPTION', 'sub-002',
     '{"subscriptionTaskId":"sub-002","action":"reward"}',
     'outbox-demo-001', 'PENDING', 1, 5, date_add(now(), interval 2 minute),
     '示例：钱包奖励回调暂不可达', null, null),
    ('retry-demo-002', 'CATALOG_SYNC_TO_TDS', 'CATALOG_ASSET', 'asset-fraud-004',
     '{"assetId":"asset-fraud-004","action":"syncPolicy"}',
     'outbox-demo-002', 'GAVE_UP', 5, 5, null,
     '示例：底座策略发布连续失败', '底座策略发布连续失败，已进入死信队列', now());

update integration_retry_task
set outbox_event_id = ifnull(outbox_event_id, concat('outbox-', left(sha2(retry_task_id, 256), 12))),
    dead_letter_reason = case
        when task_status = 'GAVE_UP' then ifnull(dead_letter_reason, last_error_message)
        else dead_letter_reason
    end,
    dead_letter_at = case
        when task_status = 'GAVE_UP' then ifnull(dead_letter_at, updated_at)
        else dead_letter_at
    end
where retry_task_id is not null;
