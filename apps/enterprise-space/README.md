# enterprise-space-app

## 1. 项目定位

`enterprise-space-app` 是建立在当前 TDS 可信数据空间底座之上的企业级应用层，定位为：

`企业统一身份中心 + 内外部协同门户`

它不替代现有平台控制台，而是面向企业内部员工、租户管理员、数据运营人员、审批人员和外部伙伴，提供统一登录、租户与组织管理、资产发布、数据申请、审批协同、订阅回调、使用记录与审计查询等业务化能力。

## 2. 设计依据

本目录下详细设计同时遵循以下约束：

1. [AGENT.md](/Users/guokemeng/own/code/dsp-connector/apps/enterprise-space/AGENT.md)
2. [生产级架构蓝图与模块拆分.md](/Users/guokemeng/own/code/dsp-connector/docs/roadmap/生产级架构蓝图与模块拆分.md)
3. [企业统一身份与内外部协同应用模块完整设计.md](/Users/guokemeng/own/code/dsp-connector/docs/roadmap/企业统一身份与内外部协同应用模块完整设计.md)
4. [企业协同空间可信身份与钱包功能设计.md](/Users/guokemeng/own/code/dsp-connector/docs/roadmap/企业协同空间可信身份与钱包功能设计.md)
5. [企业协同空间非开发人员操作手册.md](/Users/guokemeng/own/code/dsp-connector/docs/current/企业协同空间非开发人员操作手册.md) / [PDF](/Users/guokemeng/own/code/dsp-connector/docs/current/企业协同空间非开发人员操作手册.pdf)
6. [企业协同空间操作手册.md](/Users/guokemeng/own/code/dsp-connector/docs/current/企业协同空间操作手册.md)

## 3. 技术选型

### 3.1 后端

1. Java 21
2. Spring Boot 3.4.7
3. Spring Security 6
4. MyBatis-Plus
5. MySQL 8
6. Redis
7. OpenFeign 或 RestClient
8. `tds-business-sdk`

### 3.2 前端

1. Next.js
2. TypeScript
3. Ant Design
4. 当前不依赖 `@ant-design/pro-components` 和 `@ant-design/charts`
5. Tailwind CSS（可选，仅做少量布局微调）

## 4. 部署形态

一期建议采用：

`模块化单体 + 前后端分离`

原因：

1. 统一身份、租户、门户、申请审批和订阅回调之间耦合度高
2. 当前仓库已经具备底座层模块，应用层优先收敛业务边界而不是过早拆微服务
3. 更利于按本模块 `AGENT.md` 统一 DTO、VO、Entity、API 和 SQL 规范

后续可按业务量拆分为：

1. `identity-center-service`
2. `collaboration-portal-service`
3. `approval-and-subscription-service`

## 5. 应用边界

### 5.1 应用层负责

1. 企业员工 IAM
2. 外部伙伴 IAM
3. 多租户、组织、部门、岗位、角色与应用授权
4. 数据目录业务化展示
5. 资产发布入口
6. 数据申请与审批
7. 订阅、回调、使用记录和消息中心
8. 面向员工和伙伴的统一前端门户

### 5.2 底座层负责

1. EDC 控制面、协议面和数据面
2. DID、VC、trusted issuer、STS 等可信主体身份
3. 底层资产、策略、合同和交换编排
4. 钱包、分账、链上可信事实
5. 联邦目录、节点目录、数据源接入和数据传输
6. 平台级可观测、告警、补偿、计价与账单

## 6. 文档结构

1. [backend/DESIGN.md](/Users/guokemeng/own/code/dsp-connector/apps/enterprise-space/backend/DESIGN.md)
   后端详细设计，覆盖模块分层、数据模型、接口、集成、安全与部署。
2. [frontend/DESIGN.md](/Users/guokemeng/own/code/dsp-connector/apps/enterprise-space/frontend/DESIGN.md)
   前端详细设计，覆盖页面、路由、API、状态管理、组件和交互规范。
