# TDS 数据空间连接器 — AI 工作表

> 作为可信数据专家的工程诊断报告，基于 2026-04-08 全量代码审查生成。
> 项目版本：EDC 0.16.0 / FISCO BCOS 3.5.0 / Vue 3

---

## 一、项目现状总览

| 维度 | 状态 | 说明 |
|------|------|------|
| 架构完整性 | ✅ 完整 | 五大模块全部实现：身份/合约/审计/Token/前端 |
| 编译就绪度 | ⚠️ 待验证 | 2 处 EDC API 兼容性问题需确认 |
| 运行就绪度 | ⚠️ 部分 | 链上模块未部署合约，默认进入 Noop/Disabled 模式 |
| 前端完整性 | ✅ 完整 | 7 个页面全部实现，nginx SPA 路由已配置 |
| 基础设施 | ✅ 完整 | MySQL + Postgres + Mock Warehouse + EDC + 前端，docker-compose 一键启动 |
| 测试覆盖 | ❌ 缺失 | 零测试，需补充端到端验收脚本 |
| 生产就绪度 | ⚠️ 部分 | 合约未部署，无双节点演示，无监控 |

---

## 二、问题与缺失分析（按优先级排列）

### P0 — 构建阻断

| 编号 | 模块 | 问题描述 | 影响 | 建议处理 |
|------|------|----------|------|----------|
| P0-1 | `launchers/connector` | `TdsSqlLeaseSupportExtension` 引用 `org.eclipse.edc.sql.lease.spi.SqlLeaseContextBuilderProvider`、`BaseSqlLeaseStatements`、`SqlLeaseContextBuilderImpl`。EDC 0.16.0 的 `sql-lease` artifact 中这三个类路径需对照源码确认，若不匹配将编译报错 | **编译失败** | 查 `sql-lease-0.16.0.jar` 内部类名，或简化该扩展为直接 `@Provider` 返回一个 no-op 实现 |
| P0-2 | `blockchain-notary`、`token-incentive` | `TransferProcess.getContractId()` 在 EDC 0.16.x 控制面 SPI 中方法名可能已改为 `getContractAgreementId()`。`TransferAuditListener` 和 `TransferRewardListener` 均调用此方法 | **编译失败** | 在 `control-plane-spi-0.16.0.jar` 中确认方法名，若不匹配则全局替换 |

### P1 — 运行阻断（启动后功能不完整）

| 编号 | 模块 | 问题描述 | 影响 | 建议处理 |
|------|------|----------|------|----------|
| P1-1 | `edc-connector/conf` | `conf/certs/` 目录被 `config.properties` 和 `BcosClientService` 引用，但区块链功能默认禁用时该目录可缺失；启用区块链时若目录不存在将在 `BcosClientService.validateDirectory()` 抛异常 | 区块链功能无法启用 | 补充 `conf/certs/README.md` 说明如何获取 FISCO BCOS 节点证书；同时在 `BcosClientService.init()` 中改为软性警告而非硬抛异常 |
| P1-2 | `blockchain/solidity` | 三个合约（DIDRegistry、DataContractNotary、IncentiveToken）有完整源码，但没有任何部署脚本或 FISCO BCOS console 指令文档，部署步骤对业务方完全不透明 | 无法上链 | 创建 `blockchain/deploy.sh`（调用 FISCO BCOS console CLI）+ `blockchain/DEPLOY.md` |
| P1-3 | `config.properties` | 区块链合约地址（`tds.blockchain.contract.notary.address`、`tds.did.contract.registry.address`、`tds.blockchain.contract.token.address`）均为空，`tds.blockchain.enabled=false` 默认跳过，但上线时需统一填入 | 链上功能哑火 | 将合约地址填写步骤纳入部署 SOP，或在 `/tds/status` 增加配置检查提示 |
| P1-4 | `docker-compose.yml` | EDC healthcheck 调用 `/api/management/tds/status`，该端点依赖 TDS 扩展正常注册；若扩展加载失败，healthcheck 永远不通过，导致 `tds-frontend` 容器永远不启动 | 本地联调卡死 | 改 healthcheck 为 EDC 内置 `/api/check/health`（不依赖 TDS 扩展）或对 tds/status 端点做降级（无扩展时也返回 200） |

### P2 — 功能缺失（框架有但实现未闭合）

