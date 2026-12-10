import { useCallback, useEffect, useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  Film,
  LoaderCircle,
  Pencil,
  Save,
  Star,
  Trash2,
  X,
} from 'lucide-react';
import { ApiRequestError } from '../api/client';
import { trackingApi } from '../api/tracking';
import EmptyState from '../components/common/EmptyState';
import ErrorState from '../components/common/ErrorState';
import LoadingState from '../components/common/LoadingState';
import StatusBadge from '../components/common/StatusBadge';
import TmdbImage from '../components/media/TmdbImage';
import { STATUS_LABELS } from '../constants/catalog';
import type { MovieListStatus, UserMovieListResponse } from '../types/api';
import { formatDate } from '../utils/format';

type ListFilter = 'ALL' | MovieListStatus;

const FILTERS: { value: ListFilter; label: string }[] = [
  { value: 'ALL', label: 'Все' },
  { value: 'WATCHING_LATER', label: STATUS_LABELS.WATCHING_LATER },
  { value: 'WATCHED', label: STATUS_LABELS.WATCHED },
  { value: 'FAVORITE', label: STATUS_LABELS.FAVORITE },
];

const STATUS_OPTIONS: MovieListStatus[] = ['WATCHING_LATER', 'WATCHED', 'FAVORITE'];

