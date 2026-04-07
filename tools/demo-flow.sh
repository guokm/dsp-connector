#!/usr/bin/env bash
# =============================================================================
# TDS 连接器 × Mock 数仓  ——  端到端闭环演示脚本
# demo-flow.sh
#
# 用法:
#   bash tools/demo-flow.sh [PROVIDER_URL] [CONSUMER_URL]
#
# 默认参数:
#   PROVIDER_URL = http://localhost:8181
#   CONSUMER_URL = http://localhost:8282   （单机演示时二者相同，走 DSP self-negotiation）
#
# 脚本流程:
#   0. 预检  — EDC + Mock Warehouse 健康检查
#   1. 注册资产 (Asset)         — 指向 mockCustomerRisk 查询模板
#   2. 创建策略 (PolicyDef)     — 零约束（演示用）
#   3. 创建合约定义 (ContractDef)
#   4. 拉取目录 (Catalog)       — Consumer 端查询 Provider 资产目录
#   5. 发起合约谈判 (Negotiation)
#   6. 轮询谈判状态直到 FINALIZED
#   7. 发起数据传输 (TransferProcess)
#   8. 轮询传输状态直到 COMPLETED
#   9. 直连 Mock Warehouse 验证数据
#   10. 打印摘要
# =============================================================================

set -euo pipefail

# ---------------------------------------------------------------------------
# 颜色输出辅助
# ---------------------------------------------------------------------------
RED='\033[0;31m'; GREEN='\033[0;32m'; YELLOW='\033[1;33m'
CYAN='\033[0;36m'; BOLD='\033[1m'; RESET='\033[0m'

info()    { echo -e "${CYAN}[INFO]${RESET}  $*"; }
success() { echo -e "${GREEN}[OK]${RESET}    $*"; }
warn()    { echo -e "${YELLOW}[WARN]${RESET}  $*"; }
error()   { echo -e "${RED}[ERROR]${RESET} $*" >&2; }
step()    { echo -e "\n${BOLD}${CYAN}━━━ $* ━━━${RESET}"; }
banner()  { echo -e "\n${BOLD}${GREEN}$*${RESET}"; }

# ---------------------------------------------------------------------------
# 参数
# ---------------------------------------------------------------------------
PROVIDER_URL="${1:-http://localhost:8181}"
CONSUMER_URL="${2:-http://localhost:8181}"   # 单机演示 Consumer = Provider
WAREHOUSE_URL="${3:-http://localhost:8090}"
API_KEY="${TDS_API_KEY:-password}"           # 对应 config.properties 中的 edc.api.auth.key

MGMT_PROVIDER="${PROVIDER_URL}/api/management"
MGMT_CONSUMER="${CONSUMER_URL}/api/management"

# ---------------------------------------------------------------------------
# 工具函数
# ---------------------------------------------------------------------------
check_cmd() {
  command -v "$1" &>/dev/null || { error "需要安装 $1"; exit 1; }
}

mgmt_post() {   # mgmt_post <path> <json>
  local path="$1"; local body="$2"
  curl -sf -X POST "${MGMT_PROVIDER}${path}" \
    -H "Content-Type: application/json" \
    -H "x-api-key: ${API_KEY}" \
    -d "$body"
}

mgmt_get() {    # mgmt_get <url>
  curl -sf -X GET "$1" \
    -H "x-api-key: ${API_KEY}" \
    -H "Content-Type: application/json"
}

wait_state() {  # wait_state <poll_url> <state_field> <target_state> <max_secs>
  local url="$1"; local field="$2"; local target="$3"; local max="$4"
  local elapsed=0; local interval=3
  while [ "$elapsed" -lt "$max" ]; do
    local state
    state=$(mgmt_get "$url" 2>/dev/null | python3 -c "import sys,json; d=json.load(sys.stdin); print(d.get('${field}','?'))" 2>/dev/null || echo "?")
    if [ "$state" = "$target" ]; then
      success "状态达到 ${target}"
      return 0
    fi
    info "当前状态: ${state}，等待 ${interval}s ... (${elapsed}/${max}s)"
    sleep "$interval"
    elapsed=$((elapsed + interval))
  done
  error "超时: 等待 ${target} 超过 ${max}s"
  return 1
}

