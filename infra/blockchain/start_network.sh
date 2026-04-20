#!/usr/bin/env bash
set -euo pipefail

echo "=========================================="
echo "    FISCO BCOS 底层联盟链网络初始化       "
echo "=========================================="

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
ROOT_DIR="$(cd "${SCRIPT_DIR}/../.." && pwd)"
BUILD_CHAIN_VERSION="${FISCO_BCOS_VERSION:-3.5.0}"
FISCO_RUNTIME_HOME="${ROOT_DIR}/infra/blockchain/.runtime-home"
CHAIN_WORKDIR="${ROOT_DIR}/infra/blockchain/.local-chain-runtime"
FISCO_NODE_HOST="${FISCO_NODE_HOST:-127.0.0.1}"
FISCO_NODE_COUNT="${FISCO_NODE_COUNT:-1}"
FISCO_P2P_PORT_START="${FISCO_P2P_PORT_START:-30300}"
FISCO_RPC_PORT_START="${FISCO_RPC_PORT_START:-20200}"
BUILD_CHAIN_SCRIPT="${CHAIN_WORKDIR}/build_chain.sh"
NETWORK_ROOT="${CHAIN_WORKDIR}/nodes"
NETWORK_DIR="${NETWORK_ROOT}/${FISCO_NODE_HOST}"

validate_positive_integer() {
    local value="$1"
    local label="$2"
    if ! [[ "${value}" =~ ^[0-9]+$ ]] || [ "${value}" -le 0 ]; then
        echo "❌ ${label} 必须是正整数，当前值: ${value}" >&2
        exit 1
    fi
}

require_cmd() {
    command -v "$1" >/dev/null 2>&1 || {
        echo "❌ 缺少命令: $1" >&2
        exit 1
    }
}

# Keep FISCO helper binaries inside the workspace so "one-click on" works
# in sandboxes and on machines where writing to ~/.fisco is restricted.
mkdir -p "${FISCO_RUNTIME_HOME}"
mkdir -p "${CHAIN_WORKDIR}"
export HOME="${FISCO_RUNTIME_HOME}"
cd "${CHAIN_WORKDIR}"

download_build_chain() {
    local urls=(
        "https://github.com/FISCO-BCOS/FISCO-BCOS/releases/download/v${BUILD_CHAIN_VERSION}/build_chain.sh"
        "https://osp-1257653870.cos.ap-guangzhou.myqcloud.com/FISCO-BCOS/releases/v${BUILD_CHAIN_VERSION}/build_chain.sh"
    )

    rm -f "${BUILD_CHAIN_SCRIPT}"
    for url in "${urls[@]}"; do
        echo "⬇️ 尝试下载建链脚本: ${url}"
        if curl -fL# "${url}" -o "${BUILD_CHAIN_SCRIPT}"; then
            chmod u+x "${BUILD_CHAIN_SCRIPT}"
            if head -n 1 "${BUILD_CHAIN_SCRIPT}" | grep -q '^#!/'; then
                return 0
            fi
        fi
        rm -f "${BUILD_CHAIN_SCRIPT}"
    done

    echo "❌ 无法下载有效的 build_chain.sh，请检查网络或手工放置脚本。" >&2
    exit 1
}

ensure_wget_shim() {
    if command -v wget >/dev/null 2>&1; then
        return 0
    fi

    local shim_dir
    shim_dir="$(mktemp -d)"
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
    local tassl_target="${HOME}/.fisco/tassl-1.1.1b"
    local openssl_bin
    openssl_bin="$(command -v openssl || true)"
    if [ -z "${openssl_bin}" ]; then
        echo "❌ 未找到 openssl，无法为 build_chain.sh 提供兼容的 tassl 命令。" >&2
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
    ps -ef | awk '/fisco-bcos -c config.ini -g config.genesis/ && !/awk/ {print $2}'
}

count_fisco_pids() {
    find_fisco_pids | awk 'NF {count++} END {print count + 0}'
}

stop_existing_nodes() {
    local pids
    pids="$(find_fisco_pids | tr '\n' ' ' | sed 's/[[:space:]]*$//')"
    if [ -n "${pids}" ]; then
        echo "🛑 停止已有联盟链节点..."
        kill ${pids} >/dev/null 2>&1 || true
        sleep 1
        pids="$(find_fisco_pids | tr '\n' ' ' | sed 's/[[:space:]]*$//')"
        if [ -n "${pids}" ]; then
            kill -9 ${pids} >/dev/null 2>&1 || true
        fi
        sleep 1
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

chdir $node_dir or die "chdir $node_dir failed: $!";
open STDIN, '<', '/dev/null' or die "redirect stdin failed: $!";
open STDOUT, '>>', $log_file or die "redirect stdout failed: $!";
open STDERR, '>&STDOUT' or die "redirect stderr failed: $!";

exec $node_binary, '-c', 'config.ini', '-g', 'config.genesis'
    or die "exec $node_binary failed: $!";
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
            echo "❌ 未找到可执行链节点二进制: ${node_binary}" >&2
            exit 1
        fi
        echo "try to start $(basename "${node_dir_abs}")"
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
        running_count="$(count_fisco_pids)"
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
            echo "❌ 节点启动未就绪: ${node_dir}" >&2
            if [ -f "${log_file}" ]; then
                tail -n 20 "${log_file}" >&2 || true
            fi
            failed="true"
        fi
    done

    if [ "${failed}" = "true" ]; then
        exit 1
    fi
}

