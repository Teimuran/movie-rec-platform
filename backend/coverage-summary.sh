#!/usr/bin/env bash
# Prints the overall instruction / branch / line coverage from the JaCoCo CSV
# report produced by `mvn test` (target/site/jacoco/jacoco.csv).
#
# Usage:  ./coverage-summary.sh [path/to/jacoco.csv]
set -euo pipefail

csv="${1:-target/site/jacoco/jacoco.csv}"

if [ ! -f "$csv" ]; then
  echo "JaCoCo report not found at '$csv' — run 'mvn test' first." >&2
  exit 1
fi

awk -F, '
NR > 1 {
  im += $4; ic += $5;
  bm += $6; bc += $7;
  lm += $8; lc += $9;
}
END {
  instr = (ic + im) > 0 ? 100 * ic / (ic + im) : 0;
  branch = (bc + bm) > 0 ? 100 * bc / (bc + bm) : 0;
  line = (lc + lm) > 0 ? 100 * lc / (lc + lm) : 0;
  printf "JaCoCo coverage: INSTRUCTION %.1f%% (%d/%d), BRANCH %.1f%% (%d/%d), LINE %.1f%% (%d/%d)\n",
    instr, ic, ic + im,
    branch, bc, bc + bm,
    line, lc, lc + lm;
}' "$csv"
