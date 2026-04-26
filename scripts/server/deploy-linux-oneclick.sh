#!/usr/bin/env bash

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd "${SCRIPT_DIR}/../.." && pwd)"

PACKAGE_NAME="${PACKAGE_NAME:-tds-production-deploy-package}"
PACKAGE_FILE="${PACKAGE_FILE:-${ROOT_DIR}/build/${PACKAGE_NAME}.tar.gz}"
SSH_KEY_PATH="${TDS_SSH_KEY:-${ROOT_DIR}/build/ssh/tds_linux_deploy_ed25519}"
SSH_HOST="${TDS_SSH_HOST:-${1:-}}"
SSH_USER="${TDS_SSH_USER:-tds}"
SSH_PORT="${TDS_SSH_PORT:-22}"
REMOTE_DIR="${TDS_REMOTE_DIR:-/opt/tds}"
STRICT_HOST_KEY_CHECKING="${TDS_SSH_STRICT_HOST_KEY_CHECKING:-accept-new}"
INSTALL_PUBLIC_KEY="${TDS_INSTALL_PUBLIC_KEY:-false}"
SKIP_PACKAGE="${TDS_SKIP_PACKAGE:-false}"
LOCAL_ENV_FILE="${TDS_ENV_FILE:-}"
REMOTE_SKIP_PULL="${TDS_REMOTE_SKIP_PULL:-false}"
REMOTE_SKIP_START="${TDS_REMOTE_SKIP_START:-false}"
REMOTE_OVERWRITE_ENV="${TDS_REMOTE_OVERWRITE_ENV:-false}"
REMOTE_ALLOW_PLACEHOLDER_ENV="${TDS_REMOTE_ALLOW_PLACEHOLDER_ENV:-false}"

usage() {
  cat <<EOF
Usage:
  TDS_SSH_HOST=<linux-host> [options] bash scripts/server/deploy-linux-oneclick.sh
  bash scripts/server/deploy-linux-oneclick.sh <linux-host>

Required:
  TDS_SSH_HOST or first argument        Linux server hostname/IP.

Common options:
  TDS_SSH_USER=tds                     SSH user. Default: tds
  TDS_SSH_PORT=22                      SSH port. Default: 22
  TDS_SSH_KEY=<path>                   Private key path. Default: build/ssh/tds_linux_deploy_ed25519
  TDS_REMOTE_DIR=/opt/tds              Remote base directory. Default: /opt/tds
  TDS_ENV_FILE=<path>                  Local production .env to upload.
  TDS_INSTALL_PUBLIC_KEY=true          Run ssh-copy-id before deploy.
  TDS_REMOTE_OVERWRITE_ENV=true        Replace remote .env when TDS_ENV_FILE is provided.
  TDS_REMOTE_ALLOW_PLACEHOLDER_ENV=true
                                      Allow .env with CHANGE_ME/example.com placeholders.
  TDS_REMOTE_SKIP_PULL=true            Skip remote docker compose pull.
  TDS_REMOTE_SKIP_START=true           Upload/extract/verify only; do not start containers.

First-time key setup:
  1. Run this script once; it creates the key if missing and prints the public key.
  2. Add the printed .pub content to the Linux user's ~/.ssh/authorized_keys.
  3. Re-run the script to deploy.
EOF
}

bool_is_true() {
  case "${1}" in
    true|TRUE|1|yes|YES|y|Y) return 0 ;;
    *) return 1 ;;
  esac
}

ensure_key() {
  local key_dir
  key_dir="$(dirname "${SSH_KEY_PATH}")"
  mkdir -p "${key_dir}"
  chmod 700 "${key_dir}"

  if [[ ! -f "${SSH_KEY_PATH}" ]]; then
    ssh-keygen -t ed25519 -f "${SSH_KEY_PATH}" -N "" -C "tds-linux-deploy-$(whoami)@$(hostname)-$(date +%Y%m%d)" >/dev/null
  fi

  chmod 600 "${SSH_KEY_PATH}"
  if [[ -f "${SSH_KEY_PATH}.pub" ]]; then
    chmod 644 "${SSH_KEY_PATH}.pub"
  else
    ssh-keygen -y -f "${SSH_KEY_PATH}" > "${SSH_KEY_PATH}.pub"
    chmod 644 "${SSH_KEY_PATH}.pub"
  fi
}