sync_sdk_certs() {
    local sdk_dir="${NETWORK_DIR}/sdk"
    local account_file="${NETWORK_DIR}/node0/conf/node.pem"
    local target_dir="${ROOT_DIR}/services/edc-connector/launchers/connector/conf/certs"
    if [ ! -d "${sdk_dir}" ]; then
        echo "⚠️ 未找到 SDK 证书目录: ${sdk_dir}"
        return 0
    fi

    mkdir -p "${target_dir}"
    rm -rf "${target_dir:?}/"*
    cp -R "${sdk_dir}/." "${target_dir}/"
    if [ -f "${account_file}" ]; then
        cp "${account_file}" "${target_dir}/chain-account.pem"
        chmod 600 "${target_dir}/chain-account.pem"
        echo "🪪 链交易账户已同步到 ${target_dir}/chain-account.pem"
    else
        echo "⚠️ 未找到链交易账户文件: ${account_file}"
    fi
    echo "🔐 SDK 证书已同步到 ${target_dir}"
}

# 1. 检查并下载建链工具 build_chain.sh
require_cmd curl
require_cmd awk
require_cmd sed
require_cmd perl
require_cmd ps
require_cmd openssl
validate_positive_integer "${FISCO_NODE_COUNT}" "FISCO_NODE_COUNT"
validate_positive_integer "${FISCO_P2P_PORT_START}" "FISCO_P2P_PORT_START"
validate_positive_integer "${FISCO_RPC_PORT_START}" "FISCO_RPC_PORT_START"

if [ ! -f "${BUILD_CHAIN_SCRIPT}" ] || ! head -n 1 "${BUILD_CHAIN_SCRIPT}" | grep -q '^#!/'; then
    download_build_chain
fi
ensure_wget_shim
ensure_tassl_shim
normalize_build_chain_script

if [ -d "${NETWORK_ROOT}" ] && [ -z "$(find "${NETWORK_ROOT}" -mindepth 1 -print -quit 2>/dev/null)" ]; then
    rmdir "${NETWORK_ROOT}"
fi

# 2. 生成本地网络架构（默认单机 1 节点，可通过 FISCO_NODE_COUNT 调整）
if [ -d "${NETWORK_DIR}" ]; then
    existing_node_count="$(find "${NETWORK_DIR}" -maxdepth 1 -type d -name 'node*' | wc -l | tr -d ' ')"
    if [ "${existing_node_count}" != "${FISCO_NODE_COUNT}" ]; then
        backup_dir="${NETWORK_DIR}.backup.$(date +%Y%m%d%H%M%S)"
        echo "⚠️ 检测到现有链目录节点数为 ${existing_node_count}，与期望 ${FISCO_NODE_COUNT} 不一致。"
        echo "📦 现有目录将备份到 ${backup_dir}，随后按新的节点数重新生成。"
        mv "${NETWORK_DIR}" "${backup_dir}"
    fi
fi

# build_chain.sh 要求输出目录不存在。上面的节点级备份会留下 nodes 根目录，
# 其中可能还残留 ca 或历史备份目录，因此这里再做一次根目录级兜底备份，
# 确保脚本可以反复执行而不会因为 “DIR already exist” 失败。
if [ ! -d "${NETWORK_DIR}" ] && [ -d "${NETWORK_ROOT}" ] && [ -n "$(find "${NETWORK_ROOT}" -mindepth 1 -print -quit 2>/dev/null)" ]; then
    nodes_root_backup="${CHAIN_WORKDIR}/nodes.root.backup.$(date +%Y%m%d%H%M%S)"
    echo "📦 检测到遗留的 nodes 根目录，将整体备份到 ${nodes_root_backup}。"
    mv "${NETWORK_ROOT}" "${nodes_root_backup}"
fi

if [ ! -d "${NETWORK_DIR}" ]; then
    echo "⛓️ 正在生成本地单环境 ${FISCO_NODE_COUNT} 节点联盟链架构..."
    # -l: 指定 IP 与节点数
    # -p: P2P端口, RPC端口, Channel端口起始 (旧版规范，v3.x 兼容)
    # -e: 如果不用底层直接起，此处省略让脚本默认下载二进制或使用 Docker
    bash "${BUILD_CHAIN_SCRIPT}" -v "${BUILD_CHAIN_VERSION}" -l "${FISCO_NODE_HOST}:${FISCO_NODE_COUNT}" -p "${FISCO_P2P_PORT_START},${FISCO_RPC_PORT_START}" -a 0x0000000000000000000000000000000000000000
fi

# 3. 启动节点网络
echo "🚀 启动底层联盟链节点..."
stop_existing_nodes
start_nodes
verify_nodes_started
sync_sdk_certs

echo "=========================================="
echo " 底层联盟链 (FISCO BCOS) 网络已拉起完成！  "
echo " 节点数量: ${FISCO_NODE_COUNT}"
echo " 各节点 RPC 端口位于 ${FISCO_NODE_HOST}:$((${FISCO_RPC_PORT_START})) ~ ${FISCO_NODE_HOST}:$((${FISCO_RPC_PORT_START} + FISCO_NODE_COUNT - 1))"
echo "=========================================="
