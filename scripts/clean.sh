#!/usr/bin/env bash
# Clean build outputs and local runtime files.
# Usage: ./scripts/clean.sh

set -euo pipefail
source "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/common.sh"

if is_running; then
  echo "==> stop running instance first"
  ./scripts/stop.sh
fi

echo "==> gradle clean"
gradle clean

rm -f "${PID_FILE}" "${LOG_FILE}"
echo "cleaned"
