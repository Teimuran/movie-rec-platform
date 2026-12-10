import { useState } from 'react';
import type { FormEvent } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { LoaderCircle, LogIn } from 'lucide-react';
import { ApiRequestError } from '../api/client';
import AuthPageLayout from '../components/auth/AuthPageLayout';
import { useAuth } from '../context/AuthContext';

export default function LoginPage() {
  const { login } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError(null);
    if (!email.trim() || !password) {
      setError('Заполните email и пароль.');
      return;
    }
    setLoading(true);
    try {
      await login({ email: email.trim(), password });
      const from = (location.state as { from?: string } | null)?.from;
      navigate(from || '/', { replace: true });
    } catch (cause) {
      setError(
        cause instanceof ApiRequestError
          ? cause.message
          : 'Не удалось войти. Попробуйте ещё раз.',
      );
    } finally {
      setLoading(false);
    }
  }

  return (
    <AuthPageLayout
      eyebrow="С возвращением"
      title="Вход в КиноСовет"
      subtitle="Продолжите собирать личные списки и приглашать друзей в комнаты выбора."
      footer={
        <span>
          Ещё нет аккаунта?{' '}
          <Link to="/register" className="font-medium text-cinema-amber hover:text-white">
            Зарегистрироваться
          </Link>
        </span>
      }
    >
      <form className="space-y-5" onSubmit={handleSubmit} noValidate>
        {error && (
          <div
            role="alert"
            className="rounded-xl border border-rose-400/30 bg-rose-400/10 px-4 py-3 text-sm text-rose-100"
          >
            {error}
          </div>
        )}
        <label className="block">
          <span className="mb-2 block text-sm font-medium text-slate-200">Email</span>
          <input
            className="input-field"
            type="email"
            autoComplete="email"
            placeholder="you@example.com"
            value={email}
            onChange={(event) => setEmail(event.target.value)}
          />
        </label>
        <label className="block">
          <span className="mb-2 block text-sm font-medium text-slate-200">Пароль</span>
          <input
            className="input-field"
            type="password"
            autoComplete="current-password"
            placeholder="Минимум 8 символов"
            value={password}
            onChange={(event) => setPassword(event.target.value)}
          />
        </label>
        <button type="submit" className="btn-primary w-full" disabled={loading}>
          {loading ? (
            <LoaderCircle className="h-4 w-4 animate-spin" />
          ) : (
            <LogIn className="h-4 w-4" />
          )}
          {loading ? 'Входим…' : 'Войти'}
        </button>
      </form>
    </AuthPageLayout>
  );
}
