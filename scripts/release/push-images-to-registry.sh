#!/usr/bin/env bash

set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
BUILD_DIR="${ROOT_DIR}/build"

PRIVATE_REGISTRY="${PRIVATE_REGISTRY:-${REGISTRY:-${ACR_REGISTRY:-crpi-uk2dt0zvrqi3waek.cn-beijing.personal.cr.aliyuncs.com}}}"
PRIVATE_NAMESPACE="${PRIVATE_NAMESPACE:-${REGISTRY_NAMESPACE:-${ACR_NAMESPACE:-tds0411}}}"
IMAGE_TAG="${IMAGE_TAG:-latest}"
TARGET_PLATFORM="${TARGET_PLATFORM:-linux/amd64}"
PUSH_BASE_IMAGES="${PUSH_BASE_IMAGES:-true}"
BUILD_CORE_IMAGES="${BUILD_CORE_IMAGES:-true}"
BUILD_ENTERPRISE_IMAGES="${BUILD_ENTERPRISE_IMAGES:-true}"
BUILD_MARKET_IMAGES="${BUILD_MARKET_IMAGES:-true}"
REQUIRE_LINUX_IMAGE_PUSH="${REQUIRE_LINUX_IMAGE_PUSH:-true}"
ALLOW_NON_LINUX_IMAGE_PUSH="${ALLOW_NON_LINUX_IMAGE_PUSH:-false}"
ENTERPRISE_PUBLIC_API_BASE_URL="${ENTERPRISE_PUBLIC_API_BASE_URL-${TDS_ENTERPRISE_PUBLIC_API_BASE_URL-/enterprise}}"
MARKET_ADMIN_PUBLIC_API_BASE_URL="${MARKET_ADMIN_PUBLIC_API_BASE_URL-${TDS_MARKET_ADMIN_PUBLIC_API_BASE_URL-${MARKET_PUBLIC_API_BASE_URL-${TDS_MARKET_PUBLIC_API_BASE_URL-/market-admin}}}}"
MARKET_PORTAL_PUBLIC_API_BASE_URL="${MARKET_PORTAL_PUBLIC_API_BASE_URL-${TDS_MARKET_PORTAL_PUBLIC_API_BASE_URL-${MARKET_PUBLIC_API_BASE_URL-${TDS_MARKET_PUBLIC_API_BASE_URL-/market-portal}}}}"

MYSQL_VERSION="${MYSQL_VERSION:-8.4}"
POSTGRES_VERSION="${POSTGRES_VERSION:-16-alpine}"
REDIS_VERSION="${REDIS_VERSION:-7-alpine}"
MYSQL_IMAGE_TAG="${MYSQL_IMAGE_TAG:-${MYSQL_VERSION}}"
POSTGRES_IMAGE_TAG="${POSTGRES_IMAGE_TAG:-${POSTGRES_VERSION}}"
REDIS_IMAGE_TAG="${REDIS_IMAGE_TAG:-${REDIS_VERSION}}"

IMAGE_PREFIX="${PRIVATE_REGISTRY}/${PRIVATE_NAMESPACE}"

