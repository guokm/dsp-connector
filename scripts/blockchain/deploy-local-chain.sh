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
CHAIN_ENV="${CHAIN_PACKAGE_DIR}/chain.env"
CHAIN_ENV_EXAMPLE="${CHAIN_PACKAGE_DIR}/chain.env.example"
RUNTIME_DIR="${CHAIN_PACKAGE_DIR}/runtime"
OUTPUT_DIR="${CHAIN_PACKAGE_DIR}/output"
CERT_OUTPUT_DIR="${OUTPUT_DIR}/certs"
CONTRACTS_DIR="${CHAIN_PACKAGE_DIR}/build/contracts"
CHAIN_OUTPUT_FILE="${OUTPUT_DIR}/.env.blockchain.local"

if [[ ! -f "${CHAIN_ENV}" && -f "${CHAIN_ENV_EXAMPLE}" ]]; then
  cp "${CHAIN_ENV_EXAMPLE}" "${CHAIN_ENV}"
  echo "Created chain.env from template. Please update it and rerun."
  exit 1
fi

if [[ ! -f "${CHAIN_ENV}" ]]; then
  echo "Missing chain.env"
  exit 1
fi

set -a
source "${CHAIN_ENV}"
set +a

FISCO_BCOS_VERSION="${FISCO_BCOS_VERSION:-3.5.0}"
FISCO_NODE_HOST="${FISCO_NODE_HOST:-127.0.0.1}"
FISCO_NODE_COUNT="${FISCO_NODE_COUNT:-1}"
FISCO_P2P_PORT_START="${FISCO_P2P_PORT_START:-30300}"
FISCO_RPC_PORT_START="${FISCO_RPC_PORT_START:-20200}"
TDS_BLOCKCHAIN_GROUP="${TDS_BLOCKCHAIN_GROUP:-group0}"
TDS_BLOCKCHAIN_SM_CRYPTO="${TDS_BLOCKCHAIN_SM_CRYPTO:-false}"
TDS_TOKEN_INITIAL_SUPPLY="${TDS_TOKEN_INITIAL_SUPPLY:-1000000}"
TDS_WALLET_SERVICE_IMAGE="${TDS_WALLET_SERVICE_IMAGE:-crpi-uk2dt0zvrqi3waek.cn-beijing.personal.cr.aliyuncs.com/tds0411/tds-wallet-service:amd64-latest}"
NETWORK_DIR="${RUNTIME_DIR}/nodes/${FISCO_NODE_HOST}"
FISCO_RUNTIME_HOME="${RUNTIME_DIR}/home"
BUILD_CHAIN_SCRIPT="${RUNTIME_DIR}/build_chain.sh"

require_cmd() {
  if ! command -v "$1" >/dev/null 2>&1; then
    echo "Missing required command: $1"
    exit 1
  fi
}

validate_positive_integer() {
  local value="$1"
  local label="$2"
  if ! [[ "${value}" =~ ^[0-9]+$ ]] || [ "${value}" -le 0 ]; then
    echo "${label} must be a positive integer, current value: ${value}"
    exit 1
  fi
}

download_build_chain() {
  local urls=(
    "https://github.com/FISCO-BCOS/FISCO-BCOS/releases/download/v${FISCO_BCOS_VERSION}/build_chain.sh"
    "https://osp-1257653870.cos.ap-guangzhou.myqcloud.com/FISCO-BCOS/releases/v${FISCO_BCOS_VERSION}/build_chain.sh"
  )

  rm -f "${BUILD_CHAIN_SCRIPT}"
  for url in "${urls[@]}"; do
    echo "Downloading build_chain.sh from ${url}"
    if curl -fL# "${url}" -o "${BUILD_CHAIN_SCRIPT}"; then
      chmod u+x "${BUILD_CHAIN_SCRIPT}"
      if head -n 1 "${BUILD_CHAIN_SCRIPT}" | grep -q '^#!/'; then
        return 0
      fi
    fi
    rm -f "${BUILD_CHAIN_SCRIPT}"
  done

  echo "Unable to download build_chain.sh"
  exit 1
}

