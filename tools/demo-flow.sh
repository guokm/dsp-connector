#!/usr/bin/env bash
# =============================================================================
# TDS 双连接器端到端验证脚本
#
# 用法:
#   bash tools/demo-flow.sh
#
# 前置:
#   docker compose -f docker-compose.yml -f docker-compose.two-node.yml up -d --build
# =============================================================================

set -euo pipefail

RED='\033[0;31m'; GREEN='\033[0;32m'; YELLOW='\033[1;33m'
CYAN='\033[0;36m'; BOLD='\033[1m'; RESET='\033[0m'

info()    { echo -e "${CYAN}[INFO]${RESET}  $*"; }
success() { echo -e "${GREEN}[OK]${RESET}    $*"; }
warn()    { echo -e "${YELLOW}[WARN]${RESET}  $*"; }
error()   { echo -e "${RED}[ERROR]${RESET} $*" >&2; }
step()    { echo -e "\n${BOLD}${CYAN}━━━ $* ━━━${RESET}"; }

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "${ROOT_DIR}"

API_KEY="${TDS_API_KEY:-${TDS_EDC_API_KEY:-password}}"
PROVIDER_SERVICE="${PROVIDER_SERVICE:-tds-edc-connector}"
CONSUMER_SERVICE="${CONSUMER_SERVICE:-tds-edc-consumer}"
PROVIDER_MGMT_URL="http://127.0.0.1:8182/api/management"
CONSUMER_MGMT_URL="http://127.0.0.1:8182/api/management"
PROVIDER_DSP_URL="${PROVIDER_DSP_URL:-http://tds-edc-connector:8181/api/dsp}"
PROVIDER_PARTICIPANT_ID="${PROVIDER_PARTICIPANT_ID:-tds-provider-participant}"
DESTINATION_URL="${DESTINATION_URL:-http://mock-warehouse:8090/receive}"
RECEIVER_STATUS_URL="http://mock-warehouse:8090/received"
RECEIVER_RESET_URL="http://mock-warehouse:8090/received/reset"

TS="$(date +%s)"
ASSET_ID="asset-warehouse-risk-${TS}"
POLICY_ID="policy-free-${TS}"
CONTRACTDEF_ID="contractdef-warehouse-${TS}"
BIZ_DATE="$(date +%F)"

check_cmd() {
  command -v "$1" >/dev/null 2>&1 || {
    error "缺少命令: $1"
    exit 1
  }
}

compose() {
  docker compose -f docker-compose.yml -f docker-compose.two-node.yml "$@"
}

exec_json_post() {
  local service="$1"
  local url="$2"
  local body="$3"
  printf '%s' "${body}" | compose exec -T "${service}" sh -lc "body=\$(cat); wget -qO- --header='Content-Type: application/json' --header='x-api-key: ${API_KEY}' --post-data=\"\$body\" \"${url}\""
}

exec_json_get() {
  local service="$1"
  local url="$2"
  compose exec -T "${service}" sh -lc "wget -qO- --header='x-api-key: ${API_KEY}' \"${url}\""
}

exec_plain_get() {
  local service="$1"
  local url="$2"
  compose exec -T "${service}" sh -lc "wget -qO- \"${url}\""
}

wait_json_state() {
  local service="$1"
  local url="$2"
  local max_seconds="$3"
  shift 3
  local states=("$@")
  local elapsed=0
  local interval=3

  while [ "${elapsed}" -lt "${max_seconds}" ]; do
    local response state
    response="$(exec_json_get "${service}" "${url}" 2>/dev/null || true)"
    state="$(printf '%s' "${response}" | python3 -c "import json,sys; data=json.load(sys.stdin); print(data.get('state',''))" 2>/dev/null || true)"
    for target in "${states[@]}"; do
      if [ "${state}" = "${target}" ]; then
        success "状态达到 ${target}"
        return 0
      fi
    done
    info "当前状态: ${state:-UNKNOWN}，等待 ${interval}s ... (${elapsed}/${max_seconds}s)"
    sleep "${interval}"
    elapsed=$((elapsed + interval))
  done

  error "超时: ${url} 未进入目标状态 ${states[*]}"
  return 1
}

