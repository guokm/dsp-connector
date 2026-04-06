# 全局项目管理档案 (ROOT AGENT)

## 当前状态与核心约定 (Status & Rules)
- **项目名:** 可信数据空间 (Trusted Data Space - TDS)
- **技术栈:** Vue 3 (前端), Java 21 / Maven / Eclipse EDC 0.16.0 (控制/连接器层), FISCO BCOS 3.5.0 / Solidity (区块链信任层)。
- **核心规约:** 本项目下的任意三个大子模块 (`frontend`, `edc-connector`, `blockchain`) 若发生任何**逻辑性质的修改**，AI 开发助手**必须**同步修改并更新对应目录下的 `AGENT.md`，以此保证上下文在多次会话中的持久一致性。

## 重大事务逻辑变更与决议录 (Architectural Decisions)
- **业务资产互换规则:** 采用 EDC 原生 P2P 管理接口解决从内部大数仓（如通过 JDBC / HTTP）暴露地址登记的数据。
- **审计日志规则:** FISCO BCOS 底层 `DataContractNotary.sol` 即担当数据空间唯一不可抵赖的最高等级防篡改审计日志流水引擎。

## 最近一次结构修复摘要
- `edc-connector` 已改为通过手工 SPI 资源发现扩展，不再依赖注解处理器生成 EDC 扩展声明，以保证 Maven + JDK 21 可稳定构建。
- 区块链接入与审计默认关闭，只有证书、合约地址、MySQL 配置齐备时才启用，避免服务启动时伪造“成功的传输完成事件”。
- 新增 `docs/connector-warehouse-integration.md`，明确了 Connector 与数仓系统的对接流程、当前缺口和协作分工。
- `GroupWarehouse` 模块已补齐模板白名单、JDBC/HTTP 执行器和审计流封装，当前剩余缺口集中在 Data Plane 完整运行时、链上 wrapper 和管理 API。
- `blockchain` 三个合约均已补充 owner / 授权角色控制，避免任意地址注册 DID、伪造存证或无限增发 Token。

## 全局五步实现进度 (5-Steps Plan Tracking)
- [x] Step 1: 基础设施及合约实现 (Blockchain) --> *已编写 Solidity 骨架*
- [ ] Step 2: 核心桥接控制端开发 (EDC Connector)
- [ ] Step 3: 对外封装与代理支持 (API 代理层)
- [ ] Step 4: 可视化界面的集成对接 (Frontend)
- [ ] Step 5: E2E 集成验收与系统演示

（每次完成一个 Step 的里程碑，需在此更新进度）
