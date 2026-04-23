#!/usr/bin/env bash
set -euo pipefail

echo "[market] start-frontend.sh is a compatibility alias for the admin frontend. Prefer start-admin-frontend.sh."
cd "$(dirname "$0")/../frontend"
npm run dev
