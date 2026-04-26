#!/usr/bin/env bash

set -euo pipefail

ENV_FILE="${1:-.env}"
REQUIRED_IMAGE_PLATFORM="${REQUIRED_IMAGE_PLATFORM:-${TDS_IMAGE_PLATFORM:-linux/amd64}}"

image_vars=(
  TDS_EDC_CONNECTOR_IMAGE
  TDS_WALLET_SERVICE_IMAGE
  TDS_IDENTITY_SERVICE_IMAGE
  TDS_FRONTEND_IMAGE
  TDS_MOCK_WAREHOUSE_IMAGE
  TDS_ENTERPRISE_BACKEND_IMAGE
  TDS_ENTERPRISE_FRONTEND_IMAGE
  TDS_MARKET_BACKEND_IMAGE
  TDS_MARKET_ADMIN_FRONTEND_IMAGE
  TDS_MARKET_PORTAL_FRONTEND_IMAGE
  TDS_MYSQL_IMAGE
  TDS_POSTGRES_IMAGE
  TDS_REDIS_IMAGE
)

if [[ ! -f "${ENV_FILE}" ]]; then
  echo "Missing env file: ${ENV_FILE}" >&2
  exit 1
fi

require_linux_x86_64_host() {
  local kernel_name
  local machine_name
  kernel_name="$(uname -s)"
  machine_name="$(uname -m)"

  if [[ "${kernel_name}" != "Linux" ]]; then
    echo "Production deploy host must be Linux. Detected: ${kernel_name}" >&2
    exit 2
  fi

  case "${machine_name}" in
    x86_64|amd64) ;;
    *)
      echo "Production deploy host must be x86_64/amd64. Detected: ${machine_name}" >&2
      exit 2
      ;;
  esac
}

image_value() {
  local name="$1"
  awk -F= -v key="${name}" '
    $1 == key {
      value = substr($0, index($0, "=") + 1)
      gsub(/\r$/, "", value)
      gsub(/^["'\'']|["'\'']$/, "", value)
      print value
      exit
    }
  ' "${ENV_FILE}"
}

manifest_contains_required_platform() {
  local image="$1"
  local manifest_file="$2"
  docker manifest inspect "${image}" > "${manifest_file}"

  case "${REQUIRED_IMAGE_PLATFORM}" in
    linux/amd64)
      grep -Eq '"os"[[:space:]]*:[[:space:]]*"linux"' "${manifest_file}" \
        && grep -Eq '"architecture"[[:space:]]*:[[:space:]]*"amd64"' "${manifest_file}"
      ;;
    *)
      echo "Unsupported REQUIRED_IMAGE_PLATFORM=${REQUIRED_IMAGE_PLATFORM}; expected linux/amd64" >&2
      return 1
      ;;
  esac
}

require_linux_x86_64_host

missing=()
invalid=()
manifest_file="$(mktemp)"
trap 'rm -f "${manifest_file}"' EXIT

for name in "${image_vars[@]}"; do
  image="$(image_value "${name}")"
  if [[ -z "${image}" ]]; then
    missing+=("${name}")
    continue
  fi

  if ! manifest_contains_required_platform "${image}" "${manifest_file}"; then
    invalid+=("${name}=${image}")
  fi
done

if [[ "${#missing[@]}" -gt 0 ]]; then
  printf 'Missing image values in %s:\n' "${ENV_FILE}" >&2
  printf '  - %s\n' "${missing[@]}" >&2
  exit 1
fi

if [[ "${#invalid[@]}" -gt 0 ]]; then
  printf 'Images missing required platform %s:\n' "${REQUIRED_IMAGE_PLATFORM}" >&2
  printf '  - %s\n' "${invalid[@]}" >&2
  cat >&2 <<EOF

Rebuild and push on a Linux x86_64 build/release machine:
  TARGET_PLATFORM=linux/amd64 bash scripts/release/push-images-to-registry.sh

Then regenerate the deploy package or update .env with the rebuilt image tag.
EOF
  exit 3
fi

echo "Image platform check passed: ${REQUIRED_IMAGE_PLATFORM}"
