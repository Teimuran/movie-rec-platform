import { AlertTriangle } from 'lucide-react';

export default function ErrorState({
  message,
  onRetry,
}: {
  message: string;
  onRetry?: () => void;
}) {
  return (
    <div className="flex flex-col items-center justify-center gap-4 rounded-2xl border border-rose-400/20 bg-rose-400/[0.06] px-6 py-10 text-center">
      <AlertTriangle className="h-7 w-7 text-rose-200" />
      <p className="max-w-xl text-sm leading-6 text-rose-100">{message}</p>
      {onRetry && (
        <button type="button" className="btn-secondary" onClick={onRetry}>
          Попробовать снова
        </button>
      )}
    </div>
  );
}
