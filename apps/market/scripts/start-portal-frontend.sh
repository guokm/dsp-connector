#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/../portal-frontend"
npm run dev
