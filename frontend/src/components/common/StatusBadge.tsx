import { Star } from 'lucide-react';
import type { MovieListStatus } from '../../types/api';
import { STATUS_LABELS } from '../../constants/catalog';

const TONE: Record<MovieListStatus, string> = {
  WATCHED: 'border-emerald-300/25 bg-emerald-400/15 text-emerald-100',
  WATCHING_LATER: 'border-sky-300/25 bg-sky-400/15 text-sky-100',
  FAVORITE: 'border-amber-300/30 bg-amber-400/15 text-amber-100',
};

export default function StatusBadge({
  status,
  userRating,
  className = '',
}: {
  status?: MovieListStatus | null;
  userRating?: number | null;
  className?: string;
}) {
  if (!status) {
    return null;
  }
  return (
    <span
      className={`inline-flex items-center gap-1.5 rounded-full border px-2.5 py-1 text-[11px] font-medium backdrop-blur ${TONE[status]} ${className}`}
    >
      {STATUS_LABELS[status]}
      {userRating ? (
        <span className="inline-flex items-center gap-0.5 border-l border-white/20 pl-1.5">
          <Star className="h-3 w-3 fill-current" />
          {userRating}/10
        </span>
      ) : null}
    </span>
  );
}
