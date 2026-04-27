# TDS 脚本目录

部署、发布、链和验收脚本统一放在本目录，并按职责分组。

| 目录 | 用途 |
| --- | --- |
| `local/` | 本地开发或演示环境一键启动 |
| `release/` | Linux 镜像构建、推送私服、生成生产部署包 |
| `server/` | 从本地发起的 Linux 服务器一键部署和生产 readiness 检查 |
| `deploy-package/` | 生产部署包内使用的脚本源文件，由打包脚本复制进部署包 |
| `blockchain/` | 本地开关链、单机链部署、CentOS7 链服务器包装脚本 |
| `demo/` | 双 Connector 端到端演示验收脚本 |

## 常用入口

| 目标 | 在哪里执行 | 命令 |
| --- | --- | --- |
| 本地启动核心服务 | 开发机 / 演示机，仓库根目录 | `bash scripts/local/deploy.sh` |
| 开启本地联盟链模式 | 开发机 / 演示机，仓库根目录 | `bash scripts/blockchain/blockchain-mode.sh on` |
| 本地端到端验证 | 开发机 / 演示机，仓库根目录 | `bash scripts/demo/demo-flow.sh` |
| 打 Linux 镜像并推送到阿里云 ACR | 发布机，仓库根目录 | `IMAGE_TAG=prod-20260426 TARGET_PLATFORM=linux/amd64 ALLOW_NON_LINUX_IMAGE_PUSH=1 PUSH_BASE_IMAGES=false bash scripts/release/push-images-to-acr.sh` |
| 推送到通用私服 | Linux x86_64 构建机 / CI，仓库根目录 | `TARGET_PLATFORM=linux/amd64 bash scripts/release/push-images-to-registry.sh` |
| 生成生产部署包 | 发布机，仓库根目录 | `bash scripts/release/package-production-deploy.sh` |
| 从本地发布到服务器 | 本地或发布机，仓库根目录 | `TDS_SSH_HOST=106.12.166.102 TDS_SSH_USER=root TDS_REMOTE_DIR=/opt/tds bash scripts/server/deploy-linux-oneclick.sh` |
| 在服务器手动部署 | Linux 服务器，部署包解压目录 | `bash scripts/pull-images.sh && bash scripts/start.sh` |
| 区块链部署 | 链服务器或本地链目录 | `bash scripts/blockchain/deploy-local-chain.sh` 或 `bash ../../scripts/blockchain/deploy-centos7-chain.sh deploy` |

## 本地发布和验证

```bash
bash scripts/local/deploy.sh
bash scripts/blockchain/blockchain-mode.sh on
bash scripts/demo/demo-flow.sh
```

`scripts/local/deploy.sh` 使用仓库根目录的 `docker-compose.yml`，用于启动本地核心环境：Connector、钱包服务、身份服务、业务面板、mock warehouse、MySQL、Postgres 和本地 FISCO BCOS 网络。它不启动市场端服务，也不启动企业协同/企业空间服务。

本地业务面板默认访问地址：

```text
http://127.0.0.1:8088
```

## 本地打包镜像并推送私服

固定生产镜像 tag 时使用：

```bash
IMAGE_TAG=prod-20260426 \
TARGET_PLATFORM=linux/amd64 \
ALLOW_NON_LINUX_IMAGE_PUSH=1 \
PUSH_BASE_IMAGES=false \
bash scripts/release/push-images-to-acr.sh
```

脚本会在本地构建 `linux/amd64` 镜像，推送到阿里云 ACR，并把镜像清单写入：

```text
build/private-registry-images.env
```

应用镜像使用固定 `IMAGE_TAG`；基础镜像默认沿用版本 tag，例如 `mysql:8.4`、`postgres:16-alpine`、`redis:7-alpine`。

## 服务器发版

从本地一键发布到线上服务器：

```bash
TDS_SSH_HOST=106.12.166.102 \
TDS_SSH_USER=root \
TDS_REMOTE_DIR=/opt/tds \
bash scripts/server/deploy-linux-oneclick.sh
```

服务器上如果已经有部署包，也可以进入部署包目录手动执行：

```bash
cd /opt/tds/tds-production-deploy-package
bash scripts/verify-env.sh .env
bash scripts/pull-images.sh
bash scripts/start.sh
```

## 推荐完整流程

```bash
bash scripts/local/deploy.sh
bash scripts/blockchain/blockchain-mode.sh on
bash scripts/demo/demo-flow.sh
IMAGE_TAG=prod-20260426 TARGET_PLATFORM=linux/amd64 ALLOW_NON_LINUX_IMAGE_PUSH=1 PUSH_BASE_IMAGES=false bash scripts/release/push-images-to-acr.sh
TDS_SSH_HOST=106.12.166.102 TDS_SSH_USER=root TDS_REMOTE_DIR=/opt/tds bash scripts/server/deploy-linux-oneclick.sh
```