step "STEP 0 / 预检环境"
check_cmd docker
check_cmd python3

compose ps >/dev/null
exec_plain_get "${PROVIDER_SERVICE}" "http://127.0.0.1:8181/api/check/health" >/dev/null
success "Provider Connector 健康"
exec_plain_get "${CONSUMER_SERVICE}" "http://127.0.0.1:8181/api/check/health" >/dev/null
success "Consumer Connector 健康"
exec_plain_get "${CONSUMER_SERVICE}" "http://mock-warehouse:8090/health" >/dev/null
success "Mock Warehouse 健康"
exec_json_post "${CONSUMER_SERVICE}" "${RECEIVER_RESET_URL}" '{}' >/dev/null
success "已清空接收端缓存"

step "STEP 1 / 注册 GroupWarehouse 资产"
ASSET_BODY=$(cat <<EOF
{
  "@context": {
    "edc": "https://w3id.org/edc/v0.0.1/ns/"
  },
  "@id": "${ASSET_ID}",
  "properties": {
    "name": "客户风险快照 (双节点验证)",
    "description": "通过 GroupWarehouse 连接器访问 mockCustomerRisk 查询模板，返回指定业务日期的客户风险 CSV 数据",
    "contenttype": "text/csv",
    "version": "1.0"
  },
  "dataAddress": {
    "type": "GroupWarehouse",
    "queryTemplateId": "mockCustomerRisk",
    "queryParams": "${BIZ_DATE}|ALL",
    "nodeDid": "did:tds:warehouse-node",
    "fileName": "customer-risk-${TS}.csv",
    "mediaType": "text/csv"
  }
}
EOF
)
exec_json_post "${PROVIDER_SERVICE}" "${PROVIDER_MGMT_URL}/v3/assets" "${ASSET_BODY}" >/tmp/tds-asset.json
success "资产注册完成: ${ASSET_ID}"

step "STEP 2 / 创建策略"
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
exec_json_post "${PROVIDER_SERVICE}" "${PROVIDER_MGMT_URL}/v3/policydefinitions" "${POLICY_BODY}" >/tmp/tds-policy.json
success "策略创建完成: ${POLICY_ID}"

step "STEP 3 / 创建合约定义"
CONTRACT_BODY=$(cat <<EOF
{
  "@context": {
    "edc": "https://w3id.org/edc/v0.0.1/ns/"
  },
  "@id": "${CONTRACTDEF_ID}",
  "accessPolicyId": "${POLICY_ID}",
  "contractPolicyId": "${POLICY_ID}",
  "assetsSelector": [
    {
      "operandLeft": "https://w3id.org/edc/v0.0.1/ns/id",
      "operator": "=",
      "operandRight": "${ASSET_ID}"
    }
  ]
}
EOF
)
exec_json_post "${PROVIDER_SERVICE}" "${PROVIDER_MGMT_URL}/v3/contractdefinitions" "${CONTRACT_BODY}" >/tmp/tds-contractdef.json
success "合同定义创建完成: ${CONTRACTDEF_ID}"

