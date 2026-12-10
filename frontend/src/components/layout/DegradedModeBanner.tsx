import { useSyncExternalStore, useState } from 'react';
import { AlertTriangle, X } from 'lucide-react';
import { degradedModeStore } from '../../api/client';

export default function DegradedModeBanner() {
  const degraded = useSyncExternalStore(
    degradedModeStore.subscribe,
    degradedModeStore.getSnapshot,
  );
  const [dismissed, setDismissed] = useState(false);

  if (!degraded || dismissed) {
    return null;
  }

  return (
    <div
      role="status"
      className="border-b border-amber-300/20 bg-amber-300/10 px-4 py-3 text-amber-100"
    >
      <div className="mx-auto flex max-w-7xl items-start gap-3 sm:items-center">
        <AlertTriangle className="mt-0.5 h-5 w-5 shrink-0 text-cinema-amber sm:mt-0" />
        <p className="flex-1 text-sm leading-6">
          Внешний каталог временно недоступен. Поиск работает по ранее сохраненным фильмам
          системы
        </p>
        <button
          type="button"
          className="rounded-lg p-1.5 text-amber-100/70 transition hover:bg-white/10 hover:text-white"
          onClick={() => setDismissed(true)}
          aria-label="Скрыть уведомление"
        >
          <X className="h-4 w-4" />
        </button>
      </div>
    </div>
  );
}
