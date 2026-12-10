import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  ArrowRight,
  Clapperboard,
  Search,
  Sparkles,
  Trophy,
  UsersRound,
  X,
} from 'lucide-react';
import { ApiRequestError } from '../api/client';
import { catalogApi } from '../api/catalog';
import { recommendationApi } from '../api/recommendations';
import { trackingApi } from '../api/tracking';
import MovieCard from '../components/catalog/MovieCard';
import EmptyState from '../components/common/EmptyState';
import ErrorState from '../components/common/ErrorState';
import LoadingState from '../components/common/LoadingState';
import SectionHeading from '../components/common/SectionHeading';
import GenreOnboardingModal from '../components/onboarding/GenreOnboardingModal';
import { useAuth } from '../context/AuthContext';
import { FRANCHISES, QUICK_SEARCH_CHIPS } from '../constants/catalog';
import type {
  MovieSummary,
  PagedResponse,
  RecommendationResponse,
} from '../types/api';

export default function HomePage() {
  const { isAuthenticated, user } = useAuth();

  const [topMovies, setTopMovies] = useState<MovieSummary[]>([]);
  const [topLoading, setTopLoading] = useState(true);
  const [topError, setTopError] = useState<string | null>(null);

  const [recommendations, setRecommendations] = useState<RecommendationResponse | null>(null);
  const [recsLoading, setRecsLoading] = useState(false);
  const [recsError, setRecsError] = useState<string | null>(null);

  const [searchInput, setSearchInput] = useState('');
  const [searchQuery, setSearchQuery] = useState('');
  const [searchResults, setSearchResults] = useState<PagedResponse<MovieSummary> | null>(null);
  const [searching, setSearching] = useState(false);
  const [searchError, setSearchError] = useState<string | null>(null);

  const [onboardingOpen, setOnboardingOpen] = useState(false);

  const loadTop = useCallback(async () => {
    setTopLoading(true);
    setTopError(null);
    try {
      setTopMovies(await catalogApi.top(20));
    } catch (cause) {
      setTopError(
        cause instanceof ApiRequestError
          ? cause.message
          : 'Не удалось загрузить подборку шедевров.',
      );
    } finally {
      setTopLoading(false);
    }
  }, []);

  const loadRecommendations = useCallback(async () => {
    if (!isAuthenticated) {
      setRecommendations(null);
      return;
    }
    setRecsLoading(true);
    setRecsError(null);
    try {
      setRecommendations(await recommendationApi.get(12));
    } catch (cause) {
      setRecsError(
        cause instanceof ApiRequestError
          ? cause.message
          : 'Не удалось загрузить персональные рекомендации.',
      );
    } finally {
      setRecsLoading(false);
    }
  }, [isAuthenticated]);

  useEffect(() => {
    void loadTop();
  }, [loadTop]);

  useEffect(() => {
    void loadRecommendations();
  }, [loadRecommendations]);

  useEffect(() => {
    if (!isAuthenticated) {
      return;
    }
    let active = true;
    trackingApi
      .getGenres()
      .then((response) => {
        if (active && response.preferredGenres.length === 0) {
          setOnboardingOpen(true);
        }
      })
      .catch(() => {
        // Genre onboarding remains available through the explicit button.
      });
    return () => {
      active = false;
    };
  }, [isAuthenticated]);

  useEffect(() => {
    const timer = window.setTimeout(() => setSearchQuery(searchInput.trim()), 350);
    return () => window.clearTimeout(timer);
  }, [searchInput]);

  useEffect(() => {
    if (!searchQuery) {
      setSearchResults(null);
      setSearchError(null);
      return;
    }
    let active = true;
    setSearching(true);
    setSearchError(null);
    catalogApi
      .search(searchQuery, 0, 20)
      .then((response) => {
        if (active) {
          setSearchResults(response);
        }
      })
      .catch((cause) => {
        if (active) {
          setSearchError(
            cause instanceof ApiRequestError
              ? cause.message
              : 'Поиск временно недоступен. Попробуйте ещё раз.',
          );
        }
      })
      .finally(() => {
        if (active) {
          setSearching(false);
        }
      });
    return () => {
      active = false;
    };
  }, [searchQuery]);

  const submitSearch = (value: string) => {
    setSearchInput(value);
    setSearchQuery(value.trim());
  };

  return (
    <div className="pb-20">
      <section className="relative overflow-hidden border-b border-white/5">
        <div className="absolute inset-0 bg-[radial-gradient(circle_at_18%_5%,rgba(245,185,66,.16),transparent_30%),radial-gradient(circle_at_88%_10%,rgba(138,180,255,.12),transparent_26%)]" />
        <div className="relative mx-auto max-w-7xl px-4 pb-14 pt-14 sm:px-6 sm:pt-20 lg:px-8 lg:pb-20">
          <div className="max-w-4xl">
            <p className="eyebrow inline-flex items-center gap-2">
              <Clapperboard className="h-4 w-4" />
              КиноСовет
            </p>
            <h1 className="mt-5 max-w-3xl font-display text-4xl leading-[1.08] text-white sm:text-6xl">
              Вечер кино начинается <span className="text-cinema-amber">здесь</span>
            </h1>
            <p className="mt-5 max-w-2xl text-base leading-7 text-cinema-muted sm:text-lg">
              {isAuthenticated && user
                ? `Здравствуйте, ${user.nickname}. Найдите фильм под ваше настроение или соберите комнату для всей компании.`
                : 'Личные рекомендации, списки просмотра и совместный выбор фильма в компании — в одном месте.'}
            </p>
            <div className="mt-8 flex flex-wrap gap-3">
              <Link to={isAuthenticated ? '/rooms' : '/register'} className="btn-primary">
                <UsersRound className="h-4 w-4" />
                {isAuthenticated ? 'Собрать комнату' : 'Начать с КиноСоветом'}
              </Link>
              <a href="#top-rated" className="btn-secondary">
                <Trophy className="h-4 w-4" />
                Смотреть Top-250
              </a>
            </div>
          </div>

          <div className="mt-10 max-w-4xl">
            <form
              className="flex flex-col gap-3 rounded-2xl border border-white/10 bg-cinema-panel/80 p-3 shadow-2xl backdrop-blur sm:flex-row sm:items-center"
              onSubmit={(event) => {
                event.preventDefault();
                submitSearch(searchInput);
              }}
            >
              <div className="flex flex-1 items-center gap-3 px-2">
                <Search className="h-5 w-5 shrink-0 text-cinema-amber" />
                <input
                  className="w-full bg-transparent py-2 text-sm text-white placeholder:text-slate-500 focus:outline-none"
                  placeholder="Фильм, режиссёр или актёр — например, «Интерстеллар»"
                  value={searchInput}
                  onChange={(event) => setSearchInput(event.target.value)}
                  aria-label="Поиск фильмов"
                />
                {searchInput && (
                  <button
                    type="button"
                    className="rounded-lg p-1.5 text-cinema-muted hover:bg-white/5 hover:text-white"
                    onClick={() => submitSearch('')}
                    aria-label="Очистить поиск"
                  >
                    <X className="h-4 w-4" />
                  </button>
                )}
              </div>
              <button type="submit" className="btn-primary sm:px-6">
                Найти
              </button>
            </form>
            <div className="mt-3 flex flex-wrap items-center gap-2 text-xs text-cinema-muted">
              <span>Быстрый поиск:</span>
              {QUICK_SEARCH_CHIPS.map((chip) => (
                <button
                  key={chip}
                  type="button"
                  className="rounded-full border border-white/10 bg-white/5 px-3 py-1.5 transition hover:border-cinema-amber/40 hover:text-white"
                  onClick={() => submitSearch(chip)}
                >
                  {chip}
                </button>
              ))}
            </div>
          </div>
        </div>
      </section>

      <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
        {searchQuery && (
          <section className="pt-12" aria-live="polite">
            <SectionHeading
              eyebrow="Поиск"
              title={`Результаты по запросу «${searchQuery}»`}
              description={
                searchResults
                  ? `Найдено фильмов: ${searchResults.totalElements}`
                  : 'Ищем по названию, режиссёру и актёрам…'
              }
              action={
                <button type="button" className="btn-ghost" onClick={() => submitSearch('')}>
                  <X className="h-4 w-4" />
                  Сбросить
                </button>
              }
            />
            {searching ? (
              <LoadingState label="Ищем фильмы в каталоге…" />
            ) : searchError ? (
              <ErrorState message={searchError} onRetry={() => submitSearch(searchQuery)} />
            ) : searchResults && searchResults.content.length > 0 ? (
              <div className="grid grid-cols-2 gap-4 sm:grid-cols-3 lg:grid-cols-5">
                {searchResults.content.map((movie) => (
                  <MovieCard key={movie.id} movie={movie} />
                ))}
              </div>
            ) : (
              <EmptyState
                title="Ничего не нашлось"
                description="Попробуйте изменить запрос или посмотрите подборку шедевров ниже."
              />
            )}
          </section>
        )}

        <section className="pt-14">
          <SectionHeading
            eyebrow={isAuthenticated ? 'Персонально для вас' : 'Ваш вкус'}
            title="Рекомендации на вечер"
            description={
              isAuthenticated
                ? 'Детерминированный гибридный подбор по жанрам, режиссёрам, актёрам и рейтингу.'
                : 'Войдите, чтобы получить персональные рекомендации и сохранить фильмы в списки.'
            }
            action={
              isAuthenticated ? (
                <button
                  type="button"
                  className="btn-secondary"
                  onClick={() => setOnboardingOpen(true)}
                >
                  <Sparkles className="h-4 w-4" />
                  Настроить любимые жанры
                </button>
              ) : (
                <Link to="/login" className="btn-secondary">
                  Войти
                </Link>
              )
            }
          />

          {!isAuthenticated ? (
            <div className="grid gap-4 rounded-3xl border border-white/10 bg-gradient-to-br from-cinema-amber/10 to-white/[0.02] p-6 sm:grid-cols-[1fr_auto] sm:items-center sm:p-8">
              <div>
                <p className="text-lg font-semibold text-white">Рекомендации станут точнее</p>
                <p className="mt-2 max-w-2xl text-sm leading-6 text-cinema-muted">
                  Выберите любимые жанры, отметьте несколько фильмов — и КиноСовет начнёт
                  объяснять, почему каждый фильм подходит именно вам.
                </p>
              </div>
              <Link to="/register" className="btn-primary justify-self-start sm:justify-self-end">
                Создать аккаунт
                <ArrowRight className="h-4 w-4" />
              </Link>
            </div>
          ) : recsLoading ? (
            <LoadingState label="Составляем персональную подборку…" />
          ) : recsError ? (
            <ErrorState message={recsError} onRetry={() => void loadRecommendations()} />
          ) : recommendations && recommendations.recommendations.length > 0 ? (
            <>
              {recommendations.coldStart && (
                <div className="mb-4 flex flex-col gap-3 rounded-2xl border border-cinema-ice/20 bg-cinema-ice/[0.07] px-4 py-3 text-sm text-blue-100 sm:flex-row sm:items-center sm:justify-between">
                  <p className="flex items-center gap-2">
                    <Sparkles className="h-4 w-4 text-cinema-ice" />
                    Это стартовая подборка. Выберите любимые жанры, чтобы рекомендации стали
                    точнее.
                  </p>
                  <button
                    type="button"
                    className="btn-ghost shrink-0 text-blue-100"
                    onClick={() => setOnboardingOpen(true)}
                  >
                    Выбрать жанры
                  </button>
                </div>
              )}
              <div className="grid grid-cols-2 gap-4 sm:grid-cols-3 lg:grid-cols-4">
                {recommendations.recommendations.map((movie) => (
                  <MovieCard
                    key={movie.id}
                    movie={movie}
                    matchScore={movie.matchScore}
                    matchReason={movie.matchReason}
                    coldStartBadge={recommendations.coldStart}
                  />
                ))}
              </div>
            </>
          ) : (
            <EmptyState
              title="Пока нечего рекомендовать"
              description="Добавьте несколько фильмов в списки или выберите любимые жанры — подборка появится здесь."
              action={
                <button
                  type="button"
                  className="btn-primary"
                  onClick={() => setOnboardingOpen(true)}
                >
                  Выбрать любимые жанры
                </button>
              }
            />
          )}
        </section>

        <section id="top-rated" className="scroll-mt-24 pt-16">
          <SectionHeading
            eyebrow="Топ-250 / Шедевры"
            title="Кино, проверенное временем"
            description="Высокие оценки, сильные истории и фильмы, которые стоит обсудить после просмотра."
            action={
              <span className="inline-flex items-center gap-2 rounded-full border border-cinema-amber/25 bg-cinema-amber/10 px-3 py-2 text-xs text-amber-100">
                <Trophy className="h-4 w-4" />
                Рейтинг ≥ 8.0
              </span>
            }
          />
          {topLoading ? (
            <LoadingState label="Загружаем шедевры…" />
          ) : topError ? (
            <ErrorState message={topError} onRetry={() => void loadTop()} />
          ) : topMovies.length > 0 ? (
            <div className="grid grid-cols-2 gap-4 sm:grid-cols-3 lg:grid-cols-5">
              {topMovies.slice(0, 10).map((movie) => (
                <MovieCard key={movie.id} movie={movie} />
              ))}
            </div>
          ) : (
            <EmptyState
              title="Каталог пока пуст"
              description="Как только появятся фильмы, лучшие из них окажутся здесь."
            />
          )}
        </section>

        <section id="franchises" className="scroll-mt-24 pt-16">
          <SectionHeading
            eyebrow="Киновселенные"
            title="Франшизы для большого вечера"
            description="Соберите друзей и выберите лучший фильм из знакомой вселенной."
            action={
              <Link to="/rooms" className="btn-secondary">
                <UsersRound className="h-4 w-4" />
                Все комнаты
              </Link>
            }
          />
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
            {FRANCHISES.map((franchise) => (
              <Link
                key={franchise.id}
                to={`/collections/${franchise.id}`}
                className={`group relative overflow-hidden rounded-3xl border border-white/10 bg-gradient-to-br ${franchise.accent} p-6 transition hover:-translate-y-1 hover:border-cinema-amber/35`}
              >
                <div className="absolute -right-10 -top-10 h-32 w-32 rounded-full bg-white/10 blur-2xl transition group-hover:bg-cinema-amber/25" />
                <p className="text-[11px] uppercase tracking-[0.2em] text-white/50">Франшиза</p>
                <h3 className="mt-2 text-xl font-semibold text-white">{franchise.name}</h3>
                <p className="mt-2 text-sm text-white/60">{franchise.description}</p>
                <span className="mt-6 inline-flex items-center gap-2 text-sm font-medium text-cinema-amber">
                  Смотреть подборку
                  <ArrowRight className="h-4 w-4 transition group-hover:translate-x-1" />
                </span>
              </Link>
            ))}
          </div>
        </section>

        {isAuthenticated && (
          <section className="pt-16">
            <div className="flex flex-col items-start justify-between gap-5 rounded-3xl border border-white/10 bg-gradient-to-br from-white/[0.06] to-transparent p-6 sm:flex-row sm:items-center sm:p-8">
              <div>
                <p className="eyebrow">Личный кабинет</p>
                <h2 className="mt-2 text-2xl font-semibold text-white">Ваши списки всегда под рукой</h2>
                <p className="mt-2 max-w-xl text-sm leading-6 text-cinema-muted">
                  «Буду смотреть», «Просмотрено» и «Любимое» — с оценками, заметками и быстрым
                  переходом к фильму.
                </p>
              </div>
              <Link to="/lists" className="btn-primary">
                Открыть мои списки
                <ArrowRight className="h-4 w-4" />
              </Link>
            </div>
          </section>
        )}
      </div>

      <GenreOnboardingModal
        open={onboardingOpen}
        onClose={() => setOnboardingOpen(false)}
        onSaved={() => {
          setOnboardingOpen(false);
          void loadRecommendations();
        }}
      />
    </div>
  );
}
