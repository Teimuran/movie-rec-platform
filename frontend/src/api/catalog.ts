import { apiRequest } from './client';
import type {
  Collection,
  MovieCredits,
  MovieDetails,
  MovieImages,
  MovieReview,
  MovieSummary,
  PagedResponse,
  PersonDetails,
  PersonMovie,
} from '../types/api';

export interface ReviewPayload {
  content: string;
  rating?: number | null;
}

export const catalogApi = {
  search(query: string, page = 0, size = 20): Promise<PagedResponse<MovieSummary>> {
    const params = new URLSearchParams({
      query,
      page: String(page),
      size: String(size),
    });
    return apiRequest<PagedResponse<MovieSummary>>(`/movies/search?${params.toString()}`, {
      auth: false,
    });
  },

  top(limit = 20): Promise<MovieSummary[]> {
    return apiRequest<MovieSummary[]>(`/movies/top?limit=${limit}`, { auth: false });
  },

  movie(id: number | string): Promise<MovieDetails> {
    return apiRequest<MovieDetails>(`/movies/${id}`, { auth: false });
  },

  credits(id: number | string): Promise<MovieCredits> {
    return apiRequest<MovieCredits>(`/movies/${id}/credits`, { auth: false });
  },

  images(id: number | string): Promise<MovieImages> {
    return apiRequest<MovieImages>(`/movies/${id}/images`, { auth: false });
  },

  collection(id: number | string): Promise<Collection> {
    return apiRequest<Collection>(`/collections/${id}`, { auth: false });
  },

  person(id: number | string): Promise<PersonDetails> {
    return apiRequest<PersonDetails>(`/persons/${id}`, { auth: false });
  },

  personMovies(id: number | string): Promise<PersonMovie[]> {
    return apiRequest<PersonMovie[]>(`/persons/${id}/movies`);
  },

  reviews(id: number | string): Promise<MovieReview[]> {
    return apiRequest<MovieReview[]>(`/movies/${id}/reviews`, { auth: false });
  },

  createReview(id: number | string, payload: ReviewPayload): Promise<MovieReview> {
    return apiRequest<MovieReview>(`/movies/${id}/reviews`, {
      method: 'POST',
      body: payload,
    });
  },
};