# ---------------------------------------------------------------------------
# 唯一 ID 生成（复用 timestamp+随机数）
# ---------------------------------------------------------------------------
TS=$(date +%s)
ASSET_ID="asset-warehouse-risk-${TS}"
POLICY_ID="policy-free-${TS}"
CONTRACTDEF_ID="cd-warehouse-${TS}"
BIZ_DATE=$(date +%Y-%m-%d)

# =============================================================================
# STEP 0: 预检
# =============================================================================
step "STEP 0 / 预检环境"
check_cmd curl
check_cmd python3

info "检查 Provider EDC 健康状态 → ${PROVIDER_URL}/api/check/health"
if curl -sf "${PROVIDER_URL}/api/check/health" -o /dev/null; then
  success "Provider EDC 正常"
else
  error "Provider EDC 未响应，请先执行: docker compose up -d"
  exit 1
fi

info "检查 Mock Warehouse 健康状态 → ${WAREHOUSE_URL}/health"
if curl -sf "${WAREHOUSE_URL}/health" -o /dev/null; then
  success "Mock Warehouse 正常"
else
  warn "Mock Warehouse 未响应（${WAREHOUSE_URL}）"
  warn "将跳过最终数据验证步骤，连接器侧流程仍可演示"
  WAREHOUSE_OK=false
fi
WAREHOUSE_OK="${WAREHOUSE_OK:-true}"

# =============================================================================
# STEP 1: 注册 GroupWarehouse 资产
# =============================================================================
step "STEP 1 / 注册 GroupWarehouse 资产"

ASSET_BODY=$(cat <<EOF
{
  "@context": {
    "edc": "https://w3id.org/edc/v0.0.1/ns/"
  },
  "@id": "${ASSET_ID}",
  "properties": {
    "name":        "客户风险快照 (Mock)",
    "description": "通过 GroupWarehouse 连接器访问 mockCustomerRisk 查询模板，返回指定业务日期的客户风险 CSV 数据",
    "contenttype": "text/csv",
    "version":     "1.0"
  },
  "dataAddress": {
    "type":         "GroupWarehouse",
    "queryTemplate": "mockCustomerRisk",
    "queryParams":   "${BIZ_DATE}|ALL",
    "nodeDid":       "did:tds:warehouse-node"
  }
}
EOF
)

info "注册资产 ID: ${ASSET_ID}"
ASSET_RESP=$(mgmt_post "/v3/assets" "$ASSET_BODY")
echo "$ASSET_RESP" | python3 -m json.tool 2>/dev/null || echo "$ASSET_RESP"
success "资产注册完成"

# =============================================================================
# STEP 2: 创建访问策略（零约束，演示用）
# =============================================================================
step "STEP 2 / 创建访问策略"

POLICY_BODY=$(cat <<EOF
{
  "@context": {
    "edc": "https://w3id.org/edc/v0.0.1/ns/",
    "odrl": "http://www.w3.org/ns/odrl/2/"
  },
  "@id": "${POLICY_ID}",
  "policy": {
    "@type": "odrl:Set",
    "odrl:permission": []
  }
}
EOF
)

info "创建策略 ID: ${POLICY_ID}"
POLICY_RESP=$(mgmt_post "/v3/policydefinitions" "$POLICY_BODY")
echo "$POLICY_RESP" | python3 -m json.tool 2>/dev/null || echo "$POLICY_RESP"
success "策略创建完成"

# =============================================================================
# STEP 3: 创建合约定义
# =============================================================================
step "STEP 3 / 创建合约定义"

CD_BODY=$(cat <<EOF
{
  "@context": {
    "edc": "https://w3id.org/edc/v0.0.1/ns/"
  },
  "@id": "${CONTRACTDEF_ID}",
  "accessPolicyId":   "${POLICY_ID}",
  "contractPolicyId": "${POLICY_ID}",
  "assetsSelector": [
    {
      "operandLeft":  "https://w3id.org/edc/v0.0.1/ns/id",
      "operator":     "=",
      "operandRight": "${ASSET_ID}"
    }
  ]
}
EOF
)

info "创建合约定义 ID: ${CONTRACTDEF_ID}"
CD_RESP=$(mgmt_post "/v3/contractdefinitions" "$CD_BODY")
echo "$CD_RESP" | python3 -m json.tool 2>/dev/null || echo "$CD_RESP"
success "合约定义创建完成"

