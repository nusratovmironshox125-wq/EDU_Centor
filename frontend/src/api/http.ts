import { tokens } from './tokens';

/** Error with the server's message (ApiResponse.message) and HTTP status. */
export class ApiError extends Error {
  constructor(
    message: string,
    readonly status: number,
    readonly fieldErrors: { field?: string; message?: string }[] = [],
  ) {
    super(message);
  }
}

type Listener = () => void;
const sessionEndedListeners = new Set<Listener>();

/** Called when the refresh token is rejected: the user has to log in again. */
export function onSessionEnded(listener: Listener): () => void {
  sessionEndedListeners.add(listener);
  return () => sessionEndedListeners.delete(listener);
}

let refreshing: Promise<boolean> | null = null;

/** One refresh at a time: parallel 401s wait for the same new token. */
export function refreshTokens(): Promise<boolean> {
  refreshing ??= (async () => {
    const refreshToken = tokens.refresh();
    if (!refreshToken) return false;
    try {
      const res = await fetch('/api/v1/auth/refresh', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ refreshToken }),
      });
      if (!res.ok) return false;
      const body = await res.json();
      tokens.set(body.data.accessToken, body.data.refreshToken);
      return true;
    } catch {
      return false;
    }
  })().finally(() => {
    refreshing = null;
  });
  return refreshing;
}

function withToken(request: Request): Request {
  const access = tokens.access();
  if (!access) return request;
  const headers = new Headers(request.headers);
  headers.set('Authorization', `Bearer ${access}`);
  return new Request(request, { headers });
}

/**
 * fetch for the typed clients: adds the access token and, on 401, refreshes it once and repeats the request.
 * Login and refresh themselves are never retried.
 */
export async function authFetch(input: Request): Promise<Response> {
  const retry = input.clone();
  let response = await fetch(withToken(input));
  if (response.status !== 401 || input.url.includes('/api/v1/auth/')) {
    return response;
  }
  if (await refreshTokens()) {
    response = await fetch(withToken(retry));
  }
  if (response.status === 401) {
    tokens.clear();
    sessionEndedListeners.forEach((listener) => listener());
  }
  return response;
}

/** Plain GET of a binary file (PDF, Excel) with the token, saved through the browser. */
export async function download(url: string, fileName: string): Promise<void> {
  const response = await authFetch(new Request(url));
  if (!response.ok) throw new ApiError('Faylni yuklab bo‘lmadi', response.status);
  const blob = await response.blob();
  const link = document.createElement('a');
  link.href = URL.createObjectURL(blob);
  link.download = fileName;
  link.click();
  URL.revokeObjectURL(link.href);
}

/** multipart/form-data POST (file uploads) through the same token handling; returns ApiResponse.data. */
export async function postForm<T>(url: string, form: FormData): Promise<T> {
  const response = await authFetch(new Request(url, { method: 'POST', body: form }));
  const body = await response.json().catch(() => ({}));
  if (!response.ok) {
    throw new ApiError(body.message ?? `Xatolik (${response.status})`, response.status, body.errors ?? []);
  }
  return body.data as T;
}
