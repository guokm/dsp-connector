# Blockchain Identity 扩展项目档案 (BLOCKCHAIN-IDENTITY AGENT)

> 更新时间：2026-04-21
> 本文件是 `services/edc-connector/extensions/blockchain-identity` 的长期上下文入口。凡是修改 DID 生命周期、DID 解析缓存、链上/关链落库、节点目录同步或身份配置字段，必须同步更新本文件。

## 1. 项目定位

`blockchain-identity` 是 TDS Connector 内部的 DID 身份扩展，负责本节点 DID 注册、更新、停用、重新激活，以及远端 DID 解析和校验。

它不是独立服务，不单独启动；它由 launcher 装配进 `services/edc-connector` 运行时，并为合同、审计、Token 和节点目录能力提供 DID 支撑。

## 2. 启动方式

随 Connector 构建：

```bash
mvn -q -DskipTests package -f services/edc-connector/pom.xml
```

只构建本扩展：

```bash
mvn -q -DskipTests package -f services/edc-connector/extensions/blockchain-identity/pom.xml
```

运行时由 launcher 加载，无单独端口。对外能力通过 Connector Management API 暴露，例如 `POST /tds/dids`、`GET /tds/dids/{did}`、`GET /tds/nodes`、`POST /tds/nodes/discover` 和 `POST /tds/nodes/sync`。

## 3. 技术栈

1. Java 21
2. Eclipse Dataspace Components 0.16.0 SPI
3. FISCO BCOS Java SDK 3.5.0
4. `DIDRegistry` Solidity 合约
5. MySQL `tds_audit.did_cache`

## 4. 当前功能

1. `BlockchainIdentityExtension` 注册 DID 服务。
2. `FiscoDidService` 负责链上 DID 注册、更新、停用、重新激活和解析。
3. `LocalDidService` 负责链关闭场景下的 MySQL 落库兜底，直接使用 `did_cache` 作为本地 DID 注册表。
4. `NoopDidService` 只在 `tds.did.enabled=false` 时作为安全兜底。
5. 本地 DID 会在启动时按配置做幂等确认；链开时写链，链关时写 `did_cache`。
6. 支持链上 DID 枚举，用于把已注册 DID 同步为本地节点目录缓存。

## 5. 关键依赖与配置

1. `BcosClientService`
2. `DIDRegistry` 合约地址：`tds.did.contract.registry.address`
3. DID 开关：`tds.did.enabled`
4. 本地 DID 配置：`tds.did.local.*`
5. 审计库连接：`tds.audit.db.*`

## 6. 文档维护硬规则

1. 修改 DID 注册、更新、停用、重新激活、解析或枚举行为时，必须更新本文件和 `infra/blockchain/AGENT.md`。
2. 修改 `did_cache` 字段或节点目录缓存语义时，必须同步更新 `blockchain-notary/AGENT.md`、控制台节点目录页和 SDK 节点方法说明。
3. 修改关链模式下 DID 落库状态时，必须同步更新根级 `AGENT.md` 和前端展示口径。
4. 修改 `/tds/dids*` 或 `/tds/nodes*` 的请求/响应字段时，必须同步更新 launcher、SDK、接口总览和本文件。
5. 不允许只改 Java 服务或合约 ABI，而让本文件继续描述旧 DID 能力。

## 7. 逻辑变更记录

1. Init: 创建扩展实体框架。
2. Feature: 补齐 DID 生命周期、链上解析与缓存逻辑。
3. Feature: 通过 `@Extension` 明确扩展身份，避免运行时发现漂移。
4. Feature: 关链模式下新增 `LocalDidService`，`POST /tds/dids`、`GET /tds/dids/{did}` 仍可用，底层改写 `tds_audit.did_cache`。
