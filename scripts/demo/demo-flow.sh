#!/usr/bin/env bash
# =============================================================================
# TDS 双连接器端到端验证脚本
#
# 用法:
#   bash scripts/demo/demo-flow.sh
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

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
cd "${ROOT_DIR}"

API_KEY="${TDS_API_KEY:-${TDS_EDC_API_KEY:-password}}"
PROVIDER_SERVICE="${PROVIDER_SERVICE:-tds-edc-connector}"
CONSUMER_SERVICE="${CONSUMER_SERVICE:-tds-edc-consumer}"
PROVIDER_MGMT_URL="http://127.0.0.1:8182/api/management"
CONSUMER_MGMT_URL="http://127.0.0.1:8182/api/management"
# 注意：Catalog / Negotiation / Transfer 的 counterPartyAddress 是由 Consumer Connector
# 在容器内发起的服务端请求，因此这里默认使用 Docker 网络内可达的 Provider protocol context 地址。
PROVIDER_DSP_URL="${PROVIDER_DSP_URL:-http://tds-edc-connector:8183/api/protocol/2025-1}"
DSP_PROTOCOL="${DSP_PROTOCOL:-dataspace-protocol-http:2025-1}"
MGMT_CONTEXT_URL="${MGMT_CONTEXT_URL:-https://w3id.org/edc/connector/management/v2}"
PROVIDER_PARTICIPANT_ID="${PROVIDER_PARTICIPANT_ID:-tds-provider-participant}"
DESTINATION_URL="${DESTINATION_URL:-http://mock-warehouse:8090/receive}"
RECEIVER_STATUS_URL="http://mock-warehouse:8090/received"
RECEIVER_RESET_URL="http://mock-warehouse:8090/received/reset"
PROVIDER_CONNECTOR_ID="${PROVIDER_CONNECTOR_ID:-connector-shanghai-provider}"
PROVIDER_CONNECTOR_NAME="${PROVIDER_CONNECTOR_NAME:-Shanghai Provider Connector}"
PUBLISHER_USER_ID="${PUBLISHER_USER_ID:-user-provider-001}"
PUBLISHER_ORG_ID="${PUBLISHER_ORG_ID:-org-provider}"
OWNER_DEPT_ID="${OWNER_DEPT_ID:-dept-risk-center}"
WALLET_NAME="${WALLET_NAME:-风险中心钱包}"
WALLET_ADDRESS="${WALLET_ADDRESS:-0x1111111111111111111111111111111111111111}"
WALLET_DID="${WALLET_DID:-did:tds:user-wallet-001}"
SETTLEMENT_RATIO_BPS="${SETTLEMENT_RATIO_BPS:-7000}"
WALLET_TOP_UP_AMOUNT="${WALLET_TOP_UP_AMOUNT:-0}"
WALLET_TOP_UP_OPERATOR_ID="${WALLET_TOP_UP_OPERATOR_ID:-ops-admin}"
WALLET_TOP_UP_OPERATOR_NAME="${WALLET_TOP_UP_OPERATOR_NAME:-运营管理员}"
WALLET_TOP_UP_REASON="${WALLET_TOP_UP_REASON:-演示预充值}"
REQUESTER_USER_ID="${REQUESTER_USER_ID:-user-consumer-001}"
REQUESTER_ORG_ID="${REQUESTER_ORG_ID:-org-consumer}"
APPROVAL_TICKET_PREFIX="${APPROVAL_TICKET_PREFIX:-APP}"
USAGE_PURPOSE="${USAGE_PURPOSE:-risk-model-training}"
CONSUMER_CALLBACK_URL="${CONSUMER_CALLBACK_URL:-http://tds-edc-consumer:8183/api/protocol/2025-1}"

TS="$(date +%s)"
ASSET_ID="asset-warehouse-risk-${TS}"
POLICY_ID="policy-free-${TS}"
CONTRACTDEF_ID="contractdef-warehouse-${TS}"
BIZ_DATE="$(date +%F)"
APPROVAL_TICKET="${APPROVAL_TICKET_PREFIX}-${TS}"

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

