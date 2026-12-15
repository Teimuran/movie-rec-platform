// Сценарий: персональные рекомендации (требует JWT).
// Endpoint: GET /movies/recommendations?limit=...
// Requirement: p95 времени отклика чтения < 150 мс; доля ошибок < 0.5%.
// Рекомендатель полностью локальный (PostgreSQL, без внешних HTTP-вызовов).
import { sleep, check } from 'k6';
import { vuOptions, THINK_TIME, READ_THRESHOLD, ERROR_THRESHOLD } from '../config.js';
import * as api from '../lib/http.js';
import { buildUserPool, userForVU } from '../lib/auth.js';
import { makeSummary } from '../lib/summary.js';

export const options = {
  ...vuOptions(0.5),
  // NOTE: no discardResponseBodies here — setup() reads accessToken from the
  // registration response body.
  thresholds: {
    ...READ_THRESHOLD,
    ...ERROR_THRESHOLD,
  },
};

export function setup() {
  return { users: buildUserPool(options.vus + 2) };
}

export default function (data) {
  const user = userForVU(data.users);
  const res = api.get('/api/v1/movies/recommendations?limit=20', {
    kind: 'read',
    auth: user.token,
  });
  check(res, { 'recommendations ok': (r) => r.status === 200 });
  sleep(THINK_TIME);
}

export const handleSummary = makeSummary('recommendations');
