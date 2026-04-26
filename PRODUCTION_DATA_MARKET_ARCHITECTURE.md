# 生产级数据市场架构

## 生产能力状态

数据市场以平台 Market 为业务编排入口，统一 SSO 网关负责登录态和账号会话，identity-service 负责企业身份颁发、撤销、校验和 STS，wallet-service 负责钱包余额、交易、清结算主账本，可信数据空间底座负责资产创建、合同协商和 Transfer，多企业 Connector 负责 Catalog、协议地址、管理面健康、证书和 DID 能力。

## 真实闭环

平台管理入驻企业并绑定多企业 Connector。平台授予企业身份颁发权后，企业通过 identity-service 给用户颁发身份。企业协同空间完成资产审批后推送 `market.enterprise.asset-published.v1`，市场拉取真实 Connector Catalog，把资产映射为 Listing，并通过企业 `detailUrl/detailApi` 抓取脱敏详情。用户切换当前代表身份后申请资产，市场校验身份有效性，按审批策略进入可信数据空间流程。钱包和交易状态只读查询 wallet-service / 可信数据空间底座。

## 生产边界

生产 profile 必须使用真实 adapter：可信数据空间、identity-service、wallet-service、Connector Catalog、Connector 管理面、企业详情抓取、短信验证码和 IAM 登录。模拟数仓是唯一允许的 mock；市场本地内存集合只作为开发 fixture，不承担生产权威判断。

