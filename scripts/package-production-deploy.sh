#!/usr/bin/env bash

set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
PACKAGE_NAME="${PACKAGE_NAME:-tds-production-deploy-package}"
OUTPUT_DIR="${OUTPUT_DIR:-${ROOT_DIR}/build}"
OUTPUT_FILE="${OUTPUT_FILE:-${OUTPUT_DIR}/${PACKAGE_NAME}.tar.gz}"
WORK_DIR="${OUTPUT_DIR}/${PACKAGE_NAME}"

rm -rf "${WORK_DIR}"
mkdir -p "${WORK_DIR}"

cp -R "${ROOT_DIR}/docs/current/deploy-package/." "${WORK_DIR}/"
cp "${ROOT_DIR}/infra/sql/init.sql" "${WORK_DIR}/init.sql"
chmod +x "${WORK_DIR}/scripts/"*.sh

if [[ -f "${ROOT_DIR}/build/private-registry-images.env" ]]; then
  cp "${ROOT_DIR}/build/private-registry-images.env" "${WORK_DIR}/private-registry-images.env"
fi

tar -C "${OUTPUT_DIR}" -czf "${OUTPUT_FILE}" "${PACKAGE_NAME}"

cat <<EOF
Production deploy package created:
  ${OUTPUT_FILE}

Upload it to the Linux server, then run:
  tar -xzf ${PACKAGE_NAME}.tar.gz
  cd ${PACKAGE_NAME}
  cp tds.env.production.example .env
  [ -f private-registry-images.env ] && cat private-registry-images.env >> .env
  vi .env
  docker compose --env-file .env -f docker-compose.yml pull
  docker compose --env-file .env -f docker-compose.yml up -d
EOF
