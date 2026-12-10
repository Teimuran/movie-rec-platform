import type { DeckSource, MovieListStatus } from '../types/api';

export const ONBOARDING_GENRES = [
  'фантастика',
  'драма',
  'триллер',
  'приключения',
  'криминал',
  'боевик',
  'комедия',
  'фэнтези',
  'детектив',
  'история',
  'биографии',
  'мелодрама',
  'вестерн',
  'военный',
] as const;

export const STATUS_LABELS: Record<MovieListStatus, string> = {
  WATCHED: 'Просмотрено',
  WATCHING_LATER: 'Буду смотреть',
  FAVORITE: 'Любимое',
};

export const DECK_SOURCE_LABELS: Record<DeckSource, string> = {
  ALGORITHMIC: 'Умный подбор по вкусам группы',
  COLLECTION: 'Готовая франшиза',
  TOP_RATED: 'Топ-250 / Шедевры',
};

export interface FranchiseShortcut {
  id: number;
  name: string;
  description: string;
  accent: string;
}

export const FRANCHISES: FranchiseShortcut[] = [
  {
    id: 263,
    name: 'Трилогия Тёмного рыцаря',
    description: 'Бэтмен, Джокер и легенда Готэма',
    accent: 'from-amber-400/25 to-slate-900',
  },
  {
    id: 119,
    name: 'Властелин колец',
    description: 'Путь Фродо к Огненной Горе',
    accent: 'from-emerald-400/20 to-slate-900',
  },
  {
    id: 726871,
    name: 'Дюна',
    description: 'Песок, спайс и пророчество',
    accent: 'from-orange-400/25 to-slate-900',
  },
  {
    id: 2344,
    name: 'Матрица',
    description: 'Нео, Тринити и красная таблетка',
    accent: 'from-cyan-400/20 to-slate-900',
  },
  {
    id: 230,
    name: 'Крёстный отец',
    description: 'Семья, власть и цена верности',
    accent: 'from-rose-400/20 to-slate-900',
  },
  {
    id: 87096,
    name: 'Аватар',
    description: 'Пандора, на’ви и новый дом',
    accent: 'from-sky-400/20 to-slate-900',
  },
];

export const QUICK_SEARCH_CHIPS = ['Интерстеллар', 'Нолан', 'Дюна', 'Властелин колец'];
