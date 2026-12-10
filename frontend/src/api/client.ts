import type { ApiErrorBody, AuthSession } from '../types/api';

export const AUTH_STORAGE_KEY = 'movie-rec-auth';

export const API_BASE_URL = (import.meta.env.VITE_API_BASE_URL ?? '/api/v1').replace(/\/$/, '');

export class ApiRequestError extends Error {
  readonly status: number;
  readonly code: string;
  readonly fieldErrors?: Record<string, string>;

  constructor(status: number, body: Partial<ApiErrorBody> | null) {
    super(body?.message || 'Не удалось выполнить запрос. Попробуйте ещё раз.');
    this.name = 'ApiRequestError';
    this.status = status;
    this.code = body?.code || 'UNKNOWN_ERROR';
    this.fieldErrors = body?.fieldErrors;
  }
}

export function readStoredSession(): AuthSession | null {
  try {
    const raw = localStorage.getItem(AUTH_STORAGE_KEY);
    return raw ? (JSON.parse(raw) as AuthSession) : null;
  } catch {
    return null;
  }
}

export function storeSession(session: AuthSession): void {
  localStorage.setItem(AUTH_STORAGE_KEY, JSON.stringify(session));
}

export function clearStoredSession(): void {
  localStorage.removeItem(AUTH_STORAGE_KEY);
}

function accessToken(): string | null {
  return readStoredSession()?.accessToken ?? null;
}

type DegradedListener = () => void;

let degradedMode = false;
const degradedListeners = new Set<DegradedListener>();

function notifyDegraded(): void {
  degradedListeners.forEach((listener) => listener());
}

export const degradedModeStore = {
  subscribe(listener: DegradedListener): () => void {
    degradedListeners.add(listener);
    return () => degradedListeners.delete(listener);
  },
  getSnapshot(): boolean {
    return degradedMode;
  },
  mark(): void {
    if (!degradedMode) {
      degradedMode = true;
      notifyDegraded();
    }
  },
  reset(): void {
    if (degradedMode) {
      degradedMode = false;
      notifyDegraded();
    }
  },
};

export interface ApiRequestOptions extends Omit<RequestInit, 'body'> {
  body?: unknown;
  auth?: boolean;
}

export async function apiRequest<T>(
  path: string,
  options: ApiRequestOptions = {},
): Promise<T> {
  const headers = new Headers(options.headers);
  const token = accessToken();
  if (token && options.auth !== false) {
    headers.set('Authorization', `Bearer ${token}`);
  }
  if (options.body !== undefined && !(options.body instanceof FormData)) {
    headers.set('Content-Type', 'application/json');
  }
  headers.set('Accept', 'application/json');

  let response: Response;
  try {
    response = await fetch(`${API_BASE_URL}${path}`, {
      ...options,
      headers,
      body:
        options.body === undefined || options.body instanceof FormData
          ? options.body
          : JSON.stringify(options.body),
    });
  } catch {
    throw new ApiRequestError(0, {
      status: 0,
      code: 'NETWORK_ERROR',
      message: 'Сервер недоступен. Проверьте подключение к сети.',
    });
  }

  if (response.headers.get('x-degraded-mode') === 'true') {
    degradedModeStore.mark();
  }

  if (response.status === 401 && options.auth !== false && !path.startsWith('/auth/')) {
    clearStoredSession();
    window.dispatchEvent(new Event('movie-rec:auth-expired'));
  }

  if (!response.ok) {
    let body: Partial<ApiErrorBody> | null = null;
    try {
      body = (await response.json()) as Partial<ApiErrorBody>;
    } catch {
      body = null;
    }
    throw new ApiRequestError(response.status, body);
  }

  if (response.status === 204) {
    return undefined as T;
  }

  return (await response.json()) as T;
}
