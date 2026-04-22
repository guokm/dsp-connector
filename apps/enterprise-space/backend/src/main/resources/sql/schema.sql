-- 企业协同空间核心表结构。
-- 当前阶段先覆盖登录、目录、发布单、申请单、审批待办、会话和集成日志。

create table if not exists employee_user (
    id bigint primary key auto_increment comment '主键',
    user_id varchar(64) not null comment '用户编号',
    tenant_id varchar(64) not null comment '租户编号',
    tenant_name varchar(128) not null comment '租户名称',
    org_id varchar(64) not null comment '组织编号',
    org_name varchar(128) not null comment '组织名称',
    username varchar(64) not null comment '登录账号',
    password varchar(128) not null comment '登录密码哈希',
    password_algorithm varchar(32) not null default 'LEGACY_PLAIN' comment '密码算法',
    failed_login_count int not null default 0 comment '连续失败登录次数',
    locked_until datetime null comment '账号锁定截止时间',
    password_updated_at datetime null comment '密码更新时间',
    display_name varchar(64) not null comment '展示名称',
    user_type varchar(32) not null comment '用户类型',
    title varchar(64) not null comment '岗位名称',
    role_codes varchar(255) not null comment '角色编码集合',
    status varchar(32) not null default 'ACTIVE' comment '状态',
    created_at datetime not null default current_timestamp comment '创建时间',
    updated_at datetime not null default current_timestamp on update current_timestamp comment '更新时间',
    unique key uk_employee_user_user_id (user_id),
    unique key uk_employee_user_login (tenant_id, username, user_type)
) comment='企业用户表';

create table if not exists catalog_asset_cache (
    id bigint primary key auto_increment comment '主键',
    asset_id varchar(64) not null comment '资产编号',
    asset_name varchar(128) not null comment '资产名称',
    theme_domain varchar(64) not null comment '主题域',
    provider_name varchar(128) not null comment '提供方名称',
    owner_department varchar(128) null comment '资产责任部门',
    sensitivity_level varchar(64) not null comment '敏感级别',
    status varchar(32) not null comment '资产状态',
    apply_status varchar(32) null comment '可申请状态',
    governance_status varchar(32) null comment '治理状态',
    governance_message varchar(512) null comment '治理说明',
    last_governed_by varchar(64) null comment '最近治理人',
    last_governed_at datetime null comment '最近治理时间',
    masking_strategy varchar(64) null comment '脱敏策略',
    watermark_enabled tinyint(1) not null default 0 comment '是否启用水印',
    lineage_summary varchar(512) null comment '血缘摘要',
    quality_rule_summary varchar(512) null comment '质量规则摘要',
    quality_status varchar(32) null comment '质量检查状态',
    quality_score int null comment '质量评分',
    quality_checked_at datetime null comment '质量检查时间',
    description varchar(512) not null comment '资产说明',
    heat int not null default 0 comment '热度值',
    updated_at datetime not null comment '更新时间',
    unique key uk_catalog_asset_cache_asset_id (asset_id)
) comment='目录缓存表';

create table if not exists catalog_asset_field (
    id bigint primary key auto_increment comment '主键',
    field_id varchar(64) not null comment '字段编号',
    asset_id varchar(64) not null comment '资产编号',
    field_name varchar(128) not null comment '字段名称',
    field_type varchar(64) not null comment '字段类型',
    classification_level varchar(64) not null comment '字段分级',
    nullable_flag tinyint not null default 1 comment '是否可空',
    description varchar(512) null comment '字段说明',
    sort_order int not null default 0 comment '排序号',
    unique key uk_catalog_asset_field_field_id (field_id),
    key idx_catalog_asset_field_asset_id (asset_id)
) comment='目录字段明细表';

create table if not exists catalog_asset_policy_cache (
    id bigint primary key auto_increment comment '主键',
    policy_id varchar(64) not null comment '策略缓存编号',
    asset_id varchar(64) not null comment '资产编号',
    policy_name varchar(128) not null comment '策略名称',
    policy_value varchar(255) not null comment '策略值',
    policy_description varchar(512) null comment '策略说明',
    policy_raw text null comment '底座原始策略片段',
    updated_at datetime not null default current_timestamp on update current_timestamp comment '更新时间',
    unique key uk_catalog_asset_policy_cache_policy_id (policy_id),
    key idx_catalog_asset_policy_cache_asset_id (asset_id)
) comment='目录策略缓存表';

create table if not exists catalog_asset_governance_record (
    id bigint primary key auto_increment comment '主键',
    record_id varchar(64) not null comment '治理记录编号',
    asset_id varchar(64) not null comment '资产编号',
    asset_name varchar(128) not null comment '资产名称',
    operation varchar(64) not null comment '治理动作',
    from_status varchar(32) null comment '原治理状态',
    to_status varchar(32) not null comment '目标治理状态',
    reason varchar(512) null comment '治理原因',
    operator varchar(64) not null comment '操作人',
    operated_at datetime not null comment '操作时间',
    unique key uk_catalog_governance_record_id (record_id),
    key idx_catalog_governance_asset_id (asset_id)
) comment='目录资产治理记录表';

create table if not exists catalog_policy_contract_template (
    id bigint primary key auto_increment comment '主键',
    template_id varchar(64) not null comment '模板编号',
    template_type varchar(32) not null comment '模板类型：POLICY/CONTRACT',
    template_code varchar(64) not null comment '模板编码',
    template_name varchar(128) not null comment '模板名称',
    description varchar(512) null comment '模板说明',
    template_content text not null comment '模板内容',
    status varchar(32) not null comment '模板状态',
    created_by varchar(64) null comment '创建人',
    created_at datetime not null default current_timestamp comment '创建时间',
    updated_at datetime not null default current_timestamp on update current_timestamp comment '更新时间',
    unique key uk_catalog_template_id (template_id),
    unique key uk_catalog_template_code (template_code)
) comment='目录策略合同模板表';

create table if not exists partner_org_info (
    id bigint primary key auto_increment comment '主键',
    partner_org_id varchar(64) not null comment '伙伴机构编号',
    name varchar(128) not null comment '伙伴机构名称',
    status varchar(64) not null comment '当前状态',
    color varchar(16) not null comment '状态色值',
    last_sync_time datetime not null comment '最近同步时间',
    unique key uk_partner_org_info_partner_org_id (partner_org_id)
) comment='伙伴机构表';