catalog_offer_payload() {
  local asset_id="$1"
  local mode="$2"
  local catalog_json="$3"
  ASSET_ID="${asset_id}" MODE="${mode}" CATALOG_JSON="${catalog_json}" python3 - <<'PY'
import json
import os

data = json.loads(os.environ["CATALOG_JSON"])
datasets = data.get("dcat:dataset", data.get("dataset", []))
if not isinstance(datasets, list):
    datasets = [datasets]

asset_id = os.environ["ASSET_ID"]
mode = os.environ["MODE"]
policy = {}

for dataset in datasets:
    dataset_id = dataset.get("@id") or dataset.get("id")
    if dataset_id != asset_id:
        continue

    policies = dataset.get("odrl:hasPolicy", dataset.get("hasPolicy", []))
    if not isinstance(policies, list):
        policies = [policies]
    policy = policies[0] if policies else {}
    break

if mode == "id":
    print((policy or {}).get("@id", ""))
else:
    print(json.dumps(policy or {}))
PY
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
STATUS_RESPONSE="$(exec_json_get "${PROVIDER_SERVICE}" "${PROVIDER_MGMT_URL}/tds/status" || true)"
WALLET_CHAIN_READY="$(printf '%s' "${STATUS_RESPONSE}" | python3 -c "import json,sys; data=json.load(sys.stdin); print(str(data.get('wallet',{}).get('chainReady', False)).lower())" 2>/dev/null || echo false)"
TOKEN_READY="$(printf '%s' "${STATUS_RESPONSE}" | python3 -c "import json,sys; data=json.load(sys.stdin); print(str(data.get('wallet',{}).get('tokenReady', False)).lower())" 2>/dev/null || echo false)"

step "STEP 1 / 建立发布账号数字钱包"
WALLET_BODY=$(cat <<EOF
{
  "walletUserId": "${PUBLISHER_USER_ID}",
  "walletName": "${WALLET_NAME}",
  "publisherUserId": "${PUBLISHER_USER_ID}",
  "publisherOrgId": "${PUBLISHER_ORG_ID}",
  "ownerDeptId": "${OWNER_DEPT_ID}",
  "connectorId": "${PROVIDER_CONNECTOR_ID}",
  "connectorName": "${PROVIDER_CONNECTOR_NAME}",
  "walletAddress": "${WALLET_ADDRESS}",
  "walletDid": "${WALLET_DID}",
  "settlementRatioBps": ${SETTLEMENT_RATIO_BPS},
  "status": "ACTIVE"
}
EOF
)
exec_json_post "${PROVIDER_SERVICE}" "${PROVIDER_MGMT_URL}/tds/wallets" "${WALLET_BODY}" >/tmp/tds-wallet.json
success "钱包账户已就位: ${PUBLISHER_USER_ID} @ ${PROVIDER_CONNECTOR_ID}"

if [ "${WALLET_TOP_UP_AMOUNT}" -gt 0 ]; then
  step "STEP 1.5 / 手工给钱包 DID 充值"
  RECHARGE_BODY=$(cat <<EOF
{
  "walletUserId": "${PUBLISHER_USER_ID}",
  "walletDid": "${WALLET_DID}",
  "connectorId": "${PROVIDER_CONNECTOR_ID}",
  "amount": ${WALLET_TOP_UP_AMOUNT},
  "operatorId": "${WALLET_TOP_UP_OPERATOR_ID}",
  "operatorName": "${WALLET_TOP_UP_OPERATOR_NAME}",
  "reason": "${WALLET_TOP_UP_REASON}"
}
EOF
)
  RECHARGE_RESPONSE="$(exec_json_post "${PROVIDER_SERVICE}" "${PROVIDER_MGMT_URL}/tds/wallet-recharges" "${RECHARGE_BODY}")"
  RECHARGE_ID="$(printf '%s' "${RECHARGE_RESPONSE}" | python3 -c "import json,sys; print(json.load(sys.stdin).get('rechargeId',''))")"
  RECHARGE_STATUS="$(printf '%s' "${RECHARGE_RESPONSE}" | python3 -c "import json,sys; print(json.load(sys.stdin).get('status',''))")"
  if [ -z "${RECHARGE_ID}" ] || [ "${RECHARGE_STATUS}" != "CONFIRMED" ]; then
    error "钱包充值失败"
    printf '%s\n' "${RECHARGE_RESPONSE}"
    exit 1
  fi
  success "钱包充值已确认: ${RECHARGE_ID} (${RECHARGE_STATUS})"
fi

step "STEP 2 / 注册 GroupWarehouse 资产"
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
    "version": "1.0",
    "connectorId": "${PROVIDER_CONNECTOR_ID}",
    "connectorName": "${PROVIDER_CONNECTOR_NAME}",
    "publisherUserId": "${PUBLISHER_USER_ID}",
    "publisherOrgId": "${PUBLISHER_ORG_ID}",
    "ownerDeptId": "${OWNER_DEPT_ID}"
  },
  "dataAddress": {
    "type": "GroupWarehouse",
    "queryTemplateId": "mockCustomerRisk",
    "queryParams": "${BIZ_DATE}|ALL",
    "nodeDid": "did:tds:warehouse-node",
    "connectorId": "${PROVIDER_CONNECTOR_ID}",
    "connectorName": "${PROVIDER_CONNECTOR_NAME}",
    "publisherUserId": "${PUBLISHER_USER_ID}",
    "publisherOrgId": "${PUBLISHER_ORG_ID}",
    "ownerDeptId": "${OWNER_DEPT_ID}",
    "fileName": "customer-risk-${TS}.csv",
    "mediaType": "text/csv"
  }
}
EOF
)
exec_json_post "${PROVIDER_SERVICE}" "${PROVIDER_MGMT_URL}/v3/assets" "${ASSET_BODY}" >/tmp/tds-asset.json
success "资产注册完成: ${ASSET_ID}"

