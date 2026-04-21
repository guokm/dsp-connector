# TDS 内部运营控制台项目档案 (INTERNAL-CONSOLE AGENT)

> 更新时间：2026-04-21
> 本文件是 `apps/internal-console` 的长期上下文入口。凡是修改本控制台的路由、页面、接口封装、后端代理、展示字段、状态语义或容器启动方式，必须同步更新本文件。

## 1. 项目定位

`apps/internal-console` 是 TDS 可信数据空间底座的内部运营控制台。

它面向研发、运维、平台运营和联调人员，用来观察和操作 `services/edc-connector`、`wallet-service`、`identity-service`、Mock Warehouse 和区块链相关的底座能力。它不是企业门户，不承接企业员工、伙伴申请、审批流、租户 IAM 等业务页面；这些能力属于 `apps/enterprise-space`。

## 2. 启动方式

本地开发：

```bash
npm install --prefix apps/internal-console
npm run dev --prefix apps/internal-console
```

构建验证：

```bash
npm run build --prefix apps/internal-console
```

预览构建产物：

```bash
npm run preview --prefix apps/internal-console
```

容器/Compose 场景下默认由 nginx 托管静态产物，并通过 `/api` 代理到底座 Connector Management API。控制台容器对外默认端口为 `8088`。

## 3. 技术栈

1. Vue 3
2. Vite 5
3. Vue Router 4
4. Pinia
5. Axios
6. Element Plus
7. nginx 静态托管与反向代理

主要代码位置：

1. `src/main.js`：应用入口
2. `src/App.vue`：页面框架
3. `src/router/index.js`：路由定义
4. `src/api/edc.js`：EDC / TDS API 封装
5. `src/views/*`：业务页面
6. `src/styles/theme.css`：统一主题
7. `nginx.conf`：容器静态托管与 API 代理

## 4. 当前功能

1. 仪表盘：展示 Connector、链、钱包、身份、持久化和关键运行状态。
2. 资产页：查看和维护 EDC 资产，展示 `connectorId / connectorName`、发布人、组织等业务字段。
3. 合同页：查看合同定义、谈判和链上合同存证状态。
4. 传输页：发起和查看传输，默认接收地址为 `http://localhost:9999/receive`。
5. Token 页：查看节点奖励、余额和 `LOCAL_RECORDED` 关链落库状态。
6. 链上治理页：查看 DID、合同、传输审计、Token 等可信状态。
7. 数字钱包页：维护钱包账户、DID 充值、充值记录和用户分账流水。
8. 查询模板页：维护 `warehouse_query_template`，支持 JDBC/HTTP 数仓模板在线编辑。
9. 节点目录页：按 DID 发现节点、同步链上节点、复制协议地址和 SDK 推荐 JSON。
10. 可信身份页：观察身份服务、身份主档和 VC 凭证状态。
11. 接口总览页：统一展示控制面 API、TDS 增强 API、存储落点和运行入口。

## 5. 接口与状态规则

1. 所有后端请求必须通过 `src/api/edc.js` 或同级 API 封装，不在页面里散落硬编码 URL。
2. Provider / Consumer 双节点管理口必须区分，不能把资产发布、治理查询、目录拉取、谈判、传输全部误走同一台 Connector。
3. `LOCAL_RECORDED` 表示关链模式下业务成功写入本地可信底账，前端应展示为成功/本地记录，不应当成失败。
4. 新增 `/tds/*` 接口后，需要同步更新接口总览页、对应业务页和本文件。
5. 修改状态枚举、字段名或落点说明时，需要同步检查 `apps/internal-console/src/api/edc.js`、相关 `src/views/*` 页面和 `docs/current/接口总览与存储说明.md`。

## 6. 文档维护硬规则

1. 功能发生新增、删除、改名、拆分或状态语义变化时，必须更新本 `AGENT.md` 的“当前功能”和“接口与状态规则”。
2. 新增、删除或调整页面路由时，必须同步更新本文件和 `src/router/index.js` 的职责说明。
3. 修改控制台调用的后端 API、认证头、端口、代理路径或响应字段时，必须同步更新本文件。
4. 修改展示口径影响 `services/edc-connector`、`wallet-service`、`identity-service`、`infra/blockchain` 或 SDK 时，必须同时更新对应模块的 `AGENT.md`。
5. 不允许只在页面代码里体现新能力，而让本文件继续描述旧功能。

## 7. 逻辑修改变更日志

1. Init: 构建了基于 Vite 的初始 Vue 3 空白脚手架。
2. Feature: 升级为生产导向控制台，新增仪表盘、资产、合同、传输、Token、链上治理页面，并通过 `src/api/edc.js` 对接 EDC Management API 与 TDS 治理接口。
3. Feature: 新增统一主题样式 `src/styles/theme.css` 与生产 nginx 反向代理配置，前端容器默认通过 `/api` 访问连接器。
4. Feature: 新增接口总览页，统一展示控制面 API、治理 API、运行入口和存储落点。
5. Feature: 新增数字钱包页，用于维护 `publisherUserId + connectorId` 对应的钱包账户、查看用户分账流水；资产页同步新增 `connectorId / connectorName` 字段。
6. Feature: 数字钱包页补齐手工 DID 充值入口与充值记录表，底层对接 `/tds/wallet-recharges*`。
7. Feature: 新增节点目录页 `/nodes`，支持按 DID 发现外部 Connector、查看本地节点目录缓存、复制协议地址和 SDK 推荐 JSON。
8. Feature: 节点目录页新增“同步链上节点”动作，对接 `POST /tds/nodes/sync`。
9. Fix: 传输页默认接收地址从 `host.docker.internal` 改为 `http://localhost:9999/receive`，减少 Linux 浏览器环境下的名称解析差异。
10. Feature: Token 页和钱包页兼容 `LOCAL_RECORDED` 状态，用于展示区块链关闭时的“表替链”结果。
