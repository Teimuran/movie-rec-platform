import { afterEach, describe, expect, it, vi } from 'vitest';
import { catalogApi } from './catalog';

describe('catalogApi search encoding', () => {
  afterEach(() => {
    vi.restoreAllMocks();
    vi.unstubAllGlobals();
  });

  it('percent-encodes a Russian query so Tomcat receives a valid RFC request target', async () => {
    const fetchMock = vi.fn().mockResolvedValue(
      new Response(
        JSON.stringify({ content: [], page: 0, size: 10, totalElements: 0, totalPages: 0 }),
        { status: 200, headers: { 'Content-Type': 'application/json' } },
      ),
    );
    vi.stubGlobal('fetch', fetchMock);

    await catalogApi.search('Интерстеллар', 0, 10);

    const url = fetchMock.mock.calls[0][0] as string;
    expect(url).toContain(
      'query=%D0%98%D0%BD%D1%82%D0%B5%D1%80%D1%81%D1%82%D0%B5%D0%BB%D0%BB%D0%B0%D1%80',
    );
    expect(url).not.toContain('Интерстеллар');
  });
});
