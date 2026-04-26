#!/usr/bin/env bash

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd "${SCRIPT_DIR}/../.." && pwd)"
if [[ -n "${TDS_CHAIN_PACKAGE_DIR:-}" ]]; then
  CHAIN_PACKAGE_DIR="${TDS_CHAIN_PACKAGE_DIR}"
elif [[ -d "${ROOT_DIR}/docs/current/deployment-package/blockchain" ]]; then
  CHAIN_PACKAGE_DIR="${ROOT_DIR}/docs/current/deployment-package/blockchain"
else
  CHAIN_PACKAGE_DIR="${ROOT_DIR}/deployment-package/blockchain"
fi
MODE="${1:-deploy}"

usage() {
  echo "Usage: $0 prepare-host|deploy|status"
}

require_cmd() {
  if ! command -v "$1" >/dev/null 2>&1; then
    echo "Missing required command: $1"
    exit 1
  fi
}

assert_centos7() {
  if [[ ! -f /etc/centos-release ]]; then
    echo "This helper is intended for CentOS 7 hosts."
    exit 1
  fi

  if ! grep -q "CentOS Linux release 7" /etc/centos-release; then
    echo "Current host is not CentOS 7: $(cat /etc/centos-release)"
    exit 1
  fi
}

prepare_host() {
  assert_centos7

  yum install -y curl wget git bash perl which tar gzip unzip openssl iproute jq

  if ! command -v docker >/dev/null 2>&1; then
    yum install -y yum-utils device-mapper-persistent-data lvm2
    yum-config-manager --add-repo https://download.docker.com/linux/centos/docker-ce.repo
    yum install -y docker-ce docker-ce-cli containerd.io docker-compose-plugin
  fi

  systemctl enable docker
  systemctl start docker

  echo "CentOS 7 host prerequisites are ready."
  docker --version
  docker compose version
}

deploy_chain() {
  assert_centos7
  require_cmd docker
  require_cmd curl
  require_cmd perl
  require_cmd openssl
  require_cmd ps

  if [[ ! -f "${CHAIN_PACKAGE_DIR}/chain.env" && -f "${CHAIN_PACKAGE_DIR}/chain.env.example" ]]; then
    cp "${CHAIN_PACKAGE_DIR}/chain.env.example" "${CHAIN_PACKAGE_DIR}/chain.env"
    echo "Created chain.env from template. Please review it, then rerun deploy."
    exit 1
  fi

  TDS_CHAIN_PACKAGE_DIR="${CHAIN_PACKAGE_DIR}" bash "${SCRIPT_DIR}/deploy-local-chain.sh"
}

status_chain() {
  echo "==== CentOS 7 release ===="
  cat /etc/centos-release

  echo "==== Docker ===="
  docker --version || true
  docker compose version || true

  echo "==== FISCO processes ===="
  ps -ef | grep fisco-bcos | grep -v grep || true

  echo "==== RPC ports ===="
  ss -lntp | egrep '2020[0-9]' || true

  echo "==== Chain output ===="
  find "${CHAIN_PACKAGE_DIR}/output" -maxdepth 2 -type f 2>/dev/null | sort || true
}

case "${MODE}" in
  prepare-host)
    prepare_host
    ;;
  deploy)
    deploy_chain
    ;;
  status)
    status_chain
    ;;
  *)
    usage
    exit 1
    ;;
esac
