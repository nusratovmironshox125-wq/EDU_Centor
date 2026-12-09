import { useState } from 'react';
import { NavLink, Outlet } from 'react-router';
import { useQuery } from '@tanstack/react-query';
import { api, unwrap } from '../api';
import { useAuth, useUser, type Role } from '../auth/AuthContext';
import { useLiveUpdates } from '../live/useLiveUpdates';
import { ROLE } from '../lib/format';

const NAV: Record<Role, { to: string; label: string }[]> = {
  ADMIN: [
    { to: '/', label: 'Bosh sahifa' },
    { to: '/users', label: 'Foydalanuvchilar' },
    { to: '/courses', label: "Yo'nalishlar" },
    { to: '/groups', label: 'Guruhlar' },
    { to: '/payments', label: "To'lovlar" },
    { to: '/debtors', label: 'Qarzdorlar' },
    { to: '/risk', label: 'Xavf radari' },
    { to: '/notifications', label: 'Xabarlar' },
  ],
  TEACHER: [
    { to: '/', label: 'Bosh sahifa' },
    { to: '/groups', label: 'Guruhlarim' },
    { to: '/risk', label: 'Xavf radari' },
    { to: '/notifications', label: 'Xabarlar' },
  ],
  STUDENT: [
    { to: '/', label: 'Bosh sahifa' },
    { to: '/my-groups', label: 'Guruhlarim' },
    { to: '/grades', label: 'Baholarim' },
    { to: '/my-payments', label: "To'lovlarim" },
    { to: '/notifications', label: 'Xabarlar' },
  ],
  PARENT: [
    { to: '/', label: 'Farzandim' },
    { to: '/grades', label: 'Baholar' },
    { to: '/my-payments', label: "To'lovlar" },
    { to: '/notifications', label: 'Xabarlar' },
    { to: '/telegram', label: 'Telegram' },
  ],
};

export function Layout() {
  const user = useUser();
  const { logout } = useAuth();
  const [menuOpen, setMenuOpen] = useState(false);
  const live = useLiveUpdates(true);
  const unread = useQuery({
    queryKey: ['notifications', 'unread-count'],
    queryFn: () => unwrap(api.notification.GET('/api/v1/notifications/unread-count')),
    refetchInterval: 60_000,
  });
  const unreadCount = (unread.data as { unread?: number } | undefined)?.unread ?? 0;

  return (
    <div className="app">
      <header className="topbar">
        <button className="menu-button" aria-label="Menyu" onClick={() => setMenuOpen((open) => !open)}>
          ☰
        </button>
        <span className="brand">EDU_Centor</span>
        <span className={`live ${live.connected ? 'on' : ''}`} title={live.connected ? 'Jonli' : 'Ulanmagan'} />
        <NavLink to="/notifications" className="bell" aria-label={`Xabarlar: ${unreadCount} ta o'qilmagan`}>
          🔔{unreadCount > 0 && <span className="count">{unreadCount}</span>}
        </NavLink>
        <div className="who">
          <strong>{user.fullName}</strong>
          <small>{ROLE[user.role]}</small>
        </div>
        <button className="link" onClick={() => logout()}>
          Chiqish
        </button>
      </header>
      <nav className={`sidebar ${menuOpen ? 'open' : ''}`} onClick={() => setMenuOpen(false)}>
        {NAV[user.role].map((item) => (
          <NavLink key={item.to} to={item.to} end={item.to === '/'}>
            {item.label}
          </NavLink>
        ))}
      </nav>
      <main className="content">
        <Outlet />
      </main>
    </div>
  );
}