ensure_wget_shim() {
  if command -v wget >/dev/null 2>&1; then
    return 0
  fi

  local shim_dir="${RUNTIME_DIR}/bin"
  mkdir -p "${shim_dir}"
  cat > "${shim_dir}/wget" <<'EOF'
#!/bin/bash
set -euo pipefail

url=""
output=""
for arg in "$@"; do
  case "${arg}" in
    --no-check-certificate)
      ;;
    -O=*)
      output="${arg#-O=}"
      ;;
    *)
      if [[ "${arg}" == http* ]]; then
        url="${arg}"
      fi
      ;;
  esac
done

if [ -z "${url}" ]; then
  echo "wget shim: missing url" >&2
  exit 1
fi

if [ -n "${output}" ]; then
  curl -fL "${url}" -o "${output}"
else
  curl -fLO "${url}"
fi
EOF
  chmod u+x "${shim_dir}/wget"
  export PATH="${shim_dir}:${PATH}"
}

ensure_tassl_shim() {
  local tassl_target="${FISCO_RUNTIME_HOME}/.fisco/tassl-1.1.1b"
  local openssl_bin
  openssl_bin="$(command -v openssl || true)"
  if [ -z "${openssl_bin}" ]; then
    echo "Missing openssl"
    exit 1
  fi

  mkdir -p "$(dirname "${tassl_target}")"
  cat > "${tassl_target}" <<EOF
#!/bin/bash
set -euo pipefail

if [ "\${1:-}" = "req" ]; then
  has_new="false"
  has_x509="false"
  has_extensions="false"
  for arg in "\$@"; do
    [ "\${arg}" = "-new" ] && has_new="true"
    [ "\${arg}" = "-x509" ] && has_x509="true"
    [[ "\${arg}" == "-extensions" ]] && has_extensions="true"
  done
  if [ "\${has_new}" = "true" ] && [ "\${has_x509}" = "true" ] && [ "\${has_extensions}" = "false" ]; then
    exec "${openssl_bin}" "\$@" \
      -addext basicConstraints=critical,CA:TRUE \
      -addext keyUsage=critical,keyCertSign,cRLSign
  fi
fi

exec "${openssl_bin}" "\$@"
EOF
  chmod u+x "${tassl_target}"
}

normalize_build_chain_script() {
  perl -0pi -e 's/curl -IL -o \/dev\/null -s -w %\{http_code\}/curl --http1.1 -IL -o \/dev\/null -s -w %\{http_code\}/g' "${BUILD_CHAIN_SCRIPT}"
  perl -0pi -e 's/curl -#LO /curl --http1.1 -fL#O /g' "${BUILD_CHAIN_SCRIPT}"
  perl -0pi -e 's|/FISCO-BCOS/releases/\$\{compatibility_version\}/|/FISCO-BCOS/releases/v\$\{compatibility_version\}/|g' "${BUILD_CHAIN_SCRIPT}"
  perl -0pi -e 's|/releases/download/\$\{compatibility_version\}/|/releases/download/v\$\{compatibility_version\}/|g' "${BUILD_CHAIN_SCRIPT}"
}

find_fisco_pids() {
  ps -ef | awk -v runtime_prefix="${RUNTIME_DIR}" '$0 ~ runtime_prefix && /fisco-bcos/ && /config.genesis/ && !/awk/ {print $2}'
}

stop_existing_nodes() {
  local pids
  pids="$(find_fisco_pids | tr '\n' ' ' | sed 's/[[:space:]]*$//')"
  if [ -n "${pids}" ]; then
    echo "Stopping existing local chain nodes..."
    kill ${pids} >/dev/null 2>&1 || true
    sleep 1
    pids="$(find_fisco_pids | tr '\n' ' ' | sed 's/[[:space:]]*$//')"
    if [ -n "${pids}" ]; then
      kill -9 ${pids} >/dev/null 2>&1 || true
    fi
  fi
}

