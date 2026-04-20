#!/usr/bin/env bash

# 启动企业协同空间后端。
# 说明：
# 1. 当前默认连接本地 MySQL：127.0.0.1:3306/escb。
# 2. 默认账号密码使用 root/rootroot。
# 3. 如需切换其它数据库，可通过 SPRING_DATASOURCE_* 环境变量覆盖。

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
PROJECT_ROOT="$(cd "${SCRIPT_DIR}/../../.." && pwd)"

bash "${SCRIPT_DIR}/bootstrap-sdk.sh"

cd "${PROJECT_ROOT}"
mvn spring-boot:run -f apps/enterprise-space/backend/pom.xml
