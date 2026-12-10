import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Bookmark, Check, Heart, LoaderCircle, Star, Trash2 } from 'lucide-react';
import { ApiRequestError } from '../../api/client';
import { trackingApi } from '../../api/tracking';
import { STATUS_LABELS } from '../../constants/catalog';
import type { MovieListStatus, UserMovieListResponse } from '../../types/api';

const STATUS_OPTIONS: { value: MovieListStatus; icon: typeof Check }[] = [
  { value: 'WATCHING_LATER', icon: Bookmark },
  { value: 'WATCHED', icon: Check },
  { value: 'FAVORITE', icon: Heart },
];

export default function TrackingPanel({
  movieId,
  interaction,
  isAuthenticated,
  onChanged,
}: {
  movieId: number;
  interaction: UserMovieListResponse | null;
  isAuthenticated: boolean;
  onChanged: (interaction: UserMovieListResponse | null) => void;
}) {
  const [status, setStatus] = useState<MovieListStatus | null>(interaction?.status ?? null);
  const [rating, setRating] = useState<number | null>(interaction?.userRating ?? null);
  const [review, setReview] = useState(interaction?.review ?? '');
  const [saving, setSaving] = useState(false);
  const [message, setMessage] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    setStatus(interaction?.status ?? null);
    setRating(interaction?.userRating ?? null);
    setReview(interaction?.review ?? '');
  }, [interaction]);

  if (!isAuthenticated) {
    return (
      <div className="rounded-2xl border border-white/10 bg-white/[0.03] p-5">
        <p className="text-sm text-cinema-muted">
          Войдите, чтобы добавить фильм в «Буду смотреть», «Просмотрено» или «Любимое».
        </p>
        <Link to="/login" className="btn-primary mt-4">
          Войти в аккаунт
        </Link>
      </div>
    );
  }

  const persist = async (
    nextStatus: MovieListStatus,
    nextRating: number | null,
    nextReview: string,
  ) => {
    setSaving(true);
    setMessage(null);
    setError(null);
    try {
      const saved = await trackingApi.upsert({
        movieId,
        status: nextStatus,
        rating: nextRating,
        review: nextReview.trim() || null,
      });
      setStatus(saved.status);
      setRating(saved.userRating);
      setReview(saved.review ?? '');
      onChanged(saved);
      setMessage('Сохранено в ваших списках');
    } catch (cause) {
      setError(
        cause instanceof ApiRequestError
          ? cause.message
          : 'Не удалось сохранить изменения. Попробуйте ещё раз.',
      );
    } finally {
      setSaving(false);
    }
  };

  const chooseStatus = (nextStatus: MovieListStatus) => {
    setStatus(nextStatus);
    void persist(nextStatus, rating, review);
  };

  const chooseRating = (value: number) => {
    const nextStatus = status ?? 'WATCHED';
    setStatus(nextStatus);
    setRating(value);
    void persist(nextStatus, value, review);
  };

  const remove = async () => {
    setSaving(true);
    setMessage(null);
    setError(null);
    try {
      await trackingApi.remove(movieId);
      setStatus(null);
      setRating(null);
      setReview('');
      onChanged(null);
      setMessage('Фильм удалён из ваших списков');
    } catch (cause) {
      setError(
        cause instanceof ApiRequestError
          ? cause.message
          : 'Не удалось удалить фильм из списков.',
      );
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="rounded-3xl border border-white/10 bg-cinema-panel/80 p-5 shadow-xl sm:p-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <p className="eyebrow">Мой трекинг</p>
          <h2 className="mt-1 text-xl font-semibold text-white">Добавить в список</h2>
        </div>
        {status && (
          <span className="rounded-full border border-cinema-amber/30 bg-cinema-amber/10 px-3 py-1 text-xs text-amber-100">
            {STATUS_LABELS[status]}
            {rating ? ` · ★ ${rating}/10` : ''}
          </span>
        )}
      </div>

      <div className="mt-5 flex flex-wrap gap-2">
        {STATUS_OPTIONS.map(({ value, icon: Icon }) => (
          <button
            key={value}
            type="button"
            className={`inline-flex items-center gap-2 rounded-xl border px-3.5 py-2 text-sm transition ${
              status === value
                ? 'border-cinema-amber/60 bg-cinema-amber/15 text-amber-100'
                : 'border-white/10 bg-white/5 text-cinema-muted hover:border-white/25 hover:text-white'
            }`}
            onClick={() => chooseStatus(value)}
            disabled={saving}
          >
            <Icon className="h-4 w-4" />
            {STATUS_LABELS[value]}
          </button>
        ))}
        {status && (
          <button
            type="button"
            className="inline-flex items-center gap-2 rounded-xl border border-rose-400/20 bg-rose-400/10 px-3.5 py-2 text-sm text-rose-100 transition hover:bg-rose-400/15"
            onClick={remove}
            disabled={saving}
          >
            <Trash2 className="h-4 w-4" />
            Удалить
          </button>
        )}
      </div>

      <div className="mt-6">
        <p className="text-sm font-medium text-slate-200">Моя оценка</p>
        <div className="mt-2 flex flex-wrap gap-1.5">
          {Array.from({ length: 10 }, (_, index) => index + 1).map((value) => (
            <button
              key={value}
              type="button"
              aria-label={`Оценка ${value} из 10`}
              aria-pressed={rating === value}
              className={`grid h-9 w-9 place-items-center rounded-lg border text-xs font-semibold transition ${
                rating !== null && value <= rating
                  ? 'border-cinema-amber/50 bg-cinema-amber/20 text-amber-100'
                  : 'border-white/10 bg-white/5 text-cinema-muted hover:border-white/25 hover:text-white'
              }`}
              onClick={() => chooseRating(value)}
              disabled={saving}
            >
              {value === rating ? <Star className="h-3.5 w-3.5 fill-current" /> : value}
            </button>
          ))}
        </div>
      </div>

      <label className="mt-6 block">
        <span className="text-sm font-medium text-slate-200">Личная заметка или отзыв</span>
        <textarea
          className="input-field mt-2 min-h-24 resize-y"
          maxLength={2000}
          placeholder="Что запомнилось? Кому стоит посмотреть этот фильм?"
          value={review}
          onChange={(event) => setReview(event.target.value)}
        />
      </label>

      <div className="mt-4 flex flex-wrap items-center gap-3">
        <button
          type="button"
          className="btn-primary"
          onClick={() => void persist(status ?? 'WATCHED', rating, review)}
          disabled={saving}
        >
          {saving && <LoaderCircle className="h-4 w-4 animate-spin" />}
          Сохранить заметку
        </button>
        {message && <span className="text-xs text-emerald-200">{message}</span>}
      </div>
      {error && (
        <p role="alert" className="mt-3 text-sm text-rose-200">
          {error}
        </p>
      )}
    </div>
  );
}
