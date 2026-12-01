#!/usr/bin/env bash
# Smoke verify: API health + FE origin proxy + list endpoint.
# Prerequisites: `docker compose up --build` (db, api, web).
set -euo pipefail

API_BASE="${API_BASE:-http://localhost:8080}"
WEB_BASE="${WEB_BASE:-http://localhost:8081}"

fail() {
  echo "VERIFY FAIL: $*" >&2
  exit 1
}

check() {
  local name="$1" url="$2" expect="${3:-200}"
  local code
  code=$(curl -s -o /dev/null -w "%{http_code}" "$url" || echo "000")
  if [[ "$code" != "$expect" ]]; then
    fail "$name → HTTP $code (expected $expect) — $url"
  fi
  echo "OK  $name ($code) $url"
}

echo "=== Empik catalog smoke verify ==="
check "api health"       "$API_BASE/api/health"
check "web→api health"   "$WEB_BASE/api/health"
check "web shell"        "$WEB_BASE/"
check "api products"     "$API_BASE/api/products?size=1"
check "web→api products" "$WEB_BASE/api/products?size=1"

echo "=== VERIFY PASS ==="
echo "Open list UI: $WEB_BASE/products"
echo "Open form UI: $WEB_BASE/products/new"
