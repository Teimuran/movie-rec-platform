import type { ReactNode } from 'react';
import { Film } from 'lucide-react';

export default function EmptyState({
  title,
  description,
  action,
}: {
  title: string;
  description: string;
  action?: ReactNode;
}) {
  return (
    <div className="flex flex-col items-center justify-center rounded-2xl border border-dashed border-white/10 bg-white/[0.02] px-6 py-12 text-center">
      <span className="grid h-12 w-12 place-items-center rounded-2xl border border-cinema-amber/20 bg-cinema-amber/10 text-cinema-amber">
        <Film className="h-6 w-6" />
      </span>
      <h3 className="mt-4 text-lg font-semibold text-white">{title}</h3>
      <p className="mt-2 max-w-md text-sm leading-6 text-cinema-muted">{description}</p>
      {action && <div className="mt-5">{action}</div>}
    </div>
  );
}
