#!/usr/bin/env bash
# Stop the background Mercatus process started by start.sh.
# Usage: ./scripts/stop.sh

set -euo pipefail
source "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/common.sh"

stopped=false

if [[ -f "${PID_FILE}" ]]; then
  pid="$(cat "${PID_FILE}")"
  if kill -0 "${pid}" 2>/dev/null; then
    echo "==> stopping pid ${pid} (and children)"
    kill_tree "${pid}"
    for _ in $(seq 1 20); do
      if ! kill -0 "${pid}" 2>/dev/null; then
        stopped=true
        break
      fi
      sleep 0.5
    done
    if kill -0 "${pid}" 2>/dev/null; then
      echo "force kill pid ${pid}"
      kill -9 "${pid}" 2>/dev/null || true
      pgrep -P "${pid}" 2>/dev/null | xargs -r kill -9 2>/dev/null || true
    fi
    stopped=true
  fi
  rm -f "${PID_FILE}"
fi

# Fallback: bootRun / Spring Boot main class may outlive the wrapper pid
if pgrep -f 'com.mercatus.MercatusApplication' >/dev/null 2>&1; then
  echo "==> stopping MercatusApplication JVM"
  pkill -f 'com.mercatus.MercatusApplication' 2>/dev/null || true
  sleep 1
  pkill -9 -f 'com.mercatus.MercatusApplication' 2>/dev/null || true
  stopped=true
fi

if [[ "${stopped}" == "true" ]]; then
  echo "stopped"
else
  echo "not running"
fi
