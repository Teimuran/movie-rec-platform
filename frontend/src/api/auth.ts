import { apiRequest } from './client';
import type { AuthResponse, LoginRequest, RegisterRequest } from '../types/api';

export const authApi = {
  login(payload: LoginRequest): Promise<AuthResponse> {
    return apiRequest<AuthResponse>('/auth/login', {
      method: 'POST',
      body: payload,
      auth: false,
    });
  },

  register(payload: RegisterRequest): Promise<AuthResponse> {
    return apiRequest<AuthResponse>('/auth/register', {
      method: 'POST',
      body: payload,
      auth: false,
    });
  },
};