print_key_info() {
  cat <<EOF
SSH deploy key:
  private: ${SSH_KEY_PATH}
  public : ${SSH_KEY_PATH}.pub

Add this public key to ${SSH_USER}@${SSH_HOST:-<linux-host>} ~/.ssh/authorized_keys:
$(cat "${SSH_KEY_PATH}.pub")

EOF
}

remote_target() {
  printf '%s@%s' "${SSH_USER}" "${SSH_HOST}"
}

ssh_base_args() {
  printf '%s\n' \
    -i "${SSH_KEY_PATH}" \
    -p "${SSH_PORT}" \
    -o "IdentitiesOnly=yes" \
    -o "StrictHostKeyChecking=${STRICT_HOST_KEY_CHECKING}"
}

set_ssh_args() {
  ssh_args=(
    -i "${SSH_KEY_PATH}"
    -p "${SSH_PORT}"
    -o "IdentitiesOnly=yes"
    -o "StrictHostKeyChecking=${STRICT_HOST_KEY_CHECKING}"
  )
}

scp_base_args() {
  printf '%s\n' \
    -i "${SSH_KEY_PATH}" \
    -P "${SSH_PORT}" \
    -o "IdentitiesOnly=yes" \
    -o "StrictHostKeyChecking=${STRICT_HOST_KEY_CHECKING}"
}

set_scp_args() {
  scp_args=(
    -i "${SSH_KEY_PATH}"
    -P "${SSH_PORT}"
    -o "IdentitiesOnly=yes"
    -o "StrictHostKeyChecking=${STRICT_HOST_KEY_CHECKING}"
  )
}

copy_public_key_if_requested() {
  if ! bool_is_true "${INSTALL_PUBLIC_KEY}"; then
    return 0
  fi

  if ! command -v ssh-copy-id >/dev/null 2>&1; then
    echo "ssh-copy-id is not installed. Add ${SSH_KEY_PATH}.pub to authorized_keys manually." >&2
    exit 2
  fi

  ssh-copy-id -i "${SSH_KEY_PATH}.pub" -p "${SSH_PORT}" "$(remote_target)"
}

require_remote_login() {
  local ssh_args
  set_ssh_args
  ssh "${ssh_args[@]}" "$(remote_target)" "uname -s && uname -m" >/tmp/tds-linux-deploy-host.txt

  if ! grep -qx "Linux" /tmp/tds-linux-deploy-host.txt; then
    echo "Remote host is not Linux:" >&2
    cat /tmp/tds-linux-deploy-host.txt >&2
    exit 2
  fi

  if ! grep -Eq "^(x86_64|amd64)$" /tmp/tds-linux-deploy-host.txt; then
    echo "Remote host is not x86_64/amd64:" >&2
    cat /tmp/tds-linux-deploy-host.txt >&2
    exit 2
  fi
}

package_deploy_bundle() {
  if bool_is_true "${SKIP_PACKAGE}"; then
    return 0
  fi

  bash "${ROOT_DIR}/scripts/release/package-production-deploy.sh"
}

upload_bundle() {
  local ssh_args
  local scp_args
  set_ssh_args
  set_scp_args

  ssh "${ssh_args[@]}" "$(remote_target)" "mkdir -p '${REMOTE_DIR}'"
  scp "${scp_args[@]}" "${PACKAGE_FILE}" "$(remote_target):${REMOTE_DIR}/${PACKAGE_NAME}.tar.gz"

  if [[ -n "${LOCAL_ENV_FILE}" ]]; then
    if [[ ! -f "${LOCAL_ENV_FILE}" ]]; then
      echo "TDS_ENV_FILE does not exist: ${LOCAL_ENV_FILE}" >&2
      exit 1
    fi
    scp "${scp_args[@]}" "${LOCAL_ENV_FILE}" "$(remote_target):${REMOTE_DIR}/${PACKAGE_NAME}.env.upload"
  fi
}

