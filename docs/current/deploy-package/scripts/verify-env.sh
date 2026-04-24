#!/usr/bin/env bash

set -euo pipefail

ENV_FILE="${1:-.env}"

required_vars=(
  MYSQL_ROOT_PASSWORD
  TDS_EDC_API_KEY
  TDS_WALLET_API_KEY
  TDS_IDENTITY_SERVICE_API_KEY
  TDS_MYSQL_IMAGE
  TDS_EDC_CONNECTOR_IMAGE
  TDS_ENTERPRISE_BACKEND_IMAGE
  TDS_MARKET_BACKEND_IMAGE
  TDS_MARKET_ADMIN_FRONTEND_IMAGE
  TDS_MARKET_PORTAL_FRONTEND_IMAGE
  TDS_IMAGE_PLATFORM
)

if [[ ! -f "${ENV_FILE}" ]]; then
  echo "Missing env file: ${ENV_FILE}" >&2
  exit 1
fi

missing=()
for name in "${required_vars[@]}"; do
  if ! grep -Eq "^${name}=.+" "${ENV_FILE}"; then
    missing+=("${name}")
  fi
done

if [[ "${#missing[@]}" -gt 0 ]]; then
  printf 'Missing required env values in %s:\n' "${ENV_FILE}" >&2
  printf '  - %s\n' "${missing[@]}" >&2
  exit 1
fi

echo "Env check passed: ${ENV_FILE}"