step "STEP 3 / 创建策略"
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

step "STEP 4 / 创建合约定义"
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

step "STEP 5 / Consumer 拉取目录"
CATALOG_BODY=$(cat <<EOF
{
  "@context": [
    "${MGMT_CONTEXT_URL}"
  ],
  "@type": "CatalogRequest",
  "counterPartyAddress": "${PROVIDER_DSP_URL}",
  "counterPartyId": "${PROVIDER_PARTICIPANT_ID}",
  "protocol": "${DSP_PROTOCOL}",
  "querySpec": {
    "@type": "QuerySpec",
    "offset": 0,
    "limit": 50
  }
}
EOF
)
CATALOG_RESPONSE="$(exec_json_post "${CONSUMER_SERVICE}" "${CONSUMER_MGMT_URL}/v3/catalog/request" "${CATALOG_BODY}")"
OFFER_ID="$(catalog_offer_payload "${ASSET_ID}" id "${CATALOG_RESPONSE}")"
if [ -z "${OFFER_ID}" ]; then
  error "未在目录中找到资产 ${ASSET_ID}"
  printf '%s\n' "${CATALOG_RESPONSE}"
  exit 1
fi
success "目录拉取成功，Offer ID: ${OFFER_ID}"

step "STEP 6 / 发起谈判"
NEGOTIATION_BODY=$(cat <<EOF
{
  "@context": [
    "${MGMT_CONTEXT_URL}"
  ],
  "@type": "ContractRequest",
  "counterPartyAddress": "${PROVIDER_DSP_URL}",
  "providerId": "${PROVIDER_PARTICIPANT_ID}",
  "protocol": "${DSP_PROTOCOL}",
  "callbackAddresses": [
    {
      "@type": "CallbackAddress",
      "transactional": true,
      "uri": "${CONSUMER_CALLBACK_URL}",
      "events": []
    }
  ],
  "policy": {
    "@id": "${OFFER_ID}",
    "@type": "Offer",
    "assigner": "${PROVIDER_PARTICIPANT_ID}",
    "target": "${ASSET_ID}",
    "permission": [],
    "prohibition": [],
    "obligation": []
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

step "STEP 7 / 等待谈判完成"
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

step "STEP 8 / 发起传输"
TRANSFER_BODY=$(cat <<EOF
{
  "@context": {
    "edc": "https://w3id.org/edc/v0.0.1/ns/"
  },
  "@type": "TransferRequest",
  "assetId": "${ASSET_ID}",
  "contractId": "${AGREEMENT_ID}",
  "counterPartyAddress": "${PROVIDER_DSP_URL}",
  "protocol": "${DSP_PROTOCOL}",
  "transferType": "HttpData-PUSH",
  "dataDestination": {
    "@type": "DataAddress",
    "type": "HttpData",
    "properties": {
      "baseUrl": "${DESTINATION_URL}"
    }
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

step "STEP 9 / 补录业务申请上下文"
BUSINESS_BODY=$(cat <<EOF
{
  "transferId": "${TRANSFER_ID}",
  "contractId": "${AGREEMENT_ID}",
  "assetId": "${ASSET_ID}",
  "connectorId": "${PROVIDER_CONNECTOR_ID}",
  "connectorName": "${PROVIDER_CONNECTOR_NAME}",
  "publisherUserId": "${PUBLISHER_USER_ID}",
  "publisherOrgId": "${PUBLISHER_ORG_ID}",
  "ownerDeptId": "${OWNER_DEPT_ID}",
  "requesterUserId": "${REQUESTER_USER_ID}",
  "requesterOrgId": "${REQUESTER_ORG_ID}",
  "approvalTicket": "${APPROVAL_TICKET}",
  "usagePurpose": "${USAGE_PURPOSE}",
  "providerNodeDid": "did:tds:warehouse-node"
}
EOF
)
exec_json_post "${PROVIDER_SERVICE}" "${PROVIDER_MGMT_URL}/tds/business/transfers" "${BUSINESS_BODY}" >/tmp/tds-business-transfer.json
success "业务申请上下文已补录: ${REQUESTER_USER_ID} / ${APPROVAL_TICKET}"

step "STEP 10 / 等待传输完成"
TRANSFER_URL="${CONSUMER_MGMT_URL}/v3/transferprocesses/${TRANSFER_ID}"
wait_json_state "${CONSUMER_SERVICE}" "${TRANSFER_URL}" 180 COMPLETED
success "运行时传输状态已完成"

step "STEP 11 / 校验接收端与审计"
RECEIVED_RESPONSE="$(exec_plain_get "${CONSUMER_SERVICE}" "${RECEIVER_STATUS_URL}")"
RECEIVED_COUNT="$(printf '%s' "${RECEIVED_RESPONSE}" | python3 -c "import json,sys; print(json.load(sys.stdin).get('count',0))")"
if [ "${RECEIVED_COUNT}" -lt 1 ]; then
  error "接收端没有收到任何 PUSH 数据"
  printf '%s\n' "${RECEIVED_RESPONSE}"
  exit 1
fi
success "接收端已收到 ${RECEIVED_COUNT} 条 PUSH 记录"

AUDIT_QUERY_URL="${PROVIDER_MGMT_URL}/tds/transfers/${TRANSFER_ID}?contractId=${AGREEMENT_ID}&assetId=${ASSET_ID}"
AUDIT_WAIT_SECONDS="${AUDIT_WAIT_SECONDS:-18}"
AUDIT_WAIT_INTERVAL="${AUDIT_WAIT_INTERVAL:-3}"
AUDIT_ELAPSED=0
AUDIT_RESPONSE=""
LOCAL_AUDIT_STATUS=""
while [ "${AUDIT_ELAPSED}" -lt "${AUDIT_WAIT_SECONDS}" ]; do
  AUDIT_RESPONSE="$(exec_json_get "${PROVIDER_SERVICE}" "${AUDIT_QUERY_URL}" || true)"
  LOCAL_AUDIT_STATUS="$(printf '%s' "${AUDIT_RESPONSE}" | python3 -c "import json,sys; data=json.load(sys.stdin); print(data.get('status',''))" 2>/dev/null || true)"
  if [ -n "${LOCAL_AUDIT_STATUS}" ]; then
    break
  fi
  info "本地审计暂未返回，等待 ${AUDIT_WAIT_INTERVAL}s ... (${AUDIT_ELAPSED}/${AUDIT_WAIT_SECONDS}s)"
  sleep "${AUDIT_WAIT_INTERVAL}"
  AUDIT_ELAPSED=$((AUDIT_ELAPSED + AUDIT_WAIT_INTERVAL))
done

if [ -n "${LOCAL_AUDIT_STATUS}" ]; then
  success "本地审计已落账: ${LOCAL_AUDIT_STATUS}"
else
  warn "本地审计接口暂未返回审计记录，请结合 Provider 日志或交换追踪页进一步确认。"
fi

step "STEP 12 / 触发平台到用户的钱包分账"
RECEIVED_SHA="$(printf '%s' "${RECEIVED_RESPONSE}" | python3 -c "import json,sys; data=json.load(sys.stdin); items=data.get('items',[]); print((items[0] or {}).get('sha256','') if items else '')")"
RECEIVED_BYTES="$(printf '%s' "${RECEIVED_RESPONSE}" | python3 -c "import json,sys; data=json.load(sys.stdin); items=data.get('items',[]); print((items[0] or {}).get('contentLength',0) if items else 0)")"
REWARD_AMOUNT="$(python3 -c "import math; print(max(1, math.ceil(int('${RECEIVED_BYTES}') / 1048576)))")"
REWARD_ID="${TRANSFER_ID}:manual-reward"
REWARD_TX_HASH="MANUAL_REWARD_${TS}"
SETTLEMENT_TRIGGER_BODY=$(cat <<EOF
{
  "transferId": "${TRANSFER_ID}",
  "contractId": "${AGREEMENT_ID}",
  "assetId": "${ASSET_ID}",
  "rewardId": "${REWARD_ID}",
  "rewardAmount": ${REWARD_AMOUNT},
  "rewardTxHash": "${REWARD_TX_HASH}",
  "rewardStatus": "CONFIRMED"
}
EOF
)
SETTLEMENT_TRIGGER_RESPONSE="$(exec_json_post "${PROVIDER_SERVICE}" "${PROVIDER_MGMT_URL}/tds/wallet-settlements/trigger" "${SETTLEMENT_TRIGGER_BODY}")"
SETTLEMENT_ID="$(printf '%s' "${SETTLEMENT_TRIGGER_RESPONSE}" | python3 -c "import json,sys; print(json.load(sys.stdin).get('settlementId',''))")"
SETTLEMENT_STATUS="$(printf '%s' "${SETTLEMENT_TRIGGER_RESPONSE}" | python3 -c "import json,sys; print(json.load(sys.stdin).get('status',''))")"
SETTLEMENT_AMOUNT="$(printf '%s' "${SETTLEMENT_TRIGGER_RESPONSE}" | python3 -c "import json,sys; print(json.load(sys.stdin).get('settlementAmount',0))")"
if [ -z "${SETTLEMENT_ID}" ]; then
  error "用户钱包分账触发失败"
  printf '%s\n' "${SETTLEMENT_TRIGGER_RESPONSE}"
  exit 1
fi
if [ "${WALLET_CHAIN_READY}" = "true" ] && [ "${SETTLEMENT_STATUS}" != "ANCHORED" ]; then
  error "链上钱包分账未成功锚定，当前状态为 ${SETTLEMENT_STATUS}"
  printf '%s\n' "${SETTLEMENT_TRIGGER_RESPONSE}"
  exit 1
fi
success "用户钱包分账已生成: ${SETTLEMENT_ID} (${SETTLEMENT_STATUS})"

step "STEP 13 / 查询业务台账与钱包流水"
BUSINESS_LEDGER_RESPONSE="$(exec_json_get "${PROVIDER_SERVICE}" "${PROVIDER_MGMT_URL}/tds/business/transfers/${TRANSFER_ID}")"
BUSINESS_SETTLEMENT_STATUS="$(printf '%s' "${BUSINESS_LEDGER_RESPONSE}" | python3 -c "import json,sys; data=json.load(sys.stdin); print(data.get('settlementStatus',''))")"
WALLET_RESPONSE="$(exec_json_get "${PROVIDER_SERVICE}" "${PROVIDER_MGMT_URL}/tds/wallets/${PUBLISHER_USER_ID}?connectorId=${PROVIDER_CONNECTOR_ID}")"
WALLET_BALANCE="$(printf '%s' "${WALLET_RESPONSE}" | python3 -c "import json,sys; print(json.load(sys.stdin).get('balance',0))")"
WALLET_SETTLEMENTS_RESPONSE="$(exec_json_get "${PROVIDER_SERVICE}" "${PROVIDER_MGMT_URL}/tds/wallet-settlements?walletUserId=${PUBLISHER_USER_ID}&connectorId=${PROVIDER_CONNECTOR_ID}&limit=5")"
WALLET_SETTLEMENT_COUNT="$(printf '%s' "${WALLET_SETTLEMENTS_RESPONSE}" | python3 -c "import json,sys; print(len(json.load(sys.stdin).get('items',[])))")"
success "业务台账分账状态: ${BUSINESS_SETTLEMENT_STATUS:-UNKNOWN}"
success "钱包余额: ${WALLET_BALANCE} / 最近分账流水数: ${WALLET_SETTLEMENT_COUNT}"

step "STEP 14 / 输出摘要"

echo
echo -e "${BOLD}Provider Asset ID${RESET}        : ${ASSET_ID}"
echo -e "${BOLD}Policy Definition${RESET}       : ${POLICY_ID}"
echo -e "${BOLD}Contract Definition${RESET}     : ${CONTRACTDEF_ID}"
echo -e "${BOLD}Contract Agreement${RESET}      : ${AGREEMENT_ID}"
echo -e "${BOLD}Transfer Process${RESET}        : ${TRANSFER_ID}"
echo -e "${BOLD}Provider Connector${RESET}      : ${PROVIDER_CONNECTOR_ID}"
echo -e "${BOLD}Publisher User${RESET}          : ${PUBLISHER_USER_ID}"
echo -e "${BOLD}Requester User${RESET}          : ${REQUESTER_USER_ID}"
echo -e "${BOLD}Approval Ticket${RESET}         : ${APPROVAL_TICKET}"
echo -e "${BOLD}Receiver Bytes${RESET}          : ${RECEIVED_BYTES}"
echo -e "${BOLD}Receiver SHA-256${RESET}        : ${RECEIVED_SHA}"
echo -e "${BOLD}Reward Amount${RESET}           : ${REWARD_AMOUNT}"
echo -e "${BOLD}Wallet Settlement ID${RESET}    : ${SETTLEMENT_ID}"
echo -e "${BOLD}Wallet Settlement Status${RESET}: ${SETTLEMENT_STATUS}"
echo -e "${BOLD}Wallet Settlement Amount${RESET}: ${SETTLEMENT_AMOUNT}"
echo -e "${BOLD}Wallet Balance${RESET}          : ${WALLET_BALANCE}"
echo -e "${BOLD}Wallet Chain Ready${RESET}      : ${WALLET_CHAIN_READY}"
echo -e "${BOLD}Wallet Token Ready${RESET}      : ${TOKEN_READY}"
echo
echo -e "${GREEN}双连接器数据交换 + 平台钱包分账验证完成。${RESET}"
