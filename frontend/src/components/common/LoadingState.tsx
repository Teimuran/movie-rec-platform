import { LoaderCircle } from 'lucide-react';

export default function LoadingState({ label = 'Загружаем данные…' }: { label?: string }) {
  return (
    <div className="flex items-center justify-center gap-3 rounded-2xl border border-white/5 bg-white/[0.02] px-6 py-12 text-sm text-cinema-muted">
      <LoaderCircle className="h-5 w-5 animate-spin text-cinema-amber" />
      {label}
    </div>
  );
}
