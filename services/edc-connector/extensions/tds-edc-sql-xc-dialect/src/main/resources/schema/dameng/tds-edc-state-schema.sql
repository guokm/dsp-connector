-- TDS EDC 控制面状态库 Dameng 建表脚本。
--
-- 范围：
--   本文件只创建 EDC 运行时状态表，建议在 tds_edc 专用用户或默认 schema 下执行。
--   本文件不创建 tds_audit、tds_wallet、tds_identity 或企业空间业务库表。
--
-- 注意：
--   1. 启动 Connector 前手工执行本文件，并设置 edc.sql.schema.autocreate=false。
--   2. 第一版 Dameng 适配中，JSON 类字段统一使用 CLOB 保存 JSON 文本。
--   3. 表说明通过 COMMENT ON TABLE 写入 Dameng 数据字典，字段说明内联在 CREATE TABLE 列定义中。

CREATE TABLE edc_lease (
    leased_by VARCHAR(512) NOT NULL COMMENT '当前持有租约的运行时实例，通常是 EDC runtimeId。',
    leased_at BIGINT COMMENT '租约获取时间，Unix epoch 毫秒。',
    lease_duration INTEGER DEFAULT 60000 NOT NULL COMMENT '租约有效期，单位毫秒；EDC 默认值为 60000。',
    resource_id VARCHAR(512) NOT NULL COMMENT '被加锁资源的 ID，例如合同协商 ID 或传输流程 ID。',
    resource_kind VARCHAR(512) NOT NULL COMMENT '被加锁资源的类型或表名，和 resource_id 一起组成主键。',
    PRIMARY KEY(resource_id, resource_kind)
);

COMMENT ON TABLE edc_lease IS 'EDC SQL 租约表，用于状态机加锁，避免多个 Connector 实例同时处理同一个合同协商或传输流程。';

CREATE TABLE edc_asset (
    asset_id VARCHAR(512) PRIMARY KEY COMMENT 'EDC 资产 ID。',
    created_at BIGINT NOT NULL COMMENT '资产创建时间，Unix epoch 毫秒。',
    properties CLOB COMMENT '资产公开属性，JSON 文本；可出现在目录查询响应中。',
    private_properties CLOB COMMENT '资产私有属性，JSON 文本；仅供 Connector 内部使用。',
    data_address CLOB COMMENT '资产数据地址，JSON 文本；例如 HttpData、Warehouse 或其他数据源地址属性。',
    participant_context_id VARCHAR(512) NOT NULL COMMENT '拥有该资产的参与方上下文 ID；单参与方运行时通常使用默认参与方上下文。',
    dataplane_metadata CLOB COMMENT '可选的数据平面元数据，JSON 文本。'
);

COMMENT ON TABLE edc_asset IS 'EDC 资产索引状态表，保存已发布数据资产的元数据以及传输解析时使用的数据地址。';

CREATE TABLE edc_policydefinitions (
    policy_id VARCHAR(512) NOT NULL COMMENT 'EDC 策略定义 ID。',
    created_at BIGINT NOT NULL COMMENT '策略创建时间，Unix epoch 毫秒。',
    permissions CLOB COMMENT 'ODRL 权限列表，JSON 文本。',
    prohibitions CLOB COMMENT 'ODRL 禁止项列表，JSON 文本。',
    duties CLOB COMMENT 'ODRL 义务或职责列表，JSON 文本。',
    profiles CLOB COMMENT '策略 profile 列表，JSON 文本。',
    extensible_properties CLOB COMMENT '策略扩展属性，JSON 文本。',
    inherits_from VARCHAR(512) COMMENT '可选的父策略 ID 或继承标记。',
    assigner VARCHAR(512) COMMENT '策略分配方的参与方标识或身份标识。',
    assignee VARCHAR(512) COMMENT '策略接受方的参与方标识或身份标识。',
    target VARCHAR(512) COMMENT '策略作用目标，例如资产 ID 或资源 ID。',
    policy_type VARCHAR(128) NOT NULL COMMENT 'EDC 策略类型，例如 SET、OFFER、CONTRACT 或其他策略模型类型。',
    private_properties CLOB COMMENT '策略内部私有属性，JSON 文本。',
    participant_context_id VARCHAR(512) NOT NULL COMMENT '拥有该策略定义的参与方上下文 ID。',
    PRIMARY KEY(policy_id)
);

COMMENT ON TABLE edc_policydefinitions IS 'EDC 策略定义状态表，保存目录、合同定义、合同协商和传输校验使用的 ODRL 策略。';

CREATE UNIQUE INDEX edc_policydefinitions_id_uindex ON edc_policydefinitions(policy_id);

