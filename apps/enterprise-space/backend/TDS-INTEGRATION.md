# enterprise-space-app TDS Integration Design

## 1. 目标

本文档补充说明 `enterprise-space-app-backend` 如何与当前仓库中的 TDS 可信数据空间底座对接，重点回答：

1. 应用层与底座层的边界如何划分
2. 后端通过哪些客户端接入底座
3. 每条核心业务链路在什么时机调用底座
4. 本地业务单据如何与底座对象建立映射
5. 对接失败时如何补偿与审计

## 2. 总体对接原则

### 2.1 对接分层

```text
Vue Portal
  -> enterprise-space-app-backend
  -> foundation/integration
  -> tds-business-sdk / integration client
  -> TDS 底座
     -> edc-connector
     -> identity-service
     -> wallet-service
     -> blockchain / auditable facts
```

### 2.2 基本原则

1. 前端绝不直接调用底座接口
2. 应用层只暴露业务语义，不暴露底座原始对象模型
3. 优先使用 `tds-business-sdk` 的 `TdsTypedSpaceClient`
4. 只有 SDK 未覆盖的能力，才补充自定义 `integration client`
5. 所有对底座的调用必须带完整租户与用户上下文
6. 所有关键调用都要落 `integration_audit_log`

## 3. 当前可复用的底座接入能力

根据 [packages/tds-business-sdk/README.md](/Users/guokemeng/own/code/dsp-connector/packages/tds-business-sdk/README.md:1)，当前 `TdsTypedSpaceClient` 已经覆盖：

1. 运行状态与持久化：`getStatus`、`getPersistence`
2. 身份颁发：`getIdentityIssuerStatus`、`upsertIdentityProfile`、`issueIdentityCredential`
3. DID 与节点发现：`registerDid`、`resolveDid`、`discoverNode`、`syncNodes`
4. 钱包与分账：`upsertWallet`、`triggerWalletSettlement`
5. 资产、策略、合同：`createAsset`、策略模板、合同定义、`publishDataOffering`
6. 目录、协商、传输：`requestCatalog`、`startDataExchange`、`getExchangeStatus`
7. 业务台账：`recordBusinessTransfer`
8. 数仓模板治理：`warehouse-templates`

这意味着 `enterprise-space-app` 的大部分一期对接，不需要直接拼接 JSON 管理接口，而可以围绕 typed client 封装本地集成服务。

## 4. 应用对象与底座对象映射

| 应用层对象 | 本地表 | 底座对象 | 说明 |
| --- | --- | --- | --- |
| 租户 | `tenant_info` | 无直接一一映射 | 底座主要感知租户上下文，不承担企业租户主档 |
| 员工 / 伙伴用户 | `employee_user` / `partner_user_account` | 无直接一一映射 | 人员身份在应用层，底座主要识别参与方与请求上下文 |
| 伙伴机构 | `partner_org_info` | `participantId` / `organizationId` / `did` | 机构级主体需要映射到底座可信身份 |
| 目录缓存 | `catalog_asset_cache` | catalog item / asset metadata | 应用层从底座目录同步后做业务化缓存 |
| 资产草稿 | `asset_draft` | 无 | 草稿只存在应用层 |
| 资产发布单 | `asset_publish_order` | `assetId` / `policyId` / `contractDefinitionId` | 审批通过后创建底座对象 |
| 数据申请单 | `data_application_order` | `contractId` / `negotiationId` / `transferId` | 审批通过后发起交换 |
| 订阅任务 | `subscription_task` | transfer / contract / callback target | 周期性或一次性交付任务 |
| 使用记录 | `application_execution_record` | exchange status / audit / business transfer | 聚合展示，不直接替代底座台账 |
| 钱包结算台账 | 本地扩展表 | wallet settlement | 后续与 `wallet-service` 对账 |

## 5. 集成包设计

建议在 `foundation/integration` 中建立以下封装：

```text
foundation/integration
  config
    TdsClientConfig
  context
    TdsRequestContext
    TdsRequestContextBuilder
  client
    TdsCatalogClient
    TdsAssetClient
    TdsExchangeClient
    TdsIdentityClient
    TdsWalletClient
  service
    TdsCatalogIntegrationService
    TdsAssetPublishIntegrationService
    TdsExchangeIntegrationService
    TdsIdentityIntegrationService
    TdsWalletIntegrationService
  log
    IntegrationAuditLogger
  exception
    TdsIntegrationException
```

职责说明：

1. `client` 只包装 SDK 方法和底层请求
2. `service` 负责本地 DTO/VO 与 SDK 请求对象之间的转换
3. `TdsRequestContext` 负责传递 `tenantId / orgId / userId / roleCodes / userType / requestId`
4. `IntegrationAuditLogger` 统一记录请求摘要、响应摘要、耗时、结果和错误

## 6. 运行时上下文透传

所有对接调用都要由 `TenantContext` 构建 `TdsRequestContext`，最少透传以下字段：

1. `requestId`
2. `tenantId`
3. `orgId`
4. `userId`
5. `roleCodes`
6. `userType`
7. `sourceSystem=enterprise-space-app`