step "STEP 4 / Consumer 拉取目录"
CATALOG_BODY=$(cat <<EOF
{
  "@context": {
    "edc": "https://w3id.org/edc/v0.0.1/ns/"
  },
  "@type": "CatalogRequest",
  "counterPartyAddress": "${PROVIDER_DSP_URL}",
  "counterPartyId": "${PROVIDER_PARTICIPANT_ID}",
  "protocol": "dataspace-protocol-http",
  "querySpec": {
    "offset": 0,
    "limit": 50
  }
}
EOF
)
CATALOG_RESPONSE="$(exec_json_post "${CONSUMER_SERVICE}" "${CONSUMER_MGMT_URL}/v3/catalog/request" "${CATALOG_BODY}")"
OFFER_ID="$(printf '%s' "${CATALOG_RESPONSE}" | python3 -c "import json,sys; data=json.load(sys.stdin); datasets=data.get('dcat:dataset', data.get('dataset', [])); datasets=datasets if isinstance(datasets, list) else [datasets]; offer=''; \
for ds in datasets: \
    dsid=ds.get('@id') or ds.get('id'); \
    if dsid == '${ASSET_ID}': \
        policies=ds.get('odrl:hasPolicy', ds.get('hasPolicy', [])); \
        policies=policies if isinstance(policies, list) else [policies]; \
        offer=(policies[0] or {}).get('@id','') if policies else ''; \
        break; \
print(offer)")"
if [ -z "${OFFER_ID}" ]; then
  error "未在目录中找到资产 ${ASSET_ID}"
  printf '%s\n' "${CATALOG_RESPONSE}"
  exit 1
fi
success "目录拉取成功，Offer ID: ${OFFER_ID}"

step "STEP 5 / 发起谈判"
NEGOTIATION_BODY=$(cat <<EOF
{
  "@context": {
    "edc": "https://w3id.org/edc/v0.0.1/ns/",
    "odrl": "http://www.w3.org/ns/odrl/2/"
  },
  "@type": "ContractRequest",
  "counterPartyAddress": "${PROVIDER_DSP_URL}",
  "counterPartyId": "${PROVIDER_PARTICIPANT_ID}",
  "protocol": "dataspace-protocol-http",
  "policy": {
    "@id": "${OFFER_ID}",
    "@type": "odrl:Offer",
    "odrl:assigner": { "@id": "provider" },
    "odrl:permission": []
  }
}
EOF
)
NEGOTIATION_RESPONSE="$(exec_json_post "${CONSUMER_SERVICE}" "${CONSUMER_MGMT_URL}/v3/contractnegotiations" "${NEGOTIATION_BODY}")"
NEGOTIATION_ID="$(printf '%s' "${NEGOTIATION_RESPONSE}" | python3 -c "import json,sys; print(json.load(sys.stdin).get('@id',''))")"
if [ -z "${NEGOTIATION_ID}" ]; then
  error "谈判发起失败"
  printf '%s\n' "${NEGOTIATION_RESPONSE}"
  exit 1
fi
success "谈判已创建: ${NEGOTIATION_ID}"

step "STEP 6 / 等待谈判完成"
NEGOTIATION_URL="${CONSUMER_MGMT_URL}/v3/contractnegotiations/${NEGOTIATION_ID}"
wait_json_state "${CONSUMER_SERVICE}" "${NEGOTIATION_URL}" 180 FINALIZED AGREED
NEGOTIATION_DETAIL="$(exec_json_get "${CONSUMER_SERVICE}" "${NEGOTIATION_URL}")"
AGREEMENT_ID="$(printf '%s' "${NEGOTIATION_DETAIL}" | python3 -c "import json,sys; print(json.load(sys.stdin).get('contractAgreementId',''))")"
if [ -z "${AGREEMENT_ID}" ]; then
  error "未获取到 contractAgreementId"
  printf '%s\n' "${NEGOTIATION_DETAIL}"
  exit 1
fi
success "合同协议已生成: ${AGREEMENT_ID}"

