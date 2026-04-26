# 服务器部署脚本

用于从本地或发布机发起 Linux 服务器部署，并执行生产 readiness 检查。

## 脚本

| 脚本 | 用途 |
| --- | --- |
| `deploy-linux-oneclick.sh` | 打包、上传、远端校验 `.env`、拉镜像、启动服务 |
| `verify-production-readiness.sh` | 检查生产模式配置、Compose 渲染和脚本语法，可选检查运行中服务 |

## 一键部署

这是“本地运行脚本，发布到 Linux 服务器”的入口。脚本会在本地打包，上传到服务器，远端校验 `.env`、拉镜像并启动服务。

```bash
TDS_SSH_HOST=<linux-host> \
TDS_SSH_USER=tds \
TDS_REMOTE_DIR=/opt/tds \
TDS_ENV_FILE=/path/to/production.env \
bash scripts/server/deploy-linux-oneclick.sh
```

也可以直接把服务器地址作为参数：

```bash
TDS_ENV_FILE=/path/to/production.env bash scripts/server/deploy-linux-oneclick.sh <linux-host>
```

## readiness 检查

```bash
bash scripts/server/verify-production-readiness.sh
```

服务已启动后可加运行时检查：

```bash
CHECK_RUNNING=true TDS_EDC_API_KEY=<key> bash scripts/server/verify-production-readiness.sh
```

## 注意

1. 一键部署要求远端主机是 Linux x86_64 / amd64。
2. 首次执行会生成部署 SSH key，并打印公钥，需要加入远端用户 `authorized_keys`。
3. 脚本默认拒绝包含 `CHANGE_ME`、`example.com`、`replace-with` 的生产 `.env`。
