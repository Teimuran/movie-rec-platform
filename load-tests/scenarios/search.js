// Сценарий: поиск и фильтры каталога.
// Endpoint: /movies/search?query=...&page=0&size=...
// Requirement: p95 времени отклика внешнего поиска с проксированием < 800 мс
// (Выработка требований.md, §4). В офлайн-режиме (без TMDB/KP ключей) сервер
// отвечает из локального полнотекстового индекса PostgreSQL, поэтому фактическое
// время существенно ниже лимита.
import { sleep } from 'k6';
import { vuOptions, THINK_TIME, SEARCH_THRESHOLD, ERROR_THRESHOLD } from '../config.js';
import * as api from '../lib/http.js';
import { SEARCH_QUERIES, pick } from '../lib/data.js';
import { makeSummary } from '../lib/summary.js';

export const options = {
  ...vuOptions(0.6),
  discardResponseBodies: true,
  thresholds: {
    ...SEARCH_THRESHOLD,
    ...ERROR_THRESHOLD,
  },
};

export default function () {
  const query = pick(SEARCH_QUERIES);
  api.get(`/api/v1/movies/search?query=${encodeURIComponent(query)}&page=0&size=20`, { kind: 'search' });
  api.get(`/api/v1/movies/search?query=${encodeURIComponent(pick(SEARCH_QUERIES))}&page=0&size=10`, { kind: 'search' });
  sleep(THINK_TIME);
}

export const handleSummary = makeSummary('search');
