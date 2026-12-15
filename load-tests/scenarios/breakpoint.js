// Сценарий: поиск точки отказа (breakpoint / ramp-to-failure).
//
// В отличие от пороговых сценариев (catalog/search/...) этот прогон НЕ проверяет
// соответствие НФТ, а ищет нагрузку, на которой сервис начинает сбоить:
// run-breakpoint.sh запускает его несколько раз с возрастающим VUS
// (по умолчанию 20 → 40 → 80 → 120 → 160 VU) и складывает отчёты в
// `results/breakpoint-<VUS>.json`. aggregate-results.py находит первый уровень,
// где p95 превышает лимит чтения (< 150 мс) или появляются ошибки, и выводит
// его как строку «точка отказа» (INFO).
//
// ВАЖНО: порогов (thresholds) здесь намеренно нет. Провал этого прогона —
// ожидаемый результат, поэтому он не является гейтом пайплайна.
import { sleep } from 'k6';
import { vuOptions, VUS, THINK_TIME } from '../config.js';
import * as api from '../lib/http.js';
import { MOVIE_IDS, pick } from '../lib/data.js';
import { makeSummary } from '../lib/summary.js';

export const options = {
  ...vuOptions(1),
  discardResponseBodies: true,
};

export default function () {
  api.get('/api/v1/movies/top?limit=20');
  api.get(`/api/v1/movies/${pick(MOVIE_IDS)}`);
  api.get(`/api/v1/movies/${pick(MOVIE_IDS)}/credits`);
  sleep(THINK_TIME);
}

// Каждый уровень пишет свой отчёт: breakpoint-20.json, breakpoint-40.json, ...
export const handleSummary = makeSummary(`breakpoint-${VUS}`);
