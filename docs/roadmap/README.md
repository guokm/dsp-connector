# TDS 可信数据空间底座路线图文档总索引

> 更新时间：2026-04-23  
> 适用范围：面向“多上游数仓 + 多下游应用 + 多伙伴接入”的生产级建设规划

这套路线图文档不再只聚焦“怎么把单条链路跑通”，而是聚焦：

1. 如何把当前底座从“试点可用”升级为“正式生产级平台”
2. 如何支撑多个上游数仓、多个下游应用和多个外部伙伴长期接入
3. 如何把 EDC、可信治理、链上存证、身份、结算、运营和运维真正做成平台体系

## 1. 文档列表

### 1.0 V3.0 数据市场平台

适合对象：

1. 产品负责人
2. 架构师
3. 平台账号、企业协同空间、Connector、身份、钱包和交易编排研发
4. 入驻企业和多 Connector 市场化建设团队

建议阅读：

1. [V3.0 文档索引](/Users/guokemeng/own/code/dsp-connector/docs/roadmap/v3-data-market/README.md)
2. [数据市场平台详细设计与现有功能改造](/Users/guokemeng/own/code/dsp-connector/docs/roadmap/v3-data-market/数据市场平台详细设计与现有功能改造.md)

这份 V3.0 文档回答：

1. 数据市场平台如何汇聚多个入驻企业 Connector 的资产介绍。
2. 平台统一账号、企业员工、企业伙伴用户和个人用户之间是什么关系。
3. Connector 如何入驻、绑定 DID / VC、同步 Catalog 和参与市场订单。
4. 企业协同空间和可信数据空间底座现有功能要如何改造。

### 1.1 汇报与立项口径

适合对象：

1. 管理层
2. 架构评审会
3. 立项、预算、项目群协调同学

建议先读：

1. [生产级建设蓝图-PPT逐页提纲版](/Users/guokemeng/own/code/dsp-connector/docs/roadmap/production/生产级建设蓝图-PPT逐页提纲版.md)

这份文档回答：

1. 当前底座到了什么阶段
2. 为什么还不能直接定义为大规模生产平台
3. 未来 90 天和 6 个月应该投什么、补什么、验收什么

### 1.2 架构与模块拆分

适合对象：

1. 架构师
2. 平台研发负责人
3. 中后台、数仓、数据治理、安全、运维研发

建议阅读：

1. [生产级架构蓝图与模块拆分](/Users/guokemeng/own/code/dsp-connector/docs/roadmap/production/生产级架构蓝图与模块拆分.md)

这份文档回答：

1. 目标平台架构是什么
2. Control Plane、Data Plane、Identity、Catalog、治理、运营怎么拆
3. 上游数仓和下游应用分别应该通过什么边界接入

### 1.3 实施计划与资源估算

适合对象：

1. 项目经理
2. 交付经理
3. 研发管理者
4. 资源规划和预算同学

建议阅读：

1. [生产级实施计划与人天估算](/Users/guokemeng/own/code/dsp-connector/docs/roadmap/production/生产级实施计划与人天估算.md)

这份文档回答：

1. 要按哪些阶段推进
2. 每个工作包需要哪些角色
3. 粗粒度人天和风险在哪里
4. 每个阶段的验收口径是什么

### 1.4 生产级缺失功能清单

适合对象：

1. 技术负责人
2. 产品负责人
3. 安全、运维、数据治理和交付团队

建议阅读：

1. [生产级缺失功能清单](/Users/guokemeng/own/code/dsp-connector/docs/roadmap/production/生产级缺失功能清单.md)

这份文档回答：

1. 目录重排后每类生产级缺口应该落在哪个模块
2. 哪些是上线前必须补齐的 P0 能力
3. 哪些是规模化和商用阶段继续建设的 P1 / P2 能力

### 1.5 企业协同空间身份与钱包设计

适合对象：

1. 产品经理
2. 企业协同空间前后端研发
3. 可信身份、钱包和财务结算负责人
4. 实施和测试同学

建议阅读：

1. [企业协同空间可信身份与钱包功能设计](/Users/guokemeng/own/code/dsp-connector/docs/roadmap/enterprise-space/企业协同空间可信身份与钱包功能设计.md)

这份文档回答：

1. 身份颁发、VC、STS、用户钱包和机构钱包应该在企业协同空间怎么展示。
2. “我的可信身份”“我的钱包”“机构钱包”“治理中心”各自承担什么功能。
3. 需要新增哪些菜单、页面、接口、权限和数据模型。
4. 如何分 P0 / P1 / P2 落地。

### 1.6 空间参与方部署方案

适合对象：

1. 产品负责人
2. 架构师
3. 交付和实施团队
4. 轻量参与方接入团队

建议阅读：

1. [空间参与方全量与精简部署方案](/Users/guokemeng/own/code/dsp-connector/docs/roadmap/participants/空间参与方全量与精简部署方案.md)

这份文档回答：

1. 参与方为什么不一定都要全量部署 Connector、身份、钱包和企业协同空间。
2. 全量自治版和精简接入版分别部署哪些组件。
3. 精简版如何让身份验证、钱包结算、参与方目录和管理面走云端服务。
4. 个人、小企业和大型企业分别应该选择哪种接入方式。

