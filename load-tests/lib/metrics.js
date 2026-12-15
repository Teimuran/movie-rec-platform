// Custom k6 metrics.
//
// The built-in http_req_duration is aggregated globally, which is useless for a
// test that mixes reads, writes and authentication. These per-class Trends give
// exact p95/p99 numbers in the JSON summary, so the CI report can compare each
// class against the limit from "Выработка требований.md".
import { Trend, Rate } from 'k6/metrics';

// Read = cache / DB reads (p95 target < 150 ms).
export const readDuration = new Trend('http_read_duration', true);
// Search = /movies/search (p95 target < 800 ms, external-proxy limit).
export const searchDuration = new Trend('http_search_duration', true);
// Write = list upsert / review / onboarding (no dedicated NFR latency).
export const writeDuration = new Trend('http_write_duration', true);
// Auth = register / login (no dedicated NFR latency, tracked for visibility).
export const authDuration = new Trend('http_auth_duration', true);
// Any non-2xx/3xx HTTP response or transport error (SLA 99.5% -> rate < 0.5%).
export const errorRate = new Rate('http_error_rate');

export function track(kind, res) {
  if (!res || res.timings === undefined) {
    return res;
  }
  const duration = res.timings.duration;
  switch (kind) {
    case 'search':
      searchDuration.add(duration);
      break;
    case 'write':
      writeDuration.add(duration);
      break;
    case 'auth':
      authDuration.add(duration);
      break;
    default:
      readDuration.add(duration);
      break;
  }
  errorRate.add(!(res.status >= 200 && res.status < 400));
  return res;
}
