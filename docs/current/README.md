# TDS 可信数据空间底座 V1.0 文档总索引

这套 current 文档只描述“当前仓库已经实现、能部署、能验证”的内容。  
生产建设规划放到 `docs/roadmap`。

## 0. 生产 P0 基线

生产预发和上线前先读：

1. [生产级P0基线与验证](/Users/guokemeng/own/code/dsp-connector/docs/current/security/生产级P0基线与验证.md)
2. [生产Linux部署与私服镜像发布](/Users/guokemeng/own/code/dsp-connector/docs/current/deployment/部署脚本与交付说明.md)
3. [端口、安全与身份认证说明](/Users/guokemeng/own/code/dsp-connector/docs/current/security/端口、安全与身份认证说明.md)

这组文档回答：

1. `TDS_PRODUCTION_MODE` 打开后哪些配置会被启动拦截。
2. `/tds/production-readiness` 怎么验收。
3. 镜像怎么推私服，部署包怎么上传到生产 Linux。
4. Prometheus、`X-Request-Id`、身份严格校验和生产密钥怎么落地。

## 1. 总览与架构

适合对象：

1. 架构师
2. 后端研发
3. 新接手项目的同学

建议阅读顺序：

1. [开发人员详细指南](/Users/guokemeng/own/code/dsp-connector/docs/current/overview/开发人员详细指南.md)
2. [可信数据空间合作方整体说明书](/Users/guokemeng/own/code/dsp-connector/docs/current/可信数据空间合作方整体说明书.md) / [Word](/Users/guokemeng/own/code/dsp-connector/docs/current/可信数据空间合作方整体说明书.docx)
3. [企业协同空间与可信数据空间交互说明](/Users/guokemeng/own/code/dsp-connector/docs/current/integration/企业协同空间与可信数据空间交互说明.md)
4. [EDC资产目录与DataAddress安全边界说明](/Users/guokemeng/own/code/dsp-connector/docs/current/integration/EDC资产目录与DataAddress安全边界说明.md)
5. [可信数据空间底座框架总览](/Users/guokemeng/own/code/dsp-connector/docs/current/overview/可信数据空间底座框架总览.md)
6. [Eclipse EDC源码阅读总结](/Users/guokemeng/own/code/dsp-connector/docs/current/overview/Eclipse%20EDC%E6%BA%90%E7%A0%81%E9%98%85%E8%AF%BB%E6%80%BB%E7%BB%93.md)
7. [身份颁发与DCP-VC流程说明](/Users/guokemeng/own/code/dsp-connector/docs/current/integration/身份颁发与DCP-VC流程说明.md)
8. [生产级P0基线与验证](/Users/guokemeng/own/code/dsp-connector/docs/current/security/生产级P0基线与验证.md)

这组文档回答：

1. 这个底座到底是什么
2. 企业协同空间和可信数据空间如何分工与交互
3. 从准入、发布、申请、交换、订阅、结算、审计到部署验收的整体流程
4. Catalog、`AssetDataAddress` 和真实取数地址的安全边界
5. EDC、自定义扩展、钱包、区块链、前端、SDK 是怎么拼起来的
6. 当前 P0 生产基线已经补齐到哪里

## 2. 接口与系统对接

适合对象：

1. 集成开发
2. 业务系统研发
3. 测试和联调同学

建议阅读顺序：

1. [接口总览与存储说明](/Users/guokemeng/own/code/dsp-connector/docs/current/integration/接口总览与存储说明.md)
2. [EDC资产目录与DataAddress安全边界说明](/Users/guokemeng/own/code/dsp-connector/docs/current/integration/EDC资产目录与DataAddress安全边界说明.md)
3. [端口、安全与身份认证说明](/Users/guokemeng/own/code/dsp-connector/docs/current/security/端口、安全与身份认证说明.md)
4. [身份颁发与DCP-VC流程说明](/Users/guokemeng/own/code/dsp-connector/docs/current/integration/身份颁发与DCP-VC流程说明.md)
5. [接口预留与缺失功能补录说明](/Users/guokemeng/own/code/dsp-connector/docs/current/integration/接口预留与缺失功能补录说明.md)
6. [demo-flow脚本操作说明](/Users/guokemeng/own/code/dsp-connector/docs/current/testing/demo-flow脚本操作说明.md)
7. [demo-flow接口手工调用清单](/Users/guokemeng/own/code/dsp-connector/docs/current/testing/demo-flow接口手工调用清单.md)
8. [开链与关链流程实测对比](/Users/guokemeng/own/code/dsp-connector/docs/current/blockchain/开链与关链流程实测对比.md)
9. [tds-business-sdk接口对象与测试示例](/Users/guokemeng/own/code/dsp-connector/docs/current/integration/tds-business-sdk接口对象与测试示例.md)

