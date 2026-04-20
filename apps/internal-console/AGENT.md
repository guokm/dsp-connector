# Web 前端子系统管理档案 (FRONTEND AGENT)

## 模块定位
负责内部运营、联调和底座治理 UI。通过 API 与后台 `services/edc-connector` 和 `infra/blockchain` 通信，不承接企业门户业务。

## 技术栈与开发设定
- **引擎:** Vue 3 + Vite
- **代码位置:** `./src/` , 主配置 `vite.config.js`

## 逻辑修改变更日志 (Changelog)
- Init: 构建了基于 Vite 的初始 Vue 3 空白脚手架。尚未实现业务级逻辑组件。
- Feature: 已升级为生产导向控制台，新增仪表盘、资产、合同、传输、Token、链上治理 6 个业务页面，并通过 `apps/internal-console/src/api/edc.js` 对接 EDC Management API 与 TDS 只读治理接口。
- Feature: 新增统一主题样式 `src/styles/theme.css` 与生产 nginx 反向代理配置，前端容器默认通过 `/api` 访问连接器。
- Feature: 已新增“接口总览”页，统一展示控制面 API、治理 API、运行入口和存储落点，作为业务、运维、数仓三方统一查看入口。
- Feature: 已新增“数字钱包”页，用于维护 `publisherUserId + connectorId` 对应的钱包账户、查看用户分账流水；资产页同步新增 `connectorId / connectorName` 字段。
- Feature: “数字钱包”页现已补齐手工 DID 充值入口与充值记录表，底层对接 `/tds/wallet-recharges*`；“接口总览”页也已同步展示钱包充值相关接口。
- Feature: 已新增“节点目录”页 `/nodes`，支持按 DID 发现外部 Connector、查看本地节点目录缓存、复制协议地址和 SDK 推荐对接 JSON；“接口总览”页同步补充 `/tds/nodes*` 接口说明。
- Feature: “节点目录”页现已新增“同步链上节点”动作，对接 `POST /tds/nodes/sync`，新加入节点可显式把链上已注册 DID 批量同步到本地目录缓存。
- Fix: 传输页默认接收地址已从 `host.docker.internal` 改为 `http://localhost:9999/receive`，减少 Linux 浏览器环境下的名称解析差异。
- Feature: Token 页和钱包页现已兼容 `LOCAL_RECORDED` 状态，用于展示区块链关闭时的“表替链”结果，不再把这类成功入账误显示成异常。

*注：之后对涉及 UI 路由、请求后端接口规范、页面增删等核心逻辑修改，必须在此文件下方记录摘要！*
