# APISIX 代理部署指南

## 目标

这套可信数据空间底座在生产环境里推荐走“容器只监听本机回环地址，统一由 APISIX 暴露公网入口”的模式。

这样做有 4 个好处：

1. 前端、管理 API、DSP 协议入口统一到域名层治理。
2. Provider 和 Consumer 可以清晰分成两个公网主机名。
3. 连接器自身不直接暴露 `8181/8182/8183/8281/8282/8283` 到公网。
4. DID 文档里的 `serviceEndpoint` 可以直接写成 APISIX 暴露出来的正式协议地址。

## 推荐域名口径

1. Provider 控制台和 Provider API 统一走 `provider.example.com`
2. Consumer API 统一走 `consumer.example.com`

推荐映射：

1. `https://provider.example.com/` -> 前端 `127.0.0.1:8088`
2. `https://provider.example.com/api/management/*` -> Provider 管理口 `127.0.0.1:8182`
3. `https://provider.example.com/api/protocol/*` -> Provider 协议口 `127.0.0.1:8183`
4. `https://provider.example.com/api/*` -> Provider 默认口 `127.0.0.1:8181`
5. `https://consumer.example.com/api/management/*` -> Consumer 管理口 `127.0.0.1:8282`
6. `https://consumer.example.com/api/protocol/*` -> Consumer 协议口 `127.0.0.1:8283`
7. `https://consumer.example.com/api/*` -> Consumer 默认口 `127.0.0.1:8281`

## 必须同步调整的配置

至少改这几项：

1. `TDS_BIND_HOST=127.0.0.1`
2. `TDS_PROVIDER_DID_SERVICE_ENDPOINT=https://provider.example.com/api/protocol/2025-1`
3. `TDS_CONSUMER_DID_SERVICE_ENDPOINT=https://consumer.example.com/api/protocol/2025-1`
4. 业务系统或 SDK 里所有 `counterPartyAddress`、`connectorAddress`、`callbackUrl` 都填公网域名，不再填容器名。

## 前端兼容调整

这次已经顺手把前端默认口径改成更适合网关：

1. 前端已拆成 `/api/provider/management` 与 `/api/consumer/management` 两套路由，不再把 Provider / Consumer 管理口混成一个 base URL
2. 默认 Consumer callback 改成显式的 Consumer 协议地址，避免浏览器同源地址误指到 Provider
3. Provider DSP 示例地址改成 `https://provider.example.com/api/protocol/2025-1`
4. 不再默认展示容器内地址 `tds-edc-connector:8183`

## 现成部署包

直接使用 [deploy-package/README.md](/Users/guokemeng/own/code/dsp-connector/docs/current/deploy-package/README.md) 里的部署包即可，里面已经包含：

1. `amd64` 镜像环境变量模板
2. CentOS7 一键部署脚本
3. APISIX Admin API 路由脚本
4. 独立生产 compose 文件

## APISIX 配置来源

路由和 Upstream 组织方式参考了 APISIX 官方文档：

1. [Admin API](https://apisix.apache.org/docs/apisix/admin-api/)
2. [Deployment Modes / Standalone API-driven](https://apisix.apache.org/docs/apisix/deployment-modes/)
