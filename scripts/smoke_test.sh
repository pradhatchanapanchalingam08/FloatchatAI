#!/usr/bin/env bash
# End-to-end smoke test against a RUNNING demo stack (docker compose --env-file .env.demo up -d).
# Usage: scripts/smoke_test.sh [base_url]     default http://localhost:8088
set -euo pipefail
BASE="${1:-http://localhost:8088}"
fail() { echo "FAIL: $*" >&2; exit 1; }
pass() { echo "PASS: $*"; }
json() { python3 -c "import sys,json; d=json.load(sys.stdin); print(eval(sys.argv[1], {'d': d}))" "$1"; }

echo "Waiting for $BASE ..."
for i in $(seq 1 60); do curl -fsS "$BASE/api/actuator/health" >/dev/null 2>&1 && break; sleep 3; [ "$i" = 60 ] && fail "backend not healthy"; done
pass "backend healthy"

code=$(curl -s -o /dev/null -w '%{http_code}' "$BASE/api/dashboard/stats"); [ "$code" = 401 ] || fail "anonymous access should be 401, got $code"
pass "anonymous request rejected (401)"

login() { curl -fsS -X POST "$BASE/api/auth/login" -H 'Content-Type: application/json' -d "{\"email\":\"$1\",\"password\":\"Password@123\"}" | json "d['token']"; }
ADMIN=$(login admin@floatchat.in); RES=$(login researcher@floatchat.in); STU=$(login student@floatchat.in)
pass "demo logins"

code=$(curl -s -o /dev/null -w '%{http_code}' -H "Authorization: Bearer $STU" "$BASE/api/admin/users"); [ "$code" = 403 ] || fail "student on admin API should be 403, got $code"
pass "role gating (student -> 403)"

n=$(curl -fsS -H "Authorization: Bearer $STU" "$BASE/api/dashboard/stats" | json "d['totalFloats']"); [ "$n" -ge 24 ] || fail "expected >=24 floats, got $n"
pass "dashboard shows $n floats"

n=$(curl -fsS -H "Authorization: Bearer $STU" "$BASE/api/analytics/explore?region=Arabian%20Sea" | json "len(d['monthly'])"); [ "$n" -ge 30 ] || fail "explore returned $n months"
pass "explorer filters work ($n months for Arabian Sea)"

ans=$(curl -fsS -X POST "$BASE/api/chat/query" -H "Authorization: Bearer $STU" -H 'Content-Type: application/json' \
      -d '{"message":"Compare Bay of Bengal temperatures between 2023 and 2025","language":"en"}')
[ "$(echo "$ans" | json "d['intent']")" = "compare_years" ] || fail "chat intent wrong: $ans"
echo "$ans" | json "d['insightText']" | grep -q "increased" || fail "chat insight should report warming"
pass "AI chat: $(echo "$ans" | json "d['insightText']")"

rid=$(curl -fsS -X POST "$BASE/api/reports/generate" -H "Authorization: Bearer $RES" -H 'Content-Type: application/json' \
      -d '{"title":"Smoke report","regionName":"Bay of Bengal"}' | json "d['id']")
curl -fsS -H "Authorization: Bearer $RES" "$BASE/api/reports/$rid/download" -o /tmp/floatchat-smoke.pdf
head -c 4 /tmp/floatchat-smoke.pdf | grep -q '%PDF' || fail "download is not a PDF"
code=$(curl -s -o /dev/null -w '%{http_code}' -H "Authorization: Bearer $STU" "$BASE/api/reports/$rid/download"); [ "$code" = 404 ] || fail "other user's report must be hidden (404), got $code"
pass "PDF report generated, downloaded, and access-controlled"

csv=$(mktemp); printf 'wmo_id,cycle,date,latitude,longitude,depth_m,temperature_c,salinity_psu\n9900001,1,2025-12-20,13.2,80.6,10,28.5,33.7\n9900001,1,2025-12-20,13.2,80.6,100,24.1,34.2\n9900001,2,2025-12-30,13.3,80.7,10,28.4,33.8\n' > "$csv"
up=$(curl -fsS -X POST "$BASE/api/admin/datasets/upload" -H "Authorization: Bearer $ADMIN" -F "file=@$csv" -F "name=smoke")
[ "$(echo "$up" | json "d['rowsImported']")" = 3 ] || fail "import failed: $up"
curl -fsS -H "Authorization: Bearer $STU" "$BASE/api/floats/9900001" | json "d['floatInfo']['regionName']" | grep -q "Chennai" || fail "imported float should auto-assign to the Chennai region"
did=$(echo "$up" | json "d['id']"); curl -fsS -X DELETE -H "Authorization: Bearer $ADMIN" "$BASE/api/admin/datasets/$did" >/dev/null
code=$(curl -s -o /dev/null -w '%{http_code}' -H "Authorization: Bearer $STU" "$BASE/api/floats/9900001"); [ "$code" = 404 ] || fail "deleted dataset's float should be gone, got $code"
pass "CSV import -> region auto-assignment -> delete"
echo "ALL SMOKE TESTS PASSED"