create table if not exists asset_publish_order (
    id bigint primary key auto_increment comment '主键',
    publish_order_no varchar(64) not null comment '发布单号',
    asset_name varchar(128) not null comment '资产名称',
    submitter varchar(64) not null comment '提交人',
    approval_status varchar(32) not null comment '审批状态',
    publish_status varchar(32) not null comment '发布状态',
    policy_template_id varchar(64) null comment '策略模板编号',
    policy_template_code varchar(64) null comment '策略模板编码',
    contract_template_id varchar(64) null comment '合同模板编号',
    contract_template_code varchar(64) null comment '合同模板编码',
    updated_at datetime not null comment '更新时间',
    unique key uk_asset_publish_order_order_no (publish_order_no)
) comment='资产发布单表';

create table if not exists data_application_order (
    id bigint primary key auto_increment comment '主键',
    application_order_no varchar(64) not null comment '申请单号',
    asset_name varchar(128) not null comment '资产名称',
    applicant varchar(64) not null comment '申请人',
    approval_status varchar(32) not null comment '审批状态',
    execution_status varchar(32) not null comment '执行状态',
    updated_at datetime not null comment '更新时间',
    unique key uk_data_application_order_order_no (application_order_no)
) comment='数据申请单表';

create table if not exists workflow_task (
    id bigint primary key auto_increment comment '主键',
    task_id varchar(64) not null comment '任务编号',
    order_no varchar(64) not null comment '关联单号',
    asset_name varchar(128) not null comment '资产名称',
    stage varchar(64) not null comment '审批阶段',
    assignee varchar(64) not null comment '处理人',
    priority varchar(16) not null comment '优先级',
    created_at datetime not null comment '创建时间',
    unique key uk_workflow_task_task_id (task_id)
) comment='审批待办表';

create table if not exists user_session_token (
    id bigint primary key auto_increment comment '主键',
    token varchar(128) not null comment '访问令牌',
    user_id varchar(64) not null comment '用户编号',
    username varchar(64) not null comment '登录账号',
    display_name varchar(64) not null comment '展示名称',
    tenant_id varchar(64) not null comment '租户编号',
    org_id varchar(64) not null comment '组织编号',
    user_type varchar(32) not null comment '用户类型',
    role_codes varchar(255) not null comment '角色编码集合',
    expire_at datetime not null comment '过期时间',
    created_at datetime not null default current_timestamp comment '创建时间',
    unique key uk_user_session_token_token (token)
) comment='用户会话表';

create table if not exists user_refresh_token (
    id bigint primary key auto_increment comment '主键',
    refresh_token varchar(128) not null comment '刷新令牌',
    access_token varchar(128) not null comment '关联访问令牌',
    user_id varchar(64) not null comment '用户编号',
    tenant_id varchar(64) not null comment '租户编号',
    org_id varchar(64) not null comment '组织编号',
    user_type varchar(32) not null comment '用户类型',
    role_codes varchar(255) not null comment '角色编码集合',
    idp_code varchar(64) null comment '身份源编码',
    expire_at datetime not null comment '过期时间',
    revoked_at datetime null comment '吊销时间',
    created_at datetime not null default current_timestamp comment '创建时间',
    unique key uk_user_refresh_token_token (refresh_token),
    key idx_user_refresh_token_access_token (access_token)
) comment='刷新令牌表';

create table if not exists login_ticket (
    id bigint primary key auto_increment comment '主键',
    ticket_no varchar(64) not null comment '登录票据',
    tenant_id varchar(64) not null comment '租户编号',
    tenant_code varchar(64) not null comment '租户编码',
    idp_code varchar(64) not null comment '身份源编码',
    idp_type varchar(32) not null comment '身份源类型',
    user_type varchar(32) not null comment '用户类型',
    redirect_uri varchar(255) null comment '回调地址',
    external_user_code varchar(128) null comment '外部用户编码',
    display_name varchar(128) null comment '外部展示名称',
    org_id varchar(64) null comment '组织编号',
    status varchar(32) not null comment '票据状态',
    expire_at datetime not null comment '过期时间',
    used_at datetime null comment '使用时间',
    created_at datetime not null default current_timestamp comment '创建时间',
    unique key uk_login_ticket_ticket_no (ticket_no)
) comment='登录票据表';

create table if not exists integration_audit_log (
    id bigint primary key auto_increment comment '主键',
    request_id varchar(64) not null comment '请求编号',
    tenant_id varchar(64) null comment '租户编号',
    org_id varchar(64) null comment '组织编号',
    user_id varchar(64) null comment '用户编号',
    business_type varchar(64) not null comment '业务类型',
    business_id varchar(64) null comment '业务编号',
    integration_target varchar(64) not null comment '集成目标',
    operation_name varchar(128) not null comment '操作名称',
    request_summary text null comment '请求摘要',
    response_summary text null comment '响应摘要',
    success_flag tinyint(1) not null comment '是否成功',
    error_message text null comment '错误消息',
    duration_ms bigint not null comment '耗时毫秒',
    created_at datetime not null default current_timestamp comment '创建时间'
) comment='集成日志表';

create table if not exists tenant_info (
    id bigint primary key auto_increment comment '主键',
    tenant_id varchar(64) not null comment '租户编号',
    tenant_code varchar(64) not null comment '租户编码',
    tenant_name varchar(128) not null comment '租户名称',
    status varchar(32) not null default 'ENABLED' comment '状态',
    contact_name varchar(64) null comment '联系人',
    contact_phone varchar(32) null comment '联系电话',
    description varchar(255) null comment '说明',
    created_at datetime not null default current_timestamp comment '创建时间',
    updated_at datetime not null default current_timestamp on update current_timestamp comment '更新时间',
    unique key uk_tenant_info_tenant_id (tenant_id),
    unique key uk_tenant_info_tenant_code (tenant_code)
) comment='租户信息表';

create table if not exists tenant_department (
    id bigint primary key auto_increment comment '主键',
    department_id varchar(64) not null comment '部门编号',
    tenant_id varchar(64) not null comment '租户编号',
    org_id varchar(64) not null comment '组织编号',
    department_name varchar(128) not null comment '部门名称',
    parent_id varchar(64) null comment '上级部门编号',
    leader_name varchar(64) null comment '负责人',
    status varchar(32) not null default 'ENABLED' comment '状态',
    created_at datetime not null default current_timestamp comment '创建时间',
    updated_at datetime not null default current_timestamp on update current_timestamp comment '更新时间',
    unique key uk_tenant_department_department_id (department_id)
) comment='租户部门表';

create table if not exists role_info (
    id bigint primary key auto_increment comment '主键',
    role_id varchar(64) not null comment '角色编号',
    tenant_id varchar(64) not null comment '租户编号',
    role_code varchar(64) not null comment '角色编码',
    role_name varchar(128) not null comment '角色名称',
    data_scope varchar(32) not null comment '数据权限范围',
    permission_codes text null comment '权限点编码集合',
    status varchar(32) not null default 'ENABLED' comment '状态',
    created_at datetime not null default current_timestamp comment '创建时间',
    updated_at datetime not null default current_timestamp on update current_timestamp comment '更新时间',
    unique key uk_role_info_role_id (role_id),
    unique key uk_role_info_role_code (role_code)
) comment='角色信息表';