launch_node() {
  local node_dir="$1"
  local node_binary="$2"
  local log_file="${node_dir}/nohup.out"

  perl - "${node_dir}" "${node_binary}" "${log_file}" <<'EOF'
use strict;
use warnings;
use POSIX qw(setsid);

my ($node_dir, $node_binary, $log_file) = @ARGV;
my $pid = fork();
defined $pid or die "fork failed: $!";
if ($pid) {
    waitpid($pid, 0);
    exit 0;
}

setsid() or die "setsid failed: $!";
$pid = fork();
defined $pid or die "second fork failed: $!";
exit 0 if $pid;

chdir $node_dir or die "chdir failed: $!";
open STDIN, '<', '/dev/null' or die "redirect stdin failed: $!";
open STDOUT, '>>', $log_file or die "redirect stdout failed: $!";
open STDERR, '>&STDOUT' or die "redirect stderr failed: $!";

exec $node_binary, '-c', 'config.ini', '-g', 'config.genesis'
    or die "exec failed: $!";
EOF
}

start_nodes() {
  local node_dir
  for node_dir in "${NETWORK_DIR}"/node*; do
    [ -d "${node_dir}" ] || continue
    [ -f "${node_dir}/config.ini" ] || continue
    local node_dir_abs
    local node_binary
    node_dir_abs="$(cd "${node_dir}" && pwd)"
    node_binary="$(cd "${node_dir}/.." && pwd)/fisco-bcos"
    if [ ! -x "${node_binary}" ]; then
      echo "Missing node binary: ${node_binary}"
      exit 1
    fi
    : > "${node_dir_abs}/nohup.out"
    launch_node "${node_dir_abs}" "${node_binary}"
  done
}

verify_nodes_started() {
  local expected_count=0
  local running_count=0
  local retries=15
  local node_dir
  local failed="false"

  for node_dir in "${NETWORK_DIR}"/node*; do
    [ -d "${node_dir}" ] || continue
    expected_count=$((expected_count + 1))
  done

  while [ "${retries}" -gt 0 ]; do
    running_count="$(find_fisco_pids | awk 'NF {count++} END {print count + 0}')"
    if [ "${running_count}" -ge "${expected_count}" ] && [ "${expected_count}" -gt 0 ]; then
      sleep 2
      return 0
    fi
    sleep 1
    retries=$((retries - 1))
  done

  for node_dir in "${NETWORK_DIR}"/node*; do
    [ -d "${node_dir}" ] || continue
    local log_file="${node_dir}/nohup.out"
    if [ ! -f "${log_file}" ] || ! grep -Eq "running|initialize server" "${log_file}"; then
      echo "Node not ready: ${node_dir}"
      if [ -f "${log_file}" ]; then
        tail -n 20 "${log_file}" || true
      fi
      failed="true"
    fi
  done

  if [ "${failed}" = "true" ]; then
    exit 1
  fi
}

ensure_network_layout() {
  if [ -d "${NETWORK_DIR}" ]; then
    local existing_count
    existing_count="$(find "${NETWORK_DIR}" -maxdepth 1 -type d -name 'node*' | wc -l | tr -d ' ')"
    if [ "${existing_count}" != "${FISCO_NODE_COUNT}" ]; then
      local backup_dir="${NETWORK_DIR}.backup.$(date +%Y%m%d%H%M%S)"
      echo "Existing local network has ${existing_count} nodes, expected ${FISCO_NODE_COUNT}."
      echo "Backing up old layout to ${backup_dir} and regenerating."
      mv "${NETWORK_DIR}" "${backup_dir}"
    fi
  fi

  if [ ! -d "${NETWORK_DIR}" ]; then
    echo "Generating local FISCO BCOS network with ${FISCO_NODE_COUNT} node(s)..."
    (
      cd "${RUNTIME_DIR}"
      bash "${BUILD_CHAIN_SCRIPT}" -v "${FISCO_BCOS_VERSION}" -l "${FISCO_NODE_HOST}:${FISCO_NODE_COUNT}" -p "${FISCO_P2P_PORT_START},${FISCO_RPC_PORT_START}" -a 0x0000000000000000000000000000000000000000
    )
  fi
}

