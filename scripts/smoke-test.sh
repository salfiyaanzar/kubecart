#!/usr/bin/env bash
set -euo pipefail

gateway="${GATEWAY_URL:-http://localhost:8080}"

command -v jq >/dev/null || { echo "jq is required" >&2; exit 1; }

call() {
  local expected=$1 method=$2 path=$3 body=${4:-}
  local args=(-sS -X "$method" -H 'Content-Type: application/json' -w '\n%{http_code}')
  if [[ -n $body ]]; then
    args+=(--data "$body")
  fi

  local response status
  response=$(curl "${args[@]}" "$gateway$path")
  status=${response##*$'\n'}
  response=${response%$'\n'*}

  if [[ $status != "$expected" ]]; then
    echo "FAIL $method $path: expected $expected, got $status: $response" >&2
    exit 1
  fi
  echo "ok   $method $path -> $status" >&2
  printf '%s' "$response"
}

email="smoke-$(date +%s)@example.com"

user_id=$(call 201 POST /api/users "{\"email\": \"$email\", \"name\": \"Smoke Test\"}" | jq -r .id)
product_id=$(call 201 POST /api/products '{"name": "Mechanical keyboard", "price": 49.90, "stock": 5}' | jq -r .id)

call 201 POST /api/orders \
  "{\"userId\": $user_id, \"items\": [{\"productId\": $product_id, \"quantity\": 2}]}" | jq .

call 200 GET "/api/products/$product_id" | jq -e '.stock == 3' >/dev/null
call 409 POST /api/orders \
  "{\"userId\": $user_id, \"items\": [{\"productId\": $product_id, \"quantity\": 10}]}" >/dev/null
call 422 POST /api/orders \
  "{\"userId\": 999999, \"items\": [{\"productId\": $product_id, \"quantity\": 1}]}" >/dev/null
call 200 GET "/api/orders?userId=$user_id" | jq -e 'length == 1' >/dev/null

echo "Smoke test passed"