CREATE TABLE edc_contract_definitions (
    created_at BIGINT NOT NULL COMMENT '合同定义创建时间，Unix epoch 毫秒。',
    contract_definition_id VARCHAR(512) NOT NULL COMMENT 'EDC 合同定义 ID。',
    access_policy_id VARCHAR(512) NOT NULL COMMENT '访问策略 ID，用于判断请求方是否能在目录中看到该要约。',
    contract_policy_id VARCHAR(512) NOT NULL COMMENT '合同策略 ID，用于合同协商和传输授权。',
    assets_selector CLOB NOT NULL COMMENT '资产选择条件，JSON 文本；决定该合同定义覆盖哪些资产。',
    private_properties CLOB COMMENT '合同定义内部私有属性，JSON 文本。',
    participant_context_id VARCHAR(512) NOT NULL COMMENT '拥有该合同定义的参与方上下文 ID。',
    PRIMARY KEY(contract_definition_id)
);

COMMENT ON TABLE edc_contract_definitions IS 'EDC 合同定义状态表，将资产选择条件、访问策略和合同策略绑定起来，用于生成目录中的合同要约。';

CREATE TABLE edc_contract_agreement (
    agr_id VARCHAR(512) NOT NULL PRIMARY KEY COMMENT 'EDC 内部合同协议 ID，作为主键。',
    provider_agent_id VARCHAR(512) COMMENT '协议中的提供方参与方 ID。',
    consumer_agent_id VARCHAR(512) COMMENT '协议中的消费方参与方 ID。',
    signing_date BIGINT COMMENT '协议签署时间，Unix epoch 毫秒。',
    start_date BIGINT COMMENT '协议有效期开始时间，Unix epoch 毫秒；当前版本可能为空。',
    end_date INTEGER COMMENT '协议有效期结束字段，为兼容 upstream EDC schema 保留；当前 EDC 0.16.0 store 代码不写入该字段。',
    asset_id VARCHAR(512) NOT NULL COMMENT '协议覆盖的资产 ID。',
    policy CLOB COMMENT '最终合同策略，JSON 文本。',
    agr_participant_context_id VARCHAR(512) NOT NULL COMMENT '拥有该协议的参与方上下文 ID。',
    agr_agreement_id VARCHAR(512) NOT NULL COMMENT '协议层面的合同协议 ID；和参与方上下文 ID 一起唯一。',
    UNIQUE(agr_agreement_id, agr_participant_context_id)
);

COMMENT ON TABLE edc_contract_agreement IS 'EDC 合同协议状态表，保存合同协商完成后形成的最终协议。';

CREATE UNIQUE INDEX contract_agreement_id_uindex ON edc_contract_agreement(agr_id);

CREATE TABLE edc_contract_negotiation (
    id VARCHAR(512) NOT NULL PRIMARY KEY COMMENT 'EDC 合同协商 ID。',
    created_at BIGINT NOT NULL COMMENT '合同协商创建时间，Unix epoch 毫秒。',
    updated_at BIGINT NOT NULL COMMENT '合同协商最后更新时间，Unix epoch 毫秒。',
    correlation_id VARCHAR(512) COMMENT '关联 ID，用于匹配本地和远端协商消息。',
    counterparty_id VARCHAR(512) NOT NULL COMMENT '远端参与方 ID 或交易对手 ID。',
    counterparty_address VARCHAR(1024) NOT NULL COMMENT '远端 DSP 协议端点地址。',
    protocol VARCHAR(256) NOT NULL COMMENT '本次协商使用的 DSP 协议版本或协议标识。',
    type VARCHAR(128) NOT NULL COMMENT '协商类型，例如提供方侧或消费方侧流程类型。',
    state INTEGER DEFAULT 0 NOT NULL COMMENT 'EDC 状态机状态，整数编码。',
    state_count INTEGER DEFAULT 0 COMMENT '该状态被处理或重试的次数。',
    state_timestamp BIGINT COMMENT '最近一次状态流转时间，Unix epoch 毫秒。',
    error_detail VARCHAR(2048) COMMENT '协商失败或等待重试时的最近错误详情。',
    agreement_id VARCHAR(512) COMMENT '合同协议引用；有协议时指向 edc_contract_agreement.agr_id。',
    contract_offers CLOB COMMENT '协商过程中交换的合同要约，JSON 文本。',
    callback_addresses CLOB COMMENT '回调地址列表，JSON 文本。',
    trace_context CLOB COMMENT '链路追踪上下文，JSON 文本。',
    pending BOOLEAN DEFAULT FALSE COMMENT '是否存在等待中的异步处理。',
    protocol_messages CLOB COMMENT '协议消息或消息历史，JSON 文本。',
    participant_context_id VARCHAR(512) NOT NULL COMMENT '拥有该合同协商的参与方上下文 ID。'
);

COMMENT ON TABLE edc_contract_negotiation IS 'EDC 合同协商状态表，保存 DSP 合同协商状态机数据。';

