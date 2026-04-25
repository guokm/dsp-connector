# 生产级数据市场整体架构

本文档描述当前仓库中的生产级目标架构：数据市场是统一控制面，负责多企业入驻、Connector 管理、资产上架、使用申请、授权、计费和审计；企业协同空间负责企业内部资产治理和成员协同；可信数据空间作为底座，提供 DID/VC、合约、STS、Connector 数据交换和可验证审计。

生产级缺失项和补录优先级见 [PRODUCTION_GAP_ANALYSIS.md](PRODUCTION_GAP_ANALYSIS.md)。

## 总体架构图

```mermaid
flowchart TB
  User["企业用户 / 个人用户"]
  Admin["平台管理员"]
  Gateway["统一 SSO 网关\nOIDC / JWT / 受信 Header"]

  subgraph Market["数据市场控制面 apps/market"]
    MarketAdmin["市场后台\n组织 / Connector / 审计 / 计费"]
    MarketPortal["市场门户\n注册 / 浏览资产 / 申请使用"]
    MarketApi["Market Backend\n账号协同 / 资产订单 / STS 编排"]
    MarketDb[("Market MySQL\n账号 / 组织 / Connector / Listing / Order / Outbox")]
    Outbox["Outbox + Retry\n底座调用结果回写"]
  end

  subgraph EnterpriseSpace["企业协同空间 apps/enterprise-space"]
    EnterprisePortal["企业协同门户\n资产草稿 / 审批 / 成员授权"]
    EnterpriseApi["Enterprise Backend\n发布事件 / 成员授权事件"]
    EnterpriseDb[("Enterprise MySQL")]
  end

  subgraph Identity["身份与凭证底座"]
    IdentityService["identity-service\nDID 签发 / VC 签发 / 验证"]
    WalletService["wallet-service\n凭证保管 / 钱包操作"]
  end

  subgraph TrustedSpace["可信数据空间底座"]
    EDCProvider["企业 Provider Connector A/B/C"]
    EDCConsumer["Consumer / Market Hosted Connector"]
    Contract["Contract Negotiation\nPolicy / Agreement"]
    Transfer["Transfer Process\nData Plane / DSP"]
    Warehouse["Mock / Production Warehouse"]
  end

  User --> Gateway
  Admin --> Gateway
  Gateway --> MarketAdmin
  Gateway --> MarketPortal
  Gateway --> EnterprisePortal

  MarketAdmin --> MarketApi
  MarketPortal --> MarketApi
  MarketApi --> MarketDb
  MarketApi --> Outbox

  EnterprisePortal --> EnterpriseApi
  EnterpriseApi --> EnterpriseDb
  EnterpriseApi -- "asset-published.v1\nmembership-authorized.v1" --> MarketApi

  MarketApi -- "DID / VC / STS 请求" --> IdentityService
  IdentityService --> WalletService
  MarketApi -- "Connector 凭证 / 挑战验证" --> IdentityService

  Outbox -- "Contract / STS / Transfer 编排" --> EDCProvider
  Outbox --> EDCConsumer
  EDCProvider --> Contract
  EDCConsumer --> Contract
  Contract --> Transfer
  Transfer --> Warehouse
  Transfer -- "交换结果 / 交付记录" --> MarketApi
```

## 关键业务流程

1. 用户通过统一 SSO 网关登录，网关校验 OIDC/JWT 后向市场和企业协同空间透传受信主体信息。
2. 市场创建或同步平台账号，账号可以代表个人主体或多个企业成员主体，形成账号协同上下文。
3. 企业在企业协同空间完成资产草稿、审批和成员授权，通过 `asset-published.v1` 和 `membership-authorized.v1` 同步到市场。
4. 市场登记和治理多个企业 Connector，完成健康检查、DID 挑战验证、Connector VC 签发和状态管理。
5. 用户在市场门户浏览资产并申请使用，市场生成订单、审批状态、STS 授权和 outbox 事件。
6. Outbox 通过可信数据空间适配器调用底座 Connector，完成合约协商、STS/Transfer 编排和交付结果回写。
7. 市场沉淀审计、计费、交付、重试和幂等记录，用于生产运维和监管。

## 生产能力状态

| 能力 | 当前状态 | 说明 |
| --- | --- | --- |
| 多企业 Connector 管理 | 已补录到市场能力清单 | 已有登记、健康检查、挑战验证、凭证签发、启停和 catalog 同步接口。 |
| 账号协同 | 已补录到市场能力清单 | 已有个人账号、企业成员上下文和企业协同空间成员授权事件同步。 |
| 资产上架到使用闭环 | 已补录到市场能力清单 | 已覆盖企业资产同步、市场 listing、门户下单、审批、STS、exchange、delivery。 |
| MySQL 持久化 | 已补录到市场能力清单 | Market 后端生产 profile 使用 MyBatis/MyBatis Plus 与 MySQL schema/init。 |
| Linux 镜像上传 | 已补录到发布能力清单 | 镜像上传脚本默认要求 Linux 构建/发布机执行，非 Linux 只能显式实验绕过。 |
| 全系统 SSO | 待接入生产 IdP | 代码已有 bearer session 和受信 header seam；生产需接 OIDC/JWT 网关、统一登出、token 刷新和租户映射。 |
| identity-service 真实签发 | 待接入生产服务 | 当前市场有 DID/VC/STS 调用边界和本地演示实现；生产需配置真实 identity-service、证书、密钥托管和审计策略。 |
| 可信数据空间真实交换 | 待接入生产底座 | 当前通过 `TrustedSpaceExchangeAdapter` 隔离；生产需绑定真实 EDC 管理面、DSP 地址、策略和 Transfer 结果回写。 |
| 生产级账号治理 | 部分完成 | 已有账号/成员上下文；仍需组织级角色模板、SCIM/HR 同步、禁用/离职回收、跨空间权限对账。 |
| 生产可观测性 | 部分完成 | 已有 audit/outbox/retry/billing；仍需 metrics、告警、traceId 贯穿、SLA 看板。 |

## 改造边界

- 市场层可以补充能力清单、API、测试、部署脚本和文档。
- 企业协同空间通过事件协议接入市场，不直接写市场数据库。
- 可信数据空间底座通过 adapter 和 outbox 接入；没有生产配置前不改底座核心协议。
- 镜像上传和生产部署应由 Linux CI/构建机执行，开发机只做本地构建和 dry-run 验证。
