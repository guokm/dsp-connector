#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "$0")/../../.." && pwd)"

echo "[market] backend tests"
cd "$ROOT_DIR/apps/market/backend"
mvn test

echo "[market] frontend build"
cd "$ROOT_DIR/apps/market/frontend"
if [ ! -d node_modules ]; then
  npm install
fi
npm run build

echo "[market] verification completed"