这组文档回答：

1. Connector 暴露哪些接口、走哪些端口
2. 数据交换一条链路怎么跑
3. 消费者查 Catalog 时为什么看不到 Provider 的 `AssetDataAddress`
4. 业务系统该怎么接 SDK 和 `/tds/*`
5. DCP、VC 和身份颁发模块现在是怎么接进来的
6. 手工联调时每一步到底该怎么 `curl`
7. 链关闭时哪些表替代链上可信事实
8. 开链和关链跑同一条流程时，真实差异是什么
9. 当前哪些是配置预留，哪些已经补成真实能力

## 3. 部署与运维

适合对象：

1. 交付工程师
2. 运维工程师
3. 平台管理员

建议阅读顺序：

1. [生产Linux部署与私服镜像发布](/Users/guokemeng/own/code/dsp-connector/docs/current/deployment/部署脚本与交付说明.md)
2. [deployment-package/business/README.md](/Users/guokemeng/own/code/dsp-connector/docs/current/deployment-package/business/README.md)
3. [生产级P0基线与验证](/Users/guokemeng/own/code/dsp-connector/docs/current/security/生产级P0基线与验证.md)

这组文档回答：

1. 镜像怎么推送到私服
2. 生产 Linux 服务器上传哪些文件
3. 单机演示、测试环境、试点环境怎么部署
4. 应用层和联盟链分离部署时，哪些文件必须同步

## 4. 联盟链与可信底座

适合对象：

1. 链平台工程师
2. 安全工程师
3. 负责 DID / 合约 / 存证 / 钱包结算的研发

建议阅读顺序：

1. [联盟链从0到1搭建与机构入链说明](/Users/guokemeng/own/code/dsp-connector/docs/current/blockchain/联盟链从0到1搭建与机构入链说明.md)
2. [deployment-package/blockchain/README.md](/Users/guokemeng/own/code/dsp-connector/docs/current/deployment-package/blockchain/README.md)
3. [CentOS7联盟链部署命令清单](/Users/guokemeng/own/code/dsp-connector/docs/current/deployment-package/blockchain/CentOS7联盟链部署命令清单.md)

这组文档回答：

1. 本地链和测试服务器链怎么部署
2. 证书、交易账户、RPC、合约地址怎么产出
3. 业务部署包怎么复用链侧输出
4. 别的机构只是业务接入，还是要正式成为联盟链节点
5. 当前是否已经有联盟管理员审批入链功能

## 5. 业务与运营操作

适合对象：

1. 数据运营
2. 产品经理
3. 业务实施同学

建议阅读：

1. [企业协同空间非开发人员操作手册](/Users/guokemeng/own/code/dsp-connector/docs/current/operations/企业协同空间非开发人员操作手册.md)
2. [企业协同空间操作手册](/Users/guokemeng/own/code/dsp-connector/docs/current/operations/企业协同空间操作手册.md)
3. [产品运营数仓操作手册](/Users/guokemeng/own/code/dsp-connector/docs/current/operations/产品运营数仓操作手册.md)

这组文档回答：

1. 非开发人员怎么登录、发布、申请、审批、治理和结算
2. 可信身份、钱包、账单、导出、复核和申诉怎么操作
3. 实施和测试怎么按接口做验收
4. 数仓模板怎么配
5. 业务发布和模板维护如何配合

## 6. 团队建议阅读路径

如果你是第一次接手这套底座，推荐这样读：

