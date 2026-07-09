#!/usr/bin/env bash
# Run unit/integration tests.
# Usage: ./scripts/test.sh

set -euo pipefail
source "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/common.sh"

echo "==> test"
gradle test

echo "reports: ${ROOT_DIR}/build/reports/tests/test/index.html"