| 编号 | 模块 | 问题描述 | 影响 | 建议处理 |
|------|------|----------|------|----------|
| P2-1 | 整体 | 当前只有单节点设计（Provider 视角）。真正的 DSP 数据交换需要 Consumer 节点发起 Catalog 请求→协商→传输。无双节点端到端演示 | 无法演示完整可信交换流程 | 补充双节点 docker-compose（`docker-compose.two-node.yml`）或 Mock Consumer 脚本（`tools/mock-consumer/`） |
| P2-2 | `blockchain-notary` | `AuditedWarehouseInputStream.recordAudit()` 调用 `recordDataPlaneCompletion()`，但 `transferId` 字段来源依赖 DataAddress 中的属性，若 DataPlane 未正确传递 `transferId`，审计日志 transferId 将为空，导致 `finalizeTransfer` 无法关联 | 链上审计无法关联 | 在 `WarehouseDataSource.createSource()` 时将 EDC TransferProcess ID 注入 DataAddress 扩展属性 |
| P2-3 | `frontend` | Contracts 页面的 Catalog+协商 Tab 中，`fetchCatalog(counterPartyAddress)` 正常调用后返回的 offer 列表需要解析 `dcat:dataset[*].odrl:hasPolicy` 才能获取 `offerId`，当前代码是否已正确解析未确认 | 前端协商流程可能报错 | 在 Contracts.vue 中补充 Catalog 解析逻辑，提取 offerId 和 assetId |
| P2-4 | `token-incentive` | `TokenRewardService.queryBalance()` 将链上余额除以 `10^18`（假设合约实现了 decimals = 18），但 `IncentiveToken.sol` 中 `_mint()` 直接以 amount 为整数单位，没有 decimals 精度换算 | 前端余额显示偏大 18 个数量级 | 统一：要么合约引入 decimals，要么 `queryBalance()` 不除以 `10^18`（取决于合约设计） |
| P2-5 | `blockchain-notary` | `MyBatisAuditService.findLatestByTransferId()` 用 `orderByDesc("create_time")` + `LIMIT 1` 做排序，但 `create_time` 是 VARCHAR 字段（ISO-8601 字符串），字符串排序与时间排序在跨月/年时可能出错 | 多次传输时可能返回错误记录 | 将 `create_time` 改为 `DATETIME` 类型，或改用自增主键 `id` 排序 |
| P2-6 | `tools/mock-warehouse` | Mock 数仓服务有 Dockerfile 和 server.py，但没有演示数据集和端到端调用脚本 | 新人无法快速跑通 mock 闭环 | 补充 `tools/mock-warehouse/fixtures/` 示例数据 + `tools/demo-flow.sh` 全流程脚本 |

### P3 — 运维与安全

| 编号 | 模块 | 问题描述 | 影响 | 建议处理 |
|------|------|----------|------|----------|
| P3-1 | `nginx.conf` | 只有一个 API Key 认证（`x-api-key: password`），前端直接透传。生产环境需要更强认证 | 安全风险 | 启用 EDC OAuth2/JWT 扩展，或在 Nginx 层加 IP 白名单 |
| P3-2 | 整体 | 无任何监控指标（Prometheus、Grafana），无结构化日志输出 | 线上问题无法快速定位 | 引入 EDC `metrics-core` + `metrics-micrometer` 扩展，暴露 `/metrics` 端点 |
| P3-3 | `docker-compose.yml` | 数据库密码通过环境变量注入（良好实践），但没有 `.gitignore` 显式排除 `.env` 文件的说明（文档中有提，但文件本身没有校验） | .env 意外提交 | 在 `.gitignore` 中添加 `.env`，并在 README 补充提示 |
| P3-4 | `TdsSqlLeaseSupportExtension` | SQL Lease 支持扩展用于支持 EDC 多进程竞争写入时的行级乐观锁。生产单节点足够，但若需要水平扩展则必须正确实现 | 多实例竞争写入损坏 | 待 P0-1 修复后在集成测试中验证 |
| P3-5 | `edc-connector/Dockerfile` | 构建镜像时直接拷贝 `config.properties`（含默认密码），生产部署应通过 K8s Secret 或 Volume 挂载覆盖 | 密码硬编码进镜像 | 在 Dockerfile ENTRYPOINT 说明中注明通过 `-v` 挂载生产配置 |

### P4 — 文档与业务对接

