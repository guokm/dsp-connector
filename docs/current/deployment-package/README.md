# TDS 交付部署包

本目录合并原来的 `deploy-package` 和 `chain-deploy-package`，统一承载当前文档体系下的部署交付资产。

## 目录

| 目录 | 用途 |
| --- | --- |
| `business/` | 业务服务部署资产，包括 `docker-compose.yml`、生产 `.env` 模板、Nginx 配置和证书挂载说明 |
| `blockchain/` | 区块链部署资产，包括链环境模板、合约 ABI/BIN、链部署说明和 CentOS7 命令清单 |

## 配套脚本

脚本统一放在仓库根目录 `scripts/` 下：

1. 业务部署包脚本源文件：`scripts/deploy-package/`
2. 发布构建脚本：`scripts/release/`
3. 服务器一键部署脚本：`scripts/server/`
4. 区块链部署脚本：`scripts/blockchain/`

生成生产业务部署包：

```bash
bash scripts/release/package-production-deploy.sh
```

链服务器部署时，建议同时上传：

```text
deployment-package/blockchain
scripts/blockchain
```

