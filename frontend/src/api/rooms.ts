import { apiRequest } from './client';
import type {
  CreateRoomRequest,
  RoomDeck,
  RoomResult,
  RoomSession,
  RoomState,
  VoteRequest,
  VoteResponse,
} from '../types/api';

function roomPath(code: string): string {
  return `/rooms/${encodeURIComponent(code.trim().toUpperCase())}`;
}

export const roomsApi = {
  create(payload: CreateRoomRequest): Promise<RoomSession> {
    return apiRequest<RoomSession>('/rooms', { method: 'POST', body: payload });
  },

  join(code: string): Promise<RoomSession> {
    return apiRequest<RoomSession>(`${roomPath(code)}/join`, { method: 'POST' });
  },

  state(code: string): Promise<RoomState> {
    return apiRequest<RoomState>(roomPath(code));
  },

  deck(code: string): Promise<RoomDeck> {
    return apiRequest<RoomDeck>(`${roomPath(code)}/deck`);
  },

  vote(code: string, payload: VoteRequest): Promise<VoteResponse> {
    return apiRequest<VoteResponse>(`${roomPath(code)}/vote`, {
      method: 'POST',
      body: payload,
    });
  },

  result(code: string): Promise<RoomResult | null> {
    return apiRequest<RoomResult | null>(`${roomPath(code)}/result`);
  },
};
