#!/usr/bin/env bash

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

export PRIVATE_REGISTRY="${PRIVATE_REGISTRY:-${ACR_REGISTRY:-crpi-uk2dt0zvrqi3waek.cn-beijing.personal.cr.aliyuncs.com}}"
export PRIVATE_NAMESPACE="${PRIVATE_NAMESPACE:-${ACR_NAMESPACE:-tds0411}}"

exec "${SCRIPT_DIR}/push-images-to-registry.sh" "$@"
