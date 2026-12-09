import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { App } from '../App';
import { tokens } from '../api/tokens';
import { jsonResponse, renderApp } from '../test/render';

const admin = { id: 'u1', fullName: 'Admin Adminov', role: 'ADMIN', phone: '+998900000001', active: true };
const student = { id: 's1', fullName: 'Ali Valiyev', role: 'STUDENT', phone: '+998901111111', active: true };
const parent = { id: 'p1', fullName: 'Vali Valiyev', role: 'PARENT', phone: '+998902222222', active: true };

function page(content: unknown[]) {
  return { data: { content, page: 0, size: 20, totalElements: content.length, totalPages: 1, first: true, last: true } };
}

type Handler = (request: Request) => Response | undefined;

/** Signed-in admin; `handler` answers the page's own calls. */
function backend(handler: Handler) {
  const fetchMock = vi.fn(async (input: RequestInfo | URL, init?: RequestInit) => {
    const request = input instanceof Request ? input : new Request(new URL(String(input), globalThis.location.origin), init);
    const url = new URL(request.url);
    if (url.pathname === '/api/v1/auth/refresh') return jsonResponse(200, { data: { accessToken: 'a', refreshToken: 'r' } });
    if (url.pathname === '/api/v1/users/me') return jsonResponse(200, { data: admin });
    if (url.pathname.startsWith('/api/v1/notifications')) return jsonResponse(200, { data: { unread: 0 } });
    return handler(request) ?? jsonResponse(200, { data: {} });
  });
  vi.stubGlobal('fetch', fetchMock);
  return fetchMock;
}

function calls(fetchMock: ReturnType<typeof backend>, method: string, path: string): Request[] {
  return fetchMock.mock.calls
    .map(([input]) => input as Request)
    .filter((r) => r instanceof Request && r.method === method && new URL(r.url).pathname === path);
}

describe('UsersPage', () => {
  beforeEach(() => tokens.set('a', 'r'));
  afterEach(() => {
    vi.unstubAllGlobals();
    tokens.clear();
  });

  it('lists users and filters them by role', async () => {
    const fetchMock = backend((r) => {
      const url = new URL(r.url);
      if (url.pathname === '/api/v1/users') {
        return jsonResponse(200, page(url.searchParams.get('role') === 'PARENT' ? [parent] : [admin, student, parent]));
      }
      return undefined;
    });
    renderApp(<App />, '/users');

    expect(await screen.findByText('Ali Valiyev')).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Foydalanuvchilar' })).toBeInTheDocument();

    await userEvent.selectOptions(screen.getByLabelText('Rol'), 'PARENT');
    await waitFor(() => expect(screen.queryByText('Ali Valiyev')).not.toBeInTheDocument());
    const last = calls(fetchMock, 'GET', '/api/v1/users').at(-1)!;
    expect(new URL(last.url).searchParams.get('role')).toBe('PARENT');
    expect(screen.getByRole('button', { name: 'Farzandlari' })).toBeInTheDocument();
  });

  it('creates a teacher', async () => {
    const fetchMock = backend((r) => {
      if (new URL(r.url).pathname === '/api/v1/users') {
        return r.method === 'POST'
          ? jsonResponse(201, { data: { id: 't1', fullName: 'Ustoz Karimov', role: 'TEACHER', active: true } })
          : jsonResponse(200, page([admin]));
      }
      return undefined;
    });
    renderApp(<App />, '/users');

    await userEvent.click(await screen.findByRole('button', { name: '+ Yangi foydalanuvchi' }));
    const form = screen.getByRole('button', { name: 'Yaratish' }).closest('form')!;
    await userEvent.type(within(form).getByLabelText('F.I.Sh'), 'Ustoz Karimov');
    await userEvent.selectOptions(within(form).getByLabelText('Rol'), 'TEACHER');
    const phone = within(form).getByLabelText('Telefon');
    await userEvent.clear(phone);
    await userEvent.type(phone, '+998 90 123-45-67');
    await userEvent.type(within(form).getByLabelText('Parol'), 'parol1234');
    expect(phone).toBeValid();
    await userEvent.click(screen.getByRole('button', { name: 'Yaratish' }));

    await waitFor(() => expect(calls(fetchMock, 'POST', '/api/v1/users')).toHaveLength(1));
    expect(await calls(fetchMock, 'POST', '/api/v1/users')[0].json()).toEqual({
      fullName: 'Ustoz Karimov',
      phone: '+998901234567',
      password: 'parol1234',
      role: 'TEACHER',
    });
    await waitFor(() => expect(screen.queryByRole('button', { name: 'Yaratish' })).not.toBeInTheDocument());
  });

  it('links a student to a parent', async () => {
    const fetchMock = backend((r) => {
      const url = new URL(r.url);
      if (url.pathname === '/api/v1/users') {
        return jsonResponse(200, page(url.searchParams.get('role') === 'STUDENT' ? [student] : [parent]));
      }
      if (url.pathname === '/api/v1/users/p1/children') return jsonResponse(200, { data: [] });
      if (url.pathname === '/api/v1/users/p1/children/s1') return jsonResponse(200, { data: null });
      return undefined;
    });
    renderApp(<App />, '/users');

    await userEvent.click(await screen.findByRole('button', { name: 'Farzandlari' }));
    expect(await screen.findByText('Hali farzand biriktirilmagan')).toBeInTheDocument();
    await userEvent.type(screen.getByLabelText('O‘quvchini qidirish'), 'Ali');
    await userEvent.click(await screen.findByRole('button', { name: /Ali Valiyev/ }));
    await userEvent.click(screen.getByRole('button', { name: 'Biriktirish' }));

    await waitFor(() => expect(calls(fetchMock, 'POST', '/api/v1/users/p1/children/s1')).toHaveLength(1));
  });
});
