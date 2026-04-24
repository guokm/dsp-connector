#!/usr/bin/env bash

set -euo pipefail

ENV_FILE="${ENV_FILE:-.env}"
VERIFY_IMAGE_PLATFORM="${VERIFY_IMAGE_PLATFORM:-true}"

bash "$(dirname "${BASH_SOURCE[0]}")/verify-env.sh" "${ENV_FILE}"
if [[ "${VERIFY_IMAGE_PLATFORM}" != "false" && "${VERIFY_IMAGE_PLATFORM}" != "0" ]]; then
  bash "$(dirname "${BASH_SOURCE[0]}")/verify-image-platform.sh" "${ENV_FILE}"
fi
docker compose --env-file "${ENV_FILE}" -f docker-compose.yml pull
