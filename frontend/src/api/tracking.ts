import { apiRequest } from './client';
import type {
  MovieListStatus,
  OnboardingGenresResponse,
  UserMovieListRequest,
  UserMovieListResponse,
} from '../types/api';

export const trackingApi = {
  lists(status?: MovieListStatus): Promise<UserMovieListResponse[]> {
    const suffix = status ? `?status=${encodeURIComponent(status)}` : '';
    return apiRequest<UserMovieListResponse[]>(`/users/me/lists${suffix}`);
  },

  upsert(payload: UserMovieListRequest): Promise<UserMovieListResponse> {
    return apiRequest<UserMovieListResponse>('/users/me/lists', {
      method: 'POST',
      body: payload,
    });
  },

  remove(movieId: number): Promise<void> {
    return apiRequest<void>(`/users/me/lists/${movieId}`, { method: 'DELETE' });
  },

  getGenres(): Promise<OnboardingGenresResponse> {
    return apiRequest<OnboardingGenresResponse>('/users/me/onboarding-genres');
  },

  saveGenres(preferredGenres: string[]): Promise<OnboardingGenresResponse> {
    return apiRequest<OnboardingGenresResponse>('/users/me/onboarding-genres', {
      method: 'PUT',
      body: { preferredGenres },
    });
  },
};
