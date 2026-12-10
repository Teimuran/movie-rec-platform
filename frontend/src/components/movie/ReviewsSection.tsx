import { useCallback, useEffect, useState } from 'react';
import type { FormEvent } from 'react';
import { Link } from 'react-router-dom';
import { LoaderCircle, MessageCircle, Send, Star } from 'lucide-react';
import { ApiRequestError } from '../../api/client';
import { catalogApi } from '../../api/catalog';
import type { MovieReview } from '../../types/api';
import { formatDate } from '../../utils/format';
import EmptyState from '../common/EmptyState';
import ErrorState from '../common/ErrorState';
import LoadingState from '../common/LoadingState';

export default function ReviewsSection({
  movieId,
  isAuthenticated,
}: {
  movieId: number;
  isAuthenticated: boolean;
}) {
  const [reviews, setReviews] = useState<MovieReview[]>([]);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState<string | null>(null);
  const [content, setContent] = useState('');
  const [rating, setRating] = useState<number | null>(null);
  const [sending, setSending] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);

  const load = useCallback(async () => {
    setLoading(true);
    setLoadError(null);
    try {
      setReviews(await catalogApi.reviews(movieId));
    } catch (cause) {
      setLoadError(
        cause instanceof ApiRequestError ? cause.message : 'Не удалось загрузить отзывы.',
      );
    } finally {
      setLoading(false);
    }
  }, [movieId]);

  useEffect(() => {
    void load();
  }, [load]);

  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (!content.trim()) {
      setFormError('Напишите текст отзыва.');
      return;
    }
    setSending(true);
    setFormError(null);
    try {
      await catalogApi.createReview(movieId, { content: content.trim(), rating });
      setContent('');
      setRating(null);
      await load();
    } catch (cause) {
      setFormError(
        cause instanceof ApiRequestError
          ? cause.message
          : 'Не удалось отправить отзыв. Попробуйте ещё раз.',
      );
    } finally {
      setSending(false);
    }
  };

  return (
    <section className="space-y-5">
      <div className="flex items-end justify-between gap-4">
        <div>
          <p className="eyebrow">Сообщество</p>
          <h2 className="section-title mt-2">Отзывы зрителей</h2>
        </div>
        <span className="rounded-full border border-white/10 bg-white/5 px-3 py-1.5 text-xs text-cinema-muted">
          {reviews.length} {reviews.length === 1 ? 'отзыв' : 'отзывов'}
        </span>
      </div>

      {isAuthenticated ? (
        <form
          className="rounded-3xl border border-white/10 bg-cinema-panel/70 p-5 sm:p-6"
          onSubmit={submit}
        >
          <label className="block">
            <span className="text-sm font-medium text-slate-200">Ваш отзыв</span>
            <textarea
              className="input-field mt-2 min-h-28 resize-y"
              maxLength={4000}
              placeholder="Поделитесь впечатлениями о фильме…"
              value={content}
              onChange={(event) => setContent(event.target.value)}
            />
          </label>
          <div className="mt-4 flex flex-wrap items-center justify-between gap-4">
            <div className="flex flex-wrap items-center gap-1.5">
              <span className="mr-1 text-xs text-cinema-muted">Оценка:</span>
              {Array.from({ length: 10 }, (_, index) => index + 1).map((value) => (
                <button
                  key={value}
                  type="button"
                  aria-label={`Оценка ${value} из 10`}
                  aria-pressed={rating === value}
                  className={`grid h-8 w-8 place-items-center rounded-lg border text-xs transition ${
                    rating !== null && value <= rating
                      ? 'border-cinema-amber/50 bg-cinema-amber/20 text-amber-100'
                      : 'border-white/10 bg-white/5 text-cinema-muted hover:border-white/25'
                  }`}
                  onClick={() => setRating(rating === value ? null : value)}
                >
                  {value}
                </button>
              ))}
            </div>
            <button type="submit" className="btn-primary" disabled={sending}>
              {sending ? <LoaderCircle className="h-4 w-4 animate-spin" /> : <Send className="h-4 w-4" />}
              Отправить отзыв
            </button>
          </div>
          {formError && (
            <p role="alert" className="mt-3 text-sm text-rose-200">
              {formError}
            </p>
          )}
        </form>
      ) : (
        <div className="flex flex-col items-start justify-between gap-4 rounded-2xl border border-white/10 bg-white/[0.03] p-5 sm:flex-row sm:items-center">
          <p className="flex items-center gap-3 text-sm text-cinema-muted">
            <MessageCircle className="h-5 w-5 text-cinema-amber" />
            Войдите, чтобы оставить отзыв и оценку.
          </p>
          <Link to="/login" className="btn-secondary">
            Войти
          </Link>
        </div>
      )}

      {loading ? (
        <LoadingState label="Загружаем отзывы…" />
      ) : loadError ? (
        <ErrorState message={loadError} onRetry={() => void load()} />
      ) : reviews.length === 0 ? (
        <EmptyState
          title="Отзывов пока нет"
          description="Станьте первым, кто поделится впечатлением об этом фильме."
        />
      ) : (
        <div className="space-y-3">
          {reviews.map((review) => (
            <article
              key={review.id}
              className="rounded-2xl border border-white/10 bg-white/[0.03] p-5"
            >
              <div className="flex flex-wrap items-start justify-between gap-3">
                <div className="flex items-center gap-3">
                  <span className="grid h-10 w-10 place-items-center rounded-full border border-cinema-amber/25 bg-cinema-amber/10 text-sm font-semibold text-cinema-amber">
                    {review.authorNickname.slice(0, 1).toUpperCase()}
                  </span>
                  <div>
                    <p className="text-sm font-medium text-white">{review.authorNickname}</p>
                    <p className="text-xs text-cinema-muted">{formatDate(review.createdAt)}</p>
                  </div>
                </div>
                {review.rating != null && (
                  <span className="inline-flex items-center gap-1 rounded-full border border-cinema-amber/25 bg-cinema-amber/10 px-2.5 py-1 text-xs text-amber-100">
                    <Star className="h-3 w-3 fill-current" />
                    {review.rating}/10
                  </span>
                )}
              </div>
              <p className="mt-4 whitespace-pre-line text-sm leading-7 text-slate-300">
                {review.content}
              </p>
            </article>
          ))}
        </div>
      )}
    </section>
  );
}