1. 先读 [开发人员详细指南](/Users/guokemeng/own/code/dsp-connector/docs/current/overview/开发人员详细指南.md)
2. 再读 [可信数据空间合作方整体说明书](/Users/guokemeng/own/code/dsp-connector/docs/current/可信数据空间合作方整体说明书.md)
3. 再读 [企业协同空间与可信数据空间交互说明](/Users/guokemeng/own/code/dsp-connector/docs/current/integration/企业协同空间与可信数据空间交互说明.md)
4. 再读 [EDC资产目录与DataAddress安全边界说明](/Users/guokemeng/own/code/dsp-connector/docs/current/integration/EDC资产目录与DataAddress安全边界说明.md)
5. 再读 [可信数据空间底座框架总览](/Users/guokemeng/own/code/dsp-connector/docs/current/overview/可信数据空间底座框架总览.md)
6. 想理解官方底层，就读 [Eclipse EDC源码阅读总结](/Users/guokemeng/own/code/dsp-connector/docs/current/overview/Eclipse%20EDC%E6%BA%90%E7%A0%81%E9%98%85%E8%AF%BB%E6%80%BB%E7%BB%93.md)
7. 然后读 [身份颁发与DCP-VC流程说明](/Users/guokemeng/own/code/dsp-connector/docs/current/integration/身份颁发与DCP-VC流程说明.md)
8. 再读 [接口总览与存储说明](/Users/guokemeng/own/code/dsp-connector/docs/current/integration/接口总览与存储说明.md)
9. 再看 [端口、安全与身份认证说明](/Users/guokemeng/own/code/dsp-connector/docs/current/security/端口、安全与身份认证说明.md)
10. 想看“预留”到底是什么，就读 [接口预留与缺失功能补录说明](/Users/guokemeng/own/code/dsp-connector/docs/current/integration/接口预留与缺失功能补录说明.md)
11. 想跑全链路就读 [demo-flow脚本操作说明](/Users/guokemeng/own/code/dsp-connector/docs/current/testing/demo-flow脚本操作说明.md)
12. 想手工一步一步调接口，就读 [demo-flow接口手工调用清单](/Users/guokemeng/own/code/dsp-connector/docs/current/testing/demo-flow接口手工调用清单.md)
13. 想知道开链和关链到底差在哪，就读 [开链与关链流程实测对比](/Users/guokemeng/own/code/dsp-connector/docs/current/blockchain/开链与关链流程实测对比.md)
14. 要上生产 Linux 就读 [生产Linux部署与私服镜像发布](/Users/guokemeng/own/code/dsp-connector/docs/current/deployment/部署脚本与交付说明.md)
15. 要上测试环境也按 [生产Linux部署与私服镜像发布](/Users/guokemeng/own/code/dsp-connector/docs/current/deployment/部署脚本与交付说明.md) 和 [deployment-package/business/README.md](/Users/guokemeng/own/code/dsp-connector/docs/current/deployment-package/business/README.md) 执行，只是 `.env` 使用测试域名、测试镜像和测试密钥。
16. 要理解从 0 建链、机构入链和联盟管理员审批边界，就读 [联盟链从0到1搭建与机构入链说明](/Users/guokemeng/own/code/dsp-connector/docs/current/blockchain/联盟链从0到1搭建与机构入链说明.md)
17. 要上链就读 [deployment-package/blockchain/README.md](/Users/guokemeng/own/code/dsp-connector/docs/current/deployment-package/blockchain/README.md)

## 7. 关于“接口预留”的统一解释

本项目里说“预留”，以后统一按下面这个口径理解：

1. 只写了配置、状态透出、文档说明，但还没有真正拦截或处理请求，这叫“配置预留”。
2. 已经有明确的运行时实现，只是默认关闭或未在当前部署形态启用，这叫“能力预留”。
3. 生产交付时，优先把“配置预留”补成“能力预留”，避免文档写了、代码却没有生效。

当前已经补成“能力预留”的代表项：

1. `/tds/*` 业务身份认证过滤器
2. `/tds/identity/me` 业务身份调试接口
3. `8185 / 8186` 对 dedicated data plane 的端口口径说明