create table if not exists permission_point (
    id bigint primary key auto_increment comment '主键',
    permission_code varchar(64) not null comment '权限编码',
    permission_name varchar(128) not null comment '权限名称',
    permission_type varchar(32) not null comment '权限类型',
    route_path varchar(128) null comment '前端路由',
    parent_code varchar(64) null comment '父级编码',
    sort_order int not null default 0 comment '排序',
    status varchar(32) not null default 'ENABLED' comment '状态',
    unique key uk_permission_point_code (permission_code)
) comment='权限点表';

create table if not exists user_role_rel (
    id bigint primary key auto_increment comment '主键',
    user_id varchar(64) not null comment '用户编号',
    role_code varchar(64) not null comment '角色编码',
    created_at datetime not null default current_timestamp comment '创建时间'
) comment='用户角色关系表';

create table if not exists tenant_idp_config (
    id bigint primary key auto_increment comment '主键',
    idp_code varchar(64) not null comment '身份源编码',
    tenant_id varchar(64) not null comment '租户编号',
    display_name varchar(128) not null comment '展示名称',
    idp_type varchar(32) not null comment '身份源类型',
    login_mode varchar(32) not null comment '登录方式',
    enabled_flag tinyint(1) not null default 1 comment '是否启用',
    configuration_summary varchar(1000) null comment '配置摘要',
    unique key uk_tenant_idp_config_idp_code (idp_code)
) comment='租户身份源配置表';

alter table tenant_idp_config modify column configuration_summary varchar(1000) null comment '配置摘要';

create table if not exists tenant_application_binding (
    id bigint primary key auto_increment comment '主键',
    binding_id varchar(64) not null comment '绑定编号',
    tenant_id varchar(64) not null comment '租户编号',
    app_code varchar(64) not null comment '应用编码',
    app_name varchar(128) not null comment '应用名称',
    enabled_flag tinyint(1) not null default 1 comment '是否启用',
    unique key uk_tenant_application_binding_binding_id (binding_id)
) comment='租户应用绑定表';

create table if not exists partner_org_certification (
    id bigint primary key auto_increment comment '主键',
    certification_id varchar(64) not null comment '认证编号',
    partner_org_id varchar(64) not null comment '伙伴机构编号',
    credit_code varchar(64) null comment '统一社会信用代码',
    legal_person varchar(64) null comment '法定代表人',
    certification_status varchar(32) not null comment '认证状态',
    audit_remark varchar(255) null comment '审核备注',
    updated_at datetime not null default current_timestamp on update current_timestamp comment '更新时间',
    unique key uk_partner_org_certification_certification_id (certification_id)
) comment='伙伴机构认证表';

create table if not exists trusted_issuer_registry (
    id bigint primary key auto_increment comment '主键',
    issuer_id varchar(64) not null comment '签发方记录编号',
    issuer_did varchar(128) not null comment '签发方 DID',
    issuer_name varchar(128) not null comment '签发方名称',
    trust_status varchar(32) not null comment '信任状态',
    supported_credential_types varchar(512) null comment '支持的凭证类型',
    last_check_status varchar(32) null comment '最近检查状态',
    last_check_message varchar(512) null comment '最近检查说明',
    last_checked_at datetime null comment '最近检查时间',
    created_at datetime not null default current_timestamp comment '创建时间',
    updated_at datetime not null default current_timestamp on update current_timestamp comment '更新时间',
    unique key uk_trusted_issuer_registry_issuer_id (issuer_id),
    unique key uk_trusted_issuer_registry_issuer_did (issuer_did)
) comment='可信签发方注册表';

create table if not exists trusted_identity_credential (
    id bigint primary key auto_increment comment '主键',
    credential_id varchar(128) not null comment '凭证编号',
    identity_id varchar(128) not null comment '身份主档编号',
    partner_org_id varchar(64) not null comment '伙伴机构编号',
    participant_id varchar(128) null comment '可信空间参与方编号',
    did varchar(128) not null comment '主体 DID',
    issuer_did varchar(128) null comment '签发方 DID',
    issuer_name varchar(128) null comment '签发方名称',
    credential_type varchar(128) not null comment '凭证类型',
    vc_format varchar(64) not null comment 'VC 格式',
    credential_status varchar(32) not null comment '凭证状态',
    credential_hash varchar(128) null comment '凭证哈希',
    issued_at varchar(64) null comment '签发时间',
    expiration_date varchar(64) null comment '过期时间',
    revoked_at varchar(64) null comment '撤销时间',
    revocation_reason varchar(255) null comment '撤销原因',
    verify_status varchar(32) null comment '校验状态',
    last_verified_at datetime null comment '最近校验时间',
    raw_summary varchar(512) null comment '底座回执摘要',
    created_at datetime not null default current_timestamp comment '创建时间',
    updated_at datetime not null default current_timestamp on update current_timestamp comment '更新时间',
    unique key uk_trusted_identity_credential_id (credential_id),
    key idx_trusted_identity_credential_partner (partner_org_id),
    key idx_trusted_identity_credential_did (did)
) comment='可信身份凭证表';

create table if not exists sts_access_grant (
    id bigint primary key auto_increment comment '主键',
    grant_id varchar(64) not null comment 'STS 授权编号',
    partner_org_id varchar(64) not null comment '伙伴机构编号',
    credential_id varchar(128) not null comment '凭证编号',
    subject_did varchar(128) not null comment '主体 DID',
    audience varchar(128) not null comment '访问对象',
    scope varchar(255) not null comment '访问范围',
    token_hash varchar(128) not null comment '令牌哈希',
    token_fingerprint varchar(32) not null comment '令牌指纹',
    dcp_proof_id varchar(64) null comment 'DCP 证明编号',
    dcp_proof_status varchar(32) null comment 'DCP 证明状态',
    dcp_proof_summary varchar(512) null comment 'DCP 证明摘要',
    status varchar(32) not null comment '授权状态',
    issued_at datetime not null comment '签发时间',
    expires_at datetime not null comment '过期时间',
    unique key uk_sts_access_grant_grant_id (grant_id),
    key idx_sts_access_grant_partner (partner_org_id),
    key idx_sts_access_grant_credential (credential_id)
) comment='STS 访问授权表';

