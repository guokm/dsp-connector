# 联盟链身份颁发服务项目档案 (IDENTITY-SERVICE AGENT)

> 更新时间：2026-04-21
> 本文件是 `services/identity-service` 的长期上下文入口。凡是修改身份主档、VC 凭证、REST 接口、链锚定、生产护栏、环境变量或容器启动方式，必须同步更新本文件。

## 1. 项目定位

`identity-service` 是独立于 Connector 的 TDS 可信身份颁发服务。

它负责维护身份主档、身份字段、VC 凭证签发/撤销记录，并为 Connector 的 DCP/VC、谈判身份强校验和企业应用可信治理提供统一身份源。企业门户可以编排可信治理流程，但身份主档和凭证签发的服务端所有权在本项目。

## 2. 启动方式

本地构建：

```bash
mvn -q -DskipTests package -f services/identity-service/pom.xml
```

本地运行：

```bash
mvn spring-boot:run -f services/identity-service/pom.xml
```

或运行打包后的 jar：

```bash
java -jar services/identity-service/target/identity-service-1.0.0-SNAPSHOT.jar
```

Docker Compose 中服务名为 `tds-identity-service`，默认端口为 `8092`。

常用探活：

1. `http://localhost:8092/actuator/health`
2. `http://localhost:8092/actuator/prometheus`
3. `http://localhost:8092/api/identity/status`

默认本地 API Key 为 `password`，生产环境必须改掉。

## 3. 技术栈

1. Java 21
2. Spring Boot 3.4.7
3. Spring Web
4. Spring Validation
5. Spring JDBC
6. MyBatis Spring Boot 3.0.4
7. MySQL 8
8. FISCO BCOS Java SDK 3.5.0
9. Micrometer + Prometheus
10. Docker / Docker Compose

## 4. 当前功能

1. 管理 `tds_identity.identity_profile` 身份主档。
2. 管理 `tds_identity.identity_credential_record` 凭证签发与撤销记录。
3. 把 `industry`、`memberLevel`、组织、身份类型等字段统一沉淀为 `identityFields`。
4. 暴露状态接口：`GET /api/identity/status`。
5. 暴露身份主档接口：`/api/identity/profiles*`。
6. 暴露凭证接口：`/api/identity/credentials*`。
7. 暴露 STS 接口：`POST /api/identity/sts/issue`、`POST /api/identity/sts/introspect`、`POST /api/identity/sts/revoke`、`POST /api/identity/sts/{grantId}/revoke`、`GET /api/identity/sts`、`GET /api/identity/sts/{grantId}`。
8. 支持 VC 签发、查询最新有效凭证、分页查询和撤销。
9. 支持 STS 基于可用 VC 签发、hash 落库、一次性返回明文 token、introspect 校验、撤销和分页查询。
10. 支持 issuer DID、issuer 名称、VC 格式、凭证类型和链锚定相关配置。
11. 可被 Connector 通过 `tds.identity.service.*` 配置调用。
12. 暴露 Actuator `health / info / metrics / prometheus`。
13. 通过 `X-Request-Id` 串联请求、错误响应和日志上下文。
14. 支持 `identity.production-mode` / `TDS_PRODUCTION_MODE` 生产护栏，拒绝默认 API Key、默认数据库密码、mock 协议模式和缺失链上身份配置。

## 5. 身份与凭证规则

1. `identity_profile` 是 TDS 可信主体的主档，不应由 Connector、企业门户或 SDK 各自维护一份割裂模型。
2. `identityFields` 是可扩展身份属性的统一载体，新增业务字段时必须保持 JSON 结构稳定。
3. VC 签发记录必须可查询、可撤销、可排障，不允许只返回一次性载荷后丢失服务端记录。
4. Connector 的 DID、participantId 与本服务身份主档之间必须保持可追溯映射。
5. `identity-service` 是 STS 访问令牌的权威签发、校验和撤销边界；企业协同空间只保存 `sts_access_grant` 业务镜像，不得自行生成明文 Bearer token 作为可信数据空间访问令牌。
6. STS 明文 token 只在 `issue` 响应中返回一次，服务端只保存 `token_hash` 和 `token_fingerprint`；后续校验必须走 `introspect`，撤销必须走 `revoke`。
7. 生产环境不得使用 `iam-mock` 作为最终身份协议口径，也不得使用默认 API Key 或默认数据库密码。

## 6. 文档维护硬规则

1. 修改身份主档字段、凭证载荷、凭证状态或 issuer 配置时，必须更新本文件。
2. 修改 REST 路径、请求字段、响应字段、鉴权头或错误语义时，必须同步更新本文件、Connector 身份代理/调用逻辑、SDK 和企业门户可信治理页面。
3. 修改表结构时，必须同步更新 `src/main/resources/schema.sql`、mapper/domain、兼容升级逻辑和本文件。
4. 修改链锚定、DCP/VC 或严格身份校验相关规则时，必须同步更新 `services/edc-connector/AGENT.md`、根级 `AGENT.md` 和本文件。
5. 修改端口、环境变量、Dockerfile 或 Compose 配置时，必须同步更新根级 `AGENT.md` 和本文件。
6. 不允许只改代码或 SQL，而让本文件继续描述旧的身份能力。

## 7. 最近一次修复

1. Feature: 身份服务补齐 P0 生产基线，新增 Prometheus 指标、`X-Request-Id` 追踪和 `IdentityProductionReadinessGuard` 启动防误配。