export default function UserListsPage() {
  const [items, setItems] = useState<UserMovieListResponse[]>([]);
  const [filter, setFilter] = useState<ListFilter>('ALL');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [busyId, setBusyId] = useState<number | null>(null);
  const [editingId, setEditingId] = useState<number | null>(null);
  const [draftReview, setDraftReview] = useState('');

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      setItems(await trackingApi.lists());
    } catch (cause) {
      setError(
        cause instanceof ApiRequestError ? cause.message : 'Не удалось загрузить списки.',
      );
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void load();
  }, [load]);

  const counts = useMemo(() => {
    return {
      ALL: items.length,
      WATCHING_LATER: items.filter((item) => item.status === 'WATCHING_LATER').length,
      WATCHED: items.filter((item) => item.status === 'WATCHED').length,
      FAVORITE: items.filter((item) => item.status === 'FAVORITE').length,
    } satisfies Record<ListFilter, number>;
  }, [items]);

  const visible = filter === 'ALL' ? items : items.filter((item) => item.status === filter);

  const persist = async (
    item: UserMovieListResponse,
    overrides: { status?: MovieListStatus; rating?: number | null; review?: string | null },
  ) => {
    setBusyId(item.movieId);
    setError(null);
    try {
      const saved = await trackingApi.upsert({
        movieId: item.movieId,
        status: overrides.status ?? item.status,
        rating: overrides.rating !== undefined ? overrides.rating : item.userRating,
        review: overrides.review !== undefined ? overrides.review : item.review,
      });
      setItems((current) =>
        current.map((entry) => (entry.interactionId === saved.interactionId ? saved : entry)),
      );
    } catch (cause) {
      setError(
        cause instanceof ApiRequestError
          ? cause.message
          : 'Не удалось обновить запись. Попробуйте ещё раз.',
      );
    } finally {
      setBusyId(null);
    }
  };

  const remove = async (item: UserMovieListResponse) => {
    if (!window.confirm(`Удалить «${item.title}» из списков?`)) {
      return;
    }
    setBusyId(item.movieId);
    setError(null);
    try {
      await trackingApi.remove(item.movieId);
      setItems((current) => current.filter((entry) => entry.movieId !== item.movieId));
      if (editingId === item.movieId) {
        setEditingId(null);
      }
    } catch (cause) {
      setError(
        cause instanceof ApiRequestError ? cause.message : 'Не удалось удалить фильм.',
      );
    } finally {
      setBusyId(null);
    }
  };

  if (loading) {
    return (
      <div className="mx-auto max-w-7xl px-4 py-12 sm:px-6 lg:px-8">
        <LoadingState label="Загружаем ваши списки…" />
      </div>
    );
  }

  return (
    <div className="mx-auto max-w-7xl px-4 py-10 sm:px-6 lg:px-8">
      <div className="flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between">
        <div>
          <p className="eyebrow">Личное кино</p>
          <h1 className="mt-3 font-display text-4xl text-white sm:text-5xl">Мои списки</h1>
          <p className="mt-3 max-w-2xl text-sm leading-6 text-cinema-muted">
            Всё, что вы хотите посмотреть, уже посмотрели или особенно любите — с оценками и
            заметками.
          </p>
        </div>
        <Link to="/" className="btn-secondary">
          <Film className="h-4 w-4" />
          Найти фильм
        </Link>
      </div>

      <div className="scrollbar-thin mt-8 flex gap-2 overflow-x-auto pb-1">
        {FILTERS.map(({ value, label }) => (
          <button
            key={value}
            type="button"
            className={`inline-flex shrink-0 items-center gap-2 rounded-full border px-4 py-2 text-sm transition ${
              filter === value
                ? 'border-cinema-amber/50 bg-cinema-amber/15 text-amber-100'
                : 'border-white/10 bg-white/5 text-cinema-muted hover:text-white'
            }`}
            onClick={() => setFilter(value)}
          >
            {label}
            <span className="rounded-full bg-black/30 px-2 py-0.5 text-[11px]">
              {counts[value]}
            </span>
          </button>
        ))}
      </div>

      {error && (
        <div className="mt-4">
          <ErrorState message={error} onRetry={() => void load()} />
        </div>
      )}

      <div className="mt-6 space-y-3">
        {visible.length === 0 ? (
          <EmptyState
            title={filter === 'ALL' ? 'Списки пока пусты' : 'В этом списке пока пусто'}
            description="Откройте карточку фильма и добавьте его в «Буду смотреть», «Просмотрено» или «Любимое»."
            action={
              <Link to="/" className="btn-primary">
                Перейти к каталогу
              </Link>
            }
          />
        ) : (
          visible.map((item) => (
            <article
              key={item.interactionId}
              className="overflow-hidden rounded-3xl border border-white/10 bg-cinema-panel/70 p-4 sm:p-5"
            >
              <div className="flex flex-col gap-4 sm:flex-row">
                <Link
                  to={`/movies/${item.movieId}`}
                  className="mx-auto block h-40 w-28 shrink-0 overflow-hidden rounded-2xl border border-white/10 bg-cinema-soft sm:mx-0 sm:h-32 sm:w-24"
                >
                  <TmdbImage
                    src={item.posterUrl}
                    size="poster"
                    alt={`Постер фильма «${item.title}»`}
                    title={item.title}
                    className="h-full w-full"
                  />
                </Link>

                <div className="min-w-0 flex-1">
                  <div className="flex flex-wrap items-start justify-between gap-3">
                    <div>
                      <Link
                        to={`/movies/${item.movieId}`}
                        className="text-lg font-semibold text-white transition hover:text-cinema-amber"
                      >
                        {item.title}
                      </Link>
                      <p className="mt-1 text-xs text-cinema-muted">
                        {[item.originalTitle, item.releaseYear].filter(Boolean).join(' · ') ||
                          'Год не указан'}
                        {item.director ? ` · ${item.director}` : ''}
                      </p>
                    </div>
                    <StatusBadge status={item.status} userRating={item.userRating} />
                  </div>

                  <div className="mt-4 grid gap-3 sm:grid-cols-2">
                    <label className="text-xs text-cinema-muted">
                      Статус
                      <select
                        className="input-field mt-1.5 py-2 text-sm"
                        value={item.status}
                        disabled={busyId === item.movieId}
                        onChange={(event) =>
                          void persist(item, {
                            status: event.target.value as MovieListStatus,
                          })
                        }
                      >
                        {STATUS_OPTIONS.map((status) => (
                          <option key={status} value={status}>
                            {STATUS_LABELS[status]}
                          </option>
                        ))}
                      </select>
                    </label>
                    <label className="text-xs text-cinema-muted">
                      Моя оценка
                      <select
                        className="input-field mt-1.5 py-2 text-sm"
                        value={item.userRating ?? ''}
                        disabled={busyId === item.movieId}
                        onChange={(event) =>
                          void persist(item, {
                            rating: event.target.value ? Number(event.target.value) : null,
                          })
                        }
                      >
                        <option value="">Без оценки</option>
                        {Array.from({ length: 10 }, (_, index) => index + 1).map((value) => (
                          <option key={value} value={value}>
                            {value} / 10
                          </option>
                        ))}
                      </select>
                    </label>
                  </div>

                  {editingId === item.movieId ? (
                    <div className="mt-4">
                      <textarea
                        className="input-field min-h-24 resize-y"
                        maxLength={2000}
                        placeholder="Ваша заметка о фильме…"
                        value={draftReview}
                        onChange={(event) => setDraftReview(event.target.value)}
                      />
                      <div className="mt-2 flex gap-2">
                        <button
                          type="button"
                          className="btn-primary py-2"
                          disabled={busyId === item.movieId}
                          onClick={() => {
                            void persist(item, { review: draftReview.trim() || null }).then(() =>
                              setEditingId(null),
                            );
                          }}
                        >
                          {busyId === item.movieId ? (
                            <LoaderCircle className="h-4 w-4 animate-spin" />
                          ) : (
                            <Save className="h-4 w-4" />
                          )}
                          Сохранить
                        </button>
                        <button
                          type="button"
                          className="btn-ghost"
                          onClick={() => setEditingId(null)}
                        >
                          <X className="h-4 w-4" />
                          Отмена
                        </button>
                      </div>
                    </div>
                  ) : (
                    <div className="mt-4 flex flex-wrap items-start justify-between gap-3">
                      <p className="max-w-2xl text-sm leading-6 text-slate-300">
                        {item.review || 'Заметки пока нет.'}
                      </p>
                      <div className="flex items-center gap-1">
                        <button
                          type="button"
                          className="btn-ghost px-2"
                          onClick={() => {
                            setEditingId(item.movieId);
                            setDraftReview(item.review ?? '');
                          }}
                          aria-label={`Изменить заметку к фильму «${item.title}»`}
                        >
                          <Pencil className="h-4 w-4" />
                        </button>
                        <button
                          type="button"
                          className="rounded-xl px-2 py-2 text-rose-200 transition hover:bg-rose-400/10"
                          onClick={() => void remove(item)}
                          aria-label={`Удалить фильм «${item.title}» из списков`}
                          disabled={busyId === item.movieId}
                        >
                          <Trash2 className="h-4 w-4" />
                        </button>
                      </div>
                    </div>
                  )}

                  <p className="mt-3 flex items-center gap-2 text-[11px] text-cinema-muted">
                    <Star className="h-3 w-3 text-cinema-amber" />
                    Обновлено {formatDate(item.updatedAt)}
                  </p>
                </div>
              </div>
            </article>
          ))
        )}
      </div>
    </div>
  );
}
