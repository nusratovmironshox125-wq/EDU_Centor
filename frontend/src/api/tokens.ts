// Access token lives in memory; the refresh token in localStorage so a reload keeps the session (ADR 0011).
const REFRESH_KEY = 'educentor.refreshToken';

let accessToken: string | null = null;

export const tokens = {
  access: () => accessToken,
  refresh: () => localStorage.getItem(REFRESH_KEY),
  set(access: string, refresh: string) {
    accessToken = access;
    localStorage.setItem(REFRESH_KEY, refresh);
  },
  clear() {
    accessToken = null;
    localStorage.removeItem(REFRESH_KEY);
  },
};
