import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { apiRequest, AUTH_STORAGE_KEY, degradedModeStore } from './client';

function jsonResponse(
  body: unknown,
  status = 200,
  extraHeaders: Record<string, string> = {},
): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: { 'Content-Type': 'application/json', ...extraHeaders },
  });
}

describe('api client', () => {
  beforeEach(() => {
    localStorage.clear();
    degradedModeStore.reset();
  });

  afterEach(() => {
    vi.restoreAllMocks();
    vi.unstubAllGlobals();
  });

  it('attaches the Bearer token from the stored session', async () => {
    localStorage.setItem(
      AUTH_STORAGE_KEY,
      JSON.stringify({
        accessToken: 'access-123',
        refreshToken: 'refresh-123',
        user: { id: 'u1', email: 'user@example.com', nickname: 'Алиса', role: 'ROLE_USER' },
      }),
    );
    const fetchMock = vi.fn().mockResolvedValue(jsonResponse({ id: 1 }));
    vi.stubGlobal('fetch', fetchMock);

    const result = await apiRequest<{ id: number }>('/movies/1');

    expect(result).toEqual({ id: 1 });
    const init = fetchMock.mock.calls[0][1] as RequestInit;
    const headers = new Headers(init.headers);
    expect(headers.get('Authorization')).toBe('Bearer access-123');
  });

  it('marks global degraded mode from X-Degraded-Mode header', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn().mockResolvedValue(jsonResponse({ content: [] }, 200, { 'x-degraded-mode': 'true' })),
    );

    await apiRequest('/movies/search?query=test', { auth: false });

    expect(degradedModeStore.getSnapshot()).toBe(true);
  });

  it('throws a typed Russian error for non-2xx responses', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn().mockResolvedValue(
        jsonResponse(
          {
            status: 409,
            code: 'EMAIL_ALREADY_EXISTS',
            message: 'Аккаунт с email уже существует',
          },
          409,
        ),
      ),
    );

    await expect(
      apiRequest('/auth/register', { method: 'POST', body: {}, auth: false }),
    ).rejects.toMatchObject({
      status: 409,
      code: 'EMAIL_ALREADY_EXISTS',
      message: 'Аккаунт с email уже существует',
    });
  });
});
