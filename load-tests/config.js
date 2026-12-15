// Shared k6 configuration for the movie-rec-platform load tests.
//
// Every non-functional limit is taken verbatim from "Выработка требований.md"
// (section 4 — НФТ) so k6 thresholds can never drift from the specification:
//   * Read API (cache / DB) response time  p95 < 150 ms
//   * External search proxy response time  p95 < 800 ms
//   * Availability SLA 99.5%              -> error rate < 0.5%
//
// Capacity baseline from the same document (section 2):
//   * 10 000 DAU, 2 sessions/day, 15 requests/session
//   * average 3.47 req/s, peak 15.6 req/s, local vote bursts 40-50 req/s

export const REQUIREMENTS = Object.freeze({
  // §4 — НФТ
  readP95Ms: 150,
  searchP95Ms: 800,
  slaPercent: 99.5,
  maxErrorRate: 0.005, // 100% - 99.5% SLA
  // §2 — Capacity Planning Baseline
  dau: 10000,
  sessionsPerUser: 2,
  requestsPerSession: 15,
  avgRps: 3.47,
  peakRps: 15.6,
  burstRpsMax: 50,
});

function envStr(name, fallback) {
  const value = __ENV[name];
  return value === undefined || value === '' ? fallback : value;
}

function envNum(name, fallback) {
  const value = Number(__ENV[name]);
  return Number.isFinite(value) && value > 0 ? value : fallback;
}

// BASE_URL is the backend root; in CI the backend runs on localhost:8080.
export const BASE_URL = envStr('BASE_URL', 'http://localhost:8080');

// Global VU budget (workflow_dispatch input `vus`) and run duration (`duration`).
export const VUS = Math.round(envNum('VUS', 30));
export const DURATION = envStr('DURATION', '2m');

// Pause between iterations, in seconds. Simulates human think time between full
// browse / action cycles and keeps the closed-model RPS inside the documented
// burst band (~40-50 req/s, Выработка требований.md §2). Without it, 30 VUs
// hammering a Caffeine-cached catalog produce ~200 req/s — 4x above the burst.
export const THINK_TIME = envNum('THINK_TIME', 5);

// Closed-model executor options. `factor` scales the global VU budget for a
// scenario: write-heavy scenarios (BCrypt cost 12 registration) run with fewer
// VUs so a single 2-vCPU GitHub runner is not saturated by password hashing.
export function vuOptions(factor = 1) {
  return {
    vus: Math.max(1, Math.round(VUS * factor)),
    duration: DURATION,
    // Provisioning load-test users in setup() needs a little headroom.
    setupTimeout: '3m',
    // k6's default summary only computes p(90)/p(95); request p(99) too so the
    // CI report table can display it.
    summaryTrendStats: ['avg', 'min', 'med', 'max', 'p(90)', 'p(95)', 'p(99)'],
  };
}

// Thresholds (strictly the specified limits, applied to custom metrics so the
// per-check numbers are available in the JSON summary for the CI report table).
export const READ_THRESHOLD = {
  http_read_duration: [`p(95)<${REQUIREMENTS.readP95Ms}`],
};

export const SEARCH_THRESHOLD = {
  http_search_duration: [`p(95)<${REQUIREMENTS.searchP95Ms}`],
};

export const ERROR_THRESHOLD = {
  http_error_rate: [`rate<${REQUIREMENTS.maxErrorRate}`],
};
