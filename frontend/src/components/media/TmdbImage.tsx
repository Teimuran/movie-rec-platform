import { useEffect, useMemo, useState } from 'react';
import { Film } from 'lucide-react';

export type TmdbImageSize =
  | 'poster'
  | 'backdrop'
  | 'backdropFull'
  | 'profileSmall'
  | 'profile'
  | 'profileLarge';

const SIZE_PATH: Record<TmdbImageSize, string> = {
  poster: 'w500',
  backdrop: 'w780',
  backdropFull: 'original',
  profileSmall: 'w185',
  profile: 'w300',
  profileLarge: 'h632',
};

const TMDB_BASE = 'https://image.tmdb.org/t/p/';

export function tmdbUrl(path: string | null | undefined, size: TmdbImageSize): string | null {
  if (!path) {
    return null;
  }
  if (/^https?:\/\//i.test(path)) {
    return path;
  }
  const normalized = path.startsWith('/') ? path : `/${path}`;
  return `${TMDB_BASE}${SIZE_PATH[size]}${normalized}`;
}

function initials(text: string): string {
  const words = text
    .trim()
    .split(/\s+/)
    .filter(Boolean)
    .slice(0, 2);
  return words.map((word) => word[0]?.toUpperCase() ?? '').join('') || 'К';
}

interface TmdbImageProps {
  path?: string | null;
  src?: string | null;
  size?: TmdbImageSize;
  alt: string;
  title?: string;
  className?: string;
  imageClassName?: string;
  eager?: boolean;
}

export default function TmdbImage({
  path,
  src,
  size = 'poster',
  alt,
  title,
  className = '',
  imageClassName = '',
  eager = false,
}: TmdbImageProps) {
  const [failed, setFailed] = useState(false);
  const url = useMemo(() => src || tmdbUrl(path, size), [src, path, size]);
  const fallbackTitle = title || alt || 'Кино';

  useEffect(() => {
    setFailed(false);
  }, [url]);

  if (!url || failed) {
    return (
      <div
        className={`relative flex min-h-32 items-center justify-center overflow-hidden bg-[radial-gradient(circle_at_20%_10%,rgba(245,185,66,.18),transparent_35%),linear-gradient(145deg,#1a2130,#090b10)] ${className}`}
        role="img"
        aria-label={`${alt}. Изображение недоступно`}
      >
        <div className="absolute inset-0 opacity-30 [background-image:linear-gradient(135deg,transparent_0,transparent_48%,rgba(255,255,255,.08)_49%,transparent_50%)] [background-size:16px_16px]" />
        <Film className="absolute right-3 top-3 h-5 w-5 text-cinema-amber/40" />
        <div className="relative px-4 text-center">
          <span className="mx-auto grid h-14 w-14 place-items-center rounded-2xl border border-cinema-amber/30 bg-cinema-amber/10 text-lg font-semibold text-cinema-amber">
            {initials(fallbackTitle)}
          </span>
          <p className="mt-3 line-clamp-2 max-w-[14rem] text-xs font-medium text-slate-300">
            {fallbackTitle}
          </p>
        </div>
      </div>
    );
  }

  return (
    <img
      src={url}
      alt={alt}
      title={title}
      loading={eager ? 'eager' : 'lazy'}
      decoding="async"
      onError={() => setFailed(true)}
      className={`h-full w-full object-cover ${imageClassName} ${className}`}
    />
  );
}
