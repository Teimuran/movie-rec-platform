import type { ReactNode } from 'react';
import { Link } from 'react-router-dom';
import { Sparkles, Star, UserRound } from 'lucide-react';
import type { MovieListStatus } from '../../types/api';
import TmdbImage from '../media/TmdbImage';
import StatusBadge from '../common/StatusBadge';
import { formatCrewRole } from '../../utils/format';

export interface MovieCardModel {
  id: number;
  title: string;
  originalTitle?: string | null;
  releaseYear?: number | null;
  rating?: number | null;
  posterUrl?: string | null;
  director?: string | null;
  genres?: string[];
}

export default function MovieCard({
  movie,
  matchScore,
  matchReason,
  coldStartBadge = false,
  userStatus,
  userRating,
  role,
  footer,
  className = '',
}: {
  movie: MovieCardModel;
  matchScore?: number | null;
  matchReason?: string | null;
  coldStartBadge?: boolean;
  userStatus?: MovieListStatus | null;
  userRating?: number | null;
  role?: string | null;
  footer?: ReactNode;
  className?: string;
}) {
  const scorePercent =
    typeof matchScore === 'number' ? Math.round(Math.max(0, Math.min(1, matchScore)) * 100) : null;

  return (
    <article
      className={`group flex h-full flex-col overflow-hidden rounded-3xl border border-white/10 bg-cinema-panel/80 shadow-xl transition duration-300 hover:-translate-y-1 hover:border-cinema-amber/35 hover:shadow-glow ${className}`}
    >
      <Link to={`/movies/${movie.id}`} className="relative block aspect-[2/3] overflow-hidden bg-cinema-soft">
        <TmdbImage
          src={movie.posterUrl}
          alt={`Постер фильма «${movie.title}»`}
          title={movie.title}
          size="poster"
          className="h-full w-full transition duration-500 group-hover:scale-105"
        />
        <div className="absolute inset-0 bg-gradient-to-t from-black/85 via-black/10 to-transparent" />
        <div className="absolute left-3 top-3 flex max-w-[80%] flex-wrap gap-1.5">
          {userStatus && <StatusBadge status={userStatus} userRating={userRating} />}
          {coldStartBadge && (
            <span className="inline-flex items-center gap-1 rounded-full border border-cinema-ice/30 bg-cinema-ice/15 px-2.5 py-1 text-[11px] font-medium text-blue-100 backdrop-blur">
              <Sparkles className="h-3 w-3" />
              Холодный старт
            </span>
          )}
        </div>
        {movie.rating != null && (
          <span className="absolute right-3 top-3 inline-flex items-center gap-1 rounded-full border border-white/15 bg-black/55 px-2.5 py-1 text-xs font-semibold text-amber-200 backdrop-blur">
            <Star className="h-3 w-3 fill-current" />
            {movie.rating.toFixed(1)}
          </span>
        )}
        {role && (
          <span className="absolute bottom-3 left-3 rounded-full border border-white/15 bg-black/55 px-2.5 py-1 text-[11px] text-white/80 backdrop-blur">
            {formatCrewRole(role)}
          </span>
        )}
      </Link>

      <div className="flex flex-1 flex-col p-4">
        <div className="flex items-start justify-between gap-2">
          <div className="min-w-0">
            <Link to={`/movies/${movie.id}`} className="block">
              <h3 className="truncate font-semibold text-white transition group-hover:text-cinema-amber">
                {movie.title}
              </h3>
            </Link>
            <p className="mt-1 truncate text-xs text-cinema-muted">
              {[movie.originalTitle, movie.releaseYear].filter(Boolean).join(' · ') || 'Год не указан'}
            </p>
          </div>
          {scorePercent != null && (
            <span className="shrink-0 rounded-lg border border-cinema-amber/30 bg-cinema-amber/10 px-2 py-1 text-[11px] font-semibold text-cinema-amber">
              Совпадение {scorePercent}%
            </span>
          )}
        </div>

        {movie.director && (
          <p className="mt-2 flex items-center gap-1.5 truncate text-xs text-slate-400">
            <UserRound className="h-3.5 w-3.5 shrink-0" />
            {movie.director}
          </p>
        )}

        {movie.genres?.length ? (
          <div className="mt-3 flex flex-wrap gap-1.5">
            {movie.genres.slice(0, 2).map((genre) => (
              <span
                key={genre}
                className="rounded-full border border-white/10 bg-white/5 px-2 py-0.5 text-[10px] uppercase tracking-wide text-cinema-muted"
              >
                {genre}
              </span>
            ))}
          </div>
        ) : null}

        {matchReason && (
          <p className="mt-3 line-clamp-2 text-xs leading-5 text-cinema-muted">{matchReason}</p>
        )}

        {footer && <div className="mt-auto pt-4">{footer}</div>}
      </div>
    </article>
  );
}