TDS_EDC_CONNECTOR_IMAGE="${TDS_EDC_CONNECTOR_IMAGE:-${EDC_IMAGE:-${IMAGE_PREFIX}/tds-edc-connector:${IMAGE_TAG}}}"
TDS_WALLET_SERVICE_IMAGE="${TDS_WALLET_SERVICE_IMAGE:-${WALLET_IMAGE:-${IMAGE_PREFIX}/tds-wallet-service:${IMAGE_TAG}}}"
TDS_IDENTITY_SERVICE_IMAGE="${TDS_IDENTITY_SERVICE_IMAGE:-${IDENTITY_IMAGE:-${IMAGE_PREFIX}/tds-identity-service:${IMAGE_TAG}}}"
TDS_FRONTEND_IMAGE="${TDS_FRONTEND_IMAGE:-${FRONTEND_IMAGE:-${IMAGE_PREFIX}/tds-frontend:${IMAGE_TAG}}}"
TDS_MOCK_WAREHOUSE_IMAGE="${TDS_MOCK_WAREHOUSE_IMAGE:-${WAREHOUSE_IMAGE:-${IMAGE_PREFIX}/tds-mock-warehouse:${IMAGE_TAG}}}"
TDS_ENTERPRISE_BACKEND_IMAGE="${TDS_ENTERPRISE_BACKEND_IMAGE:-${ENTERPRISE_BACKEND_IMAGE:-${IMAGE_PREFIX}/tds-enterprise-backend:${IMAGE_TAG}}}"
TDS_ENTERPRISE_FRONTEND_IMAGE="${TDS_ENTERPRISE_FRONTEND_IMAGE:-${ENTERPRISE_FRONTEND_IMAGE:-${IMAGE_PREFIX}/tds-enterprise-frontend:${IMAGE_TAG}}}"
TDS_MARKET_BACKEND_IMAGE="${TDS_MARKET_BACKEND_IMAGE:-${MARKET_BACKEND_IMAGE:-${IMAGE_PREFIX}/tds-market-backend:${IMAGE_TAG}}}"
TDS_MARKET_ADMIN_FRONTEND_IMAGE="${TDS_MARKET_ADMIN_FRONTEND_IMAGE:-${MARKET_ADMIN_FRONTEND_IMAGE:-${IMAGE_PREFIX}/tds-market-admin-frontend:${IMAGE_TAG}}}"
TDS_MARKET_PORTAL_FRONTEND_IMAGE="${TDS_MARKET_PORTAL_FRONTEND_IMAGE:-${MARKET_PORTAL_FRONTEND_IMAGE:-${IMAGE_PREFIX}/tds-market-portal-frontend:${IMAGE_TAG}}}"
TDS_MYSQL_IMAGE="${TDS_MYSQL_IMAGE:-${MYSQL_IMAGE:-${IMAGE_PREFIX}/mysql:${MYSQL_IMAGE_TAG}}}"
TDS_POSTGRES_IMAGE="${TDS_POSTGRES_IMAGE:-${POSTGRES_IMAGE:-${IMAGE_PREFIX}/postgres:${POSTGRES_IMAGE_TAG}}}"
TDS_REDIS_IMAGE="${TDS_REDIS_IMAGE:-${REDIS_IMAGE:-${IMAGE_PREFIX}/redis:${REDIS_IMAGE_TAG}}}"

is_truthy() {
  case "${1:-}" in
    1|true|TRUE|yes|YES|on|ON) return 0 ;;
    *) return 1 ;;
  esac
}

docker_build() {
  local image="$1"
  shift
  if [[ -n "${TARGET_PLATFORM}" ]]; then
    docker build --platform "${TARGET_PLATFORM}" -t "${image}" "$@"
  else
    docker build -t "${image}" "$@"
  fi
}

require_linux_x86_target_platform() {
  if [[ "${TARGET_PLATFORM}" != "linux/amd64" ]]; then
    cat >&2 <<EOF
Production image target platform must be linux/amd64 for the online Linux x86_64 servers.
Detected TARGET_PLATFORM=${TARGET_PLATFORM}

Rebuild with:
  TARGET_PLATFORM=linux/amd64 bash scripts/release/push-images-to-registry.sh
EOF
    exit 2
  fi
}

docker_pull() {
  local image="$1"
  if [[ -n "${TARGET_PLATFORM}" ]]; then
    docker pull --platform "${TARGET_PLATFORM}" "${image}"
  else
    docker pull "${image}"
  fi
}

