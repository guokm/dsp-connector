#!/usr/bin/env bash

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "${SCRIPT_DIR}"

if [[ -f ".env" ]]; then
  set -a
  source ".env"
  set +a
fi

APISIX_ADMIN_URL="${APISIX_ADMIN_URL:-http://127.0.0.1:9180}"
APISIX_ADMIN_KEY="${APISIX_ADMIN_KEY:-}"
TDS_PROVIDER_PUBLIC_HOST="${TDS_PROVIDER_PUBLIC_HOST:-provider.example.com}"
TDS_CONSUMER_PUBLIC_HOST="${TDS_CONSUMER_PUBLIC_HOST:-consumer.example.com}"

if [[ -z "${APISIX_ADMIN_KEY}" || "${APISIX_ADMIN_KEY}" == CHANGE_ME_* ]]; then
  echo "Please set APISIX_ADMIN_KEY in .env before applying routes."
  exit 1
fi

call_admin() {
  local path="$1"
  local payload="$2"

  curl -fsS -X PUT "${APISIX_ADMIN_URL}/apisix/admin/${path}" \
    -H "X-API-KEY: ${APISIX_ADMIN_KEY}" \
    -H "Content-Type: application/json" \
    -d "${payload}" >/dev/null
}

call_admin "upstreams/1001" '{"name":"tds-frontend","type":"roundrobin","nodes":{"127.0.0.1:8088":1}}'
call_admin "upstreams/1002" '{"name":"tds-provider-public","type":"roundrobin","nodes":{"127.0.0.1:8181":1}}'
call_admin "upstreams/1003" '{"name":"tds-provider-management","type":"roundrobin","nodes":{"127.0.0.1:8182":1}}'
call_admin "upstreams/1004" '{"name":"tds-consumer-public","type":"roundrobin","nodes":{"127.0.0.1:8281":1}}'
call_admin "upstreams/1005" '{"name":"tds-consumer-management","type":"roundrobin","nodes":{"127.0.0.1:8282":1}}'

call_admin "routes/2001" "{\"name\":\"tds-provider-management\",\"hosts\":[\"${TDS_PROVIDER_PUBLIC_HOST}\"],\"uri\":\"/api/management/*\",\"priority\":3000,\"upstream_id\":1003}"
call_admin "routes/2002" "{\"name\":\"tds-provider-public\",\"hosts\":[\"${TDS_PROVIDER_PUBLIC_HOST}\"],\"uri\":\"/api/*\",\"priority\":2000,\"upstream_id\":1002}"
call_admin "routes/2003" "{\"name\":\"tds-provider-frontend\",\"hosts\":[\"${TDS_PROVIDER_PUBLIC_HOST}\"],\"uri\":\"/*\",\"priority\":1000,\"upstream_id\":1001}"
call_admin "routes/2004" "{\"name\":\"tds-consumer-management\",\"hosts\":[\"${TDS_CONSUMER_PUBLIC_HOST}\"],\"uri\":\"/api/management/*\",\"priority\":3000,\"upstream_id\":1005}"
call_admin "routes/2005" "{\"name\":\"tds-consumer-public\",\"hosts\":[\"${TDS_CONSUMER_PUBLIC_HOST}\"],\"uri\":\"/api/*\",\"priority\":2000,\"upstream_id\":1004}"

echo "APISIX routes have been applied."
