import { useCallback, useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { ArrowLeft, CalendarDays, Clapperboard, UserRound } from 'lucide-react';
import { ApiRequestError } from '../api/client';
import { catalogApi } from '../api/catalog';
import EmptyState from '../components/common/EmptyState';
import ErrorState from '../components/common/ErrorState';
import LoadingState from '../components/common/LoadingState';
import MovieCard from '../components/catalog/MovieCard';
import TmdbImage from '../components/media/TmdbImage';
import { useAuth } from '../context/AuthContext';
import type { PersonDetails, PersonMovie } from '../types/api';
import { formatDate, formatDepartment } from '../utils/format';

export default function PersonPage() {
  const { id } = useParams<{ id: string }>();
  const { isAuthenticated } = useAuth();
  const personId = Number(id);

  const [person, setPerson] = useState<PersonDetails | null>(null);
  const [filmography, setFilmography] = useState<PersonMovie[]>([]);
  const [loading, setLoading] = useState(true);
  const [filmsLoading, setFilmsLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [filmsError, setFilmsError] = useState<string | null>(null);

  const loadPerson = useCallback(async () => {
    if (!Number.isFinite(personId)) {
      setError('Некорректный идентификатор персоны.');
      setLoading(false);
      return;
    }
    setLoading(true);
    setError(null);
    try {
      setPerson(await catalogApi.person(personId));
    } catch (cause) {
      setError(
        cause instanceof ApiRequestError ? cause.message : 'Не удалось загрузить профиль.',
      );
      setPerson(null);
    } finally {
      setLoading(false);
    }
  }, [personId]);

  const loadFilms = useCallback(async () => {
    if (!Number.isFinite(personId)) {
      setFilmsLoading(false);
      return;
    }
    setFilmsLoading(true);
    setFilmsError(null);
    try {
      setFilmography(await catalogApi.personMovies(personId));
    } catch (cause) {
      setFilmsError(
        cause instanceof ApiRequestError
          ? cause.message
          : 'Не удалось загрузить фильмографию.',
      );
    } finally {
      setFilmsLoading(false);
    }
  }, [personId]);

  useEffect(() => {
    void loadPerson();
  }, [loadPerson]);

  useEffect(() => {
    void loadFilms();
  }, [loadFilms, isAuthenticated]);

  if (loading) {
    return (
      <div className="mx-auto max-w-7xl px-4 py-12 sm:px-6 lg:px-8">
        <LoadingState label="Загружаем профиль персоны…" />
      </div>
    );
  }

  if (error || !person) {
    return (
      <div className="mx-auto max-w-4xl px-4 py-16 sm:px-6 lg:px-8">
        <ErrorState message={error ?? 'Персона не найдена.'} onRetry={() => void loadPerson()} />
        <div className="mt-6 text-center">
          <Link to="/" className="btn-secondary">
            <ArrowLeft className="h-4 w-4" />
            На главную
          </Link>
        </div>
      </div>
    );
  }

  return (
    <div className="pb-20">
      <section className="border-b border-white/5 bg-[radial-gradient(circle_at_15%_0%,rgba(138,180,255,.12),transparent_30%)]">
        <div className="mx-auto max-w-7xl px-4 py-10 sm:px-6 lg:px-8">
          <Link to="/" className="btn-ghost -ml-2 mb-8">
            <ArrowLeft className="h-4 w-4" />
            На главную
          </Link>

          <div className="grid gap-8 lg:grid-cols-[300px_1fr] lg:items-start">
            <div className="mx-auto w-64 overflow-hidden rounded-3xl border border-white/10 bg-cinema-soft shadow-2xl sm:w-72 lg:mx-0 lg:w-full">
              <div className="aspect-[3/4]">
                <TmdbImage
                  path={person.photoUrl?.split('/').slice(-2).join('/') ?? null}
                  src={person.photoUrl}
                  size="profileLarge"
                  alt={`Фото: ${person.name}`}
                  title={person.name}
                  eager
                />
              </div>
            </div>

            <div>
              <p className="eyebrow">Человек за кадром</p>
              <h1 className="mt-3 font-display text-4xl text-white sm:text-6xl">{person.name}</h1>
              <div className="mt-4 flex flex-wrap gap-3 text-sm text-cinema-muted">
                <span className="inline-flex items-center gap-2 rounded-full border border-white/10 bg-white/5 px-3 py-1.5">
                  <Clapperboard className="h-4 w-4 text-cinema-amber" />
                  {formatDepartment(person.knownForDepartment)}
                </span>
                <span className="inline-flex items-center gap-2 rounded-full border border-white/10 bg-white/5 px-3 py-1.5">
                  <CalendarDays className="h-4 w-4 text-cinema-amber" />
                  {person.birthday ? formatDate(person.birthday) : 'Дата рождения неизвестна'}
                </span>
                <span className="inline-flex items-center gap-2 rounded-full border border-white/10 bg-white/5 px-3 py-1.5">
                  <UserRound className="h-4 w-4 text-cinema-amber" />
                  {filmography.length} проектов
                </span>
              </div>
              <p className="mt-6 max-w-3xl whitespace-pre-line text-sm leading-7 text-slate-300 sm:text-base">
                {person.biography || 'Биография пока недоступна.'}
              </p>
            </div>
          </div>
        </div>
      </section>

      <div className="mx-auto max-w-7xl space-y-14 px-4 pt-10 sm:px-6 lg:px-8">
        {person.topMovies.length > 0 && (
          <section>
            <p className="eyebrow">Избранное</p>
            <h2 className="section-title mt-2">Главные работы</h2>
            <div className="mt-5 grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
              {person.topMovies.map((movie) => (
                <Link
                  key={movie.id}
                  to={`/movies/${movie.id}`}
                  className="flex items-center justify-between gap-4 rounded-2xl border border-white/10 bg-white/[0.03] p-4 transition hover:border-cinema-amber/30 hover:bg-white/[0.06]"
                >
                  <div className="min-w-0">
                    <p className="truncate text-sm font-medium text-white">{movie.title}</p>
                    <p className="mt-1 text-xs text-cinema-muted">
                      {movie.releaseYear ?? 'Год не указан'} · {movie.role}
                    </p>
                  </div>
                  <ArrowLeft className="h-4 w-4 rotate-180 text-cinema-amber" />
                </Link>
              ))}
            </div>
          </section>
        )}

        <section>
          <p className="eyebrow">Фильмография</p>
          <h2 className="section-title mt-2">Полная фильмография</h2>
          <p className="mt-2 max-w-2xl text-sm leading-6 text-cinema-muted">
            Отметки «Просмотрено», «Буду смотреть» и «Любимое» показывают, как фильмы
            связаны с вашими списками.
          </p>

          {filmsLoading ? (
            <div className="mt-6">
              <LoadingState label="Загружаем фильмографию…" />
            </div>
          ) : filmsError ? (
            <div className="mt-6">
              <ErrorState message={filmsError} onRetry={() => void loadFilms()} />
            </div>
          ) : filmography.length === 0 ? (
            <div className="mt-6">
              <EmptyState
                title="Фильмография пока пуста"
                description="Для этой персоны ещё нет фильмов в локальном каталоге."
              />
            </div>
          ) : (
            <div className="mt-6 grid grid-cols-2 gap-4 sm:grid-cols-3 lg:grid-cols-5">
              {filmography.map((movie) => (
                <MovieCard
                  key={`${movie.id}-${movie.role}`}
                  movie={movie}
                  role={movie.role}
                  userStatus={movie.userStatus ?? null}
                  userRating={movie.userRating ?? null}
                />
              ))}
            </div>
          )}
        </section>
      </div>
    </div>
  );
}
