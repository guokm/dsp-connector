#!/usr/bin/env bash

set -euo pipefail

ENV_FILE="${ENV_FILE:-.env}"
COMPOSE_UP_FLAGS="${COMPOSE_UP_FLAGS:---force-recreate --remove-orphans}"

if docker compose version >/dev/null 2>&1; then
  COMPOSE=(docker compose)
elif command -v docker-compose >/dev/null 2>&1; then
  COMPOSE=(docker-compose)
else
  echo "Missing Docker Compose. Install docker compose plugin or docker-compose." >&2
  exit 2
fi

bash "$(dirname "${BASH_SOURCE[0]}")/verify-env.sh" "${ENV_FILE}"
# shellcheck disable=SC2206
compose_up_flags=(${COMPOSE_UP_FLAGS})
"${COMPOSE[@]}" --env-file "${ENV_FILE}" -f docker-compose.yml up -d "${compose_up_flags[@]}"