# =============================================================================
# STEP 4: Consumer 端拉取 Provider 目录
# =============================================================================
step "STEP 4 / Consumer 拉取资产目录 (Catalog)"

CATALOG_BODY=$(cat <<EOF
{
  "@context": {
    "edc": "https://w3id.org/edc/v0.0.1/ns/"
  },
  "counterPartyAddress": "${PROVIDER_URL}/api/dsp",
  "protocol": "dataspace-protocol-http",
  "querySpec": {}
}
EOF
)

info "从 Consumer 拉取 Provider 目录..."
CATALOG_RESP=$(curl -sf -X POST "${MGMT_CONSUMER}/v3/catalog/request" \
  -H "Content-Type: application/json" \
  -H "x-api-key: ${API_KEY}" \
  -d "$CATALOG_BODY")

OFFER_ID=$(echo "$CATALOG_RESP" | python3 -c "
import sys, json
data = json.load(sys.stdin)
datasets = data.get('dcat:dataset', data.get('dataset', []))
if isinstance(datasets, dict):
    datasets = [datasets]
for ds in datasets:
    if ds.get('@id') == '${ASSET_ID}':
        offers = ds.get('odrl:hasPolicy', ds.get('hasPolicy', []))
        if isinstance(offers, dict): offers = [offers]
        if offers:
            print(offers[0].get('@id',''))
            break
" 2>/dev/null || echo "")

if [ -z "$OFFER_ID" ]; then
  warn "未在目录中找到资产 ${ASSET_ID}，尝试打印目录内容："
  echo "$CATALOG_RESP" | python3 -m json.tool 2>/dev/null || echo "$CATALOG_RESP"
  error "请检查资产注册是否成功，或 EDC DSP 端口配置是否正确"
  exit 1
fi
success "目录拉取成功，Offer ID: ${OFFER_ID}"

# =============================================================================
# STEP 5: 发起合约谈判
# =============================================================================
step "STEP 5 / 发起合约谈判 (Negotiation)"

NEG_BODY=$(cat <<EOF
{
  "@context": {
    "edc": "https://w3id.org/edc/v0.0.1/ns/",
    "odrl": "http://www.w3.org/ns/odrl/2/"
  },
  "@type": "ContractRequest",
  "counterPartyAddress": "${PROVIDER_URL}/api/dsp",
  "protocol":            "dataspace-protocol-http",
  "policy": {
    "@id":   "${OFFER_ID}",
    "@type": "odrl:Offer",
    "odrl:assigner": { "@id": "provider" },
    "odrl:permission": []
  }
}
EOF
)

info "发起谈判..."
NEG_RESP=$(curl -sf -X POST "${MGMT_CONSUMER}/v3/contractnegotiations" \
  -H "Content-Type: application/json" \
  -H "x-api-key: ${API_KEY}" \
  -d "$NEG_BODY")
echo "$NEG_RESP" | python3 -m json.tool 2>/dev/null || echo "$NEG_RESP"

NEG_ID=$(echo "$NEG_RESP" | python3 -c "import sys,json; print(json.load(sys.stdin).get('@id',''))" 2>/dev/null || echo "")
if [ -z "$NEG_ID" ]; then
  error "谈判发起失败，无法获取谈判 ID"
  exit 1
fi
success "谈判 ID: ${NEG_ID}"

# =============================================================================
# STEP 6: 轮询谈判状态 → FINALIZED
# =============================================================================
step "STEP 6 / 等待谈判完成 (→ FINALIZED)"

POLL_URL="${MGMT_CONSUMER}/v3/contractnegotiations/${NEG_ID}"
wait_state "$POLL_URL" "state" "FINALIZED" 120

# 取出 agreementId
AGREEMENT_ID=$(mgmt_get "$POLL_URL" | python3 -c "import sys,json; print(json.load(sys.stdin).get('contractAgreementId',''))" 2>/dev/null || echo "")
if [ -z "$AGREEMENT_ID" ]; then
  error "无法获取 Contract Agreement ID"
  exit 1
fi
success "Contract Agreement ID: ${AGREEMENT_ID}"

# =============================================================================
# STEP 7: 发起数据传输
# =============================================================================
step "STEP 7 / 发起数据传输 (TransferProcess)"

# 使用 HttpData 接收端（指向本机临时 HTTP 接收服务），演示场景改用 HttpData PULL
# 若没有接收服务，将 destinationUrl 改为任意可用 HTTP POST 端点
DEST_URL="http://host.docker.internal:9999/receive"   # 宿主机上运行 nc 接收

TRANSFER_BODY=$(cat <<EOF
{
  "@context": {
    "edc": "https://w3id.org/edc/v0.0.1/ns/"
  },
  "@type": "TransferRequest",
  "assetId":             "${ASSET_ID}",
  "contractId":          "${AGREEMENT_ID}",
  "connectorAddress":    "${PROVIDER_URL}/api/dsp",
  "protocol":            "dataspace-protocol-http",
  "transferType":        "HttpData-PUSH",
  "dataDestination": {
    "type":      "HttpData",
    "baseUrl":   "${DEST_URL}"
  }
}
EOF
)

info "发起传输..."
TP_RESP=$(curl -sf -X POST "${MGMT_CONSUMER}/v3/transferprocesses" \
  -H "Content-Type: application/json" \
  -H "x-api-key: ${API_KEY}" \
  -d "$TRANSFER_BODY")
echo "$TP_RESP" | python3 -m json.tool 2>/dev/null || echo "$TP_RESP"

TP_ID=$(echo "$TP_RESP" | python3 -c "import sys,json; print(json.load(sys.stdin).get('@id',''))" 2>/dev/null || echo "")
if [ -z "$TP_ID" ]; then
  error "传输发起失败，无法获取 TransferProcess ID"
  exit 1
fi
success "TransferProcess ID: ${TP_ID}"

# =============================================================================
# STEP 8: 轮询传输状态 → COMPLETED
# =============================================================================
step "STEP 8 / 等待传输完成 (→ COMPLETED)"

TP_POLL_URL="${MGMT_CONSUMER}/v3/transferprocesses/${TP_ID}"
wait_state "$TP_POLL_URL" "state" "COMPLETED" 120

success "数据传输完成 ✓"

# =============================================================================
# STEP 9: 直连 Mock Warehouse 验证数据（旁路验证）
# =============================================================================
step "STEP 9 / 直连 Mock Warehouse 验证数据"

if [ "$WAREHOUSE_OK" = "true" ]; then
  info "调用 Mock Warehouse 目录接口..."
  curl -sf "${WAREHOUSE_URL}/catalog" | python3 -m json.tool

  info "拉取客户风险数据（bizDate=${BIZ_DATE} region=ALL pageSize=5）..."
  RISK_CSV=$(curl -sf "${WAREHOUSE_URL}/query/customer_risk?bizDate=${BIZ_DATE}&region=ALL&pageSize=5")
  echo "$RISK_CSV"

  ROW_COUNT=$(echo "$RISK_CSV" | wc -l)
  success "收到 $((ROW_COUNT - 1)) 行数据（含表头）"
else
  warn "Mock Warehouse 不可用，跳过数据验证"
fi

# =============================================================================
# STEP 10: 摘要
# =============================================================================
banner "════════════════════════════════════════════"
banner "  🎉  TDS 连接器 × Mock 数仓 闭环演示完成  "
banner "════════════════════════════════════════════"

echo ""
echo -e "  ${BOLD}资产 ID${RESET}             : ${ASSET_ID}"
echo -e "  ${BOLD}合约 Agreement ID${RESET}   : ${AGREEMENT_ID}"
echo -e "  ${BOLD}TransferProcess ID${RESET}  : ${TP_ID}"
echo -e "  ${BOLD}Mock Warehouse URL${RESET}  : ${WAREHOUSE_URL}"
echo -e "  ${BOLD}业务日期${RESET}            : ${BIZ_DATE}"
echo ""
echo -e "  ${CYAN}架构交互图${RESET}: docs/arch-warehouse-interaction.html"
echo -e "  ${CYAN}查询模板${RESET}  : edc-connector/launchers/connector/conf/warehouse-queries.properties"
echo ""
echo -e "  ${YELLOW}下一步${RESET}: 在宿主机监听 9999 端口查看 EDC PUSH 过来的 CSV 数据:"
echo -e "    nc -lk 9999"
echo ""
