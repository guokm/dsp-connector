# 生产 Linux 部署包

这个目录是给生产 / 预发 Linux 服务器直接上传使用的部署包，目标是：

1. 服务器不需要保存完整源码。
2. 所有应用镜像从私有镜像仓库拉取。
3. 宿主机端口默认只绑定 `127.0.0.1`，由 APISIX / Nginx / LB 统一暴露公网。
4. 同时部署可信数据空间底座、双 Connector、钱包、身份服务、内部控制台、企业协同空间、Redis、MySQL、Postgres。
5. 部署脚本内置环境校验、拉镜像、启动、初始化 SQL 和健康检查。

## 目录说明

1. `deploy-production-linux.sh`
   生产 Linux 服务器部署入口。
2. `deploy-centos7-apisix.sh`
   兼容旧命名，内部转调 `deploy-production-linux.sh`。
3. `apisix-admin-routes.sh`
   写入 Provider、Consumer、企业协同空间的 APISIX 路由。
4. `docker-compose.apisix.yml`
   Provider 底座、内部控制台、企业协同空间、MySQL、Redis、Postgres、钱包、身份服务。
5. `docker-compose.apisix.two-node.yml`
   Consumer 节点扩展。
6. `tds.env.production.example`
   生产环境变量模板。
7. `tds.env.amd64.apisix.example`
   旧版示例模板，保留兼容；新部署请使用 `tds.env.production.example`。
8. `conf/certs/`
   链证书和交易账户目录。
9. `服务器部署与联盟链说明.md`
   服务器上传清单、执行步骤、联盟链接入/自建说明。

## 推荐使用方式

在本地或 CI 推送镜像：

```bash
PRIVATE_REGISTRY=registry.example.com \
PRIVATE_NAMESPACE=tds \
IMAGE_TAG=v1.0.0 \
TARGET_PLATFORM=linux/amd64 \
ENTERPRISE_PUBLIC_API_BASE_URL=https://enterprise.example.com \
bash scripts/push-images-to-registry.sh
```

打包部署目录：

```bash
bash scripts/package-production-deploy.sh
```

上传 `build/tds-production-deploy-package.tar.gz` 到服务器后：

```bash
cd /opt/tds
tar -xzf tds-production-deploy-package.tar.gz
cd tds-production-deploy-package
cp tds.env.production.example .env
cat private-registry-images.env >> .env
vi .env
bash deploy-production-linux.sh
```

更完整流程见 [生产Linux部署与私服镜像发布.md](/Users/guokemeng/own/code/dsp-connector/docs/current/生产Linux部署与私服镜像发布.md)。

## 常用服务器命令

```bash
bash deploy-production-linux.sh deploy
bash deploy-production-linux.sh verify
bash deploy-production-linux.sh ps
bash deploy-production-linux.sh logs
bash deploy-production-linux.sh restart
bash deploy-production-linux.sh down
```

## 推荐公网入口

1. `https://provider.example.com/`
2. `https://provider.example.com/api/management/*`
3. `https://provider.example.com/api/protocol/*`
4. `https://provider.example.com/api/*`
5. `https://consumer.example.com/api/management/*`
6. `https://consumer.example.com/api/protocol/*`
7. `https://consumer.example.com/api/*`
8. `https://enterprise.example.com/`
9. `https://enterprise.example.com/api/enterprise-space/*`
10. `https://enterprise.example.com/swagger-ui.html`

如果链部署和业务部署要彻底分开，使用独立链包 [chain-deploy-package/README.md](/Users/guokemeng/own/code/dsp-connector/docs/current/chain-deploy-package/README.md)。