CREATE INDEX contract_negotiation_correlationid_index ON edc_contract_negotiation(correlation_id);
CREATE UNIQUE INDEX contract_negotiation_id_uindex ON edc_contract_negotiation(id);
CREATE INDEX contract_negotiation_agreement_id_index ON edc_contract_negotiation(agreement_id);
CREATE INDEX contract_negotiation_state ON edc_contract_negotiation(state, state_timestamp);

CREATE TABLE edc_transfer_process (
    transferprocess_id VARCHAR(512) PRIMARY KEY COMMENT 'EDC 传输流程 ID。',
    type VARCHAR(128) NOT NULL COMMENT '传输流程类型，通常表示提供方侧或消费方侧流程类型。',
    state INTEGER DEFAULT 0 NOT NULL COMMENT 'EDC 传输状态机状态，整数编码。',
    state_count INTEGER DEFAULT 0 NOT NULL COMMENT '该传输状态被处理或重试的次数。',
    state_time_stamp BIGINT COMMENT '最近一次状态流转时间，Unix epoch 毫秒。',
    created_at BIGINT NOT NULL COMMENT '传输流程创建时间，Unix epoch 毫秒。',
    updated_at BIGINT NOT NULL COMMENT '传输流程最后更新时间，Unix epoch 毫秒。',
    trace_context CLOB COMMENT '链路追踪上下文，JSON 文本。',
    error_detail VARCHAR(2048) COMMENT '传输失败或等待重试时的最近错误详情。',
    content_data_address CLOB COMMENT '解析后的内容数据地址，JSON 文本。',
    private_properties CLOB COMMENT '传输流程内部私有属性，JSON 文本。',
    callback_addresses CLOB COMMENT '传输回调地址列表，JSON 文本。',
    pending BOOLEAN DEFAULT FALSE COMMENT '是否存在等待中的异步处理。',
    transfer_type VARCHAR(256) COMMENT 'EDC 传输类型或目标类型元数据。',
    protocol_messages CLOB COMMENT '协议消息或消息历史，JSON 文本。',
    data_plane_id VARCHAR(512) COMMENT '已选择的数据平面 ID。',
    correlation_id VARCHAR(512) COMMENT '关联 ID，用于匹配传输协议消息。',
    counter_party_address VARCHAR(1024) COMMENT '本次传输对应的远端参与方协议地址。',
    protocol VARCHAR(256) COMMENT '本次传输使用的 DSP 协议版本或协议标识。',
    asset_id VARCHAR(512) COMMENT '正在传输的资产 ID。',
    contract_id VARCHAR(512) COMMENT '授权本次传输的合同协议 ID。',
    data_destination CLOB COMMENT '消费方数据目的地，JSON 文本。',
    participant_context_id VARCHAR(512) NOT NULL COMMENT '拥有该传输流程的参与方上下文 ID。',
    dataplane_metadata CLOB COMMENT '数据平面元数据，JSON 文本。',
    data_address_alias CLOB COMMENT '可选的数据地址别名，EDC 引用命名数据地址时使用。'
);

COMMENT ON TABLE edc_transfer_process IS 'EDC 传输流程状态表，保存提供方和消费方数据传输的状态机数据。';

CREATE INDEX transfer_process_state ON edc_transfer_process(state, state_time_stamp);

CREATE TABLE edc_edr_entry (
    transfer_process_id VARCHAR(512) NOT NULL PRIMARY KEY COMMENT '生成该 EDR 记录的传输流程 ID。',
    agreement_id VARCHAR(512) NOT NULL COMMENT '该 EDR 关联的合同协议 ID。',
    asset_id VARCHAR(512) NOT NULL COMMENT '该 EDR 关联的资产 ID。',
    provider_id VARCHAR(512) NOT NULL COMMENT '提供方参与方 ID。',
    contract_negotiation_id VARCHAR(512) COMMENT '该协议关联的合同协商 ID；如果无法取得则为空。',
    created_at BIGINT NOT NULL COMMENT 'EDR 记录创建时间，Unix epoch 毫秒。',
    participant_context_id VARCHAR(512) NOT NULL COMMENT '拥有该 EDR 记录的参与方上下文 ID。'
);

COMMENT ON TABLE edc_edr_entry IS 'EDC Endpoint Data Reference 索引表，保存已完成或活跃传输的 EDR 查询元数据。';

CREATE TABLE edc_accesstokendata (
    id VARCHAR(512) NOT NULL PRIMARY KEY COMMENT '访问令牌数据 ID。',
    claim_token CLOB NOT NULL COMMENT '令牌声明 ClaimToken，JSON 文本。',
    data_address CLOB NOT NULL COMMENT '数据地址 DataAddress，JSON 文本。',
    additional_properties CLOB COMMENT '令牌附加属性，JSON 文本。'
);

COMMENT ON TABLE edc_accesstokendata IS 'EDC AccessTokenData 表，保存数据平面授权使用的令牌声明数据和关联数据地址。';
