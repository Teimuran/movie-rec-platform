import { useEffect, useState } from 'react';
import type { FormEvent } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import {
  ArrowRight,
  Check,
  Clapperboard,
  Hash,
  LoaderCircle,
  Sparkles,
  Trophy,
  UsersRound,
} from 'lucide-react';
import { ApiRequestError } from '../api/client';
import { roomsApi } from '../api/rooms';
import { DECK_SOURCE_LABELS, FRANCHISES, ONBOARDING_GENRES } from '../constants/catalog';
import type { DeckSource } from '../types/api';

const MODES: {
  value: DeckSource;
  title: string;
  description: string;
  icon: typeof Sparkles;
  accent: string;
}[] = [
  {
    value: 'ALGORITHMIC',
    title: DECK_SOURCE_LABELS.ALGORITHMIC,
    description: 'Учитываем вкусы всех участников и исключаем уже просмотренное.',
    icon: Sparkles,
    accent: 'from-cinema-amber/20 to-transparent',
  },
  {
    value: 'COLLECTION',
    title: 'Готовая франшиза / киновселенная',
    description: 'Берите знакомую вселенную и выбирайте лучший фильм из неё.',
    icon: Clapperboard,
    accent: 'from-cinema-ice/20 to-transparent',
  },
  {
    value: 'TOP_RATED',
    title: 'Топ-250 / Шедевры',
    description: 'Только высокая оценка, проверенная временем классика и хиты.',
    icon: Trophy,
    accent: 'from-emerald-400/15 to-transparent',
  },
];

const GENRE_FILTERS = ONBOARDING_GENRES.slice(0, 12);

