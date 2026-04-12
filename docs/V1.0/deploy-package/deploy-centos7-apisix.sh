#!/usr/bin/env bash

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "${SCRIPT_DIR}"

if [[ ! -f ".env" && -f "tds.env.amd64.apisix.example" ]]; then
  cp "tds.env.amd64.apisix.example" ".env"
  echo "Created .env from template. Please update passwords, domains, contract addresses, and then rerun."
  exit 1
fi

if [[ ! -f ".env" ]]; then
  echo ".env not found."
  exit 1
fi

set -a
source ".env"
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

validate_env() {
  local bad=0
  if grep -Eq 'CHANGE_ME|example.com' .env; then
    echo "Found placeholder values in .env. Please replace CHANGE_ME / example.com before deployment."
    bad=1
  fi

  if is_truthy "${TDS_BLOCKCHAIN_ENABLED:-true}" || is_truthy "${TDS_WALLET_CHAIN_ENABLED:-true}"; then
    for file in ca.crt sdk.crt sdk.key chain-account.pem; do
      if [[ ! -f "${SCRIPT_DIR}/conf/certs/${file}" ]]; then
        echo "Missing blockchain cert file: ${SCRIPT_DIR}/conf/certs/${file}"
        bad=1
      fi
    done
  fi

  if [[ "${bad}" -ne 0 ]]; then
    exit 1
  fi
}

login_registry() {
  if [[ -n "${ACR_USERNAME:-}" && -n "${ACR_PASSWORD:-}" ]]; then
    printf '%s' "${ACR_PASSWORD}" | docker login --username "${ACR_USERNAME}" --password-stdin crpi-uk2dt0zvrqi3waek.cn-beijing.personal.cr.aliyuncs.com
  fi
}

deploy_stack() {
  local compose_files=(-f docker-compose.apisix.yml)
  if is_truthy "${ENABLE_CONSUMER_NODE:-true}"; then
    compose_files+=(-f docker-compose.apisix.two-node.yml)
  fi

  "${COMPOSE_CMD[@]}" "${compose_files[@]}" pull
  "${COMPOSE_CMD[@]}" "${compose_files[@]}" up -d
  "${COMPOSE_CMD[@]}" "${compose_files[@]}" ps
}

verify_runtime() {
  local frontend_port="${TDS_FRONTEND_PORT:-8088}"
  local provider_mgmt="http://${TDS_BIND_HOST:-127.0.0.1}:8182/api/management/tds/status"
  local consumer_mgmt="http://${TDS_BIND_HOST:-127.0.0.1}:${TDS_CONSUMER_MANAGEMENT_PORT:-8282}/api/management/tds/status"

  curl -fsS "http://${TDS_BIND_HOST:-127.0.0.1}:${frontend_port}" >/dev/null
  curl -fsS "${provider_mgmt}" >/dev/null
  if is_truthy "${ENABLE_CONSUMER_NODE:-true}"; then
    curl -fsS "${consumer_mgmt}" >/dev/null
  fi
}

apply_apisix_routes() {
  if is_truthy "${AUTO_APPLY_APISIX_ROUTES:-false}"; then
    bash "${SCRIPT_DIR}/apisix-admin-routes.sh"
  fi
}

require_cmd docker
require_cmd curl
detect_compose
validate_env
login_registry
deploy_stack
verify_runtime
apply_apisix_routes

cat <<EOF
Deployment completed.

Frontend:  http://${TDS_BIND_HOST:-127.0.0.1}:${TDS_FRONTEND_PORT:-8088}
Provider:  http://${TDS_BIND_HOST:-127.0.0.1}:8182/api/management/tds/status
Consumer:  http://${TDS_BIND_HOST:-127.0.0.1}:${TDS_CONSUMER_MANAGEMENT_PORT:-8282}/api/management/tds/status

If APISIX routes are not auto-applied, run:
  bash apisix-admin-routes.sh
EOF
