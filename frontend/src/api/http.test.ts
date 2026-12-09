import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { authFetch, onSessionEnded } from './http';
import { tokens } from './tokens';

function json(status: number, body: unknown = {}): Response {
  return new Response(JSON.stringify(body), { status, headers: { 'Content-Type': 'application/json' } });
}

const refreshed = { data: { accessToken: 'new-access', refreshToken: 'new-refresh' } };

describe('authFetch', () => {
  const fetchMock = vi.fn<typeof fetch>();

  beforeEach(() => {
    vi.stubGlobal('fetch', fetchMock);
    tokens.set('old-access', 'old-refresh');
  });

  afterEach(() => {
    fetchMock.mockReset();
    vi.unstubAllGlobals();
    tokens.clear();
  });

  it('adds the bearer token', async () => {
    fetchMock.mockResolvedValueOnce(json(200));
    await authFetch(new Request('http://test/api/v1/users/me'));
    const sent = fetchMock.mock.calls[0][0] as Request;
    expect(sent.headers.get('Authorization')).toBe('Bearer old-access');
  });

  it('on 401 refreshes the token once and repeats the request', async () => {
    fetchMock
      .mockResolvedValueOnce(json(401))
      .mockResolvedValueOnce(json(200, refreshed))
      .mockResolvedValueOnce(json(200, { data: 'ok' }));

    const response = await authFetch(new Request('http://test/api/v1/groups'));

    expect(response.status).toBe(200);
    const refreshCall = fetchMock.mock.calls[1];
    expect(refreshCall[0]).toBe('/api/v1/auth/refresh');
    expect(JSON.parse(String(refreshCall[1]?.body))).toEqual({ refreshToken: 'old-refresh' });
    const retried = fetchMock.mock.calls[2][0] as Request;
    expect(retried.headers.get('Authorization')).toBe('Bearer new-access');
    expect(tokens.refresh()).toBe('new-refresh');
  });

  it('parallel 401s share one refresh', async () => {
    let refreshCalls = 0;
    fetchMock.mockImplementation(async (input) => {
      if (input === '/api/v1/auth/refresh') {
        refreshCalls++;
        return json(200, refreshed);
      }
      const request = input as Request;
      return request.headers.get('Authorization') === 'Bearer new-access' ? json(200) : json(401);
    });

    const results = await Promise.all([
      authFetch(new Request('http://test/api/v1/a')),
      authFetch(new Request('http://test/api/v1/b')),
      authFetch(new Request('http://test/api/v1/c')),
    ]);

    expect(results.map((r) => r.status)).toEqual([200, 200, 200]);
    expect(refreshCalls).toBe(1);
  });

  it('ends the session when the refresh token is rejected', async () => {
    const ended = vi.fn();
    const unsubscribe = onSessionEnded(ended);
    fetchMock.mockResolvedValueOnce(json(401)).mockResolvedValueOnce(json(401));

    const response = await authFetch(new Request('http://test/api/v1/groups'));

    expect(response.status).toBe(401);
    expect(ended).toHaveBeenCalledOnce();
    expect(tokens.refresh()).toBeNull();
    unsubscribe();
  });

  it('never refreshes for the login call itself', async () => {
    fetchMock.mockResolvedValueOnce(json(401, { message: "Login yoki parol noto'g'ri" }));
    const response = await authFetch(new Request('http://test/api/v1/auth/login', { method: 'POST' }));
    expect(response.status).toBe(401);
    expect(fetchMock).toHaveBeenCalledOnce();
  });
});
