# enterprise-space-app Backend Design

## 1. 设计目标

后端承担企业统一身份中心与内外部协同门户的业务中台职责，目标是：

1. 为内部员工和外部伙伴提供统一认证、授权和租户隔离能力
2. 以业务语义封装 TDS 底座能力，屏蔽 EDC 原生复杂模型
3. 提供目录、发布、申请、审批、订阅、回调、审计等企业级应用服务
4. 在 Spring Boot 3.4.7 和 Java 21 上保持清晰分层与可持续演进

## 2. 技术基线

1. JDK：21
2. Spring Boot：3.4.7
3. Spring MVC + Validation
4. Spring Security 6
5. MyBatis-Plus
6. MySQL 8
7. Redis
8. Jackson
9. OpenFeign 或 Spring RestClient
10. Lombok
11. Maven

## 3. 部署形态

### 3.1 一期建议

采用模块化单体：

1. 一个 `enterprise-space-app-backend`
2. 一个业务数据库 `tds_enterprise_app`
3. 一个 Redis 实例承载会话、验证码、幂等键和热点缓存

### 3.2 后续演进

在以下场景出现后再拆分：

1. 身份中心与门户业务发布节奏明显不同
2. 订阅回调流量远大于普通业务流量
3. 审批、通知、回调需要异步独立扩缩容

## 4. 分层与目录设计

严格遵循 `apps/enterprise-space/AGENT.md`，采用 `app / foundation / domain` 三层模型。

```text
apps/enterprise-space/backend
  src/main/java/org/tds/enterprise
    app
      bootstrap
      config
      web
        controller
        advice
        filter
    foundation
      api
      exception
      security
      tenant
      mybatis
      util
      integration
    domain
      identity
        contract
        application
        infrastructure
        model
      tenant
        contract
        application
        infrastructure
        model
      partner
        contract
        application
        infrastructure
        model
      catalog
        contract
        application
        infrastructure
        model
      asset
        contract
        application
        infrastructure
        model
      applicationform
        contract
        application
        infrastructure
        model
      workflow
        contract
        application
        infrastructure
        model
      subscription
        contract
        application
        infrastructure
        model
      audit
        contract
        application
        infrastructure
        model
  src/main/resources
    application.yml
    mapper
    sql
      identity
      tenant
      partner
      catalog
      asset
      applicationform
      workflow
      subscription
      audit
```

说明：

1. `app` 只放启动、配置、控制器和 Web 适配，不承载业务核心逻辑
2. `foundation` 放统一返回体、分页、异常、租户上下文、安全、客户端与公共能力
3. `domain` 按业务域拆分，每个业务域内部再拆 `contract / application / infrastructure / model`

## 5. 领域模块拆分

### 5.1 `identity`

职责：

1. 登录、登出、刷新会话
2. 本地账号认证
3. OIDC / OAuth2 / LDAP 身份源适配
4. 用户主档同步与会话签发
5. 内外部用户统一认证抽象

核心对象：

1. `IdentitySource`
2. `UserSession`
3. `LoginTicket`
4. `UserPrincipal`

### 5.2 `tenant`

职责：

1. 租户、组织、部门、岗位、应用管理
2. 角色、权限、数据范围授权
3. 租户上下文解析
4. 多租户隔离规则

核心对象：

1. `Tenant`
2. `Organization`
3. `Department`
4. `Position`
5. `Role`
6. `Permission`
7. `TenantApplication`

### 5.3 `partner`

职责：

1. 外部机构受邀入驻
2. 外部管理员与用户管理
3. 机构认证与接入状态管理
4. 伙伴组织与租户绑定

核心对象：

1. `PartnerOrganization`
2. `PartnerInvitation`
3. `PartnerUser`
4. `PartnerCertification`

### 5.4 `catalog`

职责：