| 编号 | 模块 | 问题描述 | 建议处理 |
|------|------|----------|----------|
| P4-1 | `docs/` | 已有《业务对接指南》，但缺少完整的 API 接口参考文档（9 个 TDS 治理端点的请求/响应 Schema） | 补充 `docs/API参考.md`，对每个端点给出 curl 示例和返回字段说明 |
| P4-2 | `docs/` | 无部署运维手册：如何从零开始搭链 → 部署合约 → 运行连接器 → 验证健康 | 补充 `docs/部署手册.md` |
| P4-3 | `docs/` | 无故障排查手册：常见错误（区块链连接失败、合约调用 revert、Token 余额为 -1）的处理路径 | 补充 `docs/故障排查.md` |
| P4-4 | 整体 | 业务方关心的"一次完整数据交换到底产生哪些记录"没有端到端可验证的 Demo | 补充 `tools/demo-flow.sh`：自动完成资产注册→策略→合同定义→目录→协商→传输→查审计→查 Token 的完整流程 |

---

## 三、修复优先级矩阵

```
          影响范围
          小 ←———————→ 大
难度
高  │ P3-4(lease)   │ P0-1(SqlLease API)
    │               │ P0-2(TransferProcess API)
    ├───────────────┼────────────────────────
低  │ P3-3(.gitignore) │ P1-4(healthcheck)
    │ P4-x(文档)    │ P1-1(cert 软性处理)
    │               │ P2-4(queryBalance)
    │               │ P1-2(部署脚本)
    │               │ P2-6(mock 演示数据)
```

**立即执行序列（建议 AI 按此顺序处理）：**

```
Step 1  确认 EDC 0.16.0 中 TransferProcess.getContract*() 方法名
         → 修复 TransferAuditListener + TransferRewardListener

Step 2  确认 sql-lease-0.16.0 中 SqlLeaseContextBuilderProvider 类路径
         → 修复或简化 TdsSqlLeaseSupportExtension

Step 3  修改 docker-compose.yml healthcheck 改为 /api/check/health

Step 4  修复 IncentiveToken decimals 不一致（去掉 10^18 换算或补 decimals）

Step 5  修复 audit_log.create_time 排序问题（改 DATETIME 或改用 id 排序）

Step 6  创建 conf/certs/README.md + BcosClientService 软性错误处理

Step 7  创建 blockchain/deploy.sh + blockchain/DEPLOY.md

Step 8  创建 tools/demo-flow.sh 端到端演示脚本

Step 9  创建 docs/API参考.md
```

---

## 四、模块完整度评分

| 模块 | 代码完整度 | 可运行度 | 生产就绪度 |
|------|-----------|----------|-----------|
| blockchain-core | 100% | 90% | 70% |
| blockchain-identity | 100% | 50%（需部署合约） | 40% |
| blockchain-contract | 100% | 50%（需部署合约） | 40% |
| blockchain-notary | 95%（transferId 传递待确认） | 60% | 50% |
| token-incentive | 95%（decimals 待统一） | 50%（需部署合约） | 40% |
| TDS Management API | 100% | 90% | 75% |
| 前端 SPA | 95%（catalog 解析待确认） | 85% | 70% |
| 基础设施 | 90%（healthcheck 待修） | 85% | 65% |
| 智能合约 | 90%（无部署脚本） | 0%（未部署） | 20% |
| 文档 | 60%（缺 API 参考和部署手册） | — | — |

---

## 五、下一步 AI 执行建议

以下每一项均可直接交给 AI 单独完成，按顺序执行，互不依赖：

1. **[代码修复]** 检查 EDC 0.16.0 `TransferProcess` SPI，修复 `getContractId()` 方法名
2. **[代码修复]** 检查 EDC 0.16.0 `sql-lease` artifact，修复 `TdsSqlLeaseSupportExtension`
3. **[配置修复]** 将 `docker-compose.yml` healthcheck 改为 `/api/check/health`
4. **[代码修复]** 统一 `IncentiveToken.sol` 与 `TokenRewardService.queryBalance()` 的计量单位
5. **[SQL修复]** 将 `audit_log.create_time` 改为 `DATETIME`，相关 Java 实体同步
6. **[新建文件]** 创建 `conf/certs/README.md` + `BcosClientService` 软性异常处理
7. **[新建文件]** 创建 `blockchain/deploy.sh` + `blockchain/DEPLOY.md`
8. **[新建文件]** 创建 `tools/demo-flow.sh` 自动化演示脚本
9. **[新建文件]** 创建 `docs/API参考.md`（9 个 TDS 端点的 Schema 和 curl 示例）
10. **[新建文件]** 创建双节点 `docker-compose.two-node.yml`
