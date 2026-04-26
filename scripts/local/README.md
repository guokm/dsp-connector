# 本地部署脚本

用于开发机或演示机快速拉起本地 TDS 节点、链和容器组。

## 脚本

| 脚本 | 用途 |
| --- | --- |
| `deploy.sh` | 启动本地 FISCO BCOS 网络，构建本地镜像，并执行 `docker-compose up -d` |

## 使用

```bash
bash scripts/local/deploy.sh
```

## 注意

1. 该脚本使用仓库根目录的本地 `docker-compose.yml`。
2. 适合开发、演示和联调，不用于生产服务器部署。
3. Apple Silicon 或其他非 Linux x86_64 环境构建出的镜像不能直接作为生产镜像。

