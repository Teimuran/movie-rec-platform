import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import type { MovieDetails, RoomDeck, RoomState } from '../types/api';

vi.mock('../api/rooms', () => ({
  roomsApi: {
    state: vi.fn(),
    deck: vi.fn(),
    vote: vi.fn(),
    result: vi.fn(),
  },
}));

import { roomsApi } from '../api/rooms';
import RoomSessionPage from './RoomSessionPage';

const matchedMovie: MovieDetails = {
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
  overview: 'Когда засуха приводит человечество к кризису…',
  topCast: [{ id: 10297, name: 'Мэттью Макконахи', character: 'Купер', photo: null }],
};

const activeState: RoomState = {
  sessionId: 'session-1',
  pinCode: 'K7B2',
  hostUserId: 'user-1',
  status: 'ACTIVE',
  deckSource: 'ALGORITHMIC',
  collectionId: null,
  genreFilters: ['фантастика'],
  expiresAt: new Date(Date.now() + 7200_000).toISOString(),
  participants: [
    { participantId: 'p1', userId: 'user-1', nickname: 'Хозяин', joinedAt: new Date().toISOString() },
    { participantId: 'p2', userId: 'user-2', nickname: 'Друг', joinedAt: new Date().toISOString() },
  ],
  totalDeckSize: 1,
  matchAchieved: false,
  matchedMovie: null,
};

const activeDeck: RoomDeck = {
  sessionId: 'session-1',
  pinCode: 'K7B2',
  status: 'ACTIVE',
  deckSource: 'ALGORITHMIC',
  collectionId: null,
  genreFilters: ['фантастика'],
  participantCount: 2,
  participants: activeState.participants,
  cards: [
    {
      deckMovieId: 'deck-movie-1',
      sequenceOrder: 1,
      movieId: 157336,
      title: 'Интерстеллар',
      originalTitle: 'Interstellar',
      releaseYear: 2014,
      rating: 8.6,
      posterUrl: 'https://image.tmdb.org/t/p/w500/gEU2QniE6E77NI6lCU6MxlNBvIx.jpg',
      trailerYoutubeId: 'zSWdZVtXT7E',
      director: 'Кристофер Нолан',
      genres: ['фантастика', 'драма'],
      overview: 'Когда засуха приводит человечество к кризису…',
      topCast: [],
      myVote: null,
    },
  ],
};

describe('RoomSessionPage', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    vi.mocked(roomsApi.state).mockResolvedValue(activeState);
    vi.mocked(roomsApi.deck).mockResolvedValue(activeDeck);
    vi.mocked(roomsApi.vote).mockResolvedValue({
      voteRecorded: true,
      matchAchieved: true,
      matchedMovie,
    });
  });

  it('renders the swipe deck and celebrates a consensus match after LIKE', async () => {
    const user = userEvent.setup();
    render(
      <MemoryRouter initialEntries={['/rooms/K7B2']}>
        <Routes>
          <Route path="/rooms/:code" element={<RoomSessionPage />} />
        </Routes>
      </MemoryRouter>,
    );

    expect(await screen.findByRole('heading', { name: 'Интерстеллар' })).toBeInTheDocument();
    expect(screen.getByText('K7B2')).toBeInTheDocument();
    expect(screen.getByText('Хозяин')).toBeInTheDocument();
    expect(screen.getByText('Друг')).toBeInTheDocument();

    await user.click(screen.getByRole('button', { name: /Нравится/ }));

    await waitFor(() =>
      expect(roomsApi.vote).toHaveBeenCalledWith('K7B2', {
        deckMovieId: 'deck-movie-1',
        vote: 'LIKE',
      }),
    );
    expect(await screen.findByText('Идеальное совпадение!')).toBeInTheDocument();
    expect(screen.getByRole('link', { name: /Открыть карточку/ })).toHaveAttribute(
      'href',
      '/movies/157336',
    );
  });
});
