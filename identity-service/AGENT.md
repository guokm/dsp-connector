# 联盟链身份颁发项目管理档案 (IDENTITY-SERVICE AGENT)

## 模块定位
独立于 Connector 之外的身份颁发服务，负责维护 TDS 身份主档、身份字段、VC 载荷与签发记录，并为 Connector 的策略校验、谈判身份强校验和 DCP/VC 集成提供统一身份源。

## 技术栈
- JDK 21
- Spring Boot 3.4.7
- MyBatis + MySQL

## 当前职责
- 管理 `identity_profile` 身份主档
- 管理 `identity_credential_record` 凭证签发与撤销记录
- 把 `industry` 等身份属性从 Connector 内部字段提升为身份模块统一颁发的 `identityFields`
- 对外暴露 `/api/identity/status`、`/api/identity/profiles*`、`/api/identity/credentials*`
- 默认使用 MySQL `tds_identity`，并通过 `x-api-key` 与 Connector / 业务系统对接

## 维护要求
- 后续如果修改身份表结构、凭证载荷结构、REST 接口或容器启动方式，必须同步更新本文件。