1. 业务化目录缓存
2. 面向员工的目录搜索与筛选
3. 目录详情聚合展示
4. 目录同步状态与可申请状态管理
5. 资产冻结、下线、恢复和治理动作留痕
6. 策略模板与合同模板生命周期管理

核心对象：

1. `CatalogAsset`
2. `CatalogField`
3. `CatalogPolicyView`
4. `CatalogSyncRecord`
5. `CatalogGovernanceRecord`
6. `CatalogTemplate`

### 5.5 `asset`

职责：

1. 资产草稿、发布单、审批状态管理
2. 元数据补充与交付方式定义
3. 发布后与底座 `assetId` 映射
4. 发布失败补偿记录
5. 发布单绑定策略模板和合同模板
6. 审批通过后基于模板生成底座 Policy / ContractDefinition 请求

核心对象：

1. `AssetDraft`
2. `AssetPublishOrder`
3. `AssetMetadataSnapshot`
4. `AssetDeliveryConfig`
5. `CatalogTemplate`

### 5.6 `applicationform`

职责：

1. 数据申请单与申请明细管理
2. 用途、时效、范围、审批附件管理
3. 申请执行状态跟踪
4. 与交换、合同、订阅结果关联

核心对象：

1. `DataApplicationOrder`
2. `DataApplicationItem`
3. `ApplicationAttachment`
4. `ApplicationExecution`

### 5.7 `workflow`

职责：

1. 审批模板定义
2. 审批实例生成
3. 待办、已办、我发起、全量任务查询
4. 通过、驳回、打回、转办、加签动作记录

核心对象：

1. `WorkflowTemplate`
2. `WorkflowInstance`
3. `WorkflowTask`
4. `WorkflowActionRecord`

说明：

1. 一期不强依赖重型 BPM 引擎
2. 先用本地状态机 + 表驱动实现
3. 预留 `WorkflowEngineAdapter`，后续可切 Flowable 或 Camunda

### 5.8 `subscription`

职责：

1. 一次性提取与周期订阅管理
2. 回调地址配置
3. 回调日志和失败重试
4. 订阅状态与执行记录查询

核心对象：

1. `SubscriptionTask`
2. `SubscriptionEndpoint`
3. `SubscriptionDeliveryRecord`
4. `CallbackLog`

### 5.9 `audit`

职责：

1. 登录审计
2. 操作审计
3. 集成调用日志
4. 审批和订阅链路审计查询

核心对象：

1. `LoginAuditLog`
2. `OperationAuditLog`
3. `IntegrationAuditLog`
4. `BusinessTraceRecord`

### 5.10 `trust`

职责：

1. 可信签发方注册与状态观测
2. 伙伴 DID / VC 凭证生命周期管理
3. 凭证签发、校验、撤销和本地兜底保护
4. 基于有效凭证签发应用层 STS 临时访问票据
5. 与底座身份签发服务、DID 注册表和企业伙伴认证结果打通
6. 在目录访问、数据申请、审批后发布 / 交换 / 订阅链路上执行可信身份强制校验

核心对象：

1. `TrustedIssuer`
2. `TrustedIdentityCredential`
3. `StsAccessGrant`
4. `TrustedAccessGrant`

## 6. 包内职责约束

### 6.1 `contract`

只放：

1. DTO
2. QueryDTO
3. VO
4. 枚举型出参
5. Service 接口

### 6.2 `application`

只放：

1. 用例服务
2. 事务边界
3. 业务编排
4. 跨域协作

### 6.3 `infrastructure`

只放：

1. Entity
2. Mapper
3. Repository
4. 外部系统客户端
5. 持久化实现

### 6.4 `model`

只放：

1. 聚合根
2. 领域对象
3. 领域服务
4. 领域规则

## 7. 统一接口规范

遵循 `apps/enterprise-space/AGENT.md`，统一前缀：

`/api/enterprise-space`

每个资源型 Controller 默认提供：

1. `GET /getById`
2. `POST /save`
3. `PUT /update`
4. `DELETE /delete`
5. `POST /list`

