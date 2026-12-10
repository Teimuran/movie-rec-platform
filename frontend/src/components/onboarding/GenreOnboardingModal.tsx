import { useEffect, useState } from 'react';
import { Check, LoaderCircle, Sparkles, X } from 'lucide-react';
import { ApiRequestError } from '../../api/client';
import { trackingApi } from '../../api/tracking';
import { ONBOARDING_GENRES } from '../../constants/catalog';

const MIN_GENRES = 3;

export default function GenreOnboardingModal({
  open,
  onClose,
  onSaved,
}: {
  open: boolean;
  onClose: () => void;
  onSaved?: (genres: string[]) => void;
}) {
  const [selected, setSelected] = useState<string[]>([]);
  const [loading, setLoading] = useState(false);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!open) {
      return;
    }
    let active = true;
    setLoading(true);
    setError(null);
    trackingApi
      .getGenres()
      .then((response) => {
        if (active) {
          setSelected(response.preferredGenres ?? []);
        }
      })
      .catch(() => {
        if (active) {
          setSelected([]);
        }
      })
      .finally(() => {
        if (active) {
          setLoading(false);
        }
      });
    return () => {
      active = false;
    };
  }, [open]);

  useEffect(() => {
    if (!open) {
      return;
    }
    const onKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape' && !saving) {
        onClose();
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [open, onClose, saving]);

  if (!open) {
    return null;
  }

  const toggle = (genre: string) => {
    setSelected((current) =>
      current.includes(genre) ? current.filter((item) => item !== genre) : [...current, genre],
    );
  };

  const save = async () => {
    if (selected.length < MIN_GENRES) {
      setError(`Выберите минимум ${MIN_GENRES} любимых жанра.`);
      return;
    }
    setSaving(true);
    setError(null);
    try {
      const response = await trackingApi.saveGenres(selected);
      onSaved?.(response.preferredGenres);
      onClose();
    } catch (cause) {
      setError(
        cause instanceof ApiRequestError
          ? cause.message
          : 'Не удалось сохранить жанры. Попробуйте ещё раз.',
      );
    } finally {
      setSaving(false);
    }
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/80 p-4 backdrop-blur-sm"
      role="dialog"
      aria-modal="true"
      aria-labelledby="onboarding-title"
      onClick={(event) => {
        if (event.target === event.currentTarget && !saving) {
          onClose();
        }
      }}
    >
      <div className="max-h-[90vh] w-full max-w-2xl overflow-y-auto rounded-3xl border border-white/10 bg-cinema-panel p-6 shadow-2xl scrollbar-thin sm:p-8">
        <div className="flex items-start justify-between gap-4">
          <div>
            <p className="eyebrow inline-flex items-center gap-2">
              <Sparkles className="h-4 w-4" />
              Холодный старт
            </p>
            <h2 id="onboarding-title" className="mt-3 text-2xl font-semibold text-white">
              Ваши любимые жанры
            </h2>
            <p className="mt-2 max-w-lg text-sm leading-6 text-cinema-muted">
              Выберите минимум {MIN_GENRES} жанра, чтобы рекомендации и колоды комнат лучше
              учитывали вкус вашей компании. Позже жанры можно изменить.
            </p>
          </div>
          <button
            type="button"
            className="rounded-xl p-2 text-cinema-muted transition hover:bg-white/5 hover:text-white"
            onClick={onClose}
            aria-label="Закрыть настройку жанров"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        {loading ? (
          <div className="mt-10 flex items-center justify-center gap-3 text-sm text-cinema-muted">
            <LoaderCircle className="h-5 w-5 animate-spin text-cinema-amber" />
            Загружаем ваши жанры…
          </div>
        ) : (
          <div className="mt-6 flex flex-wrap gap-2">
            {ONBOARDING_GENRES.map((genre) => {
              const active = selected.includes(genre);
              return (
                <button
                  key={genre}
                  type="button"
                  aria-pressed={active}
                  className={`inline-flex items-center gap-2 rounded-full border px-4 py-2 text-sm capitalize transition ${
                    active
                      ? 'border-cinema-amber/60 bg-cinema-amber/15 text-amber-100'
                      : 'border-white/10 bg-white/5 text-cinema-muted hover:border-white/25 hover:text-white'
                  }`}
                  onClick={() => toggle(genre)}
                >
                  {active && <Check className="h-3.5 w-3.5" />}
                  {genre}
                </button>
              );
            })}
          </div>
        )}

        {error && (
          <div
            role="alert"
            className="mt-5 rounded-xl border border-rose-400/30 bg-rose-400/10 px-4 py-3 text-sm text-rose-100"
          >
            {error}
          </div>
        )}

        <div className="mt-8 flex flex-col-reverse gap-3 sm:flex-row sm:items-center sm:justify-between">
          <p className="text-xs text-cinema-muted">
            Выбрано: <span className="font-semibold text-white">{selected.length}</span> · минимум{' '}
            {MIN_GENRES}
          </p>
          <div className="flex gap-3">
            <button type="button" className="btn-secondary" onClick={onClose} disabled={saving}>
              Позже
            </button>
            <button
              type="button"
              className="btn-primary"
              onClick={save}
              disabled={saving || loading}
            >
              {saving && <LoaderCircle className="h-4 w-4 animate-spin" />}
              Сохранить жанры
            </button>
          </div>
        </div>
      </div>
    </div>
  );
}
