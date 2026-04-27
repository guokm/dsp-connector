# 部署包脚本源文件

本目录保存生产部署包内 `scripts/*.sh` 的源文件。执行 `scripts/release/package-production-deploy.sh` 时，这些脚本会被复制进 `build/tds-production-deploy-package/scripts/`。

## 脚本

| 脚本 | 用途 |
| --- | --- |
| `verify-env.sh` | 校验 `.env` 中关键变量是否齐全 |
| `verify-image-platform.sh` | 校验服务器为 Linux x86_64，并确认镜像 manifest 包含 `linux/amd64` |
| `pull-images.sh` | 执行环境校验、镜像平台校验、停止服务、删除旧应用镜像并重新拉取 |
| `start.sh` | 执行环境校验和 `docker compose up -d --force-recreate --remove-orphans` |

## 在部署包内使用

服务器上进入部署包目录后执行：

```bash
bash scripts/verify-env.sh .env
bash scripts/pull-images.sh
bash scripts/start.sh
```

## 注意

1. 不要直接手工复制本目录到服务器，应该通过 `scripts/release/package-production-deploy.sh` 生成部署包。
2. 如果私服 manifest 查询受限，可临时使用 `VERIFY_IMAGE_PLATFORM=false bash scripts/pull-images.sh`，生产建议优先修复私服或镜像。
3. `pull-images.sh` 默认会先停止 Compose 服务，并删除 `.env` 中声明的应用服务镜像，再重新 `pull`；基础镜像 MySQL/Postgres/Redis 不默认删除。
4. 如只想拉取、不删除旧应用镜像，可临时使用 `REMOVE_SERVICE_IMAGES_BEFORE_PULL=false bash scripts/pull-images.sh`。