3. [backend/TDS-INTEGRATION.md](/Users/guokemeng/own/code/dsp-connector/apps/enterprise-space/backend/TDS-INTEGRATION.md)
   应用层与可信数据空间底座的详细对接设计，覆盖 SDK 方法、对象映射、调用链和补偿策略。

## 7. 当前已落地能力

### 7.1 后端

1. Spring Boot 3.4.7 / JDK 21 工程骨架
2. 基于 MySQL `escb` 的登录、当前用户、首页工作台、目录、资产发布单、数据申请单、审批待办接口
3. Swagger / OpenAPI 文档
4. MyBatis-Plus 实体、Mapper、仓储、分页配置与 SQL 初始化脚本
5. 登录会话持久化、业务单据持久化、审批待办持久化与集成审计落库
6. TDS 集成层骨架与 typed client 封装
7. 可信身份治理接口，覆盖可信签发方、VC 凭证签发 / 校验 / 撤销、STS 临时访问票据
8. 目录、申请、审批后发布 / 交换 / 订阅链路已接入伙伴 VC / STS 强制校验
9. 目录治理接口，支持资产冻结、下线、恢复、治理记录和策略 / 合同模板台账
10. 资产发布链路已接入策略 / 合同模板，审批通过后按模板生成底座 Policy / ContractDefinition
11. 订阅回调已支持事件编号、幂等键、HMAC-SHA256 签名请求头、请求头摘要和重试日志追踪
12. Actuator 健康检查与 `/api/functional-checks` 功能检查接口
13. IAM 登录已支持 BCrypt 密码存储、历史明文密码登录后自动升级、失败次数锁定与锁定审计
14. IAM 已补齐 MFA 挑战接口，本地演示返回一次性验证码，生产可替换短信、邮件或 TOTP 通道
15. 目录治理已补齐执行治理规则、脱敏策略、水印开关、血缘摘要和质量检查接口
16. 集成补偿任务已补齐 Outbox 事件编号、死信原因与死信时间，便于生产排障和重放
17. 钱包结算已补齐账期、对账状态、对账摘要和批量对账接口
18. STS 授权已补齐 DCP 证明编号、证明状态和证明摘要，用于可信访问链路追踪
19. 可信主体业务快照 `trust_subject_profile` 已落库，聚合查询会同步内部/伙伴可信身份状态
20. 钱包账户展示快照 `wallet_account_snapshot` 已接入 wallet-service，同步失败时保留本地账本降级说明
21. 钱包结算复核表 `wallet_settlement_review_request` 已落库，用户/伙伴复核申请进入治理中心处理闭环
22. 可信凭证到期扫描和提醒接口已补齐
23. 钱包账单中心、结算单/发票导出、异常申诉、结算规则和三级钱包视图已补齐

### 7.2 前端

1. Next.js + TypeScript + Ant Design 工程骨架
2. 登录页
3. 首页工作台
4. 数据目录页
5. 数据申请页
6. 资产发布页
7. 待我审批页
8. 会话存储、业务单据创建与 API 请求封装
9. 治理中心可信身份视图，支持签发方刷新、凭证生命周期和 STS 授权查看
10. 申请详情展示可信凭证、STS 授权和可信校验状态
11. 数据目录高级筛选与治理中心资产治理页签
12. 资产发布页支持模板选择，并展示底座策略与合同定义回写信息
13. 治理中心系统健康页签，展示数据库、Redis、TDS 运行时和业务种子检查
14. 订阅回调日志展示事件编号、幂等键、签名算法、签名摘要和请求头摘要
15. 审计中心登录审计展示失败原因编码和账号锁定截止时间
16. 登录页已补齐 MFA 挑战获取与验证码输入，默认不强制但支持后端一键开启
17. 治理中心资产治理页已展示执行规则、质量状态，并支持规则保存与质检触发
18. 治理中心补偿任务页已展示 Outbox 事件、死信原因和死信时间
19. 治理中心钱包结算页已展示对账摘要，并支持手工触发批量对账
20. 治理中心 STS 授权页已展示 DCP 证明信息
21. 我的可信身份页已展示凭证到期提醒
22. 我的钱包页已支持结算流水关键字和状态筛选
23. 治理中心已支持可信凭证到期扫描和钱包结算人工复核处理
24. 治理中心钱包结算页已支持账单生成、结算单/发票导出、异常申诉处理、规则维护和机构/用户/应用三级视图
25. 我的钱包页已支持对单笔结算发起复核和异常申诉

