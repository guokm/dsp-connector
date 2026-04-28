# 生产级数据市场架构

## 生产能力状态

数据市场以平台 Market 为业务编排入口，统一 SSO 网关负责登录态和账号会话，identity-service 负责企业身份颁发、撤销、校验和 STS，可信数据空间底座负责资产创建、合同协商、Transfer 以及钱包/交易/结算状态的统一权威查询入口；底座内部可对接 wallet-service 作为钱包主账本。多企业 Connector 负责 Catalog、协议地址、管理面健康、证书和 DID 能力。

## 真实闭环

平台管理入驻企业并绑定多企业 Connector。平台授予企业身份颁发权后，企业通过 identity-service 给用户颁发身份。企业协同空间完成资产审批后推送 `market.enterprise.asset-published.v1`，市场拉取真实 Connector Catalog，把资产映射为 Listing，并通过企业 `detailUrl/detailApi` 抓取脱敏详情；仅明确公开的详情链接可展示给用户，内部详情地址/API 只作为服务端抓取源。用户切换当前代表身份后申请资产，市场校验身份有效性，按审批策略进入可信数据空间流程。钱包、交易、交换和结算状态只读查询可信数据空间底座权威接口，市场只保存快照、引用、traceId、验签状态和审计。

## 生产边界

生产 profile 必须使用真实 adapter：可信数据空间、identity-service、可信空间钱包/交易/结算状态接口、Connector Catalog、Connector 管理面、企业详情抓取、短信验证码和 IAM 登录。模拟数仓是唯一允许的 mock；市场本地内存集合只作为开发 fixture，不承担生产权威判断。
