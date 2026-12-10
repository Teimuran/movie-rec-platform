import { useState } from 'react';
import { Link, NavLink, useNavigate } from 'react-router-dom';
import { Film, LogIn, LogOut, Menu, UserPlus, X } from 'lucide-react';
import { useAuth } from '../../context/AuthContext';

const LINKS = [
  { to: '/', label: 'Главная', end: true },
  { to: '/#top-rated', label: 'Каталог и Топ' },
  { to: '/#franchises', label: 'Франшизы' },
  { to: '/lists', label: 'Мои списки' },
  { to: '/rooms', label: 'Комнаты выбора' },
];

export default function Navbar() {
  const { user, isAuthenticated, logout } = useAuth();
  const navigate = useNavigate();
  const [open, setOpen] = useState(false);

  const signOut = () => {
    logout();
    setOpen(false);
    navigate('/');
  };

  const linkClass = ({ isActive }: { isActive: boolean }) =>
    `rounded-xl px-3 py-2 text-sm transition ${
      isActive
        ? 'bg-cinema-amber/10 text-cinema-amber'
        : 'text-cinema-muted hover:bg-white/5 hover:text-white'
    }`;

  return (
    <header className="sticky top-0 z-40 border-b border-white/5 bg-cinema-ink/85 backdrop-blur-xl">
      <div className="mx-auto flex h-16 max-w-7xl items-center justify-between gap-4 px-4 sm:px-6 lg:px-8">
        <Link to="/" className="flex items-center gap-3" onClick={() => setOpen(false)}>
          <span className="grid h-9 w-9 place-items-center rounded-xl bg-cinema-amber text-cinema-ink shadow-lg shadow-cinema-amber/20">
            <Film className="h-5 w-5" />
          </span>
          <span className="font-display text-xl text-white">КиноСовет</span>
        </Link>

        <nav className="hidden items-center gap-1 lg:flex" aria-label="Основная навигация">
          {LINKS.map((link) =>
            link.to.startsWith('/#') ? (
              <Link key={link.to} to={link.to} className="rounded-xl px-3 py-2 text-sm text-cinema-muted transition hover:bg-white/5 hover:text-white">
                {link.label}
              </Link>
            ) : (
              <NavLink key={link.to} to={link.to} end={link.end} className={linkClass}>
                {link.label}
              </NavLink>
            ),
          )}
        </nav>

        <div className="hidden items-center gap-2 lg:flex">
          {isAuthenticated && user ? (
            <>
              <span className="hidden items-center gap-2 rounded-xl border border-white/10 bg-white/5 px-3 py-2 text-sm text-slate-200 xl:inline-flex">
                <span className="grid h-6 w-6 place-items-center rounded-full bg-cinema-amber/15 text-[10px] font-semibold text-cinema-amber">
                  {user.nickname.slice(0, 1).toUpperCase()}
                </span>
                {user.nickname}
              </span>
              <button type="button" className="btn-ghost" onClick={signOut}>
                <LogOut className="h-4 w-4" />
                Выйти
              </button>
            </>
          ) : (
            <>
              <Link to="/login" className="btn-ghost">
                <LogIn className="h-4 w-4" />
                Войти
              </Link>
              <Link to="/register" className="btn-primary">
                <UserPlus className="h-4 w-4" />
                Регистрация
              </Link>
            </>
          )}
        </div>

        <button
          type="button"
          className="rounded-xl border border-white/10 p-2 text-white lg:hidden"
          onClick={() => setOpen((current) => !current)}
          aria-label={open ? 'Закрыть меню' : 'Открыть меню'}
          aria-expanded={open}
        >
          {open ? <X className="h-5 w-5" /> : <Menu className="h-5 w-5" />}
        </button>
      </div>

      {open && (
        <div className="border-t border-white/5 bg-cinema-ink/95 px-4 py-4 lg:hidden">
          <nav className="flex flex-col gap-1" aria-label="Мобильная навигация">
            {LINKS.map((link) =>
              link.to.startsWith('/#') ? (
                <Link
                  key={link.to}
                  to={link.to}
                  className="rounded-xl px-3 py-2.5 text-sm text-cinema-muted hover:bg-white/5 hover:text-white"
                  onClick={() => setOpen(false)}
                >
                  {link.label}
                </Link>
              ) : (
                <NavLink
                  key={link.to}
                  to={link.to}
                  end={link.end}
                  className={linkClass}
                  onClick={() => setOpen(false)}
                >
                  {link.label}
                </NavLink>
              ),
            )}
          </nav>
          <div className="mt-4 flex flex-col gap-2 border-t border-white/10 pt-4">
            {isAuthenticated && user ? (
              <>
                <p className="px-3 text-sm text-cinema-muted">Вы вошли как {user.nickname}</p>
                <button type="button" className="btn-secondary" onClick={signOut}>
                  <LogOut className="h-4 w-4" />
                  Выйти
                </button>
              </>
            ) : (
              <>
                <Link to="/login" className="btn-secondary" onClick={() => setOpen(false)}>
                  <LogIn className="h-4 w-4" />
                  Войти
                </Link>
                <Link to="/register" className="btn-primary" onClick={() => setOpen(false)}>
                  <UserPlus className="h-4 w-4" />
                  Регистрация
                </Link>
              </>
            )}
          </div>
        </div>
      )}
    </header>
  );
}