create table if not exists trust_subject_profile (
    id bigint primary key auto_increment comment '主键',
    subject_id varchar(64) not null comment '可信主体编号',
    subject_type varchar(32) not null comment '主体类型',
    tenant_id varchar(64) not null comment '租户编号',
    org_id varchar(64) null comment '组织编号',
    user_id varchar(64) null comment '用户编号',
    partner_org_id varchar(64) null comment '伙伴机构编号',
    display_name varchar(128) not null comment '展示名称',
    participant_id varchar(128) null comment '可信空间参与方编号',
    did varchar(128) null comment '主体 DID',
    identity_status varchar(32) not null comment '身份状态',
    default_credential_id varchar(128) null comment '默认凭证编号',
    wallet_user_id varchar(64) null comment '钱包账号',
    wallet_status varchar(32) null comment '钱包状态',
    settlement_ratio_bps int null comment '分账比例 bps',
    last_identity_synced_at datetime null comment '身份最近同步时间',
    last_wallet_synced_at datetime null comment '钱包最近同步时间',
    created_at datetime not null default current_timestamp comment '创建时间',
    updated_at datetime not null default current_timestamp on update current_timestamp comment '更新时间',
    unique key uk_trust_subject_profile_subject (subject_id),
    key idx_trust_subject_profile_partner (partner_org_id),
    key idx_trust_subject_profile_user (user_id)
) comment='可信主体聚合快照表';

create table if not exists wallet_account_snapshot (
    id bigint primary key auto_increment comment '主键',
    wallet_user_id varchar(64) not null comment '钱包用户编号',
    owner_subject_id varchar(64) not null comment '归属可信主体编号',
    owner_type varchar(32) not null comment '归属类型',
    wallet_status varchar(32) not null comment '钱包状态',
    currency varchar(16) not null comment '币种',
    available_balance decimal(18,2) null comment '可用余额',
    frozen_balance decimal(18,2) null comment '冻结余额',
    pending_amount decimal(18,2) null comment '待结算金额',
    last_synced_at datetime null comment '最近同步时间',
    source varchar(32) not null comment '来源',
    raw_summary varchar(512) null comment '来源摘要',
    created_at datetime not null default current_timestamp comment '创建时间',
    updated_at datetime not null default current_timestamp on update current_timestamp comment '更新时间',
    unique key uk_wallet_account_snapshot_wallet (wallet_user_id),
    key idx_wallet_account_snapshot_owner (owner_subject_id)
) comment='钱包账户展示快照表';

create table if not exists wallet_settlement_record (
    id bigint primary key auto_increment comment '主键',
    settlement_record_id varchar(64) not null comment '结算台账编号',
    business_type varchar(32) not null comment '业务类型',
    business_id varchar(64) not null comment '业务编号',
    partner_org_id varchar(64) not null comment '伙伴机构编号',
    wallet_user_id varchar(64) null comment '钱包用户编号',
    settlement_id varchar(64) null comment '底座结算编号',
    settlement_status varchar(32) not null comment '结算状态',
    reward_status varchar(32) null comment '奖励状态',
    amount decimal(18,2) null comment '结算金额',
    currency varchar(16) null comment '币种',
    bill_period varchar(16) null comment '账期',
    reconciliation_status varchar(32) null comment '对账状态',
    reconciliation_message varchar(512) null comment '对账说明',
    reconciled_at datetime null comment '对账时间',
    error_message varchar(255) null comment '错误信息',
    created_at datetime not null default current_timestamp comment '创建时间',
    updated_at datetime not null default current_timestamp on update current_timestamp comment '更新时间',
    unique key uk_wallet_settlement_record_settlement_record_id (settlement_record_id)
) comment='钱包结算台账表';

create table if not exists wallet_settlement_review_request (
    id bigint primary key auto_increment comment '主键',
    review_request_id varchar(64) not null comment '复核申请编号',
    settlement_record_id varchar(64) null comment '结算台账编号',
    partner_org_id varchar(64) null comment '伙伴机构编号',
    requester_user_id varchar(64) null comment '申请人编号',
    requester_name varchar(64) not null comment '申请人',
    requester_type varchar(32) not null comment '申请人类型',
    reason varchar(512) null comment '申请原因',
    review_status varchar(32) not null comment '复核状态',
    reviewer_name varchar(64) null comment '复核人',
    review_result varchar(32) null comment '复核结果',
    review_comment varchar(512) null comment '复核意见',
    resolved_at datetime null comment '处理时间',
    created_at datetime not null default current_timestamp comment '创建时间',
    updated_at datetime not null default current_timestamp on update current_timestamp comment '更新时间',
    unique key uk_wallet_settlement_review_request_id (review_request_id),
    key idx_wallet_settlement_review_settlement (settlement_record_id),
    key idx_wallet_settlement_review_partner (partner_org_id),
    key idx_wallet_settlement_review_status (review_status)
) comment='钱包结算复核申请表';

create table if not exists wallet_billing_statement (
    id bigint primary key auto_increment comment '主键',
    statement_id varchar(64) not null comment '账单编号',
    statement_no varchar(64) not null comment '账单展示编号',
    partner_org_id varchar(64) not null comment '伙伴机构编号',
    wallet_user_id varchar(64) null comment '钱包用户编号',
    subject_type varchar(32) not null comment '账单主体类型',
    bill_period varchar(16) not null comment '账期',
    bill_cycle varchar(32) not null comment '结算周期',
    currency varchar(16) not null comment '币种',
    record_count int not null default 0 comment '台账笔数',
    total_amount decimal(18,2) not null default 0 comment '总金额',
    settled_amount decimal(18,2) not null default 0 comment '已结算金额',
    pending_amount decimal(18,2) not null default 0 comment '待结算金额',
    exception_amount decimal(18,2) not null default 0 comment '异常金额',
    statement_status varchar(32) not null comment '账单状态',
    generated_by varchar(64) not null comment '生成操作人',
    generated_at datetime not null comment '生成时间',
    created_at datetime not null default current_timestamp comment '创建时间',
    updated_at datetime not null default current_timestamp on update current_timestamp comment '更新时间',
    unique key uk_wallet_billing_statement_id (statement_id),
    unique key uk_wallet_billing_statement_period (partner_org_id, bill_period, currency),
    key idx_wallet_billing_statement_status (statement_status)
) comment='钱包账单中心表';

create table if not exists wallet_settlement_export_record (
    id bigint primary key auto_increment comment '主键',
    export_id varchar(64) not null comment '导出编号',
    export_type varchar(32) not null comment '导出类型',
    statement_id varchar(64) null comment '账单编号',
    settlement_record_id varchar(64) null comment '结算台账编号',
    partner_org_id varchar(64) null comment '伙伴机构编号',
    bill_period varchar(16) null comment '账期',
    currency varchar(16) null comment '币种',
    file_name varchar(128) not null comment '文件名',
    file_format varchar(16) not null comment '文件格式',
    export_status varchar(32) not null comment '导出状态',
    download_url varchar(255) null comment '下载地址或内部对象标识',
    requester_user_id varchar(64) null comment '请求用户编号',
    requester_name varchar(64) not null comment '请求人',
    generated_at datetime not null comment '生成时间',
    created_at datetime not null default current_timestamp comment '创建时间',
    unique key uk_wallet_settlement_export_id (export_id),
    key idx_wallet_settlement_export_statement (statement_id),
    key idx_wallet_settlement_export_partner (partner_org_id),
    key idx_wallet_settlement_export_status (export_status)
) comment='钱包结算导出记录表';