扩展动作接口采用动词后缀，例如：

1. `/submit`
2. `/approve`
3. `/reject`
4. `/invite`
5. `/sync`
6. `/retry`

统一响应结构：

```json
{
  "code": "0",
  "message": "success",
  "data": {},
  "requestId": "uuid"
}
```

分页请求字段：

1. `pageNo`
2. `pageSize`
3. `sortField`
4. `sortOrder`
5. `keyword`

分页响应字段：

1. `records`
2. `total`
3. `size`
4. `current`
5. `pages`

## 8. Controller 设计

### 8.1 身份与当前会话

1. `IamLoginController`
   - `POST /api/enterprise-space/iam/login`
   - `POST /api/enterprise-space/iam/logout`
   - `POST /api/enterprise-space/iam/refreshToken`
   - `POST /api/enterprise-space/iam/idp/list`
2. `MeController`
   - `GET /api/enterprise-space/me/profile`
   - `POST /api/enterprise-space/me/menu/list`
   - `POST /api/enterprise-space/me/permission/list`

### 8.2 租户与组织

1. `TenantController`
   - `GET /getById`
   - `POST /save`
   - `PUT /update`
   - `DELETE /delete`
   - `POST /list`
   - `POST /enable`
   - `POST /disable`
2. `DepartmentController`
3. `EmployeeUserController`
4. `RoleController`
5. `IdentitySourceController`
6. `TenantApplicationController`

### 8.3 伙伴接入

1. `PartnerOrganizationController`
2. `PartnerInvitationController`
3. `PartnerUserController`

扩展动作：

1. `/invite`
2. `/acceptInvite`
3. `/completeCertification`
4. `/resetPassword`

### 8.4 目录与资产

1. `CatalogAssetController`
2. `AssetDraftController`
3. `AssetPublishOrderController`
4. `CatalogGovernanceController`

扩展动作：

1. `/syncCatalog`
2. `/submitPublish`
3. `/withdraw`
4. `/republish`
5. `/catalog-governance/freeze`
6. `/catalog-governance/offline`
7. `/catalog-governance/restore`
8. `/catalog-governance/template/save`

### 8.5 申请与审批

1. `DataApplicationOrderController`
2. `WorkflowTaskController`
3. `WorkflowInstanceController`

扩展动作：

1. `/submit`
2. `/approve`
3. `/reject`
4. `/returnForSupplement`
5. `/transfer`
6. `/addSign`

### 8.6 订阅与审计

1. `SubscriptionTaskController`
2. `CallbackLogController`
3. `UsageRecordController`
4. `AuditController`

扩展动作：

1. `/executeNow`
2. `/retry`
3. `/pause`
4. `/resume`

### 8.7 可信身份治理

1. `TrustController`

扩展动作：

1. `/issuer/status`
2. `/issuer/list`
3. `/issuer/save`
4. `/credential/list`
5. `/credential/issue`
6. `/credential/verify`
7. `/credential/revoke`
8. `/sts/list`
9. `/sts/issue`

## 9. 核心业务链路

### 9.1 员工登录链路

1. 前端请求身份源列表
2. 用户选择本地账号或租户身份源
3. `identity` 域完成认证
4. 系统组装 `tenantId / orgId / userId / roleSet / userType`
5. 签发访问令牌与刷新令牌
6. 写入 Redis 会话与登录审计
7. 前端基于 `me/profile` 和 `me/menu/list` 初始化工作台

### 9.2 外部伙伴入驻链路

1. 平台管理员发起机构邀请
2. 外部机构管理员接收邀请并激活账号
3. 机构完成基础资料与认证提交
4. 平台审核通过后启用伙伴租户视图
5. 外部管理员创建本机构用户并授权角色

### 9.3 资产发布链路

1. 外部发布人员创建资产草稿
2. 补充元数据、字段分级、交付方式和责任人
3. 提交发布单
4. 工作流生成审批实例
5. 审批通过后调用 `tds-business-sdk`
6. 底座返回 `assetId / policyId / contractDefinitionId`
7. 本地更新发布状态并写集成日志

