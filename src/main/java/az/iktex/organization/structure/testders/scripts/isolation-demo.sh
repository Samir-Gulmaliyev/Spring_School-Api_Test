#!/usr/bin/env bash
set -euo pipefail

BASE="http://localhost:8080/test-demo/api/isolation"

echo "=== D1: Non-repeatable read (READ_COMMITTED vs REPEATABLE_READ) ==="
echo "During sleep, update an employee salary in department 1 via PUT /test-demo/api/employees/{id}"
curl -s "$BASE/departments/1/salary-report?isolation=READ_COMMITTED&delayMs=6000" &
PID1=$!
sleep 1
# İkinci sorğu ilə də paralel yoxlama:
curl -s "$BASE/departments/1/salary-report?isolation=READ_COMMITTED&delayMs=2000" &
PID2=$!
wait $PID1 $PID2
echo ""

curl -s "$BASE/departments/1/salary-report?isolation=REPEATABLE_READ&delayMs=4000" &
PID1=$!
wait $PID1
echo ""

echo "=== D2: Lost update (READ_COMMITTED vs REPEATABLE_READ) ==="
echo "Before READ_COMMITTED:"
curl -s http://localhost:8080/test-demo/api/employees/1
echo ""
curl -s -X POST "$BASE/employees/1/raise?amount=100&isolation=READ_COMMITTED&delayMs=4000" &
curl -s -X POST "$BASE/employees/1/raise?amount=100&isolation=READ_COMMITTED&delayMs=4000" &
wait
echo ""
echo "After READ_COMMITTED:"
curl -s http://localhost:8080/test-demo/api/employees/1
echo ""

curl -s -X POST "$BASE/employees/1/raise?amount=100&isolation=REPEATABLE_READ&delayMs=4000" &
curl -s -X POST "$BASE/employees/1/raise?amount=100&isolation=REPEATABLE_READ&delayMs=4000" &
wait
echo ""
echo "After REPEATABLE_READ:"
curl -s http://localhost:8080/test-demo/api/employees/1
echo ""

echo "=== D3: Write skew (REPEATABLE_READ vs SERIALIZABLE on course 1 with capacity=1) ==="
curl -s -X POST "$BASE/courses/1/enroll/1?isolation=REPEATABLE_READ&delayMs=4000" &
curl -s -X POST "$BASE/courses/1/enroll/2?isolation=REPEATABLE_READ&delayMs=4000" &
wait
echo ""

curl -s -X POST "$BASE/courses/1/enroll/3?isolation=SERIALIZABLE&delayMs=4000" &
curl -s -X POST "$BASE/courses/1/enroll/4?isolation=SERIALIZABLE&delayMs=4000" &
wait
echo ""