create table if not exists wallet_settlement_appeal_request (
    id bigint primary key auto_increment comment '主键',
    appeal_request_id varchar(64) not null comment '申诉编号',
    settlement_record_id varchar(64) null comment '结算台账编号',
    statement_id varchar(64) null comment '账单编号',
    partner_org_id varchar(64) null comment '伙伴机构编号',
    requester_user_id varchar(64) null comment '申请人编号',
    requester_name varchar(64) not null comment '申请人',
    requester_type varchar(32) not null comment '申请人类型',
    reason varchar(512) null comment '申诉原因',
    appeal_status varchar(32) not null comment '申诉状态',
    resolver_name varchar(64) null comment '处理人',
    appeal_result varchar(32) null comment '处理结果',
    appeal_comment varchar(512) null comment '处理意见',
    resolved_at datetime null comment '处理时间',
    created_at datetime not null default current_timestamp comment '创建时间',
    updated_at datetime not null default current_timestamp on update current_timestamp comment '更新时间',
    unique key uk_wallet_settlement_appeal_id (appeal_request_id),
    key idx_wallet_settlement_appeal_settlement (settlement_record_id),
    key idx_wallet_settlement_appeal_partner (partner_org_id),
    key idx_wallet_settlement_appeal_status (appeal_status)
) comment='钱包结算异常申诉表';

create table if not exists wallet_settlement_rule (
    id bigint primary key auto_increment comment '主键',
    rule_id varchar(64) not null comment '规则编号',
    partner_org_id varchar(64) null comment '伙伴机构编号，为空表示全局规则',
    subject_type varchar(32) not null comment '主体类型',
    currency varchar(16) not null comment '币种',
    bill_cycle varchar(32) not null comment '账期周期',
    settlement_ratio_bps int not null default 10000 comment '分账比例，万分比',
    min_settlement_amount decimal(18,2) not null default 0 comment '最低结算金额',
    auto_reconcile_flag tinyint(1) not null default 1 comment '是否自动对账',
    multi_currency_flag tinyint(1) not null default 0 comment '是否允许多币种',
    status varchar(32) not null comment '规则状态',
    effective_from varchar(32) null comment '生效开始',
    effective_to varchar(32) null comment '生效结束',
    updated_by varchar(64) not null comment '更新人',
    created_at datetime not null default current_timestamp comment '创建时间',
    updated_at datetime not null default current_timestamp on update current_timestamp comment '更新时间',
    unique key uk_wallet_settlement_rule_id (rule_id),
    key idx_wallet_settlement_rule_partner (partner_org_id),
    key idx_wallet_settlement_rule_status (status)
) comment='钱包结算规则表';

create table if not exists partner_invitation_record (
    id bigint primary key auto_increment comment '主键',
    invitation_code varchar(64) not null comment '邀请编号',
    partner_org_id varchar(64) not null comment '伙伴机构编号',
    invited_email varchar(128) not null comment '被邀请邮箱',
    invited_by varchar(64) not null comment '邀请人',
    status varchar(32) not null comment '状态',
    expire_at datetime not null comment '过期时间',
    accepted_at datetime null comment '接受时间',
    created_at datetime not null default current_timestamp comment '创建时间',
    unique key uk_partner_invitation_record_invitation_code (invitation_code)
) comment='伙伴邀请记录表';

create table if not exists partner_user_account (
    id bigint primary key auto_increment comment '主键',
    partner_user_id varchar(64) not null comment '伙伴用户编号',
    partner_org_id varchar(64) not null comment '伙伴机构编号',
    tenant_id varchar(64) not null comment '租户编号',
    username varchar(64) not null comment '登录账号',
    password varchar(128) not null comment '登录密码哈希',
    password_algorithm varchar(32) not null default 'LEGACY_PLAIN' comment '密码算法',
    failed_login_count int not null default 0 comment '连续失败登录次数',
    locked_until datetime null comment '账号锁定截止时间',
    password_updated_at datetime null comment '密码更新时间',
    display_name varchar(64) not null comment '展示名称',
    role_codes varchar(255) not null comment '角色编码集合',
    status varchar(32) not null default 'ACTIVE' comment '状态',
    created_at datetime not null default current_timestamp comment '创建时间',
    updated_at datetime not null default current_timestamp on update current_timestamp comment '更新时间',
    unique key uk_partner_user_account_partner_user_id (partner_user_id),
    unique key uk_partner_user_account_login (partner_org_id, username)
) comment='伙伴用户账号表';

create table if not exists catalog_sync_record (
    id bigint primary key auto_increment comment '主键',
    sync_id varchar(64) not null comment '同步编号',
    sync_type varchar(32) not null comment '同步类型',
    sync_status varchar(32) not null comment '同步状态',
    message varchar(255) null comment '执行说明',
    started_at datetime not null comment '开始时间',
    finished_at datetime null comment '结束时间',
    unique key uk_catalog_sync_record_sync_id (sync_id)
) comment='目录同步记录表';

create table if not exists asset_draft (
    id bigint primary key auto_increment comment '主键',
    draft_id varchar(64) not null comment '草稿编号',
    tenant_id varchar(64) not null comment '租户编号',
    asset_name varchar(128) not null comment '资产名称',
    theme_domain varchar(64) not null comment '主题域',
    description varchar(512) not null comment '资产描述',
    delivery_mode varchar(32) not null comment '交付方式',
    owner_name varchar(64) not null comment '责任人',
    status varchar(32) not null comment '状态',
    creator varchar(64) not null comment '创建人',
    created_at datetime not null default current_timestamp comment '创建时间',
    updated_at datetime not null default current_timestamp on update current_timestamp comment '更新时间',
    unique key uk_asset_draft_draft_id (draft_id)
) comment='资产草稿表';

create table if not exists asset_draft_field (
    id bigint primary key auto_increment comment '主键',
    field_id varchar(64) not null comment '字段编号',
    draft_id varchar(64) not null comment '草稿编号',
    field_name varchar(128) not null comment '字段名称',
    field_type varchar(64) not null comment '字段类型',
    classification_level varchar(64) not null comment '字段分级',
    nullable_flag tinyint not null default 1 comment '是否可空',
    description varchar(512) null comment '字段说明',
    sort_order int not null default 0 comment '排序号',
    unique key uk_asset_draft_field_field_id (field_id),
    key idx_asset_draft_field_draft_id (draft_id)
) comment='资产草稿字段表';

