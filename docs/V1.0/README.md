# TDS 可信数据空间底座 V1.0 文档总索引

这套 V1.0 文档现在按“谁来读、为了解决什么问题”重新归类。  
如果团队里有人第一次接触这个仓库，建议先从“总览与架构”开始，再按角色进入接口、部署、联盟链和业务操作文档。

## 1. 总览与架构

适合对象：

1. 架构师
2. 后端研发
3. 新接手项目的同学

建议阅读顺序：

1. [开发人员详细指南](/Users/guokemeng/own/code/dsp-connector/docs/V1.0/开发人员详细指南.md)
2. [可信数据空间底座框架总览](/Users/guokemeng/own/code/dsp-connector/docs/V1.0/可信数据空间底座框架总览.md)
3. [Eclipse EDC源码阅读总结](/Users/guokemeng/own/code/dsp-connector/docs/V1.0/Eclipse%20EDC%E6%BA%90%E7%A0%81%E9%98%85%E8%AF%BB%E6%80%BB%E7%BB%93.md)
4. [身份颁发与DCP-VC流程说明](/Users/guokemeng/own/code/dsp-connector/docs/V1.0/身份颁发与DCP-VC流程说明.md)
5. [生产级差距分析](/Users/guokemeng/own/code/dsp-connector/docs/V1.0/生产级差距分析.md)

这组文档回答：

1. 这个底座到底是什么
2. EDC、自定义扩展、钱包、区块链、前端、SDK 是怎么拼起来的
3. 当前离正式生产还有哪些差距

## 2. 接口与系统对接

适合对象：

1. 集成开发
2. 业务系统研发
3. 测试和联调同学

建议阅读顺序：

1. [接口总览与存储说明](/Users/guokemeng/own/code/dsp-connector/docs/V1.0/接口总览与存储说明.md)
2. [端口、安全与身份认证说明](/Users/guokemeng/own/code/dsp-connector/docs/V1.0/端口、安全与身份认证说明.md)
3. [身份颁发与DCP-VC流程说明](/Users/guokemeng/own/code/dsp-connector/docs/V1.0/身份颁发与DCP-VC流程说明.md)
4. [接口预留与缺失功能补录说明](/Users/guokemeng/own/code/dsp-connector/docs/V1.0/接口预留与缺失功能补录说明.md)
5. [demo-flow脚本操作说明](/Users/guokemeng/own/code/dsp-connector/docs/V1.0/demo-flow脚本操作说明.md)
6. [demo-flow接口手工调用清单](/Users/guokemeng/own/code/dsp-connector/docs/V1.0/demo-flow接口手工调用清单.md)
7. [开链与关链流程实测对比](/Users/guokemeng/own/code/dsp-connector/docs/V1.0/开链与关链流程实测对比.md)
8. [tds-business-sdk接口对象与测试示例](/Users/guokemeng/own/code/dsp-connector/docs/V1.0/tds-business-sdk接口对象与测试示例.md)

这组文档回答：

1. Connector 暴露哪些接口、走哪些端口
2. 数据交换一条链路怎么跑
3. 业务系统该怎么接 SDK 和 `/tds/*`
4. DCP、VC 和身份颁发模块现在是怎么接进来的
4. 手工联调时每一步到底该怎么 `curl`
5. 链关闭时哪些表替代链上可信事实
6. 开链和关链跑同一条流程时，真实差异是什么
7. 当前哪些是配置预留，哪些已经补成真实能力

## 3. 部署与运维

适合对象：

1. 交付工程师
2. 运维工程师
3. 平台管理员

建议阅读顺序：

1. [Linux部署指南](/Users/guokemeng/own/code/dsp-connector/docs/V1.0/Linux部署指南.md)
2. [APISIX代理部署指南](/Users/guokemeng/own/code/dsp-connector/docs/V1.0/APISIX代理部署指南.md)
3. [deploy-package/README.md](/Users/guokemeng/own/code/dsp-connector/docs/V1.0/deploy-package/README.md)
4. [服务器部署与联盟链说明](/Users/guokemeng/own/code/dsp-connector/docs/V1.0/deploy-package/服务器部署与联盟链说明.md)

这组文档回答：

