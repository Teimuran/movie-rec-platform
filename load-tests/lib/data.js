// Deterministic identifiers from the offline seed catalog.
//
// The backend seeds backend/src/main/resources/seed/catalog-ru.json (30 movies)
// and persons-ru.json (30 people) on first start, so all endpoints work with no
// TMDB / Kinopoisk API keys. These ids are used verbatim by the scenarios.
export const MOVIE_IDS = [
  157336, 27205, 155, 272, 49026, 120, 121, 122, 603, 604,
  605, 438631, 693134, 238, 240, 872585, 374720, 577922, 329865, 335984,
  680, 68718, 16869, 550, 13, 497, 98, 597, 19995, 76600,
];

export const COLLECTION_IDS = [119, 230, 263, 2344, 87096, 726871];

export const PERSON_IDS = [
  525, 10297, 1813, 6193, 947, 137427, 10865, 138, 7467, 1776,
  3894, 2524, 2037, 6384, 2975, 530, 109, 1327, 110, 1190668,
];

// Mix of exact titles, partial titles and genre words to exercise both the
// PostgreSQL websearch_to_tsquery path and the ILIKE safety net.
export const SEARCH_QUERIES = [
  'матрица',
  'властелин',
  'интерстеллар',
  'крёстный',
  'дюна',
  'джанго',
  'оппенгеймер',
  'форрест',
  'аватар',
  'тёмный',
  'фантастика',
  'драма',
  'боевик',
  'приключения',
];

export const GENRES = ['драма', 'фантастика', 'боевик', 'триллер', 'комедия'];

export function pick(items) {
  return items[Math.floor(Math.random() * items.length)];
}
