# enterprise-space-app 模块说明

## 模块定位
- 名称：`enterprise-space-app`
- 角色：`企业统一身份中心 + 内外部协同门户`
- 与 V1.0 关系：当前仓库的 `V1.0` 继续作为可信数据空间底座；本模块负责企业侧身份、租户、门户和产品化流程，不直接替代底座。

一句话理解：

`V1.0 底座负责可信交换，enterprise-space-app 负责让企业员工和外部伙伴真正用起来。`

## 当前实现状态
- 后端已从单一 `controller/service/model` 结构重构为：
  - `app`：启动、Web 装配
  - `foundation`：统一返回体、请求 ID、租户/会话上下文、TDS 集成客户端
  - `domain/contract`：请求/响应对象
  - `domain/identity`：身份源、用户、成员关系、会话令牌
  - `domain/portal`：伙伴、资产、审批、审计、TDS 集成日志
- 前端已重构为：
  - `src/api`
  - `src/pages`
  - `src/layout`
  - `src/router`
  - `src/stores`
  - `src/utils`
  - `src/styles`
- 数据层已补齐并加注释：
  - `tenant_info`
  - `identity_provider_config`
  - `user_account`
  - `user_tenant_membership`
  - `portal_login_session`
  - `partner_org_info`
  - `partner_invitation`
  - `asset_publish_order`
  - `access_request_order`
  - `audit_event`
  - `tds_integration_log`

## 已落地能力
- 统一身份中心：
  - 支持 `SSO / OAuth2 / OIDC / LDAP / Local Account` 协议建模
  - 支持用户、租户成员关系、角色、访问令牌会话
  - 支持按租户和角色做服务端访问控制
- 内外部协同门户：
  - 内部员工登录和数据申请
  - 外部伙伴登录、受邀入驻、伙伴组织管理
  - 外部伙伴发布资产草稿
  - 平台审批资产通过/驳回
  - 审计事件查询
- TDS 底座协同：
  - 审批通过后会尝试调用 V1.0 底座管理口
  - 当前会推送 `资产 + 策略 + 合同定义`
  - 集成结果写入 `tds_integration_log`

## 本轮刻意未做的能力
- `通知发送`
  - 目前未接短信/邮件网关
- `工作流引擎`
  - 目前为内建简化审批流，不是可配置工作流平台

这两项是当前模块仍保留的主要缺口；其他主链能力已经进入代码实现。

## 代码边界
- `backend`
  - 负责统一身份、租户权限、伙伴接入、资产审批、审计、TDS 集成编排
- `frontend`
  - 负责员工/伙伴统一门户、身份中心页面、审批页面、审计页面和功能复查页
- `docs/V2.0`
  - 保留设计、建设蓝图和实施文档

## 开发与验证
- 后端：
  - `mvn test`
  - `mvn package`
- 前端：
  - `npm run build`

## 维护约定
- 如果新增或删除页面、接口、表结构、权限模型或 TDS 集成方式，必须同步更新：
  - 本文件 `enterprise-space-app/AGENT.md`
  - `docs/V2.0/企业统一身份与内外部协同应用模块完整设计.md`
  - 如有目录变化，再更新 `docs/V2.0/README.md`
