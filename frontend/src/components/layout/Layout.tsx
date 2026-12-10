import { useEffect } from 'react';
import { Outlet, useLocation } from 'react-router-dom';
import { Clapperboard, Film, Github, ListChecks, UsersRound } from 'lucide-react';
import { Link } from 'react-router-dom';
import Navbar from './Navbar';
import DegradedModeBanner from './DegradedModeBanner';

function ScrollManager() {
  const location = useLocation();

  useEffect(() => {
    if (location.hash) {
      const id = decodeURIComponent(location.hash.slice(1));
      const element = document.getElementById(id);
      if (element) {
        element.scrollIntoView({ behavior: 'smooth', block: 'start' });
        return;
      }
    }
    window.scrollTo({ top: 0, behavior: 'auto' });
  }, [location.pathname, location.hash]);

  return null;
}

export default function Layout() {
  return (
    <div className="flex min-h-screen flex-col">
      <ScrollManager />
      <Navbar />
      <DegradedModeBanner />
      <main className="flex-1">
        <Outlet />
      </main>
      <footer className="border-t border-white/5 bg-cinema-ink/80">
        <div className="mx-auto grid max-w-7xl gap-8 px-4 py-10 sm:px-6 md:grid-cols-[1.3fr_1fr_1fr] lg:px-8">
          <div>
            <Link to="/" className="inline-flex items-center gap-3 text-white">
              <span className="grid h-9 w-9 place-items-center rounded-xl bg-cinema-amber text-cinema-ink">
                <Film className="h-5 w-5" />
              </span>
              <span className="font-display text-xl">КиноСовет</span>
            </Link>
            <p className="mt-4 max-w-sm text-sm leading-6 text-cinema-muted">
              Совместный подбор фильмов, личные списки, рекомендации по вкусу и комнаты для
              компании. Кино начинается с выбора.
            </p>
          </div>
          <div>
            <p className="text-sm font-medium text-white">Разделы</p>
            <div className="mt-3 flex flex-col gap-2 text-sm text-cinema-muted">
              <Link to="/" className="inline-flex items-center gap-2 hover:text-white">
                <Clapperboard className="h-4 w-4" />
                Каталог и рекомендации
              </Link>
              <Link to="/lists" className="inline-flex items-center gap-2 hover:text-white">
                <ListChecks className="h-4 w-4" />
                Мои списки
              </Link>
              <Link to="/rooms" className="inline-flex items-center gap-2 hover:text-white">
                <UsersRound className="h-4 w-4" />
                Комнаты выбора
              </Link>
            </div>
          </div>
          <div>
            <p className="text-sm font-medium text-white">Технологии</p>
            <p className="mt-3 text-sm leading-6 text-cinema-muted">
              React, TypeScript, Vite и Tailwind CSS. Постеры и трейлеры загружаются напрямую
              с CDN TMDB и YouTube — без проксирования через бэкенд.
            </p>
            <p className="mt-4 inline-flex items-center gap-2 text-xs text-cinema-muted">
              <Github className="h-3.5 w-3.5" />
              КиноСовет · учебный проект
            </p>
          </div>
        </div>
      </footer>
    </div>
  );
}
