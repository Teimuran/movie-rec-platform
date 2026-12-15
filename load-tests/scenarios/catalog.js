// Сценарий: каталог (чтение из кэша L1 Caffeine / БД PostgreSQL).
// Endpoints: /movies/top, /movies/{id}, /movies/{id}/credits, /movies/{id}/images,
//            /collections/{id}, /persons/{id}, /persons/{id}/movies
// Requirement: p95 времени отклика чтения < 150 мс (Выработка требований.md, §4).
import { sleep } from 'k6';
import { vuOptions, THINK_TIME, READ_THRESHOLD, ERROR_THRESHOLD } from '../config.js';
import * as api from '../lib/http.js';
import { MOVIE_IDS, COLLECTION_IDS, PERSON_IDS, pick } from '../lib/data.js';
import { makeSummary } from '../lib/summary.js';

export const options = {
  ...vuOptions(1),
  discardResponseBodies: true,
  thresholds: {
    ...READ_THRESHOLD,
    ...ERROR_THRESHOLD,
  },
};

export default function () {
  api.get('/api/v1/movies/top?limit=20');
  api.get(`/api/v1/movies/${pick(MOVIE_IDS)}`);
  api.get(`/api/v1/movies/${pick(MOVIE_IDS)}/credits`);
  api.get(`/api/v1/movies/${pick(MOVIE_IDS)}/images`);
  api.get(`/api/v1/collections/${pick(COLLECTION_IDS)}`);
  api.get(`/api/v1/persons/${pick(PERSON_IDS)}`);
  api.get(`/api/v1/persons/${pick(PERSON_IDS)}/movies`);
  sleep(THINK_TIME);
}

export const handleSummary = makeSummary('catalog');