run_remote_deploy() {
  local ssh_args
  set_ssh_args

  ssh "${ssh_args[@]}" "$(remote_target)" \
    "PACKAGE_NAME='${PACKAGE_NAME}' REMOTE_DIR='${REMOTE_DIR}' REMOTE_SKIP_PULL='${REMOTE_SKIP_PULL}' REMOTE_SKIP_START='${REMOTE_SKIP_START}' REMOTE_OVERWRITE_ENV='${REMOTE_OVERWRITE_ENV}' REMOTE_ALLOW_PLACEHOLDER_ENV='${REMOTE_ALLOW_PLACEHOLDER_ENV}' bash -s" <<'REMOTE'
set -euo pipefail

bool_is_true() {
  case "${1}" in
    true|TRUE|1|yes|YES|y|Y) return 0 ;;
    *) return 1 ;;
  esac
}

cd "${REMOTE_DIR}"
tar -xzf "${PACKAGE_NAME}.tar.gz"
cd "${PACKAGE_NAME}"
chmod +x scripts/*.sh

if [[ -f "${REMOTE_DIR}/${PACKAGE_NAME}.env.upload" ]]; then
  if [[ ! -f .env || "$(bool_is_true "${REMOTE_OVERWRITE_ENV}" && echo yes || echo no)" == "yes" ]]; then
    cp "${REMOTE_DIR}/${PACKAGE_NAME}.env.upload" .env
  else
    echo "Keeping existing .env; set TDS_REMOTE_OVERWRITE_ENV=true to replace it."
  fi
elif [[ ! -f .env ]]; then
  cp tds.env.production.example .env
  if [[ -f private-registry-images.env ]]; then
    cat private-registry-images.env >> .env
  fi
  cat >&2 <<EOF
Created .env from template. Replace CHANGE_ME/example.com/replace-with values before production use.
Re-run with TDS_ENV_FILE=<local-production-env> for true one-click startup.
EOF
fi

bash scripts/verify-env.sh .env

if ! bool_is_true "${REMOTE_ALLOW_PLACEHOLDER_ENV}" && grep -Ev '^[[:space:]]*#' .env | grep -Eq 'CHANGE_ME|example\.com|replace-with'; then
  cat >&2 <<EOF
.env still contains production placeholders:
  CHANGE_ME / example.com / replace-with

Upload a real env with:
  TDS_ENV_FILE=<local-production-env> bash scripts/server/deploy-linux-oneclick.sh <host>

For upload/extract checks only, use:
  TDS_REMOTE_SKIP_START=true TDS_REMOTE_ALLOW_PLACEHOLDER_ENV=true bash scripts/server/deploy-linux-oneclick.sh <host>
EOF
  exit 4
fi

set -a
# shellcheck disable=SC1091
. ./.env
set +a

if [[ -n "${PRIVATE_REGISTRY:-}" && -n "${PRIVATE_REGISTRY_USERNAME:-}" && -n "${PRIVATE_REGISTRY_PASSWORD:-}" ]]; then
  printf '%s' "${PRIVATE_REGISTRY_PASSWORD}" | docker login "${PRIVATE_REGISTRY}" -u "${PRIVATE_REGISTRY_USERNAME}" --password-stdin
fi

if ! bool_is_true "${REMOTE_SKIP_PULL}"; then
  bash scripts/pull-images.sh
fi

if ! bool_is_true "${REMOTE_SKIP_START}"; then
  bash scripts/start.sh
fi

if docker compose version >/dev/null 2>&1; then
  COMPOSE=(docker compose)
elif command -v docker-compose >/dev/null 2>&1; then
  COMPOSE=(docker-compose)
else
  echo "Missing Docker Compose. Install docker compose plugin or docker-compose." >&2
  exit 2
fi

"${COMPOSE[@]}" --env-file .env -f docker-compose.yml ps
REMOTE
}

main() {
  case "${1:-}" in
    -h|--help)
      usage
      exit 0
      ;;
  esac

  ensure_key
  print_key_info

  if [[ -z "${SSH_HOST}" ]]; then
    usage >&2
    exit 2
  fi

  copy_public_key_if_requested
  require_remote_login
  package_deploy_bundle
  upload_bundle
  run_remote_deploy
}

main "$@"