建议做法：

1. 应用层 Controller 进入后构建 `TenantContext`
2. `application service` 调用集成服务时显式传 `TdsRequestContext`
3. 集成服务将上下文注入 SDK 请求对象的扩展字段或 headers
4. 集成日志表落完整调用主体信息

## 7. 核心对接场景

### 7.1 场景 A：伙伴机构可信身份接入

适用时机：

1. 伙伴机构审核通过
2. 需要把机构纳入可信数据空间参与方体系

推荐调用顺序：

1. `registerDid`
2. `upsertIdentityProfile`
3. 按需要 `issueIdentityCredential`
4. `discoverNode` 或 `syncNodes`

本地回写字段：

1. `partner_org_info.participant_id`
2. `partner_org_info.did`
3. `partner_org_info.identity_status`
4. `partner_org_certification.credential_id`
5. `partner_org_certification.issuer_did`

说明：

1. 这里映射的是“伙伴机构作为数据空间主体”的身份
2. 不是把每个员工都注册成底座 DID
3. 人员账号仍留在应用层 IAM

### 7.2 场景 B：目录同步

适用时机：

1. 首页或目录页定时刷新
2. 用户主动点击“同步目录”
3. 新伙伴或新节点接入后刷新可见资产

推荐调用：

1. `requestCatalog`
2. 必要时 `discoverNode` / `resolveNodeAddressByDid`
3. 节点同步时 `syncNodes`

本地落表：

1. `catalog_asset_cache`
2. `catalog_asset_field`
3. `catalog_sync_record`

处理方式：

1. 将 catalog 中的技术字段转换成业务目录字段
2. 结合本地租户、部门、敏感级别、审批规则做二次加工
3. 前端只看本地缓存，不直接消费底座原始目录响应

### 7.3 场景 C：资产发布

适用时机：

1. 外部伙伴提交资产发布单并审批通过
2. 平台内部数据运营发布数据产品

推荐调用方式：

优先使用 `publishDataOffering` 一次性创建：

1. Asset
2. PolicyDefinition
3. ContractDefinition

如果场景更复杂，可拆成：

1. `createAsset`
2. `createPolicyDefinition`
3. `createContractDefinition`

本地准备数据：

1. `asset_draft`
2. `asset_draft_field`
3. `asset_delivery_config`
4. `asset_publish_snapshot`

本地回写数据：

1. `asset_publish_order.asset_id`
2. `asset_publish_order.policy_id`
3. `asset_publish_order.contract_definition_ids`
4. `asset_publish_order.publish_status`
5. `asset_publish_order.publish_error_message`

关键约束：

1. 只有审批通过后才允许真正调用底座发布
2. 发布单必须绑定租户、组织、发布人和责任人
3. 一次发布失败不能直接丢失草稿，要保留可重试状态

### 7.4 场景 D：数据申请与交换

适用时机：

1. 员工申请某个目录资产并审批通过
2. 审批完成后需要发起一次真实交换

推荐调用方式：

优先使用高阶接口：

1. `startDataExchange`

等价逻辑包括：

1. `requestCatalog`
2. `negotiateContract`
3. `startTransfer`
4. `recordBusinessTransfer`

本地准备数据：

1. `data_application_order`
2. `data_application_item`
3. 审批轨迹与用途信息
4. 回调地址或订阅目标

本地回写数据：

1. `data_application_order.negotiation_id`
2. `data_application_order.contract_id`
3. `data_application_order.transfer_id`
4. `application_execution_record.exchange_status`
5. `application_execution_record.last_sync_time`

关键约束：

1. 申请单是企业业务主单
2. `contractId / negotiationId / transferId` 是底座执行对象
3. 页面详情必须把两者关联展示，但不能把底座对象当主表

### 7.5 场景 E：交换状态查询

适用时机：

1. 用户打开申请详情
2. 运营排查交换失败
3. 定时刷新执行进度

推荐调用：

1. `getExchangeStatus`
2. 必要时 `getContract`
3. `getTransfer`
4. `getTransferAudit`
5. `getBusinessTransfer`

本地处理：

1. 更新 `application_execution_record`
2. 记录最近一次状态快照
3. 对失败状态触发告警或人工补偿

### 7.6 场景 F：订阅与回调

适用时机：

1. 申请单审批通过后创建周期订阅
2. 周期性触发底座交付
3. 应用层维护回调地址与业务回执

推荐调用：

1. 通过 `startDataExchange` 或传输接口触发交付
2. 交付完成后由应用层发送业务回调
3. 用 `getExchangeStatus` 对账交付状态

本地回写：

1. `subscription_task`
2. `subscription_delivery_record`
3. `subscription_callback_log`

说明：

1. 底座负责交换执行
2. 应用层负责业务订阅任务编排与回调结果管理

### 7.7 场景 G：钱包与结算

适用时机：

1. 后续需要按次、按量或按订阅结算
2. 交换成功后触发钱包分账

推荐调用：

1. `upsertWallet`
2. `triggerWalletSettlement`
3. `listWalletSettlements`

