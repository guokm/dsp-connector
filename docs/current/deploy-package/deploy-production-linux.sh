#!/usr/bin/env bash

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "${SCRIPT_DIR}"

COMMAND="${1:-deploy}"
ENV_FILE="${ENV_FILE:-.env}"

if [[ ! -f "${ENV_FILE}" && -f "tds.env.production.example" ]]; then
  cp "tds.env.production.example" "${ENV_FILE}"
  echo "Created ${ENV_FILE} from template. Please update secrets, domains, DID keys, contract addresses and image refs, then rerun."
  exit 1
fi

if [[ ! -f "${ENV_FILE}" ]]; then
  echo "${ENV_FILE} not found."
  exit 1
fi

set -a
source "${ENV_FILE}"
set +a

require_cmd() {
  if ! command -v "$1" >/dev/null 2>&1; then
    echo "Missing required command: $1"
    exit 1
  fi
}

detect_compose() {
  if docker compose version >/dev/null 2>&1; then
    COMPOSE_CMD=(docker compose)
  elif command -v docker-compose >/dev/null 2>&1; then
    COMPOSE_CMD=(docker-compose)
  else
    echo "Neither 'docker compose' nor 'docker-compose' is available."
    exit 1
  fi
}

is_truthy() {
  case "${1:-}" in
    1|true|TRUE|yes|YES|on|ON) return 0 ;;
    *) return 1 ;;
  esac
}

