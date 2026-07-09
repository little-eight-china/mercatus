#!/usr/bin/env bash
# Start Mercatus in the foreground (Ctrl+C to stop).
# Usage: ./scripts/run.sh

set -euo pipefail
source "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/common.sh"

if is_running; then
  echo "error: already running (pid $(cat "${PID_FILE}")). Use ./scripts/stop.sh first." >&2
  exit 1
fi

echo "==> bootRun on port ${APP_PORT}"
echo "    API:  ${APP_BASE_URL}/api/orders"
echo "    H2:   ${APP_BASE_URL}/h2-console"
exec gradle bootRun --args="--server.port=${APP_PORT}"
