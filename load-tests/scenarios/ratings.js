// Сценарий: оценки, личные списки и отзывы (требует JWT).
// Endpoints:
//   POST /users/me/lists            — upsert оценки/статуса («Просмотрено» и т.п.)
//   GET  /users/me/lists            — список с фильтром по статусу
//   PUT  /users/me/onboarding-genres— холодный старт: любимые жанры
//   POST /movies/{id}/reviews       — публичная рецензия
//   GET  /movies/{id}/reviews       — чтение рецензий
// Requirement: p95 времени отклика чтения < 150 мс; доля ошибок < 0.5%.
// Каждый VU использует собственного пользователя, поэтому уникальный индекс
// (user_id, movie_id) не даёт ложных 409/500.
import { sleep, check } from 'k6';
import { vuOptions, THINK_TIME, READ_THRESHOLD, ERROR_THRESHOLD } from '../config.js';
import * as api from '../lib/http.js';
import { buildUserPool, userForVU } from '../lib/auth.js';
import { MOVIE_IDS } from '../lib/data.js';
import { makeSummary } from '../lib/summary.js';

export const options = {
  ...vuOptions(0.6),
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
  const movieId = MOVIE_IDS[(__VU + __ITER) % MOVIE_IDS.length];

  const upsert = api.postJson('/api/v1/users/me/lists', {
    movieId,
    status: 'WATCHED',
    rating: 8,
    review: 'Сильное кино, пересматриваю регулярно.',
  }, { kind: 'write', auth: user.token });
  check(upsert, { 'list upsert 2xx': (r) => r.status === 200 || r.status === 201 });

  api.get('/api/v1/users/me/lists', { kind: 'read', auth: user.token });
  api.get('/api/v1/users/me/lists?status=WATCHED', { kind: 'read', auth: user.token });

  api.putJson('/api/v1/users/me/onboarding-genres', {
    preferredGenres: ['драма', 'фантастика', 'боевик'],
  }, { kind: 'write', auth: user.token });

  const review = api.postJson(`/api/v1/movies/${movieId}/reviews`, {
    content: 'Рецензия: мощное кино с сильной драматургией, рекомендую.',
    rating: 9,
  }, { kind: 'write', auth: user.token });
  check(review, { 'review created': (r) => r.status === 200 || r.status === 201 });

  api.get(`/api/v1/movies/${movieId}/reviews`, { kind: 'read' });

  sleep(THINK_TIME);
}

export const handleSummary = makeSummary('ratings');
