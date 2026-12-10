import { useCallback, useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { ArrowLeft, Layers, UsersRound } from 'lucide-react';
import { ApiRequestError } from '../api/client';
import { catalogApi } from '../api/catalog';
import EmptyState from '../components/common/EmptyState';
import ErrorState from '../components/common/ErrorState';
import LoadingState from '../components/common/LoadingState';
import MovieCard from '../components/catalog/MovieCard';
import type { Collection } from '../types/api';

export default function CollectionPage() {
  const { id } = useParams<{ id: string }>();
  const collectionId = Number(id);
  const [collection, setCollection] = useState<Collection | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(async () => {
    if (!Number.isFinite(collectionId)) {
      setError('Некорректный идентификатор подборки.');
      setLoading(false);
      return;
    }
    setLoading(true);
    setError(null);
    try {
      setCollection(await catalogApi.collection(collectionId));
    } catch (cause) {
      setError(
        cause instanceof ApiRequestError ? cause.message : 'Не удалось загрузить подборку.',
      );
      setCollection(null);
    } finally {
      setLoading(false);
    }
  }, [collectionId]);

  useEffect(() => {
    void load();
  }, [load]);

  if (loading) {
    return (
      <div className="mx-auto max-w-7xl px-4 py-12 sm:px-6 lg:px-8">
        <LoadingState label="Загружаем франшизу…" />
      </div>
    );
  }

  if (error || !collection) {
    return (
      <div className="mx-auto max-w-4xl px-4 py-16 sm:px-6 lg:px-8">
        <ErrorState message={error ?? 'Подборка не найдена.'} onRetry={() => void load()} />
        <div className="mt-6 text-center">
          <Link to="/" className="btn-secondary">
            <ArrowLeft className="h-4 w-4" />
            На главную
          </Link>
        </div>
      </div>
    );
  }

  return (
    <div className="pb-20">
      <section className="border-b border-white/5 bg-[radial-gradient(circle_at_85%_0%,rgba(245,185,66,.14),transparent_28%)]">
        <div className="mx-auto max-w-7xl px-4 py-10 sm:px-6 lg:px-8">
          <Link to="/" className="btn-ghost -ml-2 mb-8">
            <ArrowLeft className="h-4 w-4" />
            На главную
          </Link>
          <div className="flex flex-col gap-6 lg:flex-row lg:items-end lg:justify-between">
            <div>
              <p className="eyebrow inline-flex items-center gap-2">
                <Layers className="h-4 w-4" />
                Франшиза
              </p>
              <h1 className="mt-3 font-display text-4xl text-white sm:text-6xl">
                {collection.name}
              </h1>
              <p className="mt-3 max-w-2xl text-sm leading-6 text-cinema-muted">
                {collection.movies.length}{' '}
                {collection.movies.length === 1 ? 'фильм' : 'фильмов'} в хронологическом
                порядке. Соберите компанию и выберите лучший вечер вместе.
              </p>
            </div>
            <Link
              to={`/rooms?deckSource=COLLECTION&collectionId=${collection.id}`}
              className="btn-primary shrink-0"
            >
              <UsersRound className="h-4 w-4" />
              Создать комнату по этой франшизе
            </Link>
          </div>
        </div>
      </section>

      <div className="mx-auto max-w-7xl px-4 pt-10 sm:px-6 lg:px-8">
        {collection.movies.length === 0 ? (
          <EmptyState
            title="В подборке пока нет фильмов"
            description="Попробуйте вернуться на главную и выбрать другую франшизу."
          />
        ) : (
          <div className="grid grid-cols-2 gap-4 sm:grid-cols-3 lg:grid-cols-5">
            {collection.movies.map((movie) => (
              <MovieCard key={movie.id} movie={movie} />
            ))}
          </div>
        )}
      </div>
    </div>
  );
}
