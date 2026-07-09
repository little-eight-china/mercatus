#!/usr/bin/env bash
# Shared helpers for Mercatus scripts.

set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

export APP_NAME="${APP_NAME:-mercatus}"
export APP_PORT="${APP_PORT:-8080}"
export APP_BASE_URL="${APP_BASE_URL:-http://localhost:${APP_PORT}}"
export PID_FILE="${PID_FILE:-${ROOT_DIR}/.mercatus.pid}"
export LOG_FILE="${LOG_FILE:-${ROOT_DIR}/.mercatus.log}"

GRADLEW="${ROOT_DIR}/gradlew"

require_java() {
  if ! command -v java >/dev/null 2>&1; then
    echo "error: java not found. Install JDK 21 and ensure it is on PATH." >&2
    echo "  macOS (Homebrew): brew install openjdk@21" >&2
    echo "  then: export PATH=\"/opt/homebrew/opt/openjdk@21/bin:\$PATH\"" >&2
    exit 1
  fi

  local version
  version="$(java -version 2>&1 | awk -F[\".] '/version/ {print $2; exit}')"
  if [[ -z "${version}" || "${version}" -lt 21 ]]; then
    echo "error: JDK 21+ required (found: $(java -version 2>&1 | head -1))" >&2
    exit 1
  fi
}

gradle() {
  require_java
  if [[ ! -x "${GRADLEW}" ]]; then
    echo "error: ${GRADLEW} missing or not executable" >&2
    exit 1
  fi
  "${GRADLEW}" "$@"
}

is_running() {
  if [[ -f "${PID_FILE}" ]]; then
    local pid
    pid="$(cat "${PID_FILE}")"
    if kill -0 "${pid}" 2>/dev/null; then
      return 0
    fi
    rm -f "${PID_FILE}"
  fi
  return 1
}

# True when the HTTP server accepts connections (any status except connection failure).
wait_for_http() {
  local url="$1"
  local timeout="${2:-60}"
  local elapsed=0
  echo "waiting for ${url} (timeout ${timeout}s)..."
  while true; do
    local code
    code="$(curl -s -o /dev/null -w '%{http_code}' "${url}" || true)"
    if [[ "${code}" != "000" && -n "${code}" ]]; then
      echo "ready: ${url} (HTTP ${code})"
      return 0
    fi
    sleep 1
    elapsed=$((elapsed + 1))
    if (( elapsed >= timeout )); then
      echo "error: timed out waiting for ${url}" >&2
      return 1
    fi
  done
}

kill_tree() {
  local pid="$1"
  local children
  children="$(pgrep -P "${pid}" 2>/dev/null || true)"
  for child in ${children}; do
    kill_tree "${child}"
  done
  kill "${pid}" 2>/dev/null || true
}