create table if not exists asset_publish_snapshot (
    id bigint primary key auto_increment comment '主键',
    snapshot_id varchar(64) not null comment '快照编号',
    publish_order_no varchar(64) not null comment '发布单号',
    snapshot_content text not null comment '快照内容',
    created_at datetime not null default current_timestamp comment '创建时间',
    unique key uk_asset_publish_snapshot_snapshot_id (snapshot_id)
) comment='资产发布快照表';

create table if not exists asset_delivery_config (
    id bigint primary key auto_increment comment '主键',
    config_id varchar(64) not null comment '配置编号',
    publish_order_no varchar(64) not null comment '发布单号',
    delivery_type varchar(32) not null comment '交付类型',
    callback_url varchar(255) null comment '回调地址',
    schedule_expression varchar(64) null comment '调度表达式',
    updated_at datetime not null default current_timestamp on update current_timestamp comment '更新时间',
    unique key uk_asset_delivery_config_config_id (config_id)
) comment='资产交付配置表';

create table if not exists data_application_item (
    id bigint primary key auto_increment comment '主键',
    item_id varchar(64) not null comment '申请项编号',
    application_order_no varchar(64) not null comment '申请单号',
    asset_name varchar(128) not null comment '资产名称',
    purpose varchar(255) not null comment '使用目的',
    use_duration varchar(64) not null comment '使用时长',
    target_system varchar(128) not null comment '目标系统',
    unique key uk_data_application_item_item_id (item_id)
) comment='数据申请项表';

create table if not exists application_attachment (
    id bigint primary key auto_increment comment '主键',
    attachment_id varchar(64) not null comment '附件编号',
    application_order_no varchar(64) not null comment '申请单号',
    file_name varchar(128) not null comment '文件名称',
    file_url varchar(255) not null comment '文件地址',
    uploaded_by varchar(64) not null comment '上传人',
    created_at datetime not null default current_timestamp comment '创建时间',
    unique key uk_application_attachment_attachment_id (attachment_id)
) comment='申请附件表';

create table if not exists application_execution_record (
    id bigint primary key auto_increment comment '主键',
    execution_id varchar(64) not null comment '执行记录编号',
    application_order_no varchar(64) not null comment '申请单号',
    execution_type varchar(32) not null comment '执行类型',
    status varchar(32) not null comment '执行状态',
    receipt_summary varchar(255) null comment '回执摘要',
    error_message varchar(255) null comment '错误信息',
    updated_at datetime not null default current_timestamp on update current_timestamp comment '更新时间',
    unique key uk_application_execution_record_execution_id (execution_id)
) comment='申请执行记录表';

create table if not exists workflow_template (
    id bigint primary key auto_increment comment '主键',
    template_code varchar(64) not null comment '模板编码',
    business_type varchar(64) not null comment '业务类型',
    template_name varchar(128) not null comment '模板名称',
    node_definition text not null comment '节点定义',
    status varchar(32) not null comment '状态',
    unique key uk_workflow_template_template_code (template_code)
) comment='审批模板表';

create table if not exists workflow_instance (
    id bigint primary key auto_increment comment '主键',
    instance_id varchar(64) not null comment '实例编号',
    business_type varchar(64) not null comment '业务类型',
    business_id varchar(64) not null comment '业务编号',
    template_code varchar(64) not null comment '模板编码',
    current_stage varchar(64) not null comment '当前阶段',
    status varchar(32) not null comment '实例状态',
    initiator varchar(64) not null comment '发起人',
    started_at datetime not null comment '开始时间',
    finished_at datetime null comment '结束时间',
    unique key uk_workflow_instance_instance_id (instance_id)
) comment='审批实例表';

create table if not exists workflow_action_record (
    id bigint primary key auto_increment comment '主键',
    action_id varchar(64) not null comment '动作编号',
    instance_id varchar(64) not null comment '实例编号',
    task_id varchar(64) null comment '任务编号',
    action_type varchar(32) not null comment '动作类型',
    operator_name varchar(64) not null comment '操作人',
    action_comment varchar(255) null comment '操作意见',
    target_assignee varchar(64) null comment '目标处理人',
    created_at datetime not null default current_timestamp comment '创建时间',
    unique key uk_workflow_action_record_action_id (action_id)
) comment='审批动作记录表';

create table if not exists subscription_endpoint (
    id bigint primary key auto_increment comment '主键',
    endpoint_id varchar(64) not null comment '端点编号',
    endpoint_name varchar(128) not null comment '端点名称',
    callback_url varchar(255) not null comment '回调地址',
    secret_key varchar(128) null comment '回调密钥',
    status varchar(32) not null comment '状态',
    created_at datetime not null default current_timestamp comment '创建时间',
    unique key uk_subscription_endpoint_endpoint_id (endpoint_id)
) comment='订阅回调端点表';

create table if not exists subscription_task (
    id bigint primary key auto_increment comment '主键',
    subscription_task_id varchar(64) not null comment '订阅任务编号',
    application_order_no varchar(64) not null comment '申请单号',
    asset_name varchar(128) not null comment '资产名称',
    endpoint_id varchar(64) not null comment '端点编号',
    schedule_expression varchar(64) not null comment '调度表达式',
    status varchar(32) not null comment '状态',
    creator varchar(64) not null comment '创建人',
    last_execution_at datetime null comment '最近执行时间',
    created_at datetime not null default current_timestamp comment '创建时间',
    updated_at datetime not null default current_timestamp on update current_timestamp comment '更新时间',
    unique key uk_subscription_task_subscription_task_id (subscription_task_id)
) comment='订阅任务表';

create table if not exists subscription_delivery_record (
    id bigint primary key auto_increment comment '主键',
    delivery_id varchar(64) not null comment '交付记录编号',
    subscription_task_id varchar(64) not null comment '订阅任务编号',
    delivery_status varchar(32) not null comment '交付状态',
    payload_summary varchar(255) null comment '载荷摘要',
    delivered_at datetime not null comment '交付时间',
    unique key uk_subscription_delivery_record_delivery_id (delivery_id)
) comment='订阅交付记录表';

create table if not exists subscription_callback_log (
    id bigint primary key auto_increment comment '主键',
    callback_log_id varchar(64) not null comment '回调日志编号',
    subscription_task_id varchar(64) not null comment '订阅任务编号',
    endpoint_id varchar(64) not null comment '端点编号',
    callback_status varchar(32) not null comment '回调状态',
    retry_count int not null default 0 comment '重试次数',
    response_summary varchar(255) null comment '响应摘要',
    event_id varchar(64) null comment '回调事件编号',
    idempotency_key varchar(128) null comment '回调幂等键',
    signature_algorithm varchar(32) null comment '签名算法',
    signature_value varchar(128) null comment '签名摘要',
    request_headers_summary varchar(512) null comment '请求头摘要',
    created_at datetime not null default current_timestamp comment '创建时间',
    unique key uk_subscription_callback_log_callback_log_id (callback_log_id)
) comment='订阅回调日志表';