### 9.4 数据申请链路

1. 员工浏览业务目录并创建申请单
2. 填写用途、时间范围、系统、附件和审批单号
3. 提交后进入两级审批
4. 审批通过后调用底座发起交换或订阅
5. 记录执行状态、回执和失败原因
6. 用户从申请详情页查看审批、执行和回调全过程

## 10. 数据库设计

数据库建议：`tds_enterprise_app`

### 10.1 IAM 与租户域

1. `tenant_info`
2. `tenant_org`
3. `tenant_department`
4. `tenant_position`
5. `employee_user`
6. `employee_user_account`
7. `role_info`
8. `permission_point`
9. `user_role_rel`
10. `role_permission_rel`
11. `tenant_idp_config`
12. `tenant_application_binding`
13. `user_session_token`

### 10.2 伙伴域

1. `partner_org_info`
2. `partner_org_certification`
3. `partner_invitation_record`
4. `partner_user_account`
5. `partner_user_role_rel`

### 10.3 目录与资产域

1. `catalog_asset_cache`
2. `catalog_asset_field`
3. `catalog_sync_record`
4. `catalog_asset_governance_record`
5. `catalog_policy_contract_template`
6. `asset_draft`
7. `asset_draft_field`
8. `asset_publish_order`
9. `asset_publish_snapshot`
10. `asset_delivery_config`

### 10.4 申请与流程域

1. `data_application_order`
2. `data_application_item`
3. `application_attachment`
4. `application_execution_record`
5. `workflow_template`
6. `workflow_instance`
7. `workflow_task`
8. `workflow_action_record`

### 10.5 订阅与审计域

1. `subscription_task`
2. `subscription_endpoint`
3. `subscription_delivery_record`
4. `subscription_callback_log`
5. `login_audit_log`
6. `operation_audit_log`
7. `integration_audit_log`
8. `notification_record`

### 10.6 通用字段

所有业务主表建议统一具备：

1. `id`
2. `tenant_id`
3. `org_id`
4. `status`
5. `deleted`
6. `created_by`
7. `created_at`
8. `updated_by`
9. `updated_at`
10. `version`

说明：

1. `tenant_id` 为强制隔离字段
2. `deleted` 使用逻辑删除时需明确语义
3. `version` 用于乐观锁，适合审批、订阅、发布等状态切换表

## 11. 关键 DTO / VO 设计

### 11.1 DTO 命名

1. `TenantSaveDTO`
2. `TenantQueryDTO`
3. `EmployeeUserSaveDTO`
4. `AssetPublishOrderSaveDTO`
5. `DataApplicationOrderSaveDTO`
6. `WorkflowTaskActionDTO`
7. `SubscriptionTaskSaveDTO`

### 11.2 VO 命名

1. `TenantVO`
2. `EmployeeUserVO`
3. `CatalogAssetVO`
4. `AssetPublishOrderDetailVO`
5. `DataApplicationOrderDetailVO`
6. `WorkflowTaskVO`
7. `SubscriptionTaskVO`

## 12. 多租户与安全设计

### 12.1 租户上下文

请求进入后按以下优先级解析租户：

1. 已登录会话中的 `tenantId`
2. 受控请求头 `X-Tenant-Id`
3. 登录页选择的租户编码

`TenantContext` 在网关或应用过滤器中构建，并向下游服务透传：

1. `X-Request-Id`
2. `X-Tenant-Id`
3. `X-Org-Id`
4. `X-User-Id`
5. `X-Role-Codes`
6. `X-User-Type`

### 12.2 认证方式

一期支持：

1. 本地账号密码
2. OIDC
3. OAuth2
4. LDAP
5. 受邀伙伴账号

### 12.3 授权模型

采用：

`RBAC + Data Scope`

权限分三层：

