#!/usr/bin/env bash
# Smoke-test the running API (create → pay → ship → deliver).
# Usage: ./scripts/smoke.sh
# Requires: app already running (./scripts/start.sh or ./scripts/run.sh)

set -euo pipefail
source "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/common.sh"

BASE="${APP_BASE_URL}/api/orders"

echo "==> smoke against ${BASE}"

echo "-- get seeded order"
curl -sf "${BASE}/order-001" | python3 -m json.tool >/dev/null
echo "ok: GET /order-001"

echo "-- create order"
CREATE_RESP="$(curl -sf -X POST "${BASE}" \
  -H 'Content-Type: application/json' \
  -d '{
    "userId": "user-smoke",
    "province": "广东省",
    "city": "深圳市",
    "district": "南山区",
    "detail": "科技园路1号",
    "postalCode": "518000",
    "items": [
      { "productId": "product-006", "quantity": 1 }
    ]
  }')"

ORDER_ID="$(printf '%s' "${CREATE_RESP}" | python3 -c 'import sys,json; print(json.load(sys.stdin)["value"])')"
echo "ok: created ${ORDER_ID}"

echo "-- pay / ship / deliver"
curl -sf -X PUT "${BASE}/${ORDER_ID}/pay" -o /dev/null
curl -sf -X PUT "${BASE}/${ORDER_ID}/ship" -o /dev/null
curl -sf -X PUT "${BASE}/${ORDER_ID}/deliver" -o /dev/null
echo "ok: lifecycle"

STATUS="$(curl -sf "${BASE}/${ORDER_ID}" | python3 -c 'import sys,json; print(json.load(sys.stdin)["status"])')"
if [[ "${STATUS}" != "DELIVERED" ]]; then
  echo "error: expected DELIVERED, got ${STATUS}" >&2
  exit 1
fi

echo "==> smoke passed (${ORDER_ID} → DELIVERED)"
