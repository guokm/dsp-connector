"""
TDS Mock Warehouse Server
=========================
模拟集团数仓 HTTP 查询网关，供 TDS 连接器本地联调使用。

启动方式:
  pip install flask
  python server.py

或通过 Docker:
  docker build -t mock-warehouse .
  docker run -p 8090:8090 mock-warehouse

生产部署建议:
  使用 gunicorn / waitress 之类的 WSGI Server，不要直接暴露 Flask 开发服务器。

端点一览:
  GET  /health                          健康检查
  GET  /catalog                         列出可查询的数据集
  GET  /query/customer_risk             客户风险快照（?bizDate=2026-04-07&region=ALL）
  GET  /query/inventory                 库存汇总（?category=ALL&warehouseId=ALL）
  GET  /query/transaction_summary       交易流水汇总（?startDate=...&endDate=...）
  POST /query/custom                    自定义查询（JSON body: {"table":"...", "filter":"..."})
  POST /receive                         模拟 Consumer 接收 Provider PUSH 数据
  GET  /received                        查看最近收到的传输载荷
  POST /received/reset                  清空接收记录
"""

import csv
import hashlib
import io
import logging
import random
from collections import deque
from datetime import datetime, timedelta

from flask import Flask, Response, jsonify, request

logging.basicConfig(level=logging.INFO, format="%(asctime)s [%(levelname)s] %(message)s")
log = logging.getLogger(__name__)

app = Flask(__name__)

# ---------------------------------------------------------------------------
# 数据生成器（全部为 mock 数据，不连接真实数据库）
# ---------------------------------------------------------------------------

REGIONS = ["华东一区", "华东二区", "华南区", "华北区", "西南区"]
RISK_LEVELS = ["低风险", "中风险", "高风险", "极高风险"]
CATEGORIES = ["电子产品", "日用品", "食品", "服装", "建材"]
RECEIVED_PAYLOADS = deque(maxlen=20)


def _csv_response(rows: list[dict], filename: str) -> Response:
    """将 dict 列表序列化为 CSV 并包装成 HTTP 响应。"""
    if not rows:
        return Response(
            "(no data)\n",
            mimetype="text/csv",
            headers={"Content-Disposition": f"attachment; filename={filename}"},
        )
    buf = io.StringIO()
    writer = csv.DictWriter(buf, fieldnames=list(rows[0].keys()))
    writer.writeheader()
    writer.writerows(rows)
    return Response(
        buf.getvalue(),
        mimetype="text/csv",
        headers={
            "Content-Disposition": f"attachment; filename={filename}",
            "X-Record-Count": str(len(rows)),
        },
    )


def _payload_preview(raw: bytes, limit: int = 240) -> str:
    return raw.decode("utf-8", errors="replace")[:limit]


def _gen_customer_risk(biz_date: str, region: str, n: int = 50) -> list[dict]:
    random.seed(hash(biz_date + region) & 0xFFFF)
    rows = []
    for _ in range(n):
        cid = f"CUS{random.randint(100000, 999999)}"
        rows.append({
            "customer_id": cid,
            "customer_name": f"客户_{cid[-4:]}",
            "region": random.choice(REGIONS) if region == "ALL" else region,
            "risk_level": random.choice(RISK_LEVELS),
            "risk_score": round(random.uniform(0, 100), 2),
            "biz_date": biz_date,
            "updated_at": datetime.now().strftime("%Y-%m-%d %H:%M:%S"),
        })
    return rows


def _gen_inventory(category: str, warehouse_id: str, n: int = 40) -> list[dict]:
    random.seed(hash(category + warehouse_id) & 0xFFFF)
    rows = []
    for _ in range(n):
        sku = f"SKU{random.randint(10000, 99999)}"
        rows.append({
            "sku_id": sku,
            "sku_name": f"商品_{sku[-4:]}",
            "category": random.choice(CATEGORIES) if category == "ALL" else category,
            "warehouse_id": warehouse_id if warehouse_id != "ALL" else f"WH{random.randint(1, 10):02d}",
            "qty_on_hand": random.randint(0, 5000),
            "qty_reserved": random.randint(0, 500),
            "unit_cost": round(random.uniform(1, 999), 2),
            "snapshot_at": datetime.now().strftime("%Y-%m-%d"),
        })
    return rows


def _gen_transactions(start_date: str, end_date: str, n: int = 80) -> list[dict]:
    random.seed(hash(start_date + end_date) & 0xFFFF)
    try:
        d0 = datetime.strptime(start_date, "%Y-%m-%d")
        d1 = datetime.strptime(end_date, "%Y-%m-%d")
    except ValueError:
        d0 = d1 = datetime.now()
    delta_days = max(1, (d1 - d0).days)
    rows = []
    for _ in range(n):
        txn_date = (d0 + timedelta(days=random.randint(0, delta_days))).strftime("%Y-%m-%d")
        rows.append({
            "txn_id": f"TXN{random.randint(1000000, 9999999)}",
            "txn_date": txn_date,
            "channel": random.choice(["线上", "线下", "移动端", "API"]),
            "amount": round(random.uniform(10, 100000), 2),
            "currency": "CNY",
            "status": random.choice(["成功", "成功", "成功", "退款", "失败"]),
            "region": random.choice(REGIONS),
        })
    return sorted(rows, key=lambda r: r["txn_date"])


# ---------------------------------------------------------------------------
# 接口定义
# ---------------------------------------------------------------------------


@app.route("/health", methods=["GET"])
def health():
    return jsonify({"status": "UP", "service": "mock-warehouse", "time": datetime.now().isoformat()})


