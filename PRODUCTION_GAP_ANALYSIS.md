# 生产缺口分析

## P0-01 全系统统一 SSO

全系统统一 SSO 必须接入 IAM/OIDC/JWT 网关，生产会话由 IAM 授权，市场只保存审计所需会话镜像。默认本地 bearer session 仅允许开发 profile。

## P0-02 identity-service 权威身份

企业身份颁发、撤销、状态查询和用户使用资产前的身份校验必须以 identity-service 为准。市场通过 identity credential adapter 记录业务镜像和审计，不在生产路径伪造身份状态。

## P0-03 TrustedSpaceExchangeAdapter 真实交换

可信数据空间 createAsset、合同协商、STS、Transfer 和交换状态必须由真实 TrustedSpaceExchangeAdapter 完成。市场 outbox 负责幂等命令、失败补偿、重试和 Outbox/DLQ 审计。

## P0-04 可信空间钱包/交易/结算状态接口

钱包余额、交易流水、扣款、分账和结算状态必须通过可信数据空间底座暴露的权威接口查询/回调；底座内部可对接 wallet-service 主账本。市场只保存 `walletSettlementId`、traceId、签名校验结果和只读快照，不直接形成钱包或交易事实源。

## P0-05 Linux x86_64 交付

生产镜像必须发布 Linux x86_64 / `linux/amd64` 架构，并通过部署包 manifest 校验，避免非目标架构镜像进入交付链路。
