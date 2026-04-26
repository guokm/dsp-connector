#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "$0")/../.." && pwd)"
MODE="${1:-}"
CHAIN_ENV_FILE="${ROOT_DIR}/.env.blockchain.local"
COMPOSE_ARGS=(-f "${ROOT_DIR}/docker-compose.yml" -f "${ROOT_DIR}/docker-compose.two-node.yml")

usage() {
    echo "Usage: $0 on|off|status"
}

require_cmd() {
    command -v "$1" >/dev/null 2>&1 || {
        echo "Missing required command: $1" >&2
        exit 1
    }
}

write_off_env() {
    load_chain_env
    cat > "${CHAIN_ENV_FILE}" <<EOF
TDS_CHAIN_MASTER_ENABLED=false
TDS_BLOCKCHAIN_ENABLED=false
TDS_DID_ENABLED=true
TDS_CONTRACT_ANCHOR_ENABLED=true
TDS_TOKEN_ENABLED=true
TDS_WALLET_CHAIN_ENABLED=false
TDS_DID_CONTRACT_REGISTRY_ADDRESS=
TDS_BLOCKCHAIN_CONTRACT_NOTARY_ADDRESS=
TDS_BLOCKCHAIN_CONTRACT_TOKEN_ADDRESS=
TDS_BLOCKCHAIN_CONTRACT_WALLET_SETTLEMENT_ADDRESS=
TDS_WALLET_SETTLEMENT_CONTRACT_ADDRESS=
TDS_WALLET_TOKEN_CONTRACT_ADDRESS=
TDS_CHAIN_ACCOUNT_ADDRESS=
TDS_PROVIDER_DID_PUBLIC_KEY_BASE64=${TDS_PROVIDER_DID_PUBLIC_KEY_BASE64:-}
TDS_CONSUMER_DID_PUBLIC_KEY_BASE64=${TDS_CONSUMER_DID_PUBLIC_KEY_BASE64:-}
EOF
}

load_chain_env() {
    if [ -f "${ROOT_DIR}/.env" ]; then
        set -a
        . "${ROOT_DIR}/.env"
        set +a
    fi
    if [ -f "${CHAIN_ENV_FILE}" ]; then
        set -a
        . "${CHAIN_ENV_FILE}"
        set +a
    fi
}

restart_runtime() {
    load_chain_env
    TDS_BLOCKCHAIN_RPC_NODE="${TDS_BLOCKCHAIN_RPC_NODE:-host.docker.internal:20200}" \
    TDS_BLOCKCHAIN_GROUP="${TDS_BLOCKCHAIN_GROUP:-group0}" \
    docker compose "${COMPOSE_ARGS[@]}" up -d --force-recreate --no-deps \
        tds-wallet-service tds-edc-connector tds-edc-consumer tds-frontend
}

find_chain_pids() {
    ps -ef | awk '/fisco-bcos -c config.ini -g config.genesis/ && !/awk/ {print $2}'
}

shutdown_chain() {
    local pids
    pids="$(find_chain_pids | tr '\n' ' ' | sed 's/[[:space:]]*$//')"
    if [ -n "${pids}" ]; then
        kill ${pids} >/dev/null 2>&1 || true
        sleep 1
        pids="$(find_chain_pids | tr '\n' ' ' | sed 's/[[:space:]]*$//')"
        if [ -n "${pids}" ]; then
            kill -9 ${pids} >/dev/null 2>&1 || true
        fi
    fi
}

bootstrap_chain() {
    shutdown_chain
    bash "${ROOT_DIR}/infra/blockchain/start_network.sh"

    if [ ! -d "${ROOT_DIR}/infra/blockchain/node_modules/solc" ]; then
        npm install --prefix "${ROOT_DIR}/infra/blockchain"
    fi
    npm run --prefix "${ROOT_DIR}/infra/blockchain" compile

    mvn -q -DskipTests package dependency:build-classpath -Dmdep.outputFile=/tmp/wallet-service.cp \
        -f "${ROOT_DIR}/services/wallet-service/pom.xml"

    java -cp "${ROOT_DIR}/services/wallet-service/target/classes:$(cat /tmp/wallet-service.cp)" \
        org.tds.walletservice.tools.LocalChainContractBootstrap \
        --peer 127.0.0.1:20200 \
        --group group0 \
        --cert-path "${ROOT_DIR}/services/edc-connector/launchers/connector/conf/certs" \
        --key-store-dir "${ROOT_DIR}/services/edc-connector/launchers/connector/conf/certs" \
        --account-file "${ROOT_DIR}/services/edc-connector/launchers/connector/conf/certs/chain-account.pem" \
        --contracts-dir "${ROOT_DIR}/infra/blockchain/build/contracts" \
        --output "${CHAIN_ENV_FILE}"
}

case "${MODE}" in
    on)
        require_cmd bash
        require_cmd docker
        require_cmd mvn
        require_cmd npm
        require_cmd java
        bootstrap_chain
        restart_runtime
        ;;
    off)
        write_off_env
        shutdown_chain
        restart_runtime
        ;;
    status)
        if [ -f "${CHAIN_ENV_FILE}" ]; then
            cat "${CHAIN_ENV_FILE}"
        else
            echo "No ${CHAIN_ENV_FILE} found."
        fi
        ;;
    *)
        usage
        exit 1
        ;;
esac
