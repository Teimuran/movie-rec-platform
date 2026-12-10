import { useCallback, useEffect, useMemo, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import {
  ArrowLeft,
  ArrowRight,
  Check,
  Clipboard,
  ClipboardCheck,
  Crown,
  Heart,
  LoaderCircle,
  Sparkles,
  ThumbsDown,
  Trophy,
  UsersRound,
  X,
} from 'lucide-react';
import { ApiRequestError } from '../api/client';
import { roomsApi } from '../api/rooms';
import ErrorState from '../components/common/ErrorState';
import LoadingState from '../components/common/LoadingState';
import TmdbImage from '../components/media/TmdbImage';
import { YoutubeTrailerModal } from '../components/media/YoutubeTrailer';
import { DECK_SOURCE_LABELS } from '../constants/catalog';
import type { DeckCard, RoomDeck, RoomResult, RoomState, VoteType } from '../types/api';
import { formatRating } from '../utils/format';

export default function RoomSessionPage() {
  const { code } = useParams<{ code: string }>();
  const [state, setState] = useState<RoomState | null>(null);
  const [deck, setDeck] = useState<RoomDeck | null>(null);
  const [result, setResult] = useState<RoomResult | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [voting, setVoting] = useState(false);
  const [voteError, setVoteError] = useState<string | null>(null);
  const [copied, setCopied] = useState(false);

  const refreshRoom = useCallback(
    async (initial = false) => {
      if (!code) {
        return;
      }
      if (initial) {
        setLoading(true);
      }
      try {
        const nextState = await roomsApi.state(code);
        setState(nextState);
        setError(null);
        if (nextState.matchAchieved) {
          const nextResult = await roomsApi.result(code).catch(() => null);
          setResult(nextResult ?? null);
        } else if (nextState.status === 'ACTIVE') {
          try {
            setDeck(await roomsApi.deck(code));
          } catch (cause) {
            if (cause instanceof ApiRequestError) {
              setError(cause.message);
            }
          }
        }
      } catch (cause) {
        setError(
          cause instanceof ApiRequestError
            ? cause.message
            : 'Не удалось синхронизировать состояние комнаты.',
        );
      } finally {
        if (initial) {
          setLoading(false);
        }
      }
    },
    [code],
  );

  useEffect(() => {
    if (!code) {
      setError('Комната не найдена.');
      setLoading(false);
      return;
    }
    void refreshRoom(true);
    const interval = window.setInterval(() => void refreshRoom(false), 2500);
    return () => window.clearInterval(interval);
  }, [code, refreshRoom]);

  const currentCard = useMemo<DeckCard | null>(
    () => deck?.cards.find((card) => !card.myVote) ?? null,
    [deck],
  );
  const votedCount = deck?.cards.filter((card) => card.myVote).length ?? 0;
  const totalCards = deck?.cards.length ?? state?.totalDeckSize ?? 0;

  const castVote = useCallback(
    async (vote: VoteType) => {
      if (!code || !currentCard || voting) {
        return;
      }
      setVoting(true);
      setVoteError(null);
      try {
        const response = await roomsApi.vote(code, {
          deckMovieId: currentCard.deckMovieId,
          vote,
        });
        if (response.matchAchieved && response.matchedMovie) {
          setState((current) =>
            current
              ? {
                  ...current,
                  status: 'FINISHED',
                  matchAchieved: true,
                  matchedMovie: response.matchedMovie,
                }
              : current,
          );
          setResult({
            sessionId: state?.sessionId ?? '',
            pinCode: state?.pinCode ?? code,
            status: 'FINISHED',
            matchedAt: new Date().toISOString(),
            matchedMovie: response.matchedMovie,
          });
        } else {
          await refreshRoom(false);
        }
      } catch (cause) {
        setVoteError(
          cause instanceof ApiRequestError
            ? cause.message
            : 'Не удалось отправить голос. Попробуйте ещё раз.',
        );
        await refreshRoom(false);
      } finally {
        setVoting(false);
      }
    },
    [code, currentCard, voting, refreshRoom, state?.sessionId, state?.pinCode],
  );

  useEffect(() => {
    const onKeyDown = (event: KeyboardEvent) => {
      if (!currentCard || voting) {
        return;
      }
      const target = event.target as HTMLElement | null;
      if (target && ['INPUT', 'TEXTAREA', 'SELECT'].includes(target.tagName)) {
        return;
      }
      if (event.key === 'ArrowRight') {
        event.preventDefault();
        void castVote('LIKE');
      }
      if (event.key === 'ArrowLeft') {
        event.preventDefault();
        void castVote('DISLIKE');
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [currentCard, voting, castVote]);

  const copyPin = async () => {
    const pin = state?.pinCode;
    if (!pin) {
      return;
    }
    try {
      await navigator.clipboard.writeText(pin);
    } catch {
      // Clipboard is an optional enhancement; PIN stays visible on screen.
    }
    setCopied(true);
    window.setTimeout(() => setCopied(false), 1800);
  };

  const matchedMovie = result?.matchedMovie ?? state?.matchedMovie ?? null;

  if (loading && !state) {
    return (
      <div className="mx-auto max-w-7xl px-4 py-12 sm:px-6 lg:px-8">
        <LoadingState label="Подключаемся к комнате…" />
      </div>
    );
  }

  if (error && !state) {
    return (
      <div className="mx-auto max-w-4xl px-4 py-16 sm:px-6 lg:px-8">
        <ErrorState message={error} onRetry={() => void refreshRoom(true)} />
        <div className="mt-6 text-center">
          <Link to="/rooms" className="btn-secondary">
            <ArrowLeft className="h-4 w-4" />
            К комнатам
          </Link>
        </div>
      </div>
    );
  }

  if (!state) {
    return null;
  }

  if (matchedMovie) {
    return <MatchCelebration movie={matchedMovie} pinCode={state.pinCode} />;
  }

  return (
    <div className="mx-auto max-w-7xl px-4 py-8 sm:px-6 lg:px-8">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <Link to="/rooms" className="btn-ghost -ml-2">
          <ArrowLeft className="h-4 w-4" />
          Все комнаты
        </Link>
        <span
          className={`rounded-full border px-3 py-1.5 text-xs ${
            state.status === 'ACTIVE'
              ? 'border-emerald-300/25 bg-emerald-400/10 text-emerald-100'
              : 'border-white/10 bg-white/5 text-cinema-muted'
          }`}
        >
          {state.status === 'ACTIVE'
            ? 'Активное голосование'
            : state.status === 'FINISHED'
              ? 'Комната завершена'
              : 'Комната истекла'}
        </span>
      </div>

      {error && (
        <div
          role="alert"
          className="mt-5 flex flex-col gap-3 rounded-2xl border border-rose-400/25 bg-rose-400/10 px-4 py-3 text-sm text-rose-100 sm:flex-row sm:items-center sm:justify-between"
        >
          <span>{error}</span>
          <Link to="/rooms" className="font-medium text-white underline-offset-4 hover:underline">
            Вернуться к комнатам
          </Link>
        </div>
      )}

      <section className="mt-5 rounded-3xl border border-white/10 bg-cinema-panel/80 p-5 shadow-xl sm:p-6">
        <div className="flex flex-col gap-5 lg:flex-row lg:items-center lg:justify-between">
          <div className="flex flex-wrap items-center gap-4">
            <div>
              <p className="eyebrow">PIN комнаты</p>
              <div className="mt-1 flex items-center gap-2">
                <span className="font-mono text-3xl font-semibold tracking-[0.2em] text-cinema-amber">
                  {state.pinCode}
                </span>
                <button
                  type="button"
                  className="rounded-lg p-2 text-cinema-muted transition hover:bg-white/5 hover:text-white"
                  onClick={() => void copyPin()}
                  aria-label="Скопировать PIN-код"
                >
                  {copied ? (
                    <ClipboardCheck className="h-4 w-4 text-emerald-200" />
                  ) : (
                    <Clipboard className="h-4 w-4" />
                  )}
                </button>
              </div>
              {copied && <p className="mt-1 text-[11px] text-emerald-200">Скопировано</p>}
            </div>
            <div className="hidden h-10 w-px bg-white/10 sm:block" />
            <div>
              <p className="eyebrow">Режим</p>
              <p className="mt-1 text-sm font-medium text-white">
                {DECK_SOURCE_LABELS[state.deckSource]}
              </p>
            </div>
            <div>
              <p className="eyebrow">Участники</p>
              <p className="mt-1 inline-flex items-center gap-2 text-sm font-medium text-white">
                <UsersRound className="h-4 w-4 text-cinema-amber" />
                {state.participants.length} / 6
              </p>
            </div>
          </div>

          <div className="flex flex-wrap items-center gap-2">
            {state.participants.map((participant) => (
              <span
                key={participant.participantId}
                className="inline-flex items-center gap-2 rounded-full border border-white/10 bg-white/5 px-2.5 py-1.5 text-xs text-slate-200"
              >
                <span className="grid h-6 w-6 place-items-center rounded-full bg-cinema-amber/15 text-[10px] font-semibold text-cinema-amber">
                  {participant.nickname.slice(0, 1).toUpperCase()}
                </span>
                {participant.nickname}
                {participant.userId === state.hostUserId && (
                  <Crown className="h-3 w-3 text-cinema-amber" aria-label="Хозяин комнаты" />
                )}
              </span>
            ))}
          </div>
        </div>

        <div className="mt-5">
          <div className="flex items-center justify-between text-xs text-cinema-muted">
            <span>
              Вы просмотрели {votedCount} из {totalCards}
            </span>
            <span>{totalCards ? Math.round((votedCount / totalCards) * 100) : 0}%</span>
          </div>
          <div className="mt-2 h-2 overflow-hidden rounded-full bg-white/10">
            <div
              className="h-full rounded-full bg-gradient-to-r from-cinema-amber to-cinema-ember transition-all duration-500"
              style={{ width: `${totalCards ? (votedCount / totalCards) * 100 : 0}%` }}
            />
          </div>
        </div>
      </section>

      {state.status !== 'ACTIVE' ? (
        <div className="mt-8 rounded-3xl border border-white/10 bg-white/[0.03] px-6 py-16 text-center">
          <Trophy className="mx-auto h-10 w-10 text-cinema-amber" />
          <h2 className="mt-4 text-2xl font-semibold text-white">Комната завершена</h2>
          <p className="mt-2 text-sm text-cinema-muted">
            Состояние комнаты: {state.status === 'EXPIRED' ? 'истекла' : 'завершена'}. Вернитесь
            на страницу комнат, чтобы создать новую.
          </p>
          <Link to="/rooms" className="btn-primary mt-6">
            К комнатам
          </Link>
        </div>
      ) : state.participants.length < 2 ? (
        <section className="mt-8 grid gap-6 lg:grid-cols-[1fr_0.8fr]">
          <div className="rounded-3xl border border-cinema-amber/20 bg-gradient-to-br from-cinema-amber/10 to-transparent p-6 sm:p-8">
            <p className="eyebrow">Ожидание компании</p>
            <h2 className="mt-3 text-3xl font-semibold text-white">Пригласите друзей</h2>
            <p className="mt-3 max-w-xl text-sm leading-6 text-cinema-muted">
              Пока в комнате только вы. Отправьте PIN-код друзьям — как только они подключатся,
              колода обновится с учётом их вкусов и просмотренного.
            </p>
            <div className="mt-6 flex flex-wrap items-center gap-3">
              <span className="rounded-2xl border border-cinema-amber/30 bg-black/25 px-6 py-3 font-mono text-3xl tracking-[0.25em] text-cinema-amber">
                {state.pinCode}
              </span>
              <button type="button" className="btn-primary" onClick={() => void copyPin()}>
                {copied ? <ClipboardCheck className="h-4 w-4" /> : <Clipboard className="h-4 w-4" />}
                {copied ? 'Скопировано' : 'Скопировать PIN'}
              </button>
            </div>
          </div>
          <div className="rounded-3xl border border-white/10 bg-white/[0.03] p-6">
            <p className="text-sm font-medium text-white">Что дальше?</p>
            <ol className="mt-3 list-decimal space-y-2 pl-5 text-sm leading-6 text-cinema-muted">
              <li>Друг открывает «Комнаты выбора».</li>
              <li>Вводит ваш PIN и присоединяется.</li>
              <li>Вы оба начинаете свайпать карточки.</li>
            </ol>
          </div>
        </section>
      ) : currentCard ? (
        <section className="mt-8 grid gap-6 lg:grid-cols-[1fr_0.85fr] lg:items-start">
          <div className="overflow-hidden rounded-3xl border border-white/10 bg-cinema-panel/80 shadow-2xl">
            <div className="relative aspect-[2/3] max-h-[70vh] w-full overflow-hidden bg-cinema-soft">
              <TmdbImage
                src={currentCard.posterUrl}
                size="poster"
                alt={`Постер фильма «${currentCard.title}»`}
                title={currentCard.title}
                className="h-full w-full"
                eager
              />
              <div className="absolute left-4 top-4 rounded-full border border-white/20 bg-black/50 px-3 py-1.5 text-xs text-white/80 backdrop-blur">
                Карточка {currentCard.sequenceOrder} из {totalCards}
              </div>
            </div>
          </div>

          <div className="animate-fade-up rounded-3xl border border-white/10 bg-cinema-panel/80 p-5 shadow-2xl sm:p-7">
            <div className="flex flex-wrap items-center gap-2">
              {currentCard.genres.map((genre) => (
                <span
                  key={genre}
                  className="rounded-full border border-white/10 bg-white/5 px-2.5 py-1 text-[11px] capitalize text-cinema-muted"
                >
                  {genre}
                </span>
              ))}
            </div>
            <h1 className="mt-4 font-display text-4xl text-white">{currentCard.title}</h1>
            <p className="mt-2 text-sm text-cinema-muted">
              {currentCard.originalTitle}
              {currentCard.releaseYear ? ` · ${currentCard.releaseYear}` : ''}
              {currentCard.director ? ` · ${currentCard.director}` : ''}
            </p>
            <div className="mt-4 flex items-center gap-3">
              <span className="inline-flex items-center gap-1.5 rounded-xl border border-cinema-amber/30 bg-cinema-amber/10 px-3 py-1.5 text-sm font-semibold text-amber-100">
                <Sparkles className="h-4 w-4" />
                {formatRating(currentCard.rating)} / 10
              </span>
            </div>
            {currentCard.overview && (
              <p className="mt-5 text-sm leading-7 text-slate-300">{currentCard.overview}</p>
            )}

            <details className="mt-5 rounded-2xl border border-white/10 bg-white/[0.03] px-4 py-3">
              <summary className="cursor-pointer text-sm font-medium text-white">
                Посмотреть трейлер
              </summary>
              <div className="mt-3">
                <YoutubeTrailerModal
                  youtubeId={currentCard.trailerYoutubeId}
                  title={currentCard.title}
                  label="Открыть трейлер"
                  className="btn-secondary w-full"
                />
              </div>
            </details>

            {voteError && (
              <p role="alert" className="mt-4 rounded-xl border border-rose-400/25 bg-rose-400/10 px-4 py-3 text-sm text-rose-100">
                {voteError}
              </p>
            )}

            <div className="mt-7 grid gap-3 sm:grid-cols-2">
              <button
                type="button"
                className="inline-flex items-center justify-center gap-2 rounded-2xl border border-rose-300/25 bg-rose-400/10 px-4 py-4 text-sm font-semibold text-rose-100 transition hover:bg-rose-400/20 disabled:opacity-50"
                onClick={() => void castVote('DISLIKE')}
                disabled={voting}
              >
                {voting ? <LoaderCircle className="h-5 w-5 animate-spin" /> : <ThumbsDown className="h-5 w-5" />}
                Пропустить
                <span className="text-[10px] font-normal opacity-60">←</span>
              </button>
              <button
                type="button"
                className="inline-flex items-center justify-center gap-2 rounded-2xl border border-emerald-300/25 bg-emerald-400/10 px-4 py-4 text-sm font-semibold text-emerald-100 transition hover:bg-emerald-400/20 disabled:opacity-50"
                onClick={() => void castVote('LIKE')}
                disabled={voting}
              >
                {voting ? <LoaderCircle className="h-5 w-5 animate-spin" /> : <Heart className="h-5 w-5" />}
                Нравится
                <span className="text-[10px] font-normal opacity-60">→</span>
              </button>
            </div>
            <p className="mt-3 text-center text-[11px] text-cinema-muted">
              Используйте клавиши ← и → для быстрого выбора
            </p>
          </div>
        </section>
      ) : (
        <div className="mt-8 rounded-3xl border border-white/10 bg-white/[0.03] px-6 py-16 text-center">
          <Check className="mx-auto h-10 w-10 text-emerald-300" />
          <h2 className="mt-4 text-2xl font-semibold text-white">Вы просмотрели все карточки</h2>
          <p className="mx-auto mt-2 max-w-lg text-sm leading-6 text-cinema-muted">
            Ждём остальных участников. Как только все совпадут в одном фильме, здесь появится
            результат.
          </p>
          <div className="mt-6 inline-flex items-center gap-2 text-sm text-cinema-muted">
            <LoaderCircle className="h-4 w-4 animate-spin text-cinema-amber" />
            Обновляем состояние каждые 2,5 секунды
          </div>
        </div>
      )}

      <div className="mt-8 flex flex-wrap items-center gap-3">
        <Link to="/rooms" className="btn-ghost">
          <ArrowLeft className="h-4 w-4" />
          Выйти к комнатам
        </Link>
        <span className="text-xs text-cinema-muted">
          {state.participants.length >= 2
            ? 'Комната синхронизируется автоматически'
            : 'Ожидаем второго участника'}
        </span>
      </div>
    </div>
  );
}

function MatchCelebration({
  movie,
  pinCode,
}: {
  movie: NonNullable<RoomState['matchedMovie']>;
  pinCode: string;
}) {
  return (
    <div className="relative overflow-hidden">
      <div className="absolute inset-0 bg-[radial-gradient(circle_at_50%_0%,rgba(245,185,66,.24),transparent_38%),radial-gradient(circle_at_10%_60%,rgba(138,180,255,.14),transparent_30%)]" />
      <div className="relative mx-auto max-w-6xl px-4 py-14 sm:px-6 lg:px-8">
        <div className="text-center">
          <span className="inline-flex items-center gap-2 rounded-full border border-cinema-amber/30 bg-cinema-amber/10 px-4 py-2 text-sm text-amber-100">
            <Trophy className="h-4 w-4" />
            Идеальное совпадение
          </span>
          <h1 className="mt-5 font-display text-4xl leading-tight text-white sm:text-6xl">
            Фильм на вечер выбран!
            <br />
            <span className="text-cinema-amber">Идеальное совпадение!</span>
          </h1>
          <p className="mx-auto mt-4 max-w-2xl text-sm leading-7 text-cinema-muted">
            Все участники комнаты {pinCode} выбрали один и тот же фильм. Можно начинать.
          </p>
        </div>

        <div className="mt-10 grid gap-8 overflow-hidden rounded-[2rem] border border-cinema-amber/20 bg-cinema-panel/80 p-5 shadow-2xl sm:p-8 lg:grid-cols-[260px_1fr] lg:items-center">
          <div className="mx-auto w-52 overflow-hidden rounded-3xl border border-white/15 bg-cinema-soft sm:w-60 lg:mx-0 lg:w-full">
            <div className="aspect-[2/3]">
              <TmdbImage
                src={movie.posterUrl}
                size="poster"
                alt={`Постер фильма «${movie.title}»`}
                title={movie.title}
                eager
              />
            </div>
          </div>
          <div>
            <div className="flex flex-wrap gap-2">
              {movie.genres.map((genre) => (
                <span
                  key={genre}
                  className="rounded-full border border-white/10 bg-white/5 px-2.5 py-1 text-[11px] capitalize text-cinema-muted"
                >
                  {genre}
                </span>
              ))}
            </div>
            <h2 className="mt-3 text-3xl font-semibold text-white sm:text-4xl">{movie.title}</h2>
            <p className="mt-2 text-sm text-cinema-muted">
              {movie.originalTitle}
              {movie.releaseYear ? ` · ${movie.releaseYear}` : ''}
              {movie.director ? ` · ${movie.director}` : ''}
            </p>
            <div className="mt-4 inline-flex items-center gap-2 rounded-xl border border-cinema-amber/30 bg-cinema-amber/10 px-3 py-1.5 text-sm font-semibold text-amber-100">
              <Sparkles className="h-4 w-4" />
              {formatRating(movie.rating)} / 10
            </div>
            {movie.overview && (
              <p className="mt-4 text-sm leading-7 text-slate-300">{movie.overview}</p>
            )}
            <div className="mt-6 flex flex-wrap gap-3">
              <YoutubeTrailerModal
                youtubeId={movie.trailerYoutubeId}
                title={movie.title}
                label="Смотреть трейлер"
              />
              <Link to={`/movies/${movie.id}`} className="btn-secondary">
                <ArrowRight className="h-4 w-4" />
                Открыть карточку
              </Link>
              <Link to="/rooms" className="btn-ghost">
                <X className="h-4 w-4" />
                Новая комната
              </Link>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