sync_sdk_certs() {
  local sdk_dir="${NETWORK_DIR}/sdk"
  local account_file="${NETWORK_DIR}/node0/conf/node.pem"
  mkdir -p "${CERT_OUTPUT_DIR}"
  rm -rf "${CERT_OUTPUT_DIR:?}/"*
  cp -R "${sdk_dir}/." "${CERT_OUTPUT_DIR}/"
  cp "${account_file}" "${CERT_OUTPUT_DIR}/chain-account.pem"
  chmod 600 "${CERT_OUTPUT_DIR}/chain-account.pem"
}

login_registry() {
  if [[ -n "${ACR_USERNAME:-}" && -n "${ACR_PASSWORD:-}" ]]; then
    printf '%s' "${ACR_PASSWORD}" | docker login --username "${ACR_USERNAME}" --password-stdin crpi-uk2dt0zvrqi3waek.cn-beijing.personal.cr.aliyuncs.com
  fi
}

deploy_contracts() {
  if [ ! -d "${CONTRACTS_DIR}" ]; then
    echo "Missing contract build directory: ${CONTRACTS_DIR}"
    exit 1
  fi

  docker run --rm \
    --entrypoint java \
    -v "${CERT_OUTPUT_DIR}:/work/certs:ro" \
    -v "${CONTRACTS_DIR}:/work/contracts:ro" \
    -v "${OUTPUT_DIR}:/work/output" \
    "${TDS_WALLET_SERVICE_IMAGE}" \
    -Dloader.main=org.tds.walletservice.tools.LocalChainContractBootstrap \
    -cp /app/app.jar \
    org.springframework.boot.loader.launch.PropertiesLauncher \
    --peer "${FISCO_NODE_HOST}:${FISCO_RPC_PORT_START}" \
    --group "${TDS_BLOCKCHAIN_GROUP}" \
    --cert-path /work/certs \
    --key-store-dir /work/certs \
    --account-file /work/certs/chain-account.pem \
    --contracts-dir /work/contracts \
    --output /work/output/.env.blockchain.local \
    --sm-crypto "${TDS_BLOCKCHAIN_SM_CRYPTO}" \
    --initial-supply "${TDS_TOKEN_INITIAL_SUPPLY}"
}

require_cmd docker
require_cmd curl
require_cmd awk
require_cmd sed
require_cmd perl
require_cmd ps
require_cmd openssl
validate_positive_integer "${FISCO_NODE_COUNT}" "FISCO_NODE_COUNT"
validate_positive_integer "${FISCO_P2P_PORT_START}" "FISCO_P2P_PORT_START"
validate_positive_integer "${FISCO_RPC_PORT_START}" "FISCO_RPC_PORT_START"

mkdir -p "${RUNTIME_DIR}" "${OUTPUT_DIR}" "${CERT_OUTPUT_DIR}" "${FISCO_RUNTIME_HOME}"
export HOME="${FISCO_RUNTIME_HOME}"

login_registry

if [ ! -f "${BUILD_CHAIN_SCRIPT}" ] || ! head -n 1 "${BUILD_CHAIN_SCRIPT}" | grep -q '^#!/'; then
  download_build_chain
fi
ensure_wget_shim
ensure_tassl_shim
normalize_build_chain_script

ensure_network_layout
stop_existing_nodes
start_nodes
verify_nodes_started
sync_sdk_certs
deploy_contracts

cat <<EOF
Local chain deployment completed.

Node count:     ${FISCO_NODE_COUNT}
RPC endpoint:   ${FISCO_NODE_HOST}:${FISCO_RPC_PORT_START}
Output env:     ${CHAIN_OUTPUT_FILE}
Output certs:   ${CERT_OUTPUT_DIR}

Next step:
1. Copy ${CERT_OUTPUT_DIR}/* to the business deploy package conf/certs/
2. Copy values from ${CHAIN_OUTPUT_FILE} into the business deploy package .env
EOF