1. 单机演示、测试环境、试点环境怎么部署
2. APISIX 怎么做统一入口
3. 应用层和联盟链分离部署时，哪些文件必须同步

## 4. 联盟链与可信底座

适合对象：

1. 链平台工程师
2. 安全工程师
3. 负责 DID / 合约 / 存证 / 钱包结算的研发

建议阅读顺序：

1. [chain-deploy-package/README.md](/Users/guokemeng/own/code/dsp-connector/docs/V1.0/chain-deploy-package/README.md)
2. [CentOS7联盟链部署命令清单](/Users/guokemeng/own/code/dsp-connector/docs/V1.0/chain-deploy-package/CentOS7联盟链部署命令清单.md)

这组文档回答：

1. 本地链和测试服务器链怎么部署
2. 证书、交易账户、RPC、合约地址怎么产出
3. 业务部署包怎么复用链侧输出

## 5. 业务与运营操作

适合对象：

1. 数据运营
2. 产品经理
3. 业务实施同学

建议阅读：

1. [产品运营数仓操作手册](/Users/guokemeng/own/code/dsp-connector/docs/V1.0/产品运营数仓操作手册.md)

这组文档回答：

1. 数仓模板怎么配
2. 业务发布和模板维护如何配合

## 6. 团队建议阅读路径

如果你是第一次接手这套底座，推荐这样读：

1. 先读 [开发人员详细指南](/Users/guokemeng/own/code/dsp-connector/docs/V1.0/开发人员详细指南.md)
2. 再读 [可信数据空间底座框架总览](/Users/guokemeng/own/code/dsp-connector/docs/V1.0/可信数据空间底座框架总览.md)
3. 想理解官方底层，就读 [Eclipse EDC源码阅读总结](/Users/guokemeng/own/code/dsp-connector/docs/V1.0/Eclipse%20EDC%E6%BA%90%E7%A0%81%E9%98%85%E8%AF%BB%E6%80%BB%E7%BB%93.md)
4. 然后读 [身份颁发与DCP-VC流程说明](/Users/guokemeng/own/code/dsp-connector/docs/V1.0/身份颁发与DCP-VC流程说明.md)
5. 再读 [接口总览与存储说明](/Users/guokemeng/own/code/dsp-connector/docs/V1.0/接口总览与存储说明.md)
6. 再看 [端口、安全与身份认证说明](/Users/guokemeng/own/code/dsp-connector/docs/V1.0/端口、安全与身份认证说明.md)
7. 想看“预留”到底是什么，就读 [接口预留与缺失功能补录说明](/Users/guokemeng/own/code/dsp-connector/docs/V1.0/接口预留与缺失功能补录说明.md)
8. 想跑全链路就读 [demo-flow脚本操作说明](/Users/guokemeng/own/code/dsp-connector/docs/V1.0/demo-flow脚本操作说明.md)
9. 想手工一步一步调接口，就读 [demo-flow接口手工调用清单](/Users/guokemeng/own/code/dsp-connector/docs/V1.0/demo-flow接口手工调用清单.md)
10. 想知道开链和关链到底差在哪，就读 [开链与关链流程实测对比](/Users/guokemeng/own/code/dsp-connector/docs/V1.0/开链与关链流程实测对比.md)
11. 要上测试环境就读 [Linux部署指南](/Users/guokemeng/own/code/dsp-connector/docs/V1.0/Linux部署指南.md)
12. 要上链就读 [chain-deploy-package/README.md](/Users/guokemeng/own/code/dsp-connector/docs/V1.0/chain-deploy-package/README.md)

## 7. 关于“接口预留”的统一解释

本项目里说“预留”，以后统一按下面这个口径理解：

1. 只写了配置、状态透出、文档说明，但还没有真正拦截或处理请求，这叫“配置预留”。
2. 已经有明确的运行时实现，只是默认关闭或未在当前部署形态启用，这叫“能力预留”。
3. 生产交付时，优先把“配置预留”补成“能力预留”，避免文档写了、代码却没有生效。

当前已经补成“能力预留”的代表项：

1. `/tds/*` 业务身份认证过滤器
2. `/tds/identity/me` 业务身份调试接口
3. `8185 / 8186` 对 dedicated data plane 的端口口径说明
