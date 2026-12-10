import { render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { describe, expect, it } from 'vitest';
import MovieCard from './MovieCard';

describe('MovieCard', () => {
  it('renders Russian metadata, recommendation score, reason and user status', () => {
    render(
      <MemoryRouter>
        <MovieCard
          movie={{
            id: 157336,
            title: 'Интерстеллар',
            originalTitle: 'Interstellar',
            releaseYear: 2014,
            rating: 8.6,
            posterUrl: 'https://image.tmdb.org/t/p/w500/gEU2QniE6E77NI6lCU6MxlNBvIx.jpg',
            director: 'Кристофер Нолан',
            genres: ['фантастика', 'драма'],
          }}
          matchScore={0.8765}
          matchReason="Любимый режиссёр: Кристофер Нолан"
          coldStartBadge
          userStatus="FAVORITE"
          userRating={10}
        />
      </MemoryRouter>,
    );

    expect(screen.getByText('Интерстеллар')).toBeInTheDocument();
    expect(screen.getByText('Interstellar · 2014')).toBeInTheDocument();
    expect(screen.getByText('Совпадение 88%')).toBeInTheDocument();
    expect(screen.getByText('Любимый режиссёр: Кристофер Нолан')).toBeInTheDocument();
    expect(screen.getByText('Любимое')).toBeInTheDocument();
    expect(screen.getByText('10/10')).toBeInTheDocument();
    expect(screen.getByText('Холодный старт')).toBeInTheDocument();
  });
});
