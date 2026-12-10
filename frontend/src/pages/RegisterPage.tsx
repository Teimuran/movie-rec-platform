import { useState } from 'react';
import type { FormEvent } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { LoaderCircle, UserPlus } from 'lucide-react';
import { ApiRequestError } from '../api/client';
import AuthPageLayout from '../components/auth/AuthPageLayout';
import { useAuth } from '../context/AuthContext';

export default function RegisterPage() {
  const { register } = useAuth();
  const navigate = useNavigate();
  const [nickname, setNickname] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError(null);
    if (!nickname.trim() || !email.trim() || !password) {
      setError('Заполните все поля.');
      return;
    }
    if (password.length < 8) {
      setError('Пароль должен содержать не менее 8 символов.');
      return;
    }
    setLoading(true);
    try {
      await register({ nickname: nickname.trim(), email: email.trim(), password });
      navigate('/', { replace: true });
    } catch (cause) {
      setError(
        cause instanceof ApiRequestError
          ? cause.message
          : 'Не удалось зарегистрироваться. Попробуйте ещё раз.',
      );
    } finally {
      setLoading(false);
    }
  }

  return (
    <AuthPageLayout
      eyebrow="Первый шаг к любимому кино"
      title="Создать аккаунт"
      subtitle="Выберите любимые жанры, соберите списки и найдите фильм для совместного вечера."
      footer={
        <span>
          Уже есть аккаунт?{' '}
          <Link to="/login" className="font-medium text-cinema-amber hover:text-white">
            Войти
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
          <span className="mb-2 block text-sm font-medium text-slate-200">Как вас зовут?</span>
          <input
            className="input-field"
            type="text"
            autoComplete="nickname"
            placeholder="Ваш никнейм"
            value={nickname}
            onChange={(event) => setNickname(event.target.value)}
          />
        </label>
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
            autoComplete="new-password"
            placeholder="Минимум 8 символов"
            value={password}
            onChange={(event) => setPassword(event.target.value)}
          />
        </label>
        <button type="submit" className="btn-primary w-full" disabled={loading}>
          {loading ? (
            <LoaderCircle className="h-4 w-4 animate-spin" />
          ) : (
            <UserPlus className="h-4 w-4" />
          )}
          {loading ? 'Создаём аккаунт…' : 'Зарегистрироваться'}
        </button>
      </form>
    </AuthPageLayout>
  );
}
