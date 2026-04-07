# Connector Launcher 维护日志 (LAUNCHER AGENT)
## 职责: 应用程序启动包，负责将所有定制的 EDC 扩展与原生依赖合服。
## 逻辑变更记录:
- Init: 创建配置文件。
- Feature: 运行时已显式装配 `boot`、`connector-core`、`control-plane-core`、`dsp`、`management-api`、`data-plane-http` 和全部 TDS 自定义扩展，形成可启动的 fat jar。
- Feature: 新增 `TdsManagementApiExtension`，通过 launcher 自身的 SPI 资源把只读治理接口注册进 management API context。
- Feature: 引入 EDC 官方 Postgres SQL store 与 `sql-bootstrapper`，策略、合同定义、合同谈判、传输过程与 EDR 不再使用内存态；`config.properties` 默认区分 Postgres 状态库与 MySQL 审计库。
- Feature: 管理接口标准端口已固定为 `8182`，基础 API / DSP 入口为 `8181`；健康检查改走 `/api/management/tds/status`。
- Feature: 统一接口说明位置为 `frontend` 的“接口总览”页和 `docs/接口总览与存储说明.md`。
