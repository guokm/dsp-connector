#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "${ROOT_DIR}"

echo "[1/5] Checking production-mode wiring in Compose files..."
grep -q "TDS_PRODUCTION_MODE" docker-compose.yml
grep -q "TDS_PRODUCTION_MODE" docker-compose.two-node.yml
grep -q "EDC_SQL_SCHEMA_AUTOCREATE" docker-compose.yml

echo "[2/5] Checking production template..."
test -f infra/production/env.production.example
grep -q "TDS_MANAGEMENT_AUTH_TYPE=delegated" infra/production/env.production.example
grep -q "TDS_IDENTITY_PROTOCOL_MODE=dcp" infra/production/env.production.example
grep -q "TDS_IDENTITY_BUSINESS_AUTH_MODE=header" infra/production/env.production.example

echo "[3/5] Rendering Docker Compose..."
docker compose config >/tmp/tds-compose-production-readiness.yml

echo "[4/5] Checking script syntax..."
bash -n scripts/deploy.sh scripts/demo-flow.sh scripts/blockchain-mode.sh scripts/push-images-to-acr.sh scripts/verify-production-readiness.sh

echo "[5/5] Optional runtime checks..."
if [[ "${CHECK_RUNNING:-false}" == "true" ]]; then
  : "${TDS_EDC_API_KEY:?Set TDS_EDC_API_KEY for runtime readiness check}"
  curl -sf -H "x-api-key: ${TDS_EDC_API_KEY}" "http://localhost:8182/api/management/tds/production-readiness" >/tmp/tds-production-readiness.json
  curl -sf "http://localhost:8091/actuator/prometheus" >/tmp/tds-wallet-prometheus.txt
  curl -sf "http://localhost:8092/actuator/prometheus" >/tmp/tds-identity-prometheus.txt
  echo "Runtime readiness responses written to /tmp/tds-production-readiness.json and /tmp/tds-*-prometheus.txt"
else
  echo "Skipped live HTTP checks. Set CHECK_RUNNING=true after services are up."
fi

echo "Production readiness wiring check passed."