create table if not exists login_audit_log (
    id bigint primary key auto_increment comment '主键',
    tenant_id varchar(64) null comment '租户编号',
    username varchar(64) not null comment '账号',
    user_type varchar(32) not null comment '用户类型',
    success_flag tinyint(1) not null comment '是否成功',
    failure_reason_code varchar(64) null comment '失败原因编码',
    error_message varchar(255) null comment '错误信息',
    locked_until datetime null comment '锁定截止时间',
    created_at datetime not null default current_timestamp comment '创建时间'
) comment='登录审计日志表';

create table if not exists iam_mfa_challenge (
    id bigint primary key auto_increment comment '主键',
    challenge_id varchar(64) not null comment 'MFA 挑战编号',
    tenant_id varchar(64) not null comment '租户编号',
    username varchar(64) not null comment '登录账号',
    user_type varchar(32) not null comment '用户类型',
    delivery_channel varchar(32) not null comment '投递渠道',
    masked_target varchar(128) null comment '脱敏目标',
    verification_code varchar(16) not null comment '验证码',
    challenge_status varchar(32) not null comment '挑战状态',
    expire_at datetime not null comment '过期时间',
    verified_at datetime null comment '验证时间',
    created_at datetime not null default current_timestamp comment '创建时间',
    unique key uk_iam_mfa_challenge_challenge_id (challenge_id),
    key idx_iam_mfa_challenge_login (tenant_id, username, user_type, challenge_status)
) comment='MFA 登录挑战表';

create table if not exists operation_audit_log (
    id bigint primary key auto_increment comment '主键',
    operation_id varchar(64) not null comment '操作编号',
    business_type varchar(64) not null comment '业务类型',
    business_id varchar(64) null comment '业务编号',
    operation_name varchar(128) not null comment '操作名称',
    operator_name varchar(64) not null comment '操作人',
    result_status varchar(32) not null comment '结果状态',
    detail_summary varchar(255) null comment '详情摘要',
    created_at datetime not null default current_timestamp comment '创建时间',
    unique key uk_operation_audit_log_operation_id (operation_id)
) comment='操作审计日志表';

create table if not exists notification_record (
    id bigint primary key auto_increment comment '主键',
    notification_id varchar(64) not null comment '通知编号',
    recipient varchar(64) not null comment '接收人',
    title varchar(128) not null comment '标题',
    content varchar(255) not null comment '内容',
    read_flag tinyint(1) not null default 0 comment '是否已读',
    created_at datetime not null default current_timestamp comment '创建时间',
    unique key uk_notification_record_notification_id (notification_id)
) comment='通知记录表';

create table if not exists integration_retry_task (
    id bigint primary key auto_increment comment '主键',
    retry_task_id varchar(64) not null comment '补偿任务编号',
    task_type varchar(64) not null comment '任务类型',
    business_type varchar(64) not null comment '业务类型',
    business_id varchar(64) not null comment '业务编号',
    request_payload text null comment '请求快照',
    outbox_event_id varchar(64) null comment 'Outbox 事件编号',
    task_status varchar(32) not null comment '任务状态',
    retry_count int not null default 0 comment '重试次数',
    max_retry_count int not null default 5 comment '最大重试次数',
    next_retry_at datetime null comment '下次重试时间',
    last_error_message varchar(512) null comment '最近错误',
    dead_letter_reason varchar(512) null comment '死信原因',
    dead_letter_at datetime null comment '死信时间',
    created_at datetime not null default current_timestamp comment '创建时间',
    updated_at datetime not null default current_timestamp on update current_timestamp comment '更新时间',
    unique key uk_integration_retry_task_retry_task_id (retry_task_id),
    key idx_integration_retry_task_business (task_type, business_id),
    key idx_integration_retry_task_status (task_status, next_retry_at)
) comment='集成补偿任务表';

create table if not exists integration_state_snapshot (
    id bigint primary key auto_increment comment '主键',
    snapshot_id varchar(64) not null comment '状态快照编号',
    business_type varchar(64) not null comment '业务类型',
    business_id varchar(64) not null comment '业务编号',
    snapshot_type varchar(64) not null comment '快照类型',
    snapshot_content text not null comment '快照内容',
    created_at datetime not null default current_timestamp comment '创建时间',
    unique key uk_integration_state_snapshot_snapshot_id (snapshot_id)
) comment='集成状态快照表';

-- 为已经创建过的表补齐详细设计需要的扩展字段，避免老库重复启动时缺列。
alter table asset_publish_order add column tenant_id varchar(64) null comment '租户编号';
alter table asset_publish_order add column org_id varchar(64) null comment '组织编号';
alter table asset_publish_order add column draft_id varchar(64) null comment '草稿编号';
alter table asset_publish_order add column asset_id varchar(128) null comment '底座资产编号';
alter table asset_publish_order add column policy_template_id varchar(64) null comment '策略模板编号';
alter table asset_publish_order add column policy_template_code varchar(64) null comment '策略模板编码';
alter table asset_publish_order add column contract_template_id varchar(64) null comment '合同模板编号';
alter table asset_publish_order add column contract_template_code varchar(64) null comment '合同模板编码';
alter table asset_publish_order add column policy_id varchar(128) null comment '底座策略编号';
alter table asset_publish_order add column contract_definition_ids text null comment '底座合同定义编号集合';
alter table asset_publish_order add column integration_status varchar(32) null comment '底座集成状态';
alter table asset_publish_order add column publish_error_message varchar(512) null comment '发布失败说明';

alter table catalog_asset_cache add column owner_department varchar(128) null comment '资产责任部门';
alter table catalog_asset_cache add column apply_status varchar(32) null comment '可申请状态';
alter table catalog_asset_cache add column governance_status varchar(32) null comment '治理状态';
alter table catalog_asset_cache add column governance_message varchar(512) null comment '治理说明';
alter table catalog_asset_cache add column last_governed_by varchar(64) null comment '最近治理人';
alter table catalog_asset_cache add column last_governed_at datetime null comment '最近治理时间';
alter table catalog_asset_cache add column masking_strategy varchar(64) null comment '脱敏策略';
alter table catalog_asset_cache add column watermark_enabled tinyint(1) not null default 0 comment '是否启用水印';
alter table catalog_asset_cache add column lineage_summary varchar(512) null comment '血缘摘要';
alter table catalog_asset_cache add column quality_rule_summary varchar(512) null comment '质量规则摘要';
alter table catalog_asset_cache add column quality_status varchar(32) null comment '质量检查状态';
alter table catalog_asset_cache add column quality_score int null comment '质量评分';
alter table catalog_asset_cache add column quality_checked_at datetime null comment '质量检查时间';

