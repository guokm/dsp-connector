# 演示验收脚本

用于本地双 Connector 端到端演示验收。

## 脚本

| 脚本 | 用途 |
| --- | --- |
| `demo-flow.sh` | 自动跑完资产、目录、谈判、传输、接收端落数、审计、钱包分账和台账查询闭环 |

## 使用

先启动双 Connector 环境：

```bash
docker compose -f docker-compose.yml -f docker-compose.two-node.yml up -d --build
```

再执行：

```bash
bash scripts/demo/demo-flow.sh
```

如需给钱包充值后再跑：

```bash
WALLET_TOP_UP_AMOUNT=10 bash scripts/demo/demo-flow.sh
```

## 注意

1. 这是演示和联调用验收脚本，不是生产部署脚本。
2. Catalog、Negotiation、Transfer 中的 `counterPartyAddress` 默认使用 Docker 网络内可达地址。

