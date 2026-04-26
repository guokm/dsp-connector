#!/usr/bin/env bash

set -euo pipefail

ENV_FILE="${ENV_FILE:-.env}"
VERIFY_IMAGE_PLATFORM="${VERIFY_IMAGE_PLATFORM:-true}"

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
"${COMPOSE[@]}" --env-file "${ENV_FILE}" -f docker-compose.yml pull
