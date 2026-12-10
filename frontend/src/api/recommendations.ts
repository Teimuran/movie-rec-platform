import { apiRequest } from './client';
import type { RecommendationResponse } from '../types/api';

export const recommendationApi = {
  get(limit = 20): Promise<RecommendationResponse> {
    return apiRequest<RecommendationResponse>(`/movies/recommendations?limit=${limit}`);
  },
};
