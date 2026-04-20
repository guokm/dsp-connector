#!/usr/bin/env bash

# 启动企业协同空间前端。
# 说明：
# 1. 默认请求 http://localhost:8096。
# 2. 如需切换后端地址，可设置 NEXT_PUBLIC_API_BASE_URL。

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
PROJECT_ROOT="$(cd "${SCRIPT_DIR}/../../.." && pwd)"

cd "${PROJECT_ROOT}/apps/enterprise-space/frontend"
npm install
npm run dev
