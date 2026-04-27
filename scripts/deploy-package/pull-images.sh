#!/usr/bin/env bash

set -euo pipefail

ENV_FILE="${ENV_FILE:-.env}"
VERIFY_IMAGE_PLATFORM="${VERIFY_IMAGE_PLATFORM:-true}"
REMOVE_SERVICE_IMAGES_BEFORE_PULL="${REMOVE_SERVICE_IMAGES_BEFORE_PULL:-true}"

if docker compose version >/dev/null 2>&1; then
  COMPOSE=(docker compose)
elif command -v docker-compose >/dev/null 2>&1; then
  COMPOSE=(docker-compose)
else
  echo "Missing Docker Compose. Install docker compose plugin or docker-compose." >&2
  exit 2
fi

bash "$(dirname "${BASH_SOURCE[0]}")/verify-env.sh" "${ENV_FILE}"
if [[ "${VERIFY_IMAGE_PLATFORM}" != "false" && "${VERIFY_IMAGE_PLATFORM}" != "0" ]]; then
  bash "$(dirname "${BASH_SOURCE[0]}")/verify-image-platform.sh" "${ENV_FILE}"
fi

if [[ "${REMOVE_SERVICE_IMAGES_BEFORE_PULL}" != "false" && "${REMOVE_SERVICE_IMAGES_BEFORE_PULL}" != "0" ]]; then
  echo "Stopping compose services before refreshing service images..."
  "${COMPOSE[@]}" --env-file "${ENV_FILE}" -f docker-compose.yml stop

  echo "Removing old service images declared in ${ENV_FILE}..."
  set -a
  # shellcheck disable=SC1090
  . "${ENV_FILE}"
  set +a

  service_images=(
    "${TDS_EDC_CONNECTOR_IMAGE:-}"
    "${TDS_WALLET_SERVICE_IMAGE:-}"
    "${TDS_IDENTITY_SERVICE_IMAGE:-}"
    "${TDS_FRONTEND_IMAGE:-}"
    "${TDS_MOCK_WAREHOUSE_IMAGE:-}"
    "${TDS_ENTERPRISE_BACKEND_IMAGE:-}"
    "${TDS_ENTERPRISE_FRONTEND_IMAGE:-}"
    "${TDS_MARKET_BACKEND_IMAGE:-}"
    "${TDS_MARKET_ADMIN_FRONTEND_IMAGE:-}"
    "${TDS_MARKET_PORTAL_FRONTEND_IMAGE:-}"
  )

  for image in "${service_images[@]}"; do
    if [[ -n "${image}" ]]; then
      docker image rm -f "${image}" >/dev/null 2>&1 || true
    fi
  done
fi

"${COMPOSE[@]}" --env-file "${ENV_FILE}" -f docker-compose.yml pull