alter table data_application_order add column tenant_id varchar(64) null comment '租户编号';
alter table data_application_order add column org_id varchar(64) null comment '组织编号';
alter table data_application_order add column asset_id varchar(128) null comment '底座资产编号';
alter table data_application_order add column execution_type varchar(32) null comment '执行类型';
alter table data_application_order add column negotiation_id varchar(128) null comment '合同协商编号';
alter table data_application_order add column contract_id varchar(128) null comment '合同编号';
alter table data_application_order add column transfer_id varchar(128) null comment '传输编号';
alter table data_application_order add column subscription_task_id varchar(64) null comment '订阅任务编号';
alter table data_application_order add column subscription_endpoint_id varchar(64) null comment '订阅端点编号';
alter table data_application_order add column subscription_schedule_expression varchar(64) null comment '订阅调度表达式';
alter table data_application_order add column settlement_id varchar(64) null comment '结算编号';
alter table data_application_order add column reward_status varchar(32) null comment '奖励状态';
alter table data_application_order add column approval_ticket varchar(128) null comment '审批单号';
alter table data_application_order add column use_start_date date null comment '使用开始日期';
alter table data_application_order add column use_end_date date null comment '使用结束日期';
alter table data_application_order add column data_scope varchar(255) null comment '申请范围';
alter table data_application_order add column execution_message varchar(512) null comment '执行说明';
alter table data_application_order add column trusted_credential_id varchar(128) null comment '可信身份凭证编号';
alter table data_application_order add column sts_grant_id varchar(64) null comment 'STS 授权编号';
alter table data_application_order add column trust_status varchar(32) null comment '可信访问校验状态';

alter table data_application_item add column approval_ticket varchar(128) null comment '审批单号';
alter table data_application_item add column data_scope varchar(255) null comment '申请范围';
alter table data_application_item add column use_start_date date null comment '使用开始日期';
alter table data_application_item add column use_end_date date null comment '使用结束日期';

alter table employee_user add column password_algorithm varchar(32) not null default 'LEGACY_PLAIN' comment '密码算法';
alter table employee_user add column failed_login_count int not null default 0 comment '连续失败登录次数';
alter table employee_user add column locked_until datetime null comment '账号锁定截止时间';
alter table employee_user add column password_updated_at datetime null comment '密码更新时间';

alter table partner_user_account add column password_algorithm varchar(32) not null default 'LEGACY_PLAIN' comment '密码算法';
alter table partner_user_account add column failed_login_count int not null default 0 comment '连续失败登录次数';
alter table partner_user_account add column locked_until datetime null comment '账号锁定截止时间';
alter table partner_user_account add column password_updated_at datetime null comment '密码更新时间';

alter table login_audit_log add column failure_reason_code varchar(64) null comment '失败原因编码';
alter table login_audit_log add column locked_until datetime null comment '锁定截止时间';

alter table application_execution_record add column last_sync_at datetime null comment '最近同步时间';

alter table workflow_task add column tenant_id varchar(64) null comment '租户编号';
alter table workflow_instance add column tenant_id varchar(64) null comment '租户编号';

alter table subscription_endpoint add column tenant_id varchar(64) null comment '租户编号';
alter table subscription_endpoint add column creator varchar(64) null comment '创建人';
alter table subscription_endpoint add column updated_at datetime not null default current_timestamp on update current_timestamp comment '更新时间';

alter table subscription_task add column tenant_id varchar(64) null comment '租户编号';
alter table subscription_task add column settlement_id varchar(64) null comment '结算编号';
alter table subscription_task add column reward_status varchar(32) null comment '奖励状态';

alter table subscription_delivery_record add column tenant_id varchar(64) null comment '租户编号';
alter table subscription_delivery_record add column endpoint_id varchar(64) null comment '端点编号';

alter table subscription_callback_log add column tenant_id varchar(64) null comment '租户编号';
alter table subscription_callback_log add column callback_url varchar(255) null comment '回调地址';
alter table subscription_callback_log add column last_retry_at datetime null comment '最近重试时间';
alter table subscription_callback_log add column next_retry_at datetime null comment '下次重试时间';
alter table subscription_callback_log add column updated_at datetime not null default current_timestamp on update current_timestamp comment '更新时间';
alter table subscription_callback_log add column event_id varchar(64) null comment '回调事件编号';
alter table subscription_callback_log add column idempotency_key varchar(128) null comment '回调幂等键';
alter table subscription_callback_log add column signature_algorithm varchar(32) null comment '签名算法';
alter table subscription_callback_log add column signature_value varchar(128) null comment '签名摘要';
alter table subscription_callback_log add column request_headers_summary varchar(512) null comment '请求头摘要';
alter table sts_access_grant add column dcp_proof_id varchar(64) null comment 'DCP 证明编号';
alter table sts_access_grant add column dcp_proof_status varchar(32) null comment 'DCP 证明状态';
alter table sts_access_grant add column dcp_proof_summary varchar(512) null comment 'DCP 证明摘要';
alter table wallet_settlement_record add column bill_period varchar(16) null comment '账期';
alter table wallet_settlement_record add column reconciliation_status varchar(32) null comment '对账状态';
alter table wallet_settlement_record add column reconciliation_message varchar(512) null comment '对账说明';
alter table wallet_settlement_record add column reconciled_at datetime null comment '对账时间';
alter table integration_retry_task add column outbox_event_id varchar(64) null comment 'Outbox 事件编号';
alter table integration_retry_task add column dead_letter_reason varchar(512) null comment '死信原因';
alter table integration_retry_task add column dead_letter_at datetime null comment '死信时间';
alter table partner_org_info add column participant_id varchar(64) null comment '可信空间参与方编号';
alter table partner_org_info add column tenant_id varchar(64) not null default 'tenant-partner-a' comment '归属伙伴租户编号';
alter table partner_org_info add column did varchar(128) null comment '可信身份 DID';
alter table partner_org_info add column identity_status varchar(32) null comment '可信身份同步状态';
alter table partner_org_info add column wallet_user_id varchar(64) null comment '钱包用户编号';
alter table partner_org_info add column wallet_status varchar(32) null comment '钱包状态';
alter table partner_org_info add column settlement_ratio_bps int null comment '默认结算分账比例';
alter table partner_invitation_record add column tenant_id varchar(64) not null default 'tenant-partner-a' comment '归属伙伴租户编号';
alter table partner_org_certification add column credential_id varchar(128) null comment '凭证编号';
alter table partner_org_certification add column issuer_did varchar(128) null comment '签发方 DID';