docker_login() {
  local username="${PRIVATE_REGISTRY_USERNAME:-${REGISTRY_USERNAME:-${ACR_USERNAME:-}}}"
  local password="${PRIVATE_REGISTRY_PASSWORD:-${REGISTRY_PASSWORD:-${ACR_PASSWORD:-}}}"

  if [[ -n "${username}" && -n "${password}" ]]; then
    printf '%s' "${password}" | docker login --username "${username}" --password-stdin "${PRIVATE_REGISTRY}"
  else
    echo "Skipping docker login. Set PRIVATE_REGISTRY_USERNAME and PRIVATE_REGISTRY_PASSWORD, or login manually first."
  fi
}

require_linux_image_push() {
  if ! is_truthy "${REQUIRE_LINUX_IMAGE_PUSH}"; then
    return
  fi

  local kernel_name
  kernel_name="$(uname -s)"
  if [[ "${kernel_name}" == "Linux" ]]; then
    return
  fi

  if is_truthy "${ALLOW_NON_LINUX_IMAGE_PUSH}"; then
    echo "WARNING: running image publish script on ${kernel_name}; ALLOW_NON_LINUX_IMAGE_PUSH=1 is for local dry-run or lab use only." >&2
    return
  fi

  cat >&2 <<EOF
Image build/push must run on a Linux build or release machine.
Detected: ${kernel_name}

Use a Linux CI runner or production release host for pushing images to:
  ${PRIVATE_REGISTRY}/${PRIVATE_NAMESPACE}

For local dry-run only, set ALLOW_NON_LINUX_IMAGE_PUSH=1 explicitly.
EOF
  exit 2
}

push_image() {
  docker push "$1"
}

write_image_env() {
  mkdir -p "${BUILD_DIR}"
  cat > "${BUILD_DIR}/private-registry-images.env" <<EOF
TDS_EDC_CONNECTOR_IMAGE=${TDS_EDC_CONNECTOR_IMAGE}
TDS_WALLET_SERVICE_IMAGE=${TDS_WALLET_SERVICE_IMAGE}
TDS_IDENTITY_SERVICE_IMAGE=${TDS_IDENTITY_SERVICE_IMAGE}
TDS_FRONTEND_IMAGE=${TDS_FRONTEND_IMAGE}
TDS_MOCK_WAREHOUSE_IMAGE=${TDS_MOCK_WAREHOUSE_IMAGE}
TDS_ENTERPRISE_BACKEND_IMAGE=${TDS_ENTERPRISE_BACKEND_IMAGE}
TDS_ENTERPRISE_FRONTEND_IMAGE=${TDS_ENTERPRISE_FRONTEND_IMAGE}
TDS_MARKET_BACKEND_IMAGE=${TDS_MARKET_BACKEND_IMAGE}
TDS_MARKET_ADMIN_FRONTEND_IMAGE=${TDS_MARKET_ADMIN_FRONTEND_IMAGE}
TDS_MARKET_PORTAL_FRONTEND_IMAGE=${TDS_MARKET_PORTAL_FRONTEND_IMAGE}
TDS_MYSQL_IMAGE=${TDS_MYSQL_IMAGE}
TDS_POSTGRES_IMAGE=${TDS_POSTGRES_IMAGE}
TDS_REDIS_IMAGE=${TDS_REDIS_IMAGE}
TDS_IMAGE_PLATFORM=${TARGET_PLATFORM}
EOF
}

require_linux_image_push
require_linux_x86_target_platform
docker_login

echo "==> Building TDS service images"
if is_truthy "${BUILD_CORE_IMAGES}"; then
  docker_build "${TDS_EDC_CONNECTOR_IMAGE}" "${ROOT_DIR}/services/edc-connector"
  docker_build "${TDS_WALLET_SERVICE_IMAGE}" "${ROOT_DIR}/services/wallet-service"
  docker_build "${TDS_IDENTITY_SERVICE_IMAGE}" "${ROOT_DIR}/services/identity-service"
  docker_build "${TDS_FRONTEND_IMAGE}" "${ROOT_DIR}/apps/internal-console"
  docker_build "${TDS_MOCK_WAREHOUSE_IMAGE}" "${ROOT_DIR}/tools/mock-warehouse"
