import { render, screen, fireEvent } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import TmdbImage, { tmdbUrl } from './TmdbImage';

describe('TmdbImage', () => {
  it('builds direct TMDB CDN URLs for all sizes', () => {
    expect(tmdbUrl('/poster.jpg', 'poster')).toBe(
      'https://image.tmdb.org/t/p/w500/poster.jpg',
    );
    expect(tmdbUrl('/backdrop.jpg', 'backdrop')).toBe(
      'https://image.tmdb.org/t/p/w780/backdrop.jpg',
    );
    expect(tmdbUrl('/backdrop.jpg', 'backdropFull')).toBe(
      'https://image.tmdb.org/t/p/original/backdrop.jpg',
    );
    expect(tmdbUrl('/person.jpg', 'profile')).toBe(
      'https://image.tmdb.org/t/p/w300/person.jpg',
    );
    expect(tmdbUrl('/person.jpg', 'profileLarge')).toBe(
      'https://image.tmdb.org/t/p/h632/person.jpg',
    );
    expect(tmdbUrl('https://cdn.example.com/poster.jpg', 'poster')).toBe(
      'https://cdn.example.com/poster.jpg',
    );
  });

  it('renders a Russian fallback card when the CDN image fails', () => {
    render(
      <TmdbImage
        path="/broken.jpg"
        size="poster"
        alt="Постер Интерстеллар"
        title="Интерстеллар"
      />,
    );

    const image = screen.getByRole('img', { name: 'Постер Интерстеллар' });
    expect(image).toHaveAttribute('src', 'https://image.tmdb.org/t/p/w500/broken.jpg');

    fireEvent.error(image);

    expect(screen.getByRole('img', { name: /Интерстеллар/ })).toBeInTheDocument();
    expect(screen.getByText('Интерстеллар')).toBeInTheDocument();
    expect(screen.getByText('И')).toBeInTheDocument();
  });
});
