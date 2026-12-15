#!/usr/bin/env bash
# Runs every k6 scenario sequentially against a locally started backend.
#
# Each scenario writes its own JSON/text report into $K6_SUMMARY_DIR (consumed by
# aggregate-results.py). Threshold failures do NOT abort the loop — the overall
# verdict is computed from the collected reports.
#
# Usage:  VUS=30 DURATION=2m ./run-scenarios.sh [all|catalog,search,...]
set -u

SCENARIO_SELECT="${1:-all}"
VUS="${VUS:-30}"
DURATION="${DURATION:-2m}"
THINK_TIME="${THINK_TIME:-1}"
BASE_URL="${BASE_URL:-http://localhost:8080}"
K6_SUMMARY_DIR="${K6_SUMMARY_DIR:-load-tests/results}"
SCENARIO_DIR="$(cd "$(dirname "$0")" && pwd)/scenarios"

mkdir -p "${K6_SUMMARY_DIR}"

ALL_SCENARIOS=(catalog search recommendations auth ratings)
if [ "${SCENARIO_SELECT}" = "all" ]; then
  SCENARIOS=("${ALL_SCENARIOS[@]}")
else
  IFS=',' read -r -a SCENARIOS <<< "${SCENARIO_SELECT}"
fi

echo "k6 load test: vus=${VUS} duration=${DURATION} think_time=${THINK_TIME}s base_url=${BASE_URL}"
echo "scenarios: ${SCENARIOS[*]}"

for scenario in "${SCENARIOS[@]}"; do
  script="${SCENARIO_DIR}/${scenario}.js"
  if [ ! -f "${script}" ]; then
    echo "::warning::Unknown scenario '${scenario}' — skipping"
    continue
  fi
  {
    echo "::group::k6 scenario: ${scenario} (vus=${VUS}, duration=${DURATION})"
    k6 run \
      --no-color \
      -e BASE_URL="${BASE_URL}" \
      -e VUS="${VUS}" \
      -e DURATION="${DURATION}" \
      -e THINK_TIME="${THINK_TIME}" \
      -e K6_SUMMARY_DIR="${K6_SUMMARY_DIR}" \
      "${script}"
    code=$?
    echo "scenario '${scenario}' k6 exit code: ${code} (0 = thresholds satisfied)"
    echo "::endgroup::"
  }
done

# Never fail here: aggregate-results.py decides pass/fail from the reports.
exit 0
