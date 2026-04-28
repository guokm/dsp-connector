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

  if ! grep -R -E -q -- "$pattern" "$path"; then
    echo "[market] expected ${description} in ${path}" >&2
    exit 1
  fi
}

reject_source_text() {
  local path="$1"
  local pattern="$2"
  local description="$3"

  if grep -R -E -n -- "$pattern" "$path"; then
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

echo "[market] production artifacts"
require_path "$ROOT_DIR/PRODUCTION_DATA_MARKET_ARCHITECTURE.md" "production data market architecture document"
require_path "$ROOT_DIR/PRODUCTION_GAP_ANALYSIS.md" "production gap analysis document"
require_path "$MARKET_DIR/backend/src/main/resources/sql/schema.sql" "market MySQL schema"
require_path "$MARKET_DIR/backend/src/main/resources/sql/init.sql" "market MySQL seed"
require_source_text "$ROOT_DIR/PRODUCTION_DATA_MARKET_ARCHITECTURE.md" "统一 SSO 网关|可信数据空间底座|多企业 Connector|生产能力状态" "production architecture and gap map"
require_source_text "$ROOT_DIR/PRODUCTION_GAP_ANALYSIS.md" "P0-01|全系统统一 SSO|identity-service|TrustedSpaceExchangeAdapter|Outbox/DLQ|Linux x86_64" "production gap analysis priorities"
require_source_text "$MARKET_DIR/backend/src/main/resources/sql/schema.sql" "market_account|market_listing|market_order|market_outbox_event|market_listing_sync_record" "production market schema tables"
require_source_text "$MARKET_DIR/backend/src/main/java" "market.enterprise.asset-published.v1|syncEnterpriseAsset|market_outbox_event|OutboxEvent|FunctionalChecks" "enterprise sync and outbox implementation"
require_source_text "$MARKET_DIR/backend/src/main/java" "assertNoPortalImpersonation|Authorization|X-Market-Service-Token|sessionByToken" "principal and integration security guard"
require_source_text "$MARKET_DIR/backend/src/main/java" "productionReadiness|ProductionCapability|SSO_GATEWAY|LINUX_IMAGE_PUBLISH" "production readiness capability inventory"
require_source_text "$ROOT_DIR/scripts/release/push-images-to-registry.sh" "require_linux_image_push|ALLOW_NON_LINUX_IMAGE_PUSH|TARGET_PLATFORM=.*linux/amd64|require_linux_x86_target_platform" "Linux x86_64 image publish guard"
require_path "$ROOT_DIR/scripts/deploy-package/verify-image-platform.sh" "deploy package image platform verifier"
require_source_text "$ROOT_DIR/scripts/deploy-package" "verify-image-platform|REQUIRED_IMAGE_PLATFORM|linux/amd64|docker manifest inspect" "deploy-time linux/amd64 manifest verification"
reject_source_text "$MARKET_DIR/backend/src/test" "X-Market-Account-Id|X-Market-Role" "legacy spoofable header auth in tests"

echo "[market] production demo flow"
bash "$MARKET_DIR/scripts/demo-production-flow.sh"

echo "[market] admin frontend contract"
require_path "$MARKET_DIR/frontend/src/app/dashboard/page.tsx" "admin dashboard route"
require_path "$MARKET_DIR/frontend/src/app/login/page.tsx" "admin login route"
require_path "$MARKET_DIR/frontend/src/app/listings/page.tsx" "admin listings route"
require_path "$MARKET_DIR/frontend/src/app/connectors/page.tsx" "admin connectors route"
require_path "$MARKET_DIR/frontend/src/app/organizations/page.tsx" "admin organizations route"
require_path "$MARKET_DIR/frontend/src/app/orders/page.tsx" "admin orders route"
require_path "$MARKET_DIR/frontend/src/app/identity/page.tsx" "admin identity route"
require_path "$MARKET_DIR/frontend/src/app/billing/page.tsx" "admin billing route"
require_path "$MARKET_DIR/frontend/src/app/audit/page.tsx" "admin audit route"
require_source_text "$MARKET_DIR/frontend/src" "数据市场后台管理|管理控制台" "admin naming"
require_source_text "$MARKET_DIR/frontend/src" "tds.market.admin.accessToken|/api/data-market/accounts/login|/api/data-market/admin/" "admin login and semantic admin API usage"
reject_source_text "$MARKET_DIR/frontend/src/lib/request.ts" "market-admin-demo-token" "silent admin demo token fallback"
reject_source_text "$MARKET_DIR/frontend/src/lib/auth.ts" "NEXT_PUBLIC_MARKET_TOKEN|configuredAdminToken" "public admin token fallback"
reject_source_text "$MARKET_DIR/frontend/Dockerfile" "NEXT_PUBLIC_MARKET_TOKEN|market-admin-demo-token" "admin docker token default"

echo "[market] admin frontend build"
ensure_node_modules "$MARKET_DIR/frontend"
npm run build

echo "[market] portal frontend contract"
require_path "$MARKET_DIR/portal-frontend/package.json" "portal frontend package"
require_source_text "$MARKET_DIR/portal-frontend/package.json" "--port 3002" "portal frontend port split"
require_source_text "$MARKET_DIR/frontend/src/lib/request.ts" "Authorization|Bearer" "admin auth headers"
require_source_text "$MARKET_DIR/portal-frontend/src/lib/request.ts" "Authorization|Bearer" "portal auth headers"
require_path "$MARKET_DIR/portal-frontend/src/app/page.tsx" "portal home route"
require_path "$MARKET_DIR/portal-frontend/src/app/login/page.tsx" "portal login route"
require_path "$MARKET_DIR/portal-frontend/src/app/register/page.tsx" "portal register route"
require_path "$MARKET_DIR/portal-frontend/src/app/datasets/page.tsx" "portal datasets route"
require_path "$MARKET_DIR/portal-frontend/src/app/datasets/[listingId]/page.tsx" "portal dataset detail dynamic route"
require_path "$MARKET_DIR/portal-frontend/src/app/workspace/page.tsx" "portal workspace route"
require_path "$MARKET_DIR/portal-frontend/src/app/workspace/orders/page.tsx" "portal workspace orders route"
require_path "$MARKET_DIR/portal-frontend/src/app/workspace/deliveries/page.tsx" "portal workspace deliveries route"
require_path "$MARKET_DIR/portal-frontend/src/app/workspace/identity/page.tsx" "portal workspace identity route"
require_path "$MARKET_DIR/portal-frontend/src/app/workspace/billing/page.tsx" "portal workspace billing route"
require_path "$MARKET_DIR/portal-frontend/src/app/workspace/drafts/page.tsx" "portal workspace drafts route"
require_path "$MARKET_DIR/portal-frontend/src/app/workspace/drafts/new/page.tsx" "portal new draft route"
require_source_text "$MARKET_DIR/portal-frontend/src" "蓝色|深蓝|blue|#0b|#1d4ed8|#2563eb|#1677ff" "blue marketplace theme"
require_source_text "$MARKET_DIR/portal-frontend/src" "tds.market.portal.accessToken|/api/data-market/accounts/register|/api/data-market/accounts/login" "portal login and registration flow"
require_source_text "$MARKET_DIR/backend/src/main/java" "TRUSTED_SPACE_WALLET_STATUS_API|walletAuthorityStatus|walletSettlementStatus" "trusted-space/base wallet status production readiness gap"
reject_source_text "$MARKET_DIR/backend/src/main/java" "market-admin-demo-token|market-zhangsan-demo-token|market-lisi-demo-token" "literal demo bearer tokens in backend production source"
reject_source_text "$MARKET_DIR/portal-frontend/src/lib/request.ts" "market-lisi-demo-token" "silent portal demo token fallback"
reject_source_text "$MARKET_DIR/portal-frontend/src/lib/auth.ts" "NEXT_PUBLIC_MARKET_TOKEN|configuredPortalToken" "public portal token fallback"
reject_source_text "$MARKET_DIR/portal-frontend/Dockerfile" "NEXT_PUBLIC_MARKET_TOKEN|market-lisi-demo-token" "portal docker token default"
reject_source_text "$MARKET_DIR/portal-frontend/src/components/portal/PortalPage.tsx" "acct-lisi|acct-zhangsan|personal-lisi" "seed account impersonation in portal apply flow"
reject_source_text "$MARKET_DIR/portal-frontend/src" "Connector[[:space:]]*运维|组织审批|平台结算管理|全局审计|审计监管中心|最终上架|策略终审" "admin-only portal capability"

echo "[market] portal frontend build"
ensure_node_modules "$MARKET_DIR/portal-frontend"
npm run build

echo "[market] verification completed"