本地回写：

1. 申请单或订阅任务上的结算状态
2. 本地结算对账台账
3. `integration_audit_log`

说明：

1. 一期可以只保留接口和日志，不急着前端产品化
2. 但数据模型要预留 `walletUserId / settlementId / rewardStatus`

## 8. 场景与 SDK 方法对照表

| 业务场景 | 优先 SDK 方法 | 应用层封装服务 |
| --- | --- | --- |
| 伙伴主体身份注册 | `registerDid` / `upsertIdentityProfile` / `issueIdentityCredential` | `TdsIdentityIntegrationService` |
| 节点发现与目录同步 | `discoverNode` / `syncNodes` / `requestCatalog` | `TdsCatalogIntegrationService` |
| 资产发布 | `publishDataOffering` 或 `createAsset` + 策略 + 合同 | `TdsAssetPublishIntegrationService` |
| 申请执行交换 | `startDataExchange` | `TdsExchangeIntegrationService` |
| 查询交换状态 | `getExchangeStatus` / `getTransferAudit` | `TdsExchangeIntegrationService` |
| 业务传输回写 | `recordBusinessTransfer` | `TdsExchangeIntegrationService` |
| 钱包结算 | `upsertWallet` / `triggerWalletSettlement` | `TdsWalletIntegrationService` |

## 9. 时序建议

### 9.1 资产发布

```mermaid
sequenceDiagram
    participant User as Partner User
    participant App as enterprise-space-app
    participant WF as Workflow
    participant TDS as TDS SDK / Connector

    User->>App: 提交资产发布单
    App->>WF: 创建审批实例
    WF-->>App: 审批通过
    App->>TDS: publishDataOffering
    TDS-->>App: assetId/policyId/contractDefinitionIds
    App->>App: 回写发布单与审计日志
```

### 9.2 数据申请

```mermaid
sequenceDiagram
    participant User as Employee
    participant App as enterprise-space-app
    participant WF as Workflow
    participant TDS as TDS SDK / Connector

    User->>App: 提交申请单
    App->>WF: 创建审批实例
    WF-->>App: 审批通过
    App->>TDS: startDataExchange
    TDS-->>App: negotiationId/contractId/transferId
    App->>App: 回写申请单和执行记录
    App->>TDS: getExchangeStatus
    TDS-->>App: 交换状态/审计状态
```

## 10. 异常与补偿设计

### 10.1 必须补偿的异常

1. SDK 调用成功，但本地事务提交失败
2. 本地审批通过，但底座调用失败
3. 目录同步过程中部分节点成功、部分节点失败
4. 交换已成功，但应用层回调失败
5. 钱包分账已触发，但本地结算状态未更新

### 10.2 补偿任务建议

建议新增补偿表：

1. `integration_retry_task`
2. `integration_state_snapshot`

任务类型建议：

1. `ASSET_PUBLISH_RETRY`
2. `EXCHANGE_START_RETRY`
3. `EXCHANGE_STATUS_SYNC`
4. `CATALOG_SYNC_RETRY`
5. `CALLBACK_RETRY`
6. `WALLET_SETTLEMENT_RETRY`

### 10.3 幂等控制

以下动作需要业务幂等键：

1. 资产发布
2. 交换发起
3. 回调发送
4. 钱包分账触发

幂等键建议：

1. `publishOrderNo`
2. `applicationOrderNo`
3. `subscriptionDeliveryNo`
4. `settlementTriggerNo`

## 11. 审计设计

所有对底座的关键调用必须写入 `integration_audit_log`，建议字段：

1. `request_id`
2. `tenant_id`
3. `org_id`
4. `user_id`
5. `business_type`
6. `business_id`
7. `integration_target`
8. `operation_name`
9. `request_summary`
10. `response_summary`
11. `success_flag`
12. `error_code`
13. `error_message`
14. `duration_ms`
15. `created_at`

## 12. 一期实施顺序

### 12.1 第一批

1. `TdsClientConfig`
2. `TdsRequestContext`
3. `IntegrationAuditLogger`
4. `TdsCatalogIntegrationService`
5. `TdsAssetPublishIntegrationService`
6. `TdsExchangeIntegrationService`

### 12.2 第二批

1. `TdsIdentityIntegrationService`
2. `TdsWalletIntegrationService`
3. 补偿任务与状态同步任务

## 13. 明确不放在应用层的内容

以下能力继续归底座，不在 `enterprise-space-app` 重复实现：

1. EDC Control Plane 状态机
2. 协议面处理
3. Data Plane 传输执行
4. DID 文档底层解析与链上锚定
5. 钱包链上结算实现
6. 联邦目录底层同步机制

## 14. 下一步编码建议

如果继续落代码，建议按下面顺序推进：

1. 先在 `backend` 搭 `foundation/integration` 骨架
2. 先接 `requestCatalog`、`publishDataOffering`、`startDataExchange` 三条主链
3. 再补 `getExchangeStatus` 和 `integration_audit_log`
4. 最后再接身份和钱包扩展能力
