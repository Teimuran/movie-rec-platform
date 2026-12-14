import { useCallback, useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { ArrowLeft, CalendarDays, Film, ShieldAlert, Star, Users } from 'lucide-react';
import { ApiRequestError } from '../api/client';
import { catalogApi } from '../api/catalog';
import { trackingApi } from '../api/tracking';
import BackdropGalleryLightbox from '../components/media/BackdropGalleryLightbox';
import TmdbImage from '../components/media/TmdbImage';
import { YoutubeTrailer, YoutubeTrailerModal } from '../components/media/YoutubeTrailer';
import ErrorState from '../components/common/ErrorState';
import LoadingState from '../components/common/LoadingState';
import CreditsSection from '../components/movie/CreditsSection';
import ReviewsSection from '../components/movie/ReviewsSection';
import TrackingPanel from '../components/movie/TrackingPanel';
import { useAuth } from '../context/AuthContext';
import type {
  MovieCredits,
  MovieDetails,
  MovieImages,
  UserMovieListResponse,
} from '../types/api';
import { formatRating } from '../utils/format';

export default function MovieDetailPage() {
  const { id } = useParams<{ id: string }>();
  const { isAuthenticated } = useAuth();
  const movieId = Number(id);

  const [movie, setMovie] = useState<MovieDetails | null>(null);
  const [images, setImages] = useState<MovieImages | null>(null);
  const [credits, setCredits] = useState<MovieCredits | null>(null);
  const [interaction, setInteraction] = useState<UserMovieListResponse | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(async () => {
    if (!Number.isFinite(movieId)) {
      setError('Некорректный идентификатор фильма.');
      setLoading(false);
      return;
    }
    setLoading(true);
    setError(null);
    try {
      const data = await catalogApi.movie(movieId);
      setMovie(data);
    } catch (cause) {
      setError(
        cause instanceof ApiRequestError ? cause.message : 'Не удалось загрузить фильм.',
      );
      setMovie(null);
    } finally {
      setLoading(false);
    }

    catalogApi
      .images(movieId)
      .then(setImages)
      .catch(() => setImages(null));
    catalogApi
      .credits(movieId)
      .then(setCredits)
      .catch(() => setCredits(null));
  }, [movieId]);

  useEffect(() => {
    void load();
  }, [load]);

  useEffect(() => {
    if (!isAuthenticated || !Number.isFinite(movieId)) {
      setInteraction(null);
      return;
    }
    let active = true;
    trackingApi
      .lists()
      .then((items) => {
        if (active) {
          setInteraction(items.find((item) => item.movieId === movieId) ?? null);
        }
      })
      .catch(() => {
        if (active) {
          setInteraction(null);
        }
      });
    return () => {
      active = false;
    };
  }, [isAuthenticated, movieId]);

  if (loading) {
    return (
      <div className="mx-auto max-w-7xl px-4 py-12 sm:px-6 lg:px-8">
        <LoadingState label="Загружаем карточку фильма…" />
      </div>
    );
  }

  if (error || !movie) {
    return (
      <div className="mx-auto max-w-4xl px-4 py-16 sm:px-6 lg:px-8">
        <ErrorState message={error ?? 'Фильм не найден.'} onRetry={() => void load()} />
        <div className="mt-6 text-center">
          <Link to="/" className="btn-secondary">
            <ArrowLeft className="h-4 w-4" />
            На главную
          </Link>
        </div>
      </div>
    );
  }

  const backdrop = images?.backdrops?.[0];

  return (
    <div className="pb-20">
      <section className="relative overflow-hidden border-b border-white/5">
        <div className="absolute inset-0">
          <TmdbImage
            src={backdrop?.previewUrl ?? movie.posterUrl}
            size="backdrop"
            alt={`Кадр из фильма «${movie.title}»`}
            title={movie.title}
            className="h-full w-full scale-105 object-cover opacity-25 blur-[2px]"
          />
          <div className="absolute inset-0 bg-gradient-to-b from-cinema-ink/50 via-cinema-ink/80 to-cinema-ink" />
        </div>

        <div className="relative mx-auto max-w-7xl px-4 pb-12 pt-8 sm:px-6 lg:px-8">
          <Link to="/" className="btn-ghost mb-6 -ml-2 text-cinema-muted">
            <ArrowLeft className="h-4 w-4" />
            Назад к подборкам
          </Link>

          <div className="grid gap-8 lg:grid-cols-[280px_1fr] lg:items-end">
            <div className="mx-auto w-52 overflow-hidden rounded-3xl border border-white/15 bg-cinema-soft shadow-2xl sm:w-64 lg:mx-0 lg:w-full">
              <div className="aspect-[2/3]">
                <TmdbImage
                  src={movie.posterUrl}
                  size="poster"
                  alt={`Постер фильма «${movie.title}»`}
                  title={movie.title}
                  eager
                />
              </div>
            </div>

            <div>
              <div className="flex flex-wrap items-center gap-2">
                {movie.collectionId && movie.collectionName && (
                  <Link
                    to={`/collections/${movie.collectionId}`}
                    className="rounded-full border border-cinema-amber/30 bg-cinema-amber/10 px-3 py-1 text-xs text-amber-100 transition hover:bg-cinema-amber/20"
                  >
                    <Film className="mr-1 inline h-3 w-3" />
                    {movie.collectionName}
                  </Link>
                )}
                {movie.genres.map((genre) => (
                  <span
                    key={genre}
                    className="rounded-full border border-white/10 bg-white/5 px-3 py-1 text-xs capitalize text-cinema-muted"
                  >
                    {genre}
                  </span>
                ))}
              </div>

              <h1 className="mt-4 font-display text-4xl leading-tight text-white sm:text-6xl">
                {movie.title}
              </h1>
              <p className="mt-2 text-base text-cinema-muted">
                {movie.originalTitle}
                {movie.releaseYear ? ` · ${movie.releaseYear}` : ''}
                {movie.director ? ` · реж. ${movie.director}` : ''}
              </p>

              <div className="mt-5 flex flex-wrap items-center gap-4">
                <span className="inline-flex items-center gap-2 rounded-2xl border border-cinema-amber/30 bg-cinema-amber/10 px-4 py-2 text-lg font-semibold text-amber-100">
                  <Star className="h-5 w-5 fill-current" />
                  {formatRating(movie.rating)}
                  <span className="text-xs font-normal text-amber-100/60">/ 10</span>
                </span>
                {movie.ageRating && (
                  <span
                    className="inline-flex items-center gap-2 rounded-2xl border border-white/15 bg-white/5 px-3 py-2 text-sm font-semibold text-cinema-muted"
                    title="Возрастной рейтинг"
                  >
                    <ShieldAlert className="h-4 w-4" />
                    {movie.ageRating}
                  </span>
                )}
                <span className="inline-flex items-center gap-2 text-sm text-cinema-muted">
                  <CalendarDays className="h-4 w-4" />
                  {movie.releaseYear ?? 'Год не указан'}
                </span>
                <a
                  href="#cast"
                  className="inline-flex items-center gap-2 text-sm text-cinema-muted transition hover:text-white"
                  aria-label={`Перейти к списку актёров: ${movie.topCast.length} в главных ролях`}
                >
                  <Users className="h-4 w-4" />
                  {movie.topCast.length} в главных ролях
                </a>
              </div>

              {movie.overview && (
                <p className="mt-5 max-w-3xl text-sm leading-7 text-slate-300 sm:text-base">
                  {movie.overview}
                </p>
              )}

              <div className="mt-7 flex flex-wrap gap-3">
                <YoutubeTrailerModal
                  youtubeId={movie.trailerYoutubeId}
                  title={movie.title}
                  label="Смотреть трейлер"
                />
                <a href="#tracking" className="btn-secondary">
                  Добавить в список
                </a>
              </div>
            </div>
          </div>
        </div>
      </section>

      <div className="mx-auto max-w-7xl space-y-14 px-4 pt-10 sm:px-6 lg:px-8">
        <section id="tracking" className="scroll-mt-24">
          <TrackingPanel
            movieId={movie.id}
            interaction={interaction}
            isAuthenticated={isAuthenticated}
            onChanged={setInteraction}
          />
        </section>

        <section>
          <div className="mb-5">
            <p className="eyebrow">Атмосфера</p>
            <h2 className="section-title mt-2">Трейлер</h2>
          </div>
          <YoutubeTrailer youtubeId={movie.trailerYoutubeId} title={movie.title} />
        </section>

        {images?.backdrops?.length ? (
          <section>
            <div className="mb-5">
              <p className="eyebrow">Галерея</p>
              <h2 className="section-title mt-2">Кадры из фильма</h2>
              <p className="mt-2 text-sm text-cinema-muted">
                Нажмите на кадр, чтобы открыть его в полном размере.
              </p>
            </div>
            <BackdropGalleryLightbox
              backdrops={images.backdrops}
              movieTitle={movie.title}
            />
          </section>
        ) : null}

        <div id="cast" className="scroll-mt-24">
          <CreditsSection credits={credits} topCast={movie.topCast} />
        </div>

        <ReviewsSection movieId={movie.id} isAuthenticated={isAuthenticated} />
      </div>
    </div>
  );
}
