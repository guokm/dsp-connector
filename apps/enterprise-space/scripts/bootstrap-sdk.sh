#!/usr/bin/env bash

# 安装 tds-business-sdk 到本地 Maven 仓库。
# 后端项目依赖该 SDK，因此首次启动前建议先执行本脚本。

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
PROJECT_ROOT="$(cd "${SCRIPT_DIR}/../../.." && pwd)"

cd "${PROJECT_ROOT}"
mvn -q -DskipTests install -f packages/tds-business-sdk/pom.xml
