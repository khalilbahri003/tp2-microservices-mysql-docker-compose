#!/usr/bin/env bash
set -euo pipefail
BASE_CUSTOMER="${BASE_CUSTOMER:-http://localhost:8081}"
BASE_ACCOUNT="${BASE_ACCOUNT:-http://localhost:8082}"
BASE_TRANSACTION="${BASE_TRANSACTION:-http://localhost:8083}"
BASE_NOTIFICATION="${BASE_NOTIFICATION:-http://localhost:8084}"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
wait_for() {
  local url="$1" name="$2"
  for _ in $(seq 1 90); do
    if curl -fsS --connect-timeout 1 "$url" >/dev/null 2>&1; then
      echo "READY: $name"
      return 0
    fi
    sleep 1
  done
  echo "Service indisponible après 90 secondes: $name ($url)" >&2
  exit 1
}
request() {
  local expected="$1" label="$2" output="$3"; shift 3
  local status
  status="$(curl -sS -o "$output" -w '%{http_code}' "$@")"
  if [[ "$status" != "$expected" ]]; then
    echo "FAIL: $label — attendu HTTP $expected, reçu $status" >&2
    cat "$output" >&2 || true
    exit 1
  fi
  echo "PASS: $label (HTTP $status)"
}
json_field() { python3 -c 'import json,sys; v=json.load(sys.stdin); print(v[sys.argv[1]])' "$1" < "$2"; }
assert_balance() {
  python3 - "$1" "$2" <<'PY'
import json,sys
from decimal import Decimal
value=Decimal(str(json.load(open(sys.argv[1]))['balance']))
expected=Decimal(sys.argv[2])
if value != expected:
    print(f"Balance invalide: {value}, attendu: {expected}",file=sys.stderr)
    raise SystemExit(1)
PY
}
wait_for "$BASE_CUSTOMER/api/customers" "Customer Service"
wait_for "$BASE_ACCOUNT/api/accounts" "Account Service"
wait_for "$BASE_TRANSACTION/api/transactions" "Transaction Service"
wait_for "$BASE_NOTIFICATION/api/notifications" "Notification Service"
STAMP="$(date +%s)$$"
request 201 'Créer un client' "$TMP/customer.json" -X POST "$BASE_CUSTOMER/api/customers" -H 'Content-Type: application/json' -d "{\"firstName\":\"TP2\",\"lastName\":\"Demo\",\"email\":\"tp2-${STAMP}@example.com\",\"phone\":\"22123456\"}"
CUSTOMER_ID="$(json_field id "$TMP/customer.json")"
request 201 'Créer le compte source (solde 1000)' "$TMP/source.json" -X POST "$BASE_ACCOUNT/api/accounts" -H 'Content-Type: application/json' -d "{\"accountNumber\":\"TP2-SRC-${STAMP}\",\"customerId\":${CUSTOMER_ID},\"balance\":1000}"
SOURCE_ID="$(json_field id "$TMP/source.json")"
request 201 'Créer le compte destination (solde 200)' "$TMP/destination.json" -X POST "$BASE_ACCOUNT/api/accounts" -H 'Content-Type: application/json' -d "{\"accountNumber\":\"TP2-DST-${STAMP}\",\"customerId\":${CUSTOMER_ID},\"balance\":200}"
DESTINATION_ID="$(json_field id "$TMP/destination.json")"
request 201 'Effectuer le virement de 250' "$TMP/transfer.json" -X POST "$BASE_TRANSACTION/api/transactions/transfer" -H 'Content-Type: application/json' -d "{\"sourceAccountId\":${SOURCE_ID},\"destinationAccountId\":${DESTINATION_ID},\"amount\":250}"
if [[ "$(json_field status "$TMP/transfer.json")" != "COMPLETED" ]]; then echo 'FAIL: transaction non terminée' >&2; cat "$TMP/transfer.json" >&2; exit 1; fi
request 200 'Consulter le compte source' "$TMP/source-after.json" "$BASE_ACCOUNT/api/accounts/${SOURCE_ID}"
assert_balance "$TMP/source-after.json" 750
request 200 'Consulter le compte destination' "$TMP/destination-after.json" "$BASE_ACCOUNT/api/accounts/${DESTINATION_ID}"
assert_balance "$TMP/destination-after.json" 450
echo 'PASS: soldes attendus : source=750, destination=450'
request 200 'Historique des transactions du compte source' "$TMP/history.json" "$BASE_TRANSACTION/api/transactions/account/${SOURCE_ID}"
request 200 'Notifications du client' "$TMP/notifications.json" "$BASE_NOTIFICATION/api/notifications/customer/${CUSTOMER_ID}"
python3 - "$TMP/notifications.json" <<'PY'
import json,sys
items=json.load(open(sys.argv[1]))
if not items:
 print('Aucune notification reçue',file=sys.stderr); raise SystemExit(1)
PY
echo 'PASS: notifications présentes'
status="$(curl -sS -o "$TMP/insufficient.json" -w '%{http_code}' -X POST "$BASE_TRANSACTION/api/transactions/transfer" -H 'Content-Type: application/json' -d "{\"sourceAccountId\":${SOURCE_ID},\"destinationAccountId\":${DESTINATION_ID},\"amount\":10000}")"
if [[ "$status" != 409 && "$status" != 422 ]]; then echo "FAIL: virement sans provision attendu HTTP 409/422, reçu $status" >&2; cat "$TMP/insufficient.json" >&2; exit 1; fi
echo "PASS: virement sans provision refusé (HTTP $status)"
echo 'Scénario TP2 terminé avec succès.'