@app.route("/catalog", methods=["GET"])
def catalog():
    """返回本 mock 服务暴露的数据集清单，供文档和前端展示。"""
    return jsonify({
        "datasets": [
            {
                "id": "customer_risk",
                "description": "客户风险快照（按业务日期和区域筛选）",
                "endpoint": "/query/customer_risk",
                "params": {"bizDate": "YYYY-MM-DD", "region": "区域名或ALL"},
                "sampleUrl": "/query/customer_risk?bizDate=2026-04-07&region=ALL",
            },
            {
                "id": "inventory",
                "description": "库存快照（按品类和仓库筛选）",
                "endpoint": "/query/inventory",
                "params": {"category": "品类名或ALL", "warehouseId": "仓库ID或ALL"},
                "sampleUrl": "/query/inventory?category=ALL&warehouseId=ALL",
            },
            {
                "id": "transaction_summary",
                "description": "交易流水汇总（按日期范围筛选）",
                "endpoint": "/query/transaction_summary",
                "params": {"startDate": "YYYY-MM-DD", "endDate": "YYYY-MM-DD"},
                "sampleUrl": "/query/transaction_summary?startDate=2026-04-01&endDate=2026-04-07",
            },
        ]
    })


@app.route("/query/customer_risk", methods=["GET"])
def query_customer_risk():
    biz_date = request.args.get("bizDate", datetime.now().strftime("%Y-%m-%d"))
    region = request.args.get("region", "ALL")
    page_size = int(request.args.get("pageSize", 50))
    log.info("customer_risk query: bizDate=%s region=%s pageSize=%d", biz_date, region, page_size)
    rows = _gen_customer_risk(biz_date, region, min(page_size, 500))
    return _csv_response(rows, f"customer_risk_{biz_date}.csv")


@app.route("/query/inventory", methods=["GET"])
def query_inventory():
    category = request.args.get("category", "ALL")
    warehouse_id = request.args.get("warehouseId", "ALL")
    page_size = int(request.args.get("pageSize", 40))
    log.info("inventory query: category=%s warehouseId=%s", category, warehouse_id)
    rows = _gen_inventory(category, warehouse_id, min(page_size, 500))
    return _csv_response(rows, f"inventory_{category}.csv")


@app.route("/query/transaction_summary", methods=["GET"])
def query_transaction_summary():
    start_date = request.args.get("startDate", (datetime.now() - timedelta(days=7)).strftime("%Y-%m-%d"))
    end_date = request.args.get("endDate", datetime.now().strftime("%Y-%m-%d"))
    page_size = int(request.args.get("pageSize", 80))
    log.info("transaction_summary query: %s ~ %s", start_date, end_date)
    rows = _gen_transactions(start_date, end_date, min(page_size, 1000))
    return _csv_response(rows, f"transactions_{start_date}_{end_date}.csv")


@app.route("/query/custom", methods=["POST"])
def query_custom():
    """通用查询接口，接受 JSON body 指定 table 和 filter。"""
    body = request.get_json(silent=True) or {}
    table = body.get("table", "customer_risk")
    filter_val = body.get("filter", {})
    log.info("custom query: table=%s filter=%s", table, filter_val)

    if table == "customer_risk":
        rows = _gen_customer_risk(filter_val.get("bizDate", "2026-04-07"), filter_val.get("region", "ALL"))
    elif table == "inventory":
        rows = _gen_inventory(filter_val.get("category", "ALL"), filter_val.get("warehouseId", "ALL"))
    else:
        rows = _gen_transactions(
            filter_val.get("startDate", "2026-04-01"),
            filter_val.get("endDate", "2026-04-07"),
        )
    return _csv_response(rows, f"{table}_custom.csv")


@app.route("/receive", methods=["POST"])
def receive():
    raw = request.get_data(cache=False) or b""
    payload = {
        "receivedAt": datetime.now().isoformat(),
        "contentType": request.headers.get("Content-Type", ""),
        "contentLength": len(raw),
        "sha256": hashlib.sha256(raw).hexdigest(),
        "preview": _payload_preview(raw),
        "headers": {
            "content-disposition": request.headers.get("Content-Disposition", ""),
            "edc-transfer-process-id": request.headers.get("X-Transfer-Process-Id", ""),
        },
    }
    RECEIVED_PAYLOADS.appendleft(payload)
    log.info("received provider push: contentLength=%d sha256=%s", payload["contentLength"], payload["sha256"])
    return jsonify({
        "status": "ACCEPTED",
        "stored": True,
        "receivedAt": payload["receivedAt"],
        "contentLength": payload["contentLength"],
        "sha256": payload["sha256"],
    }), 202


@app.route("/received", methods=["GET"])
def received():
    return jsonify({
        "count": len(RECEIVED_PAYLOADS),
        "items": list(RECEIVED_PAYLOADS),
    })


@app.route("/received/reset", methods=["POST"])
def reset_received():
    RECEIVED_PAYLOADS.clear()
    return jsonify({"status": "CLEARED", "count": 0})


# ---------------------------------------------------------------------------
# 启动入口
# ---------------------------------------------------------------------------


if __name__ == "__main__":
    import os

    port = int(os.environ.get("MOCK_WAREHOUSE_PORT", 8090))
    log.info("Mock Warehouse Server starting on port %d", port)
    log.info("Catalog:  http://localhost:%d/catalog", port)
    log.info("Health:   http://localhost:%d/health", port)
    log.info("Receive:  http://localhost:%d/receive", port)
    log.info("Received: http://localhost:%d/received", port)
    app.run(host="0.0.0.0", port=port, debug=False)