has_unresolved_placeholders() {
  awk '
    /^[[:space:]]*($|#)/ { next }
    /CHANGE_ME|example[.]com|replace-with/ { found=1 }
    END { exit found ? 0 : 1 }
  ' "${ENV_FILE}"
}

is_zero_address() {
  [[ "${1:-}" =~ ^0x0{40}$ ]]
}

require_nonzero_address() {
  local name="$1"

  if [[ -z "${!name:-}" ]]; then
    echo "Missing required blockchain address: ${name}"
    bad=1
    return
  fi

  if is_zero_address "${!name:-}"; then
    echo "Blockchain address ${name} is still zero address. Replace it with the deployed contract/account address."
    bad=1
  fi
}

compose_files() {
  COMPOSE_FILES=(-f docker-compose.apisix.yml)
  if is_truthy "${ENABLE_CONSUMER_NODE:-true}"; then
    COMPOSE_FILES+=(-f docker-compose.apisix.two-node.yml)
  fi
}

validate_env() {
  local bad=0

  if has_unresolved_placeholders; then
    echo "Found placeholder values in ${ENV_FILE}. Replace CHANGE_ME / example.com / replace-with before deployment."
    bad=1
  fi

  local required_vars=(
    MYSQL_ROOT_PASSWORD
    TDS_EDC_STATE_DB_PASSWORD
    TDS_EDC_API_KEY
    TDS_WALLET_API_KEY
    TDS_IDENTITY_SERVICE_API_KEY
    TDS_EDC_CONNECTOR_IMAGE
    TDS_WALLET_SERVICE_IMAGE
    TDS_IDENTITY_SERVICE_IMAGE
    TDS_FRONTEND_IMAGE
    TDS_MOCK_WAREHOUSE_IMAGE
    TDS_ENTERPRISE_BACKEND_IMAGE
    TDS_ENTERPRISE_FRONTEND_IMAGE
    TDS_MYSQL_IMAGE
    TDS_POSTGRES_IMAGE
    TDS_REDIS_IMAGE
    TDS_PROVIDER_DID
    TDS_PROVIDER_DID_PUBLIC_KEY_BASE64
    TDS_PROVIDER_DID_SERVICE_ENDPOINT
  )

  if is_truthy "${ENABLE_CONSUMER_NODE:-true}"; then
    required_vars+=(TDS_CONSUMER_STATE_DB_PASSWORD TDS_CONSUMER_DID TDS_CONSUMER_DID_PUBLIC_KEY_BASE64 TDS_CONSUMER_DID_SERVICE_ENDPOINT)
  fi

  for name in "${required_vars[@]}"; do
    if [[ -z "${!name:-}" ]]; then
      echo "Missing required env: ${name}"
      bad=1
    fi
  done

  if is_truthy "${TDS_BLOCKCHAIN_ENABLED:-true}" || is_truthy "${TDS_WALLET_CHAIN_ENABLED:-true}" || is_truthy "${TDS_IDENTITY_CHAIN_ENABLED:-true}"; then
    for file in ca.crt sdk.crt sdk.key chain-account.pem; do
      if [[ ! -f "${SCRIPT_DIR}/conf/certs/${file}" ]]; then
        echo "Missing blockchain cert file: ${SCRIPT_DIR}/conf/certs/${file}"
        bad=1
      fi
    done
  fi

  if is_truthy "${TDS_DID_ENABLED:-true}" || is_truthy "${TDS_IDENTITY_CHAIN_ENABLED:-true}"; then
    require_nonzero_address TDS_DID_CONTRACT_REGISTRY_ADDRESS
  fi

  if is_truthy "${TDS_CONTRACT_ANCHOR_ENABLED:-true}"; then
    require_nonzero_address TDS_BLOCKCHAIN_CONTRACT_NOTARY_ADDRESS
  fi

  if is_truthy "${TDS_TOKEN_ENABLED:-true}"; then
    require_nonzero_address TDS_BLOCKCHAIN_CONTRACT_TOKEN_ADDRESS
    require_nonzero_address TDS_CHAIN_ACCOUNT_ADDRESS
  fi

  if is_truthy "${TDS_WALLET_CHAIN_ENABLED:-true}"; then
    require_nonzero_address TDS_BLOCKCHAIN_CONTRACT_WALLET_SETTLEMENT_ADDRESS
    require_nonzero_address TDS_WALLET_SETTLEMENT_CONTRACT_ADDRESS
    require_nonzero_address TDS_WALLET_TOKEN_CONTRACT_ADDRESS
  fi

  if [[ "${bad}" -ne 0 ]]; then
    exit 1
  fi
}

login_registry() {
  local registry="${PRIVATE_REGISTRY:-${REGISTRY:-${ACR_REGISTRY:-}}}"
  local username="${PRIVATE_REGISTRY_USERNAME:-${REGISTRY_USERNAME:-${ACR_USERNAME:-}}}"
  local password="${PRIVATE_REGISTRY_PASSWORD:-${REGISTRY_PASSWORD:-${ACR_PASSWORD:-}}}"

  if [[ -n "${registry}" && -n "${username}" && -n "${password}" ]]; then
    printf '%s' "${password}" | docker login --username "${username}" --password-stdin "${registry}"
  fi
}

init_mysql_schema() {
  if [[ -f "init.sql" ]]; then
    echo "==> Applying init.sql to tds-mysql"
    docker exec -i tds-mysql mysql -uroot -p"${MYSQL_ROOT_PASSWORD}" < init.sql
  else
    echo "init.sql not found, skipping manual MySQL schema initialization."
  fi
}

deploy_stack() {
  "${COMPOSE_CMD[@]}" "${COMPOSE_FILES[@]}" pull
  "${COMPOSE_CMD[@]}" "${COMPOSE_FILES[@]}" up -d
  init_mysql_schema
  "${COMPOSE_CMD[@]}" "${COMPOSE_FILES[@]}" ps
}

verify_url() {
  local name="$1"
  local url="$2"
  shift 2
  echo "==> Checking ${name}: ${url}"
  curl -fsS "$@" "${url}" >/dev/null
}

verify_management_if_possible() {
  local verify_host="${TDS_VERIFY_HOST:-127.0.0.1}"
  local header="${TDS_VERIFY_MANAGEMENT_AUTH_HEADER:-}"

  if [[ -n "${header}" ]]; then
    verify_url "Provider production readiness" "http://${verify_host}:8182/api/management/tds/production-readiness" -H "${header}"
    if is_truthy "${ENABLE_CONSUMER_NODE:-true}"; then
      verify_url "Consumer production readiness" "http://${verify_host}:${TDS_CONSUMER_MANAGEMENT_PORT:-8282}/api/management/tds/production-readiness" -H "${header}"
    fi
    return
  fi

  if [[ "${TDS_MANAGEMENT_AUTH_TYPE:-delegated}" == "" || "${TDS_MANAGEMENT_AUTH_TYPE:-delegated}" == "legacy-api-key" ]]; then
    verify_url "Provider TDS status" "http://${verify_host}:8182/api/management/tds/status" -H "x-api-key: ${TDS_EDC_API_KEY}"
    if is_truthy "${ENABLE_CONSUMER_NODE:-true}"; then
      verify_url "Consumer TDS status" "http://${verify_host}:${TDS_CONSUMER_MANAGEMENT_PORT:-8282}/api/management/tds/status" -H "x-api-key: ${TDS_EDC_API_KEY}"
    fi
  else
    echo "Skipping management API verification because TDS_MANAGEMENT_AUTH_TYPE=${TDS_MANAGEMENT_AUTH_TYPE:-delegated}."
    echo "Set TDS_VERIFY_MANAGEMENT_AUTH_HEADER='Authorization: Bearer <token>' to verify management APIs."
  fi
}

verify_runtime() {
  local verify_host="${TDS_VERIFY_HOST:-127.0.0.1}"

  verify_url "Internal console" "http://${verify_host}:${TDS_FRONTEND_PORT:-8088}"
  verify_url "Enterprise frontend" "http://${verify_host}:${TDS_ENTERPRISE_FRONTEND_PORT:-3000}/login"
  verify_url "Enterprise backend health" "http://${verify_host}:${TDS_ENTERPRISE_BACKEND_PORT:-8096}/actuator/health"
  verify_url "Wallet health" "http://${verify_host}:${TDS_WALLET_SERVICE_PORT:-8091}/actuator/health"
  verify_url "Identity health" "http://${verify_host}:${TDS_IDENTITY_SERVICE_PORT:-8092}/actuator/health"
  verify_url "Provider connector health" "http://${verify_host}:8181/api/check/health"
  verify_url "Provider DSP version" "http://${verify_host}:8183/api/protocol/.well-known/dspace-version"
  if is_truthy "${ENABLE_CONSUMER_NODE:-true}"; then
    verify_url "Consumer connector health" "http://${verify_host}:${TDS_CONSUMER_PUBLIC_PORT:-8281}/api/check/health"
    verify_url "Consumer DSP version" "http://${verify_host}:${TDS_CONSUMER_PROTOCOL_PORT:-8283}/api/protocol/.well-known/dspace-version"
  fi
  verify_management_if_possible
}

apply_apisix_routes() {
  if is_truthy "${AUTO_APPLY_APISIX_ROUTES:-false}"; then
    bash "${SCRIPT_DIR}/apisix-admin-routes.sh"
  fi
}

require_cmd docker
require_cmd curl
detect_compose
compose_files

case "${COMMAND}" in
  deploy|up)
    validate_env
    login_registry
    deploy_stack
    verify_runtime
    apply_apisix_routes
    ;;
  pull)
    validate_env
    login_registry
    "${COMPOSE_CMD[@]}" "${COMPOSE_FILES[@]}" pull
    ;;
  verify)
    verify_runtime
    ;;
  ps)
    "${COMPOSE_CMD[@]}" "${COMPOSE_FILES[@]}" ps
    ;;
  logs)
    "${COMPOSE_CMD[@]}" "${COMPOSE_FILES[@]}" logs -f --tail=200
    ;;
  down)
    "${COMPOSE_CMD[@]}" "${COMPOSE_FILES[@]}" down
    ;;
  restart)
    "${COMPOSE_CMD[@]}" "${COMPOSE_FILES[@]}" restart
    verify_runtime
    ;;
  *)
    echo "Usage: bash deploy-production-linux.sh [deploy|pull|verify|ps|logs|down|restart]"
    exit 1
    ;;
esac

cat <<EOF
Production command '${COMMAND}' completed.

Internal console:      http://${TDS_VERIFY_HOST:-127.0.0.1}:${TDS_FRONTEND_PORT:-8088}
Enterprise frontend:  http://${TDS_VERIFY_HOST:-127.0.0.1}:${TDS_ENTERPRISE_FRONTEND_PORT:-3000}/login
Enterprise backend:   http://${TDS_VERIFY_HOST:-127.0.0.1}:${TDS_ENTERPRISE_BACKEND_PORT:-8096}
EOF
