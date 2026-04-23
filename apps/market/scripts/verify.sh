#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "$0")/../../.." && pwd)"
MARKET_DIR="$ROOT_DIR/apps/market"

require_path() {
  local path="$1"
  local description="$2"

  if [ ! -e "$path" ]; then
    echo "[market] missing ${description}: ${path}" >&2
    exit 1
  fi
}

require_source_text() {
  local path="$1"
  local pattern="$2"
  local description="$3"

  if ! grep -R -E -q "$pattern" "$path"; then
    echo "[market] expected ${description} in ${path}" >&2
    exit 1
  fi
}

reject_source_text() {
  local path="$1"
  local pattern="$2"
  local description="$3"

  if grep -R -E -n "$pattern" "$path"; then
    echo "[market] forbidden ${description} found in ${path}" >&2
    exit 1
  fi
}

ensure_node_modules() {
  local app_dir="$1"

  cd "$app_dir"
  if [ ! -d node_modules ]; then
    npm install
  fi
}

echo "[market] backend tests"
cd "$MARKET_DIR/backend"
mvn test

echo "[market] admin frontend contract"
require_path "$MARKET_DIR/frontend/src/app/dashboard/page.tsx" "admin dashboard route"
require_path "$MARKET_DIR/frontend/src/app/listings/page.tsx" "admin listings route"
require_path "$MARKET_DIR/frontend/src/app/connectors/page.tsx" "admin connectors route"
require_path "$MARKET_DIR/frontend/src/app/organizations/page.tsx" "admin organizations route"
require_path "$MARKET_DIR/frontend/src/app/orders/page.tsx" "admin orders route"
require_path "$MARKET_DIR/frontend/src/app/identity/page.tsx" "admin identity route"
require_path "$MARKET_DIR/frontend/src/app/billing/page.tsx" "admin billing route"
require_path "$MARKET_DIR/frontend/src/app/audit/page.tsx" "admin audit route"
require_source_text "$MARKET_DIR/frontend/src" "数据市场后台管理|管理控制台" "admin naming"

echo "[market] admin frontend build"
ensure_node_modules "$MARKET_DIR/frontend"
npm run build

echo "[market] portal frontend contract"
require_path "$MARKET_DIR/portal-frontend/package.json" "portal frontend package"
require_path "$MARKET_DIR/portal-frontend/src/app/page.tsx" "portal home route"
require_path "$MARKET_DIR/portal-frontend/src/app/datasets/page.tsx" "portal datasets route"
if ! find "$MARKET_DIR/portal-frontend/src/app/datasets" -path "*/[*]*/page.tsx" -print -quit | grep -q .; then
  echo "[market] missing portal dataset detail dynamic route under portal-frontend/src/app/datasets" >&2
  exit 1
fi
require_path "$MARKET_DIR/portal-frontend/src/app/workspace/page.tsx" "portal workspace route"
require_path "$MARKET_DIR/portal-frontend/src/app/workspace/orders/page.tsx" "portal workspace orders route"
require_path "$MARKET_DIR/portal-frontend/src/app/workspace/deliveries/page.tsx" "portal workspace deliveries route"
require_path "$MARKET_DIR/portal-frontend/src/app/workspace/identity/page.tsx" "portal workspace identity route"
require_path "$MARKET_DIR/portal-frontend/src/app/workspace/billing/page.tsx" "portal workspace billing route"
require_path "$MARKET_DIR/portal-frontend/src/app/workspace/drafts/page.tsx" "portal workspace drafts route"
require_path "$MARKET_DIR/portal-frontend/src/app/workspace/drafts/new/page.tsx" "portal new draft route"
require_source_text "$MARKET_DIR/portal-frontend/src" "蓝色|深蓝|blue|#0b|#1d4ed8|#2563eb|#1677ff" "blue marketplace theme"
reject_source_text "$MARKET_DIR/portal-frontend/src" "Connector[[:space:]]*运维|组织审批|平台结算管理|全局审计|审计监管中心|最终上架|策略终审" "admin-only portal capability"

echo "[market] portal frontend build"
ensure_node_modules "$MARKET_DIR/portal-frontend"
npm run build

echo "[market] verification completed"
