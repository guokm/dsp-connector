#!/usr/bin/env bash

set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

ACR_REGISTRY="${ACR_REGISTRY:-crpi-uk2dt0zvrqi3waek.cn-beijing.personal.cr.aliyuncs.com}"
ACR_NAMESPACE="${ACR_NAMESPACE:-tds0411}"
IMAGE_TAG="${IMAGE_TAG:-latest}"
TARGET_PLATFORM="${TARGET_PLATFORM:-}"
MYSQL_VERSION="${MYSQL_VERSION:-8.3}"
POSTGRES_VERSION="${POSTGRES_VERSION:-16-alpine}"

docker_build() {
  if [[ -n "${TARGET_PLATFORM}" ]]; then
    docker build --platform "${TARGET_PLATFORM}" -t "$1" "$2"
  else
    docker build -t "$1" "$2"
  fi
}

docker_pull() {
  if [[ -n "${TARGET_PLATFORM}" ]]; then
    docker pull --platform "${TARGET_PLATFORM}" "$1"
  else
    docker pull "$1"
  fi
}

EDC_IMAGE="${EDC_IMAGE:-${ACR_REGISTRY}/${ACR_NAMESPACE}/tds-edc-connector:${IMAGE_TAG}}"
WALLET_IMAGE="${WALLET_IMAGE:-${ACR_REGISTRY}/${ACR_NAMESPACE}/tds-wallet-service:${IMAGE_TAG}}"
FRONTEND_IMAGE="${FRONTEND_IMAGE:-${ACR_REGISTRY}/${ACR_NAMESPACE}/tds-frontend:${IMAGE_TAG}}"
WAREHOUSE_IMAGE="${WAREHOUSE_IMAGE:-${ACR_REGISTRY}/${ACR_NAMESPACE}/tds-mock-warehouse:${IMAGE_TAG}}"
MYSQL_IMAGE="${MYSQL_IMAGE:-${ACR_REGISTRY}/${ACR_NAMESPACE}/mysql:${MYSQL_VERSION}}"
POSTGRES_IMAGE="${POSTGRES_IMAGE:-${ACR_REGISTRY}/${ACR_NAMESPACE}/postgres:${POSTGRES_VERSION}}"

if [[ -n "${ACR_USERNAME:-}" && -n "${ACR_PASSWORD:-}" ]]; then
  printf '%s' "${ACR_PASSWORD}" | docker login --username "${ACR_USERNAME}" --password-stdin "${ACR_REGISTRY}"
else
  echo "Skipping docker login. Set ACR_USERNAME and ACR_PASSWORD, or login manually first."
fi

echo "==> Building custom images"
docker_build "${EDC_IMAGE}" "${ROOT_DIR}/services/edc-connector"
docker_build "${WALLET_IMAGE}" "${ROOT_DIR}/services/wallet-service"
docker_build "${FRONTEND_IMAGE}" "${ROOT_DIR}/apps/internal-console"
docker_build "${WAREHOUSE_IMAGE}" "${ROOT_DIR}/tools/mock-warehouse"

echo "==> Mirroring database images"
docker_pull "mysql:${MYSQL_VERSION}"
docker tag "mysql:${MYSQL_VERSION}" "${MYSQL_IMAGE}"
docker_pull "postgres:${POSTGRES_VERSION}"
docker tag "postgres:${POSTGRES_VERSION}" "${POSTGRES_IMAGE}"

echo "==> Pushing images to ACR"
docker push "${EDC_IMAGE}"
docker push "${WALLET_IMAGE}"
docker push "${FRONTEND_IMAGE}"
docker push "${WAREHOUSE_IMAGE}"
docker push "${MYSQL_IMAGE}"
docker push "${POSTGRES_IMAGE}"

cat <<EOF
Completed.

Use these image refs in production:
  TDS_EDC_CONNECTOR_IMAGE=${EDC_IMAGE}
  TDS_WALLET_SERVICE_IMAGE=${WALLET_IMAGE}
  TDS_FRONTEND_IMAGE=${FRONTEND_IMAGE}
  TDS_MOCK_WAREHOUSE_IMAGE=${WAREHOUSE_IMAGE}
  TDS_MYSQL_IMAGE=${MYSQL_IMAGE}
  TDS_POSTGRES_IMAGE=${POSTGRES_IMAGE}
EOF
