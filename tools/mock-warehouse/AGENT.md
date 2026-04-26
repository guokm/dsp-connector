# Mock Warehouse 项目档案 (MOCK-WAREHOUSE AGENT)

> 更新时间：2026-04-21
> 本文件是 `tools/mock-warehouse` 的长期上下文入口。凡是修改模拟数据集、返回字段、接收队列、健康检查、端口、镜像启动命令或联调语义，必须同步更新本文件。

## 1. 项目定位

`tools/mock-warehouse` 是本地联调用的模拟数仓 HTTP 服务。

它为 `services/edc-connector` 的 `GroupWarehouse` 数据源、双 Connector PUSH 传输、数仓模板和控制台联调提供稳定的无外部依赖测试目标。它不是生产数仓，也不承载真实业务规则。

## 2. 启动方式

本地 Python 运行：

```bash
python -m pip install -r tools/mock-warehouse/requirements.txt
MOCK_WAREHOUSE_PORT=8090 python tools/mock-warehouse/server.py
```

Docker 运行：

```bash
docker build -t tds-mock-warehouse:local tools/mock-warehouse
docker run --rm -p 8090:8090 tds-mock-warehouse:local
```

Docker Compose 中服务名为 `mock-warehouse`，默认宿主机端口为 `8090`。

常用探活：

1. `http://localhost:8090/health`
2. `http://localhost:8090/catalog`
3. `http://localhost:8090/received`

## 3. 技术栈

1. Python 3.12
2. Flask 3.0
3. Gunicorn 23
4. Docker Alpine 镜像
5. CSV 响应生成
6. 内存队列保存最近 PUSH 接收载荷

容器默认使用 `1` 个 worker + 多线程，保证 `/receive` 与 `/received` 在本地联调下共享同一份内存队列。

## 4. 当前功能

1. `GET /health`：健康检查。
2. `GET /catalog`：列出 mock 数据集。
3. `GET /query/customer_risk`：客户风险快照，参数包括 `bizDate`、`region`、`pageSize`。
4. `GET /query/inventory`：库存汇总，参数包括 `category`、`warehouseId`、`pageSize`。
5. `GET /query/transaction_summary`：交易流水汇总，参数包括 `startDate`、`endDate`、`pageSize`。
6. `POST /query/custom`：按 JSON body 选择 mock 表和过滤参数。
7. `POST /receive`：模拟 Consumer 接收 Provider PUSH 数据，返回 `202 ACCEPTED`。
8. `GET /received`：查看最近收到的传输载荷、hash、headers 和 preview。
9. `POST /received/reset`：清空接收队列。

## 5. 联调规则

1. 默认端口固定为 `8090`，Compose 健康检查使用 `127.0.0.1:8090/health`。
2. CSV 响应字段是 Connector 数仓模板、控制台展示和 E2E 脚本的契约，不要随意改名。
3. `/receive` 返回的 `sha256`、`contentLength` 和 `receivedAt` 用于验证 PUSH 传输是否真正落到 Consumer 侧。
4. 本服务生成的都是 mock 数据，不接真实数据库，不写生产业务逻辑。

## 6. 文档维护硬规则

1. 新增、删除或调整 mock 数据集时，必须更新本文件的“当前功能”和 Connector 数仓模板说明。
2. 修改返回字段、文件名、Content-Type、请求参数或错误语义时，必须同步更新本文件、`warehouse-queries.properties`、SDK 数仓模板示例和控制台模板页说明。
3. 修改 `/receive`、`/received` 或接收队列行为时，必须同步更新 `scripts/demo/demo-flow.sh` 相关说明和本文件。
4. 修改端口、Dockerfile、Gunicorn worker/thread 参数或健康检查时，必须同步更新本文件和根级 `AGENT.md`。
5. 不允许只在 `server.py` 里新增联调能力，而让本文件继续描述旧接口。
