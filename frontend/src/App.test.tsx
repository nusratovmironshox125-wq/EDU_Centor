import { afterEach, describe, expect, it, vi } from 'vitest';
import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { App } from './App';
import { tokens } from './api/tokens';
import { jsonResponse, renderApp } from './test/render';

const admin = { id: 'u1', fullName: 'Admin Adminov', role: 'ADMIN', phone: '+998900000001' };

describe('App', () => {
  afterEach(() => {
    vi.unstubAllGlobals();
    tokens.clear();
  });

  it('sends a guest to the login page', async () => {
    vi.stubGlobal('fetch', vi.fn());
    renderApp(<App />, '/payments');
    expect(await screen.findByRole('button', { name: 'Kirish' })).toBeInTheDocument();
  });

  it('shows the server message when the login is wrong', async () => {
    vi.stubGlobal('fetch', vi.fn(async () => jsonResponse(401, { success: false, message: "Login yoki parol noto'g'ri" })));
    renderApp(<App />, '/login');

    await userEvent.type(await screen.findByLabelText('Telefon yoki email'), '+998901234567');
    await userEvent.type(screen.getByLabelText('Parol'), 'wrong');
    await userEvent.click(screen.getByRole('button', { name: 'Kirish' }));

    expect(await screen.findByRole('alert')).toHaveTextContent("Login yoki parol noto'g'ri");
  });

  it('logs in and shows the menu of the role', async () => {
    vi.stubGlobal('fetch', vi.fn(async (input: RequestInfo | URL) => {
      const url = input instanceof Request ? input.url : String(input);
      if (url.endsWith('/api/v1/auth/login')) {
        return jsonResponse(200, { data: { accessToken: 'a', refreshToken: 'r' } });
      }
      if (url.endsWith('/api/v1/users/me')) return jsonResponse(200, { data: admin });
      return jsonResponse(200, { data: {} });
    }));
    renderApp(<App />, '/login');

    await userEvent.type(await screen.findByLabelText('Telefon yoki email'), '+998900000001');
    await userEvent.type(screen.getByLabelText('Parol'), 'secret');
    await userEvent.click(screen.getByRole('button', { name: 'Kirish' }));

    await waitFor(() => expect(screen.getByText('Admin Adminov')).toBeInTheDocument());
    expect(screen.getByRole('link', { name: 'Qarzdorlar' })).toBeInTheDocument();
    expect(screen.queryByRole('link', { name: 'Telegram' })).not.toBeInTheDocument();
    expect(tokens.refresh()).toBe('r');
  });
});
