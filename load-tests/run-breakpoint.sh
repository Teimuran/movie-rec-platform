#!/usr/bin/env bash
# Ramp-to-failure: runs the read workload at increasing VU levels to locate the
# point of failure — the load at which read p95 crosses the NFR limit (< 150 ms)
# or errors appear (SLA 99.5% -> error rate >= 0.5%).
#
# Each level writes results/breakpoint-<VUS>.json; aggregate-results.py reads
# them and prints the knee as an INFO row. This run is informational: it never
# fails the job (k6 is invoked without thresholds).
#
# Usage:  BREAKPOINT_VUS=20,40,80,120,160 ./run-breakpoint.sh
set -u

BASE_URL="${BASE_URL:-http://localhost:8080}"
K6_SUMMARY_DIR="${K6_SUMMARY_DIR:-load-tests/results}"
BREAKPOINT_VUS="${BREAKPOINT_VUS:-20,40,80,120,160}"
BREAKPOINT_DURATION="${BREAKPOINT_DURATION:-30s}"
BREAKPOINT_THINK_TIME="${BREAKPOINT_THINK_TIME:-1}"
SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"

mkdir -p "${K6_SUMMARY_DIR}"

IFS=',' read -r -a LEVELS <<< "${BREAKPOINT_VUS}"

echo "k6 breakpoint: levels=[${BREAKPOINT_VUS}] duration=${BREAKPOINT_DURATION} think_time=${BREAKPOINT_THINK_TIME}s base_url=${BASE_URL}"

for vu in "${LEVELS[@]}"; do
  {
    echo "::group::k6 breakpoint level: ${vu} VU"
    k6 run \
      --no-color \
      -e BASE_URL="${BASE_URL}" \
      -e VUS="${vu}" \
      -e DURATION="${BREAKPOINT_DURATION}" \
      -e THINK_TIME="${BREAKPOINT_THINK_TIME}" \
      -e K6_SUMMARY_DIR="${K6_SUMMARY_DIR}" \
      "${SCRIPT_DIR}/scenarios/breakpoint.js"
    echo "level ${vu} VU k6 exit code: $? (non-zero expected once the service degrades)"
    echo "::endgroup::"
  }
done

# Informational run: the verdict is computed by aggregate-results.py, never here.
exit 0