fi

if is_truthy "${BUILD_ENTERPRISE_IMAGES}"; then
  echo "==> Building enterprise-space images"
  docker_build "${TDS_ENTERPRISE_BACKEND_IMAGE}" -f "${ROOT_DIR}/apps/enterprise-space/backend/Dockerfile" "${ROOT_DIR}"
  docker_build "${TDS_ENTERPRISE_FRONTEND_IMAGE}" \
    --build-arg "NEXT_PUBLIC_API_BASE_URL=${ENTERPRISE_PUBLIC_API_BASE_URL}" \
    -f "${ROOT_DIR}/apps/enterprise-space/frontend/Dockerfile" "${ROOT_DIR}"
fi

if is_truthy "${BUILD_MARKET_IMAGES}"; then
  echo "==> Building market images"
  (cd "${ROOT_DIR}/apps/market/backend" && mvn -q -DskipTests package)
  docker_build "${TDS_MARKET_BACKEND_IMAGE}" "${ROOT_DIR}/apps/market/backend"
  docker_build "${TDS_MARKET_ADMIN_FRONTEND_IMAGE}" \
    --build-arg "NEXT_PUBLIC_API_BASE_URL=${MARKET_ADMIN_PUBLIC_API_BASE_URL}" \
    "${ROOT_DIR}/apps/market/frontend"
  docker_build "${TDS_MARKET_PORTAL_FRONTEND_IMAGE}" \
    --build-arg "NEXT_PUBLIC_API_BASE_URL=${MARKET_PORTAL_PUBLIC_API_BASE_URL}" \
    "${ROOT_DIR}/apps/market/portal-frontend"
fi

if is_truthy "${PUSH_BASE_IMAGES}"; then
  echo "==> Mirroring base images"
  docker_pull "mysql:${MYSQL_VERSION}"
  docker tag "mysql:${MYSQL_VERSION}" "${TDS_MYSQL_IMAGE}"
  docker_pull "postgres:${POSTGRES_VERSION}"
  docker tag "postgres:${POSTGRES_VERSION}" "${TDS_POSTGRES_IMAGE}"
  docker_pull "redis:${REDIS_VERSION}"
  docker tag "redis:${REDIS_VERSION}" "${TDS_REDIS_IMAGE}"
fi

echo "==> Pushing images"
if is_truthy "${BUILD_CORE_IMAGES}"; then
  push_image "${TDS_EDC_CONNECTOR_IMAGE}"
  push_image "${TDS_WALLET_SERVICE_IMAGE}"
  push_image "${TDS_IDENTITY_SERVICE_IMAGE}"
  push_image "${TDS_FRONTEND_IMAGE}"
  push_image "${TDS_MOCK_WAREHOUSE_IMAGE}"
fi
if is_truthy "${BUILD_ENTERPRISE_IMAGES}"; then
  push_image "${TDS_ENTERPRISE_BACKEND_IMAGE}"
  push_image "${TDS_ENTERPRISE_FRONTEND_IMAGE}"
fi
if is_truthy "${BUILD_MARKET_IMAGES}"; then
  push_image "${TDS_MARKET_BACKEND_IMAGE}"
  push_image "${TDS_MARKET_ADMIN_FRONTEND_IMAGE}"
  push_image "${TDS_MARKET_PORTAL_FRONTEND_IMAGE}"
fi
if is_truthy "${PUSH_BASE_IMAGES}"; then
  push_image "${TDS_MYSQL_IMAGE}"
  push_image "${TDS_POSTGRES_IMAGE}"
  push_image "${TDS_REDIS_IMAGE}"
fi

write_image_env

cat <<EOF
Completed.

Image refs were written to:
  ${BUILD_DIR}/private-registry-images.env

Copy those values into docs/current/deployment-package/business/.env on the production server.
Target platform:
  ${TARGET_PLATFORM}
EOF
