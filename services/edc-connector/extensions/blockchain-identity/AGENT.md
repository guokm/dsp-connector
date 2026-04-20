# Identity 扩展维护日志 (BLOCKCHAIN-IDENTITY AGENT)
## 职责
- 负责本节点 DID 注册、更新、停用、重新激活
- 负责远端 DID 解析和校验
- 为 contract、notary、token 模块提供统一身份能力

## 当前实现
- `BlockchainIdentityExtension` 已注册为显式 `@Extension`
- `FiscoDidService` 负责链上交互
- `LocalDidService` 负责链关闭场景下的 MySQL 落库兜底，直接使用 `did_cache` 作为本地 DID 注册表
- `NoopDidService` 只在 `tds.did.enabled=false` 时作为安全兜底
- 本地 DID 会在启动时按配置做幂等确认；链开时写链，链关时写 `did_cache`

## 依赖
- `BcosClientService`
- `DIDRegistry` 合约地址
- `tds.did.local.*` 本地身份配置

## 逻辑变更记录
- Init: 创建扩展实体框架。
- Feature: 补齐 DID 生命周期、链上解析与缓存逻辑。
- Feature: 已通过 `@Extension` 明确扩展身份，避免运行时发现漂移。
- Feature: 关链模式下新增 `LocalDidService`，`POST /tds/dids`、`GET /tds/dids/{did}` 仍可用，底层改写 `tds_audit.did_cache`。
