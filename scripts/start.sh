#!/usr/bin/env bash
# Start Mercatus in the background.
# Usage: ./scripts/start.sh

set -euo pipefail
source "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/common.sh"

require_java

if is_running; then
  echo "already running (pid $(cat "${PID_FILE}"))"
  exit 0
fi

if pgrep -f 'com.mercatus.MercatusApplication' >/dev/null 2>&1; then
  echo "error: MercatusApplication already running without pid file. Run ./scripts/stop.sh" >&2
  exit 1
fi

echo "==> starting ${APP_NAME} in background (port ${APP_PORT})"
: >"${LOG_FILE}"
nohup "${GRADLEW}" bootRun --args="--server.port=${APP_PORT}" \
  >"${LOG_FILE}" 2>&1 &
echo $! >"${PID_FILE}"

if wait_for_http "${APP_BASE_URL}/api/orders/order-001" 90; then
  echo "started pid=$(cat "${PID_FILE}")"
  echo "log: ${LOG_FILE}"
  echo "api: ${APP_BASE_URL}/api/orders"
else
  echo "error: failed to start — last log lines:" >&2
  tail -n 40 "${LOG_FILE}" >&2 || true
  ./scripts/stop.sh >/dev/null 2>&1 || true
  exit 1
fi
