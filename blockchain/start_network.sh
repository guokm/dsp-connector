#!/bin/bash
set -euo pipefail

# 进入 blockchain/build_chain_ops 工作目录
cd "$(dirname "$0")/build_chain_ops"

echo "=========================================="
echo "    FISCO BCOS 底层联盟链网络初始化       "
echo "=========================================="

ROOT_DIR="$(cd ../.. && pwd)"
BUILD_CHAIN_VERSION="${FISCO_BCOS_VERSION:-3.5.0}"

download_build_chain() {
    local target_file="build_chain.sh"
    local urls=(
        "https://github.com/FISCO-BCOS/FISCO-BCOS/releases/download/v${BUILD_CHAIN_VERSION}/build_chain.sh"
        "https://osp-1257653870.cos.ap-guangzhou.myqcloud.com/FISCO-BCOS/releases/v${BUILD_CHAIN_VERSION}/build_chain.sh"
    )

    rm -f "${target_file}"
    for url in "${urls[@]}"; do
        echo "⬇️ 尝试下载建链脚本: ${url}"
        if curl -fL# "${url}" -o "${target_file}"; then
            chmod u+x "${target_file}"
            if head -n 1 "${target_file}" | grep -q '^#!/'; then
                return 0
            fi
        fi
        rm -f "${target_file}"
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
    perl -0pi -e 's/curl -IL -o \/dev\/null -s -w %\{http_code\}/curl --http1.1 -IL -o \/dev\/null -s -w %\{http_code\}/g' build_chain.sh
    perl -0pi -e 's/curl -#LO /curl --http1.1 -fL#O /g' build_chain.sh
    perl -0pi -e 's|/FISCO-BCOS/releases/\$\{compatibility_version\}/|/FISCO-BCOS/releases/v\$\{compatibility_version\}/|g' build_chain.sh
    perl -0pi -e 's|/releases/download/\$\{compatibility_version\}/|/releases/download/v\$\{compatibility_version\}/|g' build_chain.sh
}

sync_sdk_certs() {
    local sdk_dir="nodes/127.0.0.1/sdk"
    local target_dir="${ROOT_DIR}/edc-connector/launchers/connector/conf/certs"
    if [ ! -d "${sdk_dir}" ]; then
        echo "⚠️ 未找到 SDK 证书目录: ${sdk_dir}"
        return 0
    fi

    mkdir -p "${target_dir}"
    rm -rf "${target_dir:?}/"*
    cp -R "${sdk_dir}/." "${target_dir}/"
    echo "🔐 SDK 证书已同步到 ${target_dir}"
}

# 1. 检查并下载建链工具 build_chain.sh
if [ ! -f "build_chain.sh" ] || ! head -n 1 "build_chain.sh" | grep -q '^#!/'; then
    download_build_chain
fi
ensure_wget_shim
ensure_tassl_shim
normalize_build_chain_script

if [ -d "nodes" ] && [ -z "$(find "nodes" -mindepth 1 -print -quit 2>/dev/null)" ]; then
    rmdir "nodes"
fi

# 2. 生成本地 4 节点网络架构
if [ ! -d "nodes/127.0.0.1" ]; then
    echo "⛓️ 正在生成本地单环境 4 节点联盟链架构..."
    # -l: 指定 IP 与节点数
    # -p: P2P端口, RPC端口, Channel端口起始 (旧版规范，v3.x 兼容)
    # -e: 如果不用底层直接起，此处省略让脚本默认下载二进制或使用 Docker
    bash build_chain.sh -v "${BUILD_CHAIN_VERSION}" -l 127.0.0.1:4 -p 30300,20200 -a 0x0000000000000000000000000000000000000000
fi

# 3. 启动节点网络
echo "🚀 启动底层联盟链节点..."
bash nodes/127.0.0.1/start_all.sh
sync_sdk_certs

echo "=========================================="
 echo " 底层联盟链 (FISCO BCOS) 网络已拉起完成！  "
echo " 各节点 RPC 端口位于 127.0.0.1:20200 ~ 20203"
echo "=========================================="
