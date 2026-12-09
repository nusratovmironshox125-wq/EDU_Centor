import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from 'react';
import { useQueryClient } from '@tanstack/react-query';
import { api, unwrap, type Auth } from '../api';
import { onSessionEnded, refreshTokens } from '../api/http';
import { tokens } from '../api/tokens';

export type User = Auth['schemas']['UserResponse'];
export type Role = NonNullable<User['role']>;

interface AuthState {
  user: User | null;
  ready: boolean;
  login: (login: string, password: string) => Promise<void>;
  logout: () => Promise<void>;
}

const AuthContext = createContext<AuthState | null>(null);

async function loadMe(): Promise<User> {
  return unwrap(api.auth.GET('/api/v1/users/me'));
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>(null);
  const [ready, setReady] = useState(false);
  const queryClient = useQueryClient();

  // A saved refresh token restores the session after a reload.
  useEffect(() => {
    (async () => {
      if (tokens.refresh() && (await refreshTokens())) {
        try {
          setUser(await loadMe());
        } catch {
          tokens.clear();
        }
      }
      setReady(true);
    })();
    return onSessionEnded(() => {
      setUser(null);
      queryClient.clear();
    });
  }, [queryClient]);

  const login = useCallback(async (login: string, password: string) => {
    const token = await unwrap(api.auth.POST('/api/v1/auth/login', { body: { login, password } }));
    tokens.set(token.accessToken!, token.refreshToken!);
    setUser(await loadMe());
  }, []);

  const logout = useCallback(async () => {
    const refreshToken = tokens.refresh();
    if (refreshToken) {
      await api.auth.POST('/api/v1/auth/logout', { body: { refreshToken } }).catch(() => undefined);
    }
    tokens.clear();
    setUser(null);
    queryClient.clear();
  }, [queryClient]);

  const value = useMemo(() => ({ user, ready, login, logout }), [user, ready, login, logout]);
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthState {
  const state = useContext(AuthContext);
  if (!state) throw new Error('useAuth outside AuthProvider');
  return state;
}

/** The signed-in user; only used under routes that require login. */
export function useUser(): User & { id: string; role: Role } {
  const { user } = useAuth();
  if (!user?.id || !user.role) throw new Error('Not signed in');
  return user as User & { id: string; role: Role };
}
