# TDS 数据市场平台 V3.0 文档索引

> 更新时间：2026-04-26
> 适用范围：面向“数据市场平台 + 多入驻企业 Connector + 统一账号 + 可信身份 + 市场订单交易”的 V3.0 产品与技术建设

V3.0 的目标是把现有可信数据空间底座和企业协同空间，升级为一个可承载多企业入驻、多 Connector 资产上架、个人/企业/伙伴统一登录和跨 Connector 交易的数据市场平台。

## 1. 推荐先读

1. [数据市场平台详细设计与现有功能改造](/Users/guokemeng/own/code/dsp-connector/docs/roadmap/v3-data-market/数据市场平台详细设计与现有功能改造.md)
2. [数据市场真实业务闭环整改计划](/Users/guokemeng/own/code/dsp-connector/docs/roadmap/v3-data-market/数据市场真实业务闭环整改计划.md)

这份文档回答：

1. 数据市场平台和现有“可信数据空间底座、企业协同空间”是什么关系。
2. 平台统一账号、企业员工、企业伙伴用户、个人用户之间如何建模。
3. 入驻企业 Connector 如何注册、校验 DID / VC、同步资产目录。
4. 个人和企业用户如何在市场上使用资产，是否必须自建 Connector。
5. 现有 Connector、identity-service、wallet-service、企业协同空间、SDK 分别要怎么改造。
6. V3.0 的阶段拆解、验收口径和最小可执行闭环是什么。
7. 市场用户端注册/登录、后台管理登录、当前用户工作台归属、身份和钱包镜像记录如何落地。
8. 真实业务闭环中哪些能力必须接真实 identity-service、wallet-service、可信数据空间和 Connector，哪些整改项完成后才能勾选。

## 2. 与 V2.0 的关系

V2.0 文档聚焦生产级底座建设：

1. 控制面、数据面、身份、钱包、链、治理、运维的生产级拆分。
2. 企业协同空间的身份、钱包和治理增强。
3. 参与方全量自治版和精简接入版部署形态。

V3.0 在 V2.0 基础上增加“市场平台”口径：

1. 多企业入驻。
2. 多 Connector 注册与纳管。
3. 跨 Connector 资产目录聚合。
4. 平台统一账号和组织成员关系。
5. 市场订单、申请、交换、审计、结算闭环。

建议阅读顺序：

1. [空间参与方全量与精简部署方案](/Users/guokemeng/own/code/dsp-connector/docs/roadmap/participants/空间参与方全量与精简部署方案.md)
2. [生产级架构蓝图与模块拆分](/Users/guokemeng/own/code/dsp-connector/docs/roadmap/production/生产级架构蓝图与模块拆分.md)
3. [数据市场平台详细设计与现有功能改造](/Users/guokemeng/own/code/dsp-connector/docs/roadmap/v3-data-market/数据市场平台详细设计与现有功能改造.md)
4. [数据市场真实业务闭环整改计划](/Users/guokemeng/own/code/dsp-connector/docs/roadmap/v3-data-market/数据市场真实业务闭环整改计划.md)
