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
| 本地启动 | 开发机 / 演示机，仓库根目录 | `bash scripts/local/deploy.sh` |
| 推送到通用私服 | Linux x86_64 构建机 / CI，仓库根目录 | `TARGET_PLATFORM=linux/amd64 bash scripts/release/push-images-to-registry.sh` |
| 推送到阿里云 ACR | Linux x86_64 构建机 / CI，仓库根目录 | `TARGET_PLATFORM=linux/amd64 bash scripts/release/push-images-to-acr.sh` |
| 生成生产部署包 | 发布机，仓库根目录 | `bash scripts/release/package-production-deploy.sh` |
| 从本地发布到服务器 | 本地或发布机，仓库根目录 | `TDS_ENV_FILE=/path/to/production.env bash scripts/server/deploy-linux-oneclick.sh <linux-host>` |
| 在服务器手动部署 | Linux 服务器，部署包解压目录 | `bash scripts/pull-images.sh && bash scripts/start.sh` |
| 区块链部署 | 链服务器或本地链目录 | `bash scripts/blockchain/deploy-local-chain.sh` 或 `bash ../../scripts/blockchain/deploy-centos7-chain.sh deploy` |

## 生产发布主流程

```bash
TARGET_PLATFORM=linux/amd64 bash scripts/release/push-images-to-registry.sh
bash scripts/release/package-production-deploy.sh
TDS_ENV_FILE=/path/to/production.env bash scripts/server/deploy-linux-oneclick.sh <linux-host>
```
