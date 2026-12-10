import type { ReactNode } from 'react';
import { Film } from 'lucide-react';
import { Link } from 'react-router-dom';

export default function AuthPageLayout({
  eyebrow,
  title,
  subtitle,
  children,
  footer,
}: {
  eyebrow: string;
  title: string;
  subtitle: string;
  children: ReactNode;
  footer: ReactNode;
}) {
  return (
    <main className="mx-auto flex min-h-[calc(100vh-5rem)] w-full max-w-6xl items-center px-4 py-10 sm:px-6 lg:px-8">
      <div className="grid w-full overflow-hidden rounded-[2rem] border border-white/10 bg-cinema-panel/70 shadow-2xl backdrop-blur lg:grid-cols-[1.05fr_0.95fr]">
        <section className="relative hidden overflow-hidden bg-[radial-gradient(circle_at_20%_10%,rgba(245,185,66,.24),transparent_32%),linear-gradient(160deg,#11151e,#090b10)] p-12 lg:flex lg:flex-col lg:justify-between">
          <div>
            <Link to="/" className="inline-flex items-center gap-3 text-white">
              <span className="grid h-11 w-11 place-items-center rounded-2xl bg-cinema-amber text-cinema-ink">
                <Film className="h-6 w-6" />
              </span>
              <span className="font-display text-2xl">КиноСовет</span>
            </Link>
            <p className="eyebrow mt-16">Кино начинается с выбора</p>
            <h1 className="mt-4 max-w-md font-display text-5xl leading-tight text-white">
              Найдите фильм, который объединит вашу компанию
            </h1>
            <p className="mt-6 max-w-md text-base leading-7 text-cinema-muted">
              Личные списки, рекомендации по вашему вкусу и совместные комнаты с
              голосованием в реальном времени.
            </p>
          </div>
          <div className="grid grid-cols-3 gap-3 text-center">
            {[
              ['3', 'системных списка'],
              ['6', 'участников в комнате'],
              ['35', 'карточек в колоде'],
            ].map(([value, label]) => (
              <div key={label} className="rounded-2xl border border-white/10 bg-white/5 p-4">
                <p className="text-2xl font-semibold text-cinema-amber">{value}</p>
                <p className="mt-1 text-xs leading-5 text-cinema-muted">{label}</p>
              </div>
            ))}
          </div>
        </section>

        <section className="p-6 sm:p-10 lg:p-12">
          <p className="eyebrow">{eyebrow}</p>
          <h2 className="mt-3 text-3xl font-semibold tracking-tight text-white">{title}</h2>
          <p className="mt-3 text-sm leading-6 text-cinema-muted">{subtitle}</p>
          <div className="mt-8">{children}</div>
          <div className="mt-8 border-t border-white/10 pt-6 text-sm text-cinema-muted">
            {footer}
          </div>
        </section>
      </div>
    </main>
  );
}
