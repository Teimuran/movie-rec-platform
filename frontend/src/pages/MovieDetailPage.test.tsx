import { render, screen } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import type { MovieDetails } from '../types/api';

vi.mock('../api/catalog', () => ({
  catalogApi: {
    movie: vi.fn(),
    images: vi.fn(),
    credits: vi.fn(),
    reviews: vi.fn(),
    createReview: vi.fn(),
  },
}));

vi.mock('../api/tracking', () => ({
  trackingApi: {
    lists: vi.fn(),
    upsert: vi.fn(),
    remove: vi.fn(),
  },
}));

import { catalogApi } from '../api/catalog';
import { AuthProvider } from '../context/AuthContext';
import MovieDetailPage from './MovieDetailPage';

const movie: MovieDetails = {
  id: 157336,
  title: 'Интерстеллар',
  originalTitle: 'Interstellar',
  releaseYear: 2014,
  posterUrl: 'https://image.tmdb.org/t/p/w500/gEU2QniE6E77NI6lCU6MxlNBvIx.jpg',
  trailerYoutubeId: 'zSWdZVtXT7E',
  rating: 8.6,
  ageRating: '12+',
  director: 'Кристофер Нолан',
  collectionId: null,
  collectionName: null,
  genres: ['фантастика', 'драма'],
  overview: 'Описание фильма.',
  topCast: [
    { id: 10297, name: 'Мэттью Макконахи', character: 'Купер', photo: null },
    { id: 1813, name: 'Энн Хэтэуэй', character: 'Брэнд', photo: null },
  ],
};

describe('MovieDetailPage', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    vi.mocked(catalogApi.movie).mockResolvedValue(movie);
    vi.mocked(catalogApi.images).mockResolvedValue({ movieId: 157336, backdrops: [] });
    vi.mocked(catalogApi.credits).mockResolvedValue({
      movieId: 157336,
      cast: [{ id: 10297, name: 'Мэттью Макконахи', character: 'Купер', photo: null, order: 0 }],
      crew: { directors: [], writers: [], producers: [], composers: [], camera: [] },
    });
    vi.mocked(catalogApi.reviews).mockResolvedValue([]);
  });

  it('renders the age rating and links the top-cast count to the cast section', async () => {
    render(
      <MemoryRouter initialEntries={['/movies/157336']}>
        <AuthProvider>
          <Routes>
            <Route path="/movies/:id" element={<MovieDetailPage />} />
          </Routes>
        </AuthProvider>
      </MemoryRouter>,
    );

    expect(await screen.findByRole('heading', { name: 'Интерстеллар' })).toBeInTheDocument();
    expect(screen.getByText('12+')).toBeInTheDocument();

    const castLink = screen.getByRole('link', { name: /в главных ролях/ });
    expect(castLink).toHaveAttribute('href', '#cast');

    expect(document.getElementById('cast')).not.toBeNull();
  });
});