1. 菜单权限
2. 按钮权限
3. 数据范围权限

数据范围建议至少支持：

1. 本人
2. 本部门
3. 本组织
4. 本租户
5. 指定伙伴机构

### 12.4 审计要求

必须记录：

1. 登录成功与失败
2. 身份源切换
3. 租户切换
4. 资产发布提交与审批
5. 申请提交与审批
6. 订阅创建、暂停、恢复和回调重试
7. 对底座的关键集成调用

## 13. 与底座集成设计

### 13.1 集成原则

1. 优先调用 `tds-business-sdk`
2. 仅在 SDK 不覆盖时补充 `integration client`
3. 前端绝不直接调用底座接口
4. 应用层统一封装业务语义

### 13.2 集成客户端

建议在 `foundation/integration` 中拆分：

1. `TdsAssetClient`
2. `TdsCatalogClient`
3. `TdsApplicationClient`
4. `TdsSubscriptionClient`
5. `IdentityServiceClient`
6. `WalletServiceClient`

### 13.3 典型集成调用

1. 资产发布审批通过后：
   解析发布单绑定的策略 / 合同模板，生成底座资产、ODRL Policy 和 ContractDefinition
2. 数据申请审批通过后：
   调用底座发起合同协商、传输或订阅
3. 伙伴机构认证通过后：
   调用底座注册 DID、创建身份主档，并把 VC 凭证纳入 `trust` 模块生命周期台账
4. 业务系统访问底座前：
   基于有效 VC 凭证签发 STS 临时票据，后续可替换为底座正式 STS 服务
5. 目录查询、申请创建和审批通过后的发布 / 交换 / 订阅：
   对伙伴机构强制校验 DID、VC 状态和过期时间，并写入 STS 授权台账
6. 查询使用记录时：
   聚合本地申请单、底座执行状态和回调日志

### 13.4 失败补偿

对以下动作建立补偿任务：

1. 发布成功但本地状态未更新
2. 审批通过但底座调用失败
3. 回调发送失败
4. 同步目录失败

## 14. 缓存与异步设计

### 14.1 Redis 场景

1. 登录会话
2. 刷新令牌
3. 身份源短缓存
4. 目录热点缓存
5. 幂等键
6. 审批动作防重

### 14.2 异步任务

建议使用 Spring Scheduler 或消息队列承载：

1. 目录同步
2. 回调重试
3. 伙伴邀请过期清理
4. 审计归档
5. 补偿任务重放

## 15. 配置设计

`application.yml` 建议至少包含：

1. `spring.datasource`
2. `spring.data.redis`
3. `enterprise.security`
4. `enterprise.tenant`
5. `enterprise.idp`
6. `enterprise.integration.tds`
7. `enterprise.integration.identity`
8. `enterprise.integration.wallet`
9. `enterprise.callback`

敏感配置进入环境变量或密钥系统，不写死在仓库中。

## 16. 测试策略

### 16.1 单元测试

覆盖：

1. 领域规则
2. 审批状态机
3. 租户上下文解析
4. 权限判定

### 16.2 集成测试

覆盖：

1. 登录与会话
2. 资产发布链路
3. 申请审批链路
4. 订阅回调链路
5. SDK 集成调用

### 16.3 验收测试

覆盖：

1. 内部员工登录并提交申请
2. 外部伙伴受邀入驻并发布资产
3. 审批通过后底座状态同步
4. 回调失败后重试成功

## 17. 一期实施优先级

### 17.1 P0

1. 登录与身份源
2. 租户、员工、角色
3. 伙伴机构与邀请
4. 目录查询
5. 资产草稿与发布单
6. 申请单与两级审批

### 17.2 P1

1. 订阅任务
2. 回调日志
3. 使用记录
4. 审计检索
5. 通知中心

### 17.3 P2

1. 正式 OIDC / LDAP 双向同步
2. 更细粒度数据范围
3. 消息中心
4. 补偿任务中心