### 1.7 政府信创部署差距与计划

适合对象：

1. 政府项目售前和方案负责人
2. 架构师、安全负责人和交付经理
3. 信创、等保、密评、离线交付团队

建议阅读：

1. [政府信创部署差距分析与改进计划](/Users/guokemeng/own/code/dsp-connector/docs/roadmap/government-xc/政府信创部署差距分析与改进计划.md)

这份文档回答：

1. 当前代码和部署包为什么还不能直接声明满足政府信创部署要求。
2. Docker 镜像、国产数据库、SQL 方言、国密、离线供应链和网关中间件分别缺什么。
3. 如何按 P0 / P1 / P2 / P3 / P4 分阶段改造和验收。

### 1.8 政府信创详细实施计划

适合对象：

1. 项目经理
2. 架构负责人
3. 后端、前端、EDC、DevOps、安全和测试负责人
4. 政府信创交付团队

建议阅读：

1. [政府信创改造详细实施计划](/Users/guokemeng/own/code/dsp-connector/docs/roadmap/government-xc/政府信创改造详细实施计划.md)

这份文档回答：

1. 信创改造要分哪些阶段、每阶段做什么、谁参与、交付物是什么。
2. `TDS_XC_MODE`、`verify-xc-readiness.sh`、`xc-dameng`、`xc-sm`、离线包、SBOM、密评材料如何逐步落地。
3. 12 周左右的详细排期、验收清单、风险和第一版交付边界。

## 2. 建议阅读顺序

如果你是管理层或项目发起人：

1. [生产级建设蓝图-PPT逐页提纲版](/Users/guokemeng/own/code/dsp-connector/docs/roadmap/production/生产级建设蓝图-PPT逐页提纲版.md)
2. [生产级实施计划与人天估算](/Users/guokemeng/own/code/dsp-connector/docs/roadmap/production/生产级实施计划与人天估算.md)

如果你是架构师或技术负责人：

1. [生产级建设蓝图-PPT逐页提纲版](/Users/guokemeng/own/code/dsp-connector/docs/roadmap/production/生产级建设蓝图-PPT逐页提纲版.md)
2. [生产级架构蓝图与模块拆分](/Users/guokemeng/own/code/dsp-connector/docs/roadmap/production/生产级架构蓝图与模块拆分.md)
3. [生产级实施计划与人天估算](/Users/guokemeng/own/code/dsp-connector/docs/roadmap/production/生产级实施计划与人天估算.md)
4. [生产级缺失功能清单](/Users/guokemeng/own/code/dsp-connector/docs/roadmap/production/生产级缺失功能清单.md)
5. [企业协同空间可信身份与钱包功能设计](/Users/guokemeng/own/code/dsp-connector/docs/roadmap/enterprise-space/企业协同空间可信身份与钱包功能设计.md)
6. [空间参与方全量与精简部署方案](/Users/guokemeng/own/code/dsp-connector/docs/roadmap/participants/空间参与方全量与精简部署方案.md)
7. [政府信创部署差距分析与改进计划](/Users/guokemeng/own/code/dsp-connector/docs/roadmap/government-xc/政府信创部署差距分析与改进计划.md)
8. [政府信创改造详细实施计划](/Users/guokemeng/own/code/dsp-connector/docs/roadmap/government-xc/政府信创改造详细实施计划.md)

如果你是交付、运维、项目经理：

1. [生产级建设蓝图-PPT逐页提纲版](/Users/guokemeng/own/code/dsp-connector/docs/roadmap/production/生产级建设蓝图-PPT逐页提纲版.md)
2. [生产级实施计划与人天估算](/Users/guokemeng/own/code/dsp-connector/docs/roadmap/production/生产级实施计划与人天估算.md)
3. [生产级架构蓝图与模块拆分](/Users/guokemeng/own/code/dsp-connector/docs/roadmap/production/生产级架构蓝图与模块拆分.md)
4. [空间参与方全量与精简部署方案](/Users/guokemeng/own/code/dsp-connector/docs/roadmap/participants/空间参与方全量与精简部署方案.md)
5. [政府信创部署差距分析与改进计划](/Users/guokemeng/own/code/dsp-connector/docs/roadmap/government-xc/政府信创部署差距分析与改进计划.md)
6. [政府信创改造详细实施计划](/Users/guokemeng/own/code/dsp-connector/docs/roadmap/government-xc/政府信创改造详细实施计划.md)

## 3. 与 V1.0 文档的关系

V1.0 更偏：

1. 当前仓库已经具备哪些能力
2. 接口、端口、身份、链路怎么工作
3. 单节点或双节点联调怎么跑

V2.0 更偏：

1. 平台级建设目标
2. 生产级能力缺口与治理闭环
3. 多组织、多应用、多数仓、多环境的落地方式

如果需要回看现状能力基线，建议同时参考：

1. [V1.0 文档总索引](/Users/guokemeng/own/code/dsp-connector/docs/current/README.md)
2. [生产级差距分析](/Users/guokemeng/own/code/dsp-connector/docs/roadmap/production/生产级缺失功能清单.md)
3. [可信数据空间底座框架总览](/Users/guokemeng/own/code/dsp-connector/docs/current/overview/可信数据空间底座框架总览.md)
