import { useEffect, useState } from 'react';
import { Play, X } from 'lucide-react';

function youtubeEmbedUrl(id: string): string {
  return `https://www.youtube.com/embed/${id}?rel=0`;
}

export function YoutubeTrailer({
  youtubeId,
  title,
  className = '',
}: {
  youtubeId: string | null | undefined;
  title: string;
  className?: string;
}) {
  if (!youtubeId) {
    return (
      <div
        className={`grid aspect-video place-items-center rounded-2xl border border-dashed border-white/15 bg-white/[0.03] px-6 text-center ${className}`}
      >
        <div>
          <Play className="mx-auto h-8 w-8 text-cinema-amber/60" />
          <p className="mt-3 text-sm text-cinema-muted">Трейлер пока недоступен</p>
        </div>
      </div>
    );
  }

  return (
    <div className={`overflow-hidden rounded-2xl border border-white/10 bg-black ${className}`}>
      <iframe
        className="aspect-video w-full"
        src={youtubeEmbedUrl(youtubeId)}
        title={`Трейлер: ${title}`}
        allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture; web-share"
        allowFullScreen
        loading="lazy"
        referrerPolicy="strict-origin-when-cross-origin"
      />
    </div>
  );
}

export function YoutubeTrailerModal({
  youtubeId,
  title,
  label = 'Смотреть трейлер',
  className = 'btn-secondary',
}: {
  youtubeId: string | null | undefined;
  title: string;
  label?: string;
  className?: string;
}) {
  const [open, setOpen] = useState(false);

  useEffect(() => {
    if (!open) {
      return;
    }
    const onKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape') {
        setOpen(false);
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [open]);

  return (
    <>
      <button type="button" className={className} onClick={() => setOpen(true)} disabled={!youtubeId}>
        <Play className="h-4 w-4" />
        {label}
      </button>
      {open && youtubeId && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/85 p-4 backdrop-blur-sm"
          role="dialog"
          aria-modal="true"
          aria-label={`Трейлер: ${title}`}
          onClick={(event) => {
            if (event.target === event.currentTarget) {
              setOpen(false);
            }
          }}
        >
          <div className="w-full max-w-5xl">
            <div className="mb-3 flex items-center justify-between gap-4">
              <p className="font-medium text-white">{title}</p>
              <button
                type="button"
                className="rounded-xl border border-white/15 bg-black/40 p-2 text-white transition hover:bg-white/10"
                onClick={() => setOpen(false)}
                aria-label="Закрыть трейлер"
              >
                <X className="h-5 w-5" />
              </button>
            </div>
            <div className="overflow-hidden rounded-2xl border border-white/10 bg-black">
              <iframe
                className="aspect-video w-full"
                src={youtubeEmbedUrl(youtubeId)}
                title={`Трейлер: ${title}`}
                allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture; web-share"
                allowFullScreen
              />
            </div>
          </div>
        </div>
      )}
    </>
  );
}