step "STEP 7 / 发起传输"
TRANSFER_BODY=$(cat <<EOF
{
  "@context": {
    "edc": "https://w3id.org/edc/v0.0.1/ns/"
  },
  "@type": "TransferRequest",
  "assetId": "${ASSET_ID}",
  "contractId": "${AGREEMENT_ID}",
  "connectorAddress": "${PROVIDER_DSP_URL}",
  "protocol": "dataspace-protocol-http",
  "transferType": "HttpData-PUSH",
  "dataDestination": {
    "type": "HttpData",
    "baseUrl": "${DESTINATION_URL}"
  }
}
EOF
)
TRANSFER_RESPONSE="$(exec_json_post "${CONSUMER_SERVICE}" "${CONSUMER_MGMT_URL}/v3/transferprocesses" "${TRANSFER_BODY}")"
TRANSFER_ID="$(printf '%s' "${TRANSFER_RESPONSE}" | python3 -c "import json,sys; print(json.load(sys.stdin).get('@id',''))")"
if [ -z "${TRANSFER_ID}" ]; then
  error "传输创建失败"
  printf '%s\n' "${TRANSFER_RESPONSE}"
  exit 1
fi
success "传输已创建: ${TRANSFER_ID}"

step "STEP 8 / 等待传输完成"
TRANSFER_URL="${CONSUMER_MGMT_URL}/v3/transferprocesses/${TRANSFER_ID}"
wait_json_state "${CONSUMER_SERVICE}" "${TRANSFER_URL}" 180 COMPLETED
success "运行时传输状态已完成"

step "STEP 9 / 校验接收端与审计"
RECEIVED_RESPONSE="$(exec_plain_get "${CONSUMER_SERVICE}" "${RECEIVER_STATUS_URL}")"
RECEIVED_COUNT="$(printf '%s' "${RECEIVED_RESPONSE}" | python3 -c "import json,sys; print(json.load(sys.stdin).get('count',0))")"
if [ "${RECEIVED_COUNT}" -lt 1 ]; then
  error "接收端没有收到任何 PUSH 数据"
  printf '%s\n' "${RECEIVED_RESPONSE}"
  exit 1
fi
success "接收端已收到 ${RECEIVED_COUNT} 条 PUSH 记录"

AUDIT_RESPONSE="$(exec_json_get "${PROVIDER_SERVICE}" "${PROVIDER_MGMT_URL}/tds/contracts/${AGREEMENT_ID}" || true)"
LOCAL_AUDIT_STATUS="$(printf '%s' "${AUDIT_RESPONSE}" | python3 -c "import json,sys; data=json.load(sys.stdin); local=data.get('localAudit') or {}; print(local.get('status',''))" 2>/dev/null || true)"
if [ -n "${LOCAL_AUDIT_STATUS}" ]; then
  success "本地审计已落账: ${LOCAL_AUDIT_STATUS}"
else
  warn "本地审计接口暂未返回 localAudit，请结合 Provider 日志进一步确认。"
fi

step "STEP 10 / 输出摘要"
RECEIVED_SHA="$(printf '%s' "${RECEIVED_RESPONSE}" | python3 -c "import json,sys; data=json.load(sys.stdin); items=data.get('items',[]); print((items[0] or {}).get('sha256','') if items else '')")"
RECEIVED_BYTES="$(printf '%s' "${RECEIVED_RESPONSE}" | python3 -c "import json,sys; data=json.load(sys.stdin); items=data.get('items',[]); print((items[0] or {}).get('contentLength',0) if items else 0)")"

echo
echo -e "${BOLD}Provider Asset ID${RESET}        : ${ASSET_ID}"
echo -e "${BOLD}Policy Definition${RESET}       : ${POLICY_ID}"
echo -e "${BOLD}Contract Definition${RESET}     : ${CONTRACTDEF_ID}"
echo -e "${BOLD}Contract Agreement${RESET}      : ${AGREEMENT_ID}"
echo -e "${BOLD}Transfer Process${RESET}        : ${TRANSFER_ID}"
echo -e "${BOLD}Receiver Bytes${RESET}          : ${RECEIVED_BYTES}"
echo -e "${BOLD}Receiver SHA-256${RESET}        : ${RECEIVED_SHA}"
echo
echo -e "${GREEN}双连接器数据交换验证完成。${RESET}"