export default function RoomsHubPage() {
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const initialMode = (searchParams.get('deckSource') as DeckSource | null) ?? 'ALGORITHMIC';
  const initialCollection = searchParams.get('collectionId');

  const [mode, setMode] = useState<DeckSource>(MODES.some((item) => item.value === initialMode) ? initialMode : 'ALGORITHMIC');
  const [collectionId, setCollectionId] = useState<number>(() => {
    const parsed = initialCollection ? Number(initialCollection) : Number.NaN;
    return Number.isFinite(parsed) ? parsed : FRANCHISES[0].id;
  });
  const [genres, setGenres] = useState<string[]>([]);
  const [creating, setCreating] = useState(false);
  const [createError, setCreateError] = useState<string | null>(null);
  const [joinPin, setJoinPin] = useState('');
  const [joining, setJoining] = useState(false);
  const [joinError, setJoinError] = useState<string | null>(null);

  useEffect(() => {
    if (initialMode === 'COLLECTION' && initialCollection) {
      const parsed = Number(initialCollection);
      setMode('COLLECTION');
      setCollectionId(Number.isFinite(parsed) ? parsed : FRANCHISES[0].id);
    }
  }, [initialMode, initialCollection]);

  const toggleGenre = (genre: string) => {
    setGenres((current) =>
      current.includes(genre) ? current.filter((item) => item !== genre) : [...current, genre],
    );
  };

  const createRoom = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setCreating(true);
    setCreateError(null);
    try {
      const session = await roomsApi.create({
        deckSource: mode,
        collectionId: mode === 'COLLECTION' ? collectionId : null,
        genreFilters: mode === 'COLLECTION' ? [] : genres,
      });
      navigate(`/rooms/${session.pinCode}`);
    } catch (cause) {
      setCreateError(
        cause instanceof ApiRequestError
          ? cause.message
          : 'Не удалось создать комнату. Попробуйте ещё раз.',
      );
    } finally {
      setCreating(false);
    }
  };

  const joinRoom = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    const pin = joinPin.trim().toUpperCase();
    if (pin.length < 4 || pin.length > 6) {
      setJoinError('Введите PIN-код комнаты из 4–6 символов.');
      return;
    }
    setJoining(true);
    setJoinError(null);
    try {
      const session = await roomsApi.join(pin);
      navigate(`/rooms/${session.pinCode}`);
    } catch (cause) {
      setJoinError(
        cause instanceof ApiRequestError
          ? cause.message
          : 'Не удалось войти в комнату. Проверьте PIN-код.',
      );
    } finally {
      setJoining(false);
    }
  };

  return (
    <div className="mx-auto max-w-7xl px-4 py-10 sm:px-6 lg:px-8">
      <div className="max-w-3xl">
        <p className="eyebrow inline-flex items-center gap-2">
          <UsersRound className="h-4 w-4" />
          Комнаты выбора
        </p>
        <h1 className="mt-3 font-display text-4xl text-white sm:text-5xl">
          Пусть фильм выберет вся компания
        </h1>
        <p className="mt-3 text-sm leading-6 text-cinema-muted sm:text-base">
          Создайте комнату, отправьте друзьям PIN-код и голосуйте за карточки. Когда все
          совпадут — вечер спасён.
        </p>
      </div>

      <div className="mt-10 grid gap-6 lg:grid-cols-[1.25fr_0.75fr]">
        <form className="glass-panel p-5 sm:p-7" onSubmit={createRoom}>
          <div className="flex items-center justify-between gap-4">
            <div>
              <p className="eyebrow">Создать комнату</p>
              <h2 className="mt-2 text-2xl font-semibold text-white">Соберите колоду</h2>
            </div>
            <span className="rounded-full border border-white/10 bg-white/5 px-3 py-1.5 text-xs text-cinema-muted">
              2–6 участников
            </span>
          </div>

          <div className="mt-6 grid gap-3">
            {MODES.map(({ value, title, description, icon: Icon, accent }) => (
              <button
                key={value}
                type="button"
                aria-pressed={mode === value}
                className={`flex items-start gap-4 rounded-2xl border p-4 text-left transition ${
                  mode === value
                    ? 'border-cinema-amber/50 bg-gradient-to-br ' + accent
                    : 'border-white/10 bg-white/[0.02] hover:border-white/20'
                }`}
                onClick={() => setMode(value)}
              >
                <span
                  className={`mt-0.5 grid h-10 w-10 shrink-0 place-items-center rounded-xl ${
                    mode === value
                      ? 'bg-cinema-amber text-cinema-ink'
                      : 'bg-white/5 text-cinema-muted'
                  }`}
                >
                  <Icon className="h-5 w-5" />
                </span>
                <span className="min-w-0 flex-1">
                  <span className="block text-sm font-semibold text-white">{title}</span>
                  <span className="mt-1 block text-xs leading-5 text-cinema-muted">{description}</span>
                </span>
                {mode === value && <Check className="mt-1 h-5 w-5 text-cinema-amber" />}
              </button>
            ))}
          </div>

          {mode === 'COLLECTION' && (
            <label className="mt-6 block text-sm text-cinema-muted">
              Франшиза
              <select
                className="input-field mt-2"
                value={collectionId}
                onChange={(event) => setCollectionId(Number(event.target.value))}
              >
                {FRANCHISES.map((franchise) => (
                  <option key={franchise.id} value={franchise.id}>
                    {franchise.name}
                  </option>
                ))}
              </select>
            </label>
          )}

          {mode !== 'COLLECTION' && (
            <div className="mt-6">
              <p className="text-sm text-cinema-muted">
                Жанровые фильтры <span className="text-white/40">(необязательно)</span>
              </p>
              <div className="mt-2 flex flex-wrap gap-2">
                {GENRE_FILTERS.map((genre) => {
                  const active = genres.includes(genre);
                  return (
                    <button
                      key={genre}
                      type="button"
                      aria-pressed={active}
                      className={`rounded-full border px-3 py-1.5 text-xs capitalize transition ${
                        active
                          ? 'border-cinema-amber/50 bg-cinema-amber/15 text-amber-100'
                          : 'border-white/10 bg-white/5 text-cinema-muted hover:text-white'
                      }`}
                      onClick={() => toggleGenre(genre)}
                    >
                      {genre}
                    </button>
                  );
                })}
              </div>
            </div>
          )}

          {createError && (
            <p role="alert" className="mt-5 rounded-xl border border-rose-400/25 bg-rose-400/10 px-4 py-3 text-sm text-rose-100">
              {createError}
            </p>
          )}

          <button type="submit" className="btn-primary mt-6 w-full sm:w-auto" disabled={creating}>
            {creating ? <LoaderCircle className="h-4 w-4 animate-spin" /> : <ArrowRight className="h-4 w-4" />}
            Создать комнату
          </button>
        </form>

        <div className="space-y-6">
          <form className="glass-panel p-5 sm:p-7" onSubmit={joinRoom}>
            <p className="eyebrow">Есть PIN?</p>
            <h2 className="mt-2 text-2xl font-semibold text-white">Войти в комнату</h2>
            <p className="mt-2 text-sm leading-6 text-cinema-muted">
              Введите код, который прислал друг. Регистр не важен.
            </p>
            <label className="mt-5 block">
              <span className="sr-only">PIN-код комнаты</span>
              <input
                className="input-field text-center font-mono text-2xl uppercase tracking-[0.4em]"
                maxLength={6}
                placeholder="K7B2"
                value={joinPin}
                onChange={(event) => setJoinPin(event.target.value.toUpperCase())}
                aria-label="PIN-код комнаты"
              />
            </label>
            {joinError && (
              <p role="alert" className="mt-3 text-sm text-rose-200">
                {joinError}
              </p>
            )}
            <button type="submit" className="btn-secondary mt-4 w-full" disabled={joining}>
              {joining ? <LoaderCircle className="h-4 w-4 animate-spin" /> : <Hash className="h-4 w-4" />}
              Войти по PIN
            </button>
          </form>

          <div className="rounded-3xl border border-white/10 bg-white/[0.03] p-5 text-sm leading-6 text-cinema-muted">
            <p className="font-medium text-white">Как проходит выбор</p>
            <ol className="mt-3 list-decimal space-y-2 pl-5">
              <li>Хозяин создаёт комнату и получает PIN.</li>
              <li>Друзья входят по PIN и видят колоду.</li>
              <li>Каждый свайпает карточки: «Нравится» или «Пропустить».</li>
              <li>Когда все лайкнули один фильм — он выбран.</li>
            </ol>
            <Link to="/lists" className="mt-5 inline-flex items-center gap-2 text-cinema-amber hover:text-white">
              Сначала проверить свои списки
              <ArrowRight className="h-4 w-4" />
            </Link>
          </div>
        </div>
      </div>
    </div>
  );
}
