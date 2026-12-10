import { useEffect, useState } from 'react';
import { ChevronLeft, ChevronRight, Images, X } from 'lucide-react';
import type { BackdropImage } from '../../types/api';
import TmdbImage from './TmdbImage';

export default function BackdropGalleryLightbox({
  backdrops,
  movieTitle,
}: {
  backdrops: BackdropImage[];
  movieTitle: string;
}) {
  const [currentIndex, setCurrentIndex] = useState<number | null>(null);

  useEffect(() => {
    if (currentIndex === null) {
      return;
    }
    const onKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape') {
        setCurrentIndex(null);
      }
      if (event.key === 'ArrowRight') {
        setCurrentIndex((index) => (index === null ? null : (index + 1) % backdrops.length));
      }
      if (event.key === 'ArrowLeft') {
        setCurrentIndex((index) =>
          index === null ? null : (index - 1 + backdrops.length) % backdrops.length,
        );
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [currentIndex, backdrops.length]);

  if (!backdrops.length) {
    return null;
  }

  const current = currentIndex === null ? null : backdrops[currentIndex];

  return (
    <>
      <div className="grid grid-cols-2 gap-3 sm:grid-cols-3 lg:grid-cols-4">
        {backdrops.map((backdrop, index) => (
          <button
            key={backdrop.filePath || backdrop.previewUrl}
            type="button"
            className="group relative aspect-video overflow-hidden rounded-2xl border border-white/10 bg-cinema-soft text-left focus:outline-none focus:ring-2 focus:ring-cinema-amber/60"
            onClick={() => setCurrentIndex(index)}
            aria-label={`Открыть кадр ${index + 1} фильма ${movieTitle}`}
          >
            <TmdbImage
              src={backdrop.previewUrl}
              path={backdrop.filePath}
              size="backdrop"
              alt={`Кадр ${index + 1}: ${movieTitle}`}
              title={movieTitle}
              className="h-full w-full transition duration-500 group-hover:scale-105"
            />
            <span className="absolute inset-0 bg-gradient-to-t from-black/60 via-transparent to-transparent opacity-0 transition group-hover:opacity-100" />
            <Images className="absolute bottom-3 right-3 h-4 w-4 text-white/70 opacity-0 transition group-hover:opacity-100" />
          </button>
        ))}
      </div>

      {current && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/95 p-4"
          role="dialog"
          aria-modal="true"
          aria-label={`Галерея кадров фильма ${movieTitle}`}
          onClick={(event) => {
            if (event.target === event.currentTarget) {
              setCurrentIndex(null);
            }
          }}
        >
          <button
            type="button"
            className="absolute right-4 top-4 rounded-xl border border-white/15 bg-black/40 p-2 text-white transition hover:bg-white/10"
            onClick={() => setCurrentIndex(null)}
            aria-label="Закрыть галерею"
          >
            <X className="h-6 w-6" />
          </button>
          <span className="absolute left-4 top-5 rounded-full border border-white/15 bg-black/40 px-3 py-1 text-xs text-white/80">
            {currentIndex! + 1} / {backdrops.length}
          </span>

          {backdrops.length > 1 && (
            <button
              type="button"
              className="absolute left-3 top-1/2 -translate-y-1/2 rounded-full border border-white/15 bg-black/50 p-3 text-white transition hover:bg-white/10 sm:left-6"
              onClick={() =>
                setCurrentIndex((index) =>
                  index === null ? null : (index - 1 + backdrops.length) % backdrops.length,
                )
              }
              aria-label="Предыдущий кадр"
            >
              <ChevronLeft className="h-7 w-7" />
            </button>
          )}

          <div className="max-h-[85vh] w-full max-w-6xl overflow-hidden rounded-2xl border border-white/10 bg-black">
            <TmdbImage
              src={current.fullUrl}
              path={current.filePath}
              size="backdropFull"
              alt={`Кадр ${currentIndex! + 1}: ${movieTitle}`}
              title={movieTitle}
              className="max-h-[85vh] w-full"
              imageClassName="max-h-[85vh] w-full object-contain"
              eager
            />
          </div>

          {backdrops.length > 1 && (
            <button
              type="button"
              className="absolute right-3 top-1/2 -translate-y-1/2 rounded-full border border-white/15 bg-black/50 p-3 text-white transition hover:bg-white/10 sm:right-6"
              onClick={() =>
                setCurrentIndex((index) => (index === null ? null : (index + 1) % backdrops.length))
              }
              aria-label="Следующий кадр"
            >
              <ChevronRight className="h-7 w-7" />
            </button>
          )}
        </div>
      )}
    </>
  );
}