## 8. 订阅回调验签约定

订阅任务执行时，后端会向端点发送 JSON 载荷，并附带以下请求头：

1. `X-TDS-Callback-Event-Id`：回调事件编号，用于全链路追踪。
2. `X-TDS-Callback-Timestamp`：毫秒时间戳，用于下游判断请求新鲜度。
3. `X-TDS-Callback-Idempotency-Key`：幂等键，下游应按该值去重。
4. `X-TDS-Callback-Signature-Algorithm`：签名算法，配置密钥时为 `HMAC-SHA256`。
5. `X-TDS-Callback-Signature`：签名摘要，签名内容为 `eventId + timestamp + idempotencyKey + payload` 的换行拼接文本。
6. `X-TDS-Source`：固定为 `enterprise-space-app`，用于识别来源系统。

下游系统只保存回调密钥，不应要求应用层明文传递密钥；重试时会沿用原事件编号和幂等键，避免同一业务事件被重复消费。

## 9. Swagger 与页面入口

1. 后端 Swagger：`http://localhost:8096/swagger-ui.html`
2. 后端 Actuator：`http://localhost:8096/actuator/health`
3. 后端功能检查：`http://localhost:8096/api/functional-checks`
4. 前端登录页：`http://localhost:3000/login`
5. 前端首页：`http://localhost:3000/home`
6. 前端目录页：`http://localhost:3000/catalog`
7. 前端数据申请页：`http://localhost:3000/applications`
8. 前端资产发布页：`http://localhost:3000/publish`
9. 前端待我审批页：`http://localhost:3000/approvals`
10. 前端我的可信身份：`http://localhost:3000/identity`
11. 前端我的钱包：`http://localhost:3000/wallet`
12. 前端治理中心：`http://localhost:3000/governance`

## 10. 启动脚本

脚本目录：

`apps/enterprise-space/scripts`

包含：

1. `bootstrap-sdk.sh`
2. `start-backend.sh`
3. `start-frontend.sh`
4. `verify.sh`

后端默认数据库参数：

1. Host：`127.0.0.1`
2. Port：`3306`
3. Database：`escb`
4. Username：`root`
5. Password：`rootroot`

## 11. 当前目录

```text
apps/enterprise-space/
  AGENT.md
  README.md
  backend/
    DESIGN.md
    TDS-INTEGRATION.md
  frontend/
    DESIGN.md
```

主要源码目录：

```text
apps/enterprise-space/
  backend/
    src/main/java/org/tds/enterprise
    src/main/resources
  frontend/
    src
```

## 12. 一期目标

一期目标不是做一个“大而全”的中台，而是先形成企业级可用的最小闭环：

1. 内部员工可统一登录
2. 外部伙伴可受邀接入
3. 能按租户识别内部与外部身份
4. 能浏览目录、发布资产、提交申请和处理审批
5. 能看到订阅结果、回调记录和使用留痕
6. 能通过应用层统一封装底座能力，不直接暴露底层复杂协议模型

## 13. 交付原则

后续进入编码阶段时，每个需求至少同步交付：

1. 后端代码
2. 前端代码
3. SQL 脚本
4. 路由、导航、权限
5. 文档更新
6. 验证记录
