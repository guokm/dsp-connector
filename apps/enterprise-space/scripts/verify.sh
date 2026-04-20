#!/usr/bin/env bash

# 验证企业协同空间前后端是否能完成基础构建。
# 当前会执行：
# 1. 安装 SDK
# 2. 后端 Maven 打包
# 3. 前端 Next.js 构建

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
PROJECT_ROOT="$(cd "${SCRIPT_DIR}/../../.." && pwd)"

bash "${SCRIPT_DIR}/bootstrap-sdk.sh"

cd "${PROJECT_ROOT}"
mvn -q -DskipTests package -f apps/enterprise-space/backend/pom.xml

cd "${PROJECT_ROOT}/apps/enterprise-space/frontend"
npm install
npm run build
