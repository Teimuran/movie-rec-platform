import { Link } from 'react-router-dom';
import { ArrowLeft, Film, Home } from 'lucide-react';

export default function NotFoundPage() {
  return (
    <main className="mx-auto flex min-h-[65vh] max-w-3xl items-center justify-center px-4 py-16">
      <div className="glass-panel w-full p-8 text-center sm:p-12">
        <span className="mx-auto grid h-14 w-14 place-items-center rounded-2xl border border-cinema-amber/25 bg-cinema-amber/10 text-cinema-amber">
          <Film className="h-7 w-7" />
        </span>
        <p className="eyebrow mt-6">404</p>
        <h1 className="mt-2 font-display text-4xl text-white">Такой страницы нет</h1>
        <p className="mx-auto mt-3 max-w-lg text-sm leading-6 text-cinema-muted">
          Возможно, ссылка устарела или фильм переехал в другую подборку. Вернитесь на главную
          и продолжите выбирать кино.
        </p>
        <div className="mt-7 flex flex-wrap justify-center gap-3">
          <Link to="/" className="btn-primary">
            <Home className="h-4 w-4" />
            На главную
          </Link>
          <Link to="/rooms" className="btn-secondary">
            <ArrowLeft className="h-4 w-4" />
            В комнаты
          </Link>
        </div>
      </div>
    </main>
  );
}
