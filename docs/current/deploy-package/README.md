# CentOS7 + APISIX 部署包

这个目录是给服务器直接上传使用的最小部署包，目标是：

1. 不依赖源码目录里的 `docker-compose.yml`
2. 直接从阿里云个人仓库拉 `amd64` 镜像
3. 默认只绑定到 `127.0.0.1`
4. 由 APISIX 统一代理前端、Provider、Consumer
5. 业务部署不需要上传整个源码仓库

## 目录说明

1. `deploy-centos7-apisix.sh`
   服务器一键部署脚本
2. `apisix-admin-routes.sh`
   使用 APISIX Admin API 写入推荐路由
3. `docker-compose.apisix.yml`
   Provider + 前端 + 钱包 + MySQL + Postgres + Mock Warehouse
4. `docker-compose.apisix.two-node.yml`
   Consumer 节点扩展
5. `tds.env.amd64.apisix.example`
   生产环境变量模板
6. `conf/certs/`
   链证书和交易账户目录
7. `服务器部署与联盟链说明.md`
   服务器上传清单、执行步骤、联盟链接入/自建说明

## 使用步骤

1. 把整个 `deploy-package` 目录上传到服务器。
2. 把 `tds.env.amd64.apisix.example` 复制成 `.env`。
3. 修改 `.env` 里的密码、域名、DID、公网协议地址、合约地址。
4. 把链证书上传到 `conf/certs/`。
5. 执行：

```bash
bash deploy-centos7-apisix.sh
```

6. 如果 APISIX 没有自动写路由，再执行：

```bash
bash apisix-admin-routes.sh
```

更详细的服务器操作、上传清单、初始化 SQL 执行方式、联盟链部署口径，请看 [服务器部署与联盟链说明.md](/Users/guokemeng/own/code/dsp-connector/docs/current/deploy-package/服务器部署与联盟链说明.md)。

如果你们需要“链部署”和“业务部署”彻底分开，直接使用独立链包 [chain-deploy-package/README.md](/Users/guokemeng/own/code/dsp-connector/docs/current/chain-deploy-package/README.md)。

## 推荐公网入口

1. `https://provider.example.com/`
2. `https://provider.example.com/api/management/*`
3. `https://provider.example.com/api/protocol/*`
4. `https://provider.example.com/api/*`
5. `https://consumer.example.com/api/management/*`
6. `https://consumer.example.com/api/protocol/*`
7. `https://consumer.example.com/api/*`

这样前端、管理 API 和 DSP 协议地址口径会保持一致。
