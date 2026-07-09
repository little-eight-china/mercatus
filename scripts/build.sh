#!/usr/bin/env bash
# Build the project (compile + package, skip tests).
# Usage: ./scripts/build.sh [--with-tests]

set -euo pipefail
source "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/common.sh"

if [[ "${1:-}" == "--with-tests" ]]; then
  echo "==> build + test"
  gradle clean build
else
  echo "==> build (skip tests)"
  gradle clean build -x test
fi

echo "artifact: $(ls -1 build/libs/*.jar 2>/dev/null | head -1 || echo 'n/a')"
