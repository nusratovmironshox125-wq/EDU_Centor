import { useDeferredValue, useState, type FormEvent } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { api, unwrap, type Auth } from '../api';
import { useUser, type Role } from '../auth/AuthContext';
import { StudentSearch } from '../components/Pickers';
import { Card, Empty, ErrorBox, Loader, Table } from '../components/ui';
import { date, ROLE } from '../lib/format';

type User = Auth['schemas']['UserResponse'];

const ROLES: Role[] = ['STUDENT', 'TEACHER', 'PARENT', 'ADMIN'];
/** +998 and nine digits; spaces and dashes are allowed and removed before sending. */
const PHONE = String.raw`\+998[\s\-]*(\d[\s\-]*){9}`;

/** Admin: every account of the center, with create, edit, block and parent ↔ child links. */
export function UsersPage() {
  const [q, setQ] = useState('');
  const [role, setRole] = useState<Role | ''>('');
  const [active, setActive] = useState<'' | 'true' | 'false'>('');
  const [page, setPage] = useState(0);
  const [editing, setEditing] = useState<User | 'new' | null>(null);
  const [parent, setParent] = useState<User | null>(null);
  const query = useDeferredValue(q.trim());
  const filters = {
    q: query || undefined,
    role: role || undefined,
    active: active === '' ? undefined : active === 'true',
  };
  const users = useQuery({
    queryKey: ['users', 'list', filters, page],
    queryFn: () => unwrap(api.auth.GET('/api/v1/users', {
      params: { query: { ...filters, page, size: 20, sort: ['createdAt,desc'] } },
    })),
  });
  const rows = users.data?.content ?? [];

  function openForm(target: User | 'new') {
    setParent(null);
    setEditing(target);
  }

  function openChildren(target: User) {
    setEditing(null);
    setParent(target);
  }

  return (
    <>
      <h1>Foydalanuvchilar</h1>
      {editing && (
        <UserForm
          user={editing === 'new' ? null : editing}
          onClose={() => setEditing(null)}
          onSaved={(saved) => {
            setEditing(null);
            if (saved.role === 'PARENT') setParent(saved);
          }}
        />
      )}
      {parent && <ChildrenPanel parent={parent} onClose={() => setParent(null)} />}
      <Card
        title="Ro'yxat"
        actions={
          <button className="primary" onClick={() => openForm('new')}>
            + Yangi foydalanuvchi
          </button>
        }
      >
        <div className="row filters">
          <label>
            Qidirish
            <input
              type="search"
              value={q}
              onChange={(e) => { setQ(e.target.value); setPage(0); }}
              placeholder="Ism, telefon yoki email"
            />
          </label>
          <label>
            Rol
            <select value={role} onChange={(e) => { setRole(e.target.value as Role | ''); setPage(0); }}>
              <option value="">Hammasi</option>
              {ROLES.map((r) => (
                <option key={r} value={r}>
                  {ROLE[r]}
                </option>
              ))}
            </select>
          </label>
          <label>
            Holat
            <select value={active} onChange={(e) => { setActive(e.target.value as '' | 'true' | 'false'); setPage(0); }}>
              <option value="">Hammasi</option>
              <option value="true">Faol</option>
              <option value="false">Bloklangan</option>
            </select>
          </label>
        </div>
        <Loader loading={users.isLoading} error={users.error}>
          <p className="muted">Jami: {users.data?.totalElements ?? 0}</p>
          {rows.length === 0 && <Empty>Foydalanuvchi topilmadi</Empty>}
          {rows.length > 0 && (
            <div className="user-cards">
              <Table>
                <thead>
                  <tr>
                    <th>F.I.Sh</th>
                    <th>Telefon</th>
                    <th>Rol</th>
                    <th>Holat</th>
                    <th>Qo'shilgan</th>
                    <th />
                  </tr>
                </thead>
                <tbody>
                  {rows.map((u) => (
                    <tr key={u.id} className={u.active ? '' : 'inactive'}>
                      <td data-label="F.I.Sh">
                        {u.fullName}
                        {u.email && <div className="muted small">{u.email}</div>}
                      </td>
                      <td data-label="Telefon" className="nowrap">{u.phone}</td>
                      <td data-label="Rol">{ROLE[u.role ?? ''] ?? u.role}</td>
                      <td data-label="Holat">
                        <span className={`badge ${u.active ? 'green' : 'grey'}`}>{u.active ? 'Faol' : 'Bloklangan'}</span>
                      </td>
                      <td data-label="Qo'shilgan" className="nowrap">{date(u.createdAt)}</td>
                      <td>
                        <div className="actions wrap">
                          <button onClick={() => openForm(u)}>Tahrirlash</button>
                          {u.role === 'PARENT' && <button onClick={() => openChildren(u)}>Farzandlari</button>}
                          <ActiveToggle user={u} />
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </Table>
            </div>
          )}
          {(users.data?.totalPages ?? 0) > 1 && (
            <div className="pager">
              <button disabled={users.data?.first} onClick={() => setPage((p) => p - 1)}>←</button>
              <span>{page + 1} / {users.data?.totalPages}</span>
              <button disabled={users.data?.last} onClick={() => setPage((p) => p + 1)}>→</button>
            </div>
          )}
        </Loader>
      </Card>
    </>
  );
}

/** Block or unblock an account; an admin cannot block themself. */
function ActiveToggle({ user }: { user: User }) {
  const me = useUser();
  const queryClient = useQueryClient();
  const toggle = useMutation({
    mutationFn: () => unwrap(api.auth.PATCH('/api/v1/users/{id}/active', {
      params: { path: { id: user.id! } },
      body: { active: !user.active },
    })),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['users'] }),
  });
  if (user.id === me.id) return null;
  function run() {
    const text = user.active
      ? `${user.fullName} bloklansinmi? U tizimga kira olmaydi.`
      : `${user.fullName} qayta faollashtirilsinmi?`;
    if (globalThis.confirm?.(text) === false) return;
    toggle.mutate();
  }
  return (
    <>
      <button className={user.active ? 'danger' : ''} disabled={toggle.isPending} onClick={run}>
        {user.active ? 'Bloklash' : 'Faollashtirish'}
      </button>
      {toggle.error && <ErrorBox error={toggle.error} />}
    </>
  );
}

/** Create (user = null) or edit form. An empty password on edit keeps the current one. */
function UserForm({ user, onClose, onSaved }: {
  user: User | null;
  onClose: () => void;
  onSaved: (saved: User) => void;
}) {
  const me = useUser();
  const queryClient = useQueryClient();
  const [form, setForm] = useState({
    fullName: user?.fullName ?? '',
    phone: user?.phone ?? '+998',
    email: user?.email ?? '',
    password: '',
    role: (user?.role ?? 'STUDENT') as Role,
  });
  const save = useMutation({
    mutationFn: () => {
      const body = {
        fullName: form.fullName.trim(),
        phone: form.phone.replace(/[\s-]/g, ''),
        email: form.email.trim() || undefined,
        password: form.password || undefined,
        role: form.role,
      };
      return user
        ? unwrap(api.auth.PUT('/api/v1/users/{id}', { params: { path: { id: user.id! } }, body }))
        : unwrap(api.auth.POST('/api/v1/users', { body: { ...body, password: form.password } }));
    },
    onSuccess: (saved) => {
      queryClient.invalidateQueries({ queryKey: ['users'] });
      onSaved(saved);
    },
  });
  function submit(event: FormEvent) {
    event.preventDefault();
    save.mutate();
  }
  const isSelf = user?.id === me.id;
  return (
    <Card
      title={user ? `Tahrirlash: ${user.fullName}` : 'Yangi foydalanuvchi'}
      actions={<button className="link" onClick={onClose}>Yopish</button>}
    >
      <form className="form" onSubmit={submit}>
        <div className="row">
          <label>
            F.I.Sh
            <input
              value={form.fullName}
              onChange={(e) => setForm({ ...form, fullName: e.target.value })}
              maxLength={150}
              required
            />
          </label>
          <label>
            Rol
            <select
              value={form.role}
              onChange={(e) => setForm({ ...form, role: e.target.value as Role })}
              disabled={isSelf}
            >
              {ROLES.map((r) => (
                <option key={r} value={r}>
                  {ROLE[r]}
                </option>
              ))}
            </select>
          </label>
        </div>
        <div className="row">
          <label>
            Telefon
            <input
              type="tel"
              value={form.phone}
              onChange={(e) => setForm({ ...form, phone: e.target.value })}
              pattern={PHONE}
              title="Masalan: +998901234567"
              placeholder="+998901234567"
              required
            />
          </label>
          <label>
            Email (ixtiyoriy)
            <input
              type="email"
              value={form.email}
              onChange={(e) => setForm({ ...form, email: e.target.value })}
              maxLength={150}
            />
          </label>
        </div>
        <label>
          {user ? "Yangi parol (bo'sh qoldirsangiz o'zgarmaydi)" : 'Parol'}
          <input
            type="password"
            autoComplete="new-password"
            value={form.password}
            onChange={(e) => setForm({ ...form, password: e.target.value })}
            minLength={8}
            maxLength={72}
            required={!user}
          />
        </label>
        <p className="muted small">
          Foydalanuvchi telefon raqami (yoki email) va shu parol bilan kiradi. Parol kamida 8 belgi.
        </p>
        <ErrorBox error={save.error} />
        <div className="actions">
          <button className="primary" disabled={save.isPending}>
            {user ? 'Saqlash' : 'Yaratish'}
          </button>
          <button type="button" onClick={onClose}>
            Bekor qilish
          </button>
        </div>
      </form>
    </Card>
  );
}

/** A parent's children: link a student found by name or phone, or remove a link. */
function ChildrenPanel({ parent, onClose }: { parent: User; onClose: () => void }) {
  const queryClient = useQueryClient();
  const parentId = parent.id!;
  const [student, setStudent] = useState<{ id: string; fullName: string } | null>(null);
  const children = useQuery({
    queryKey: ['users', 'children', parentId],
    queryFn: () => unwrap(api.auth.GET('/api/v1/users/{parentId}/children', {
      params: { path: { parentId } },
    })),
  });
  const refresh = () => queryClient.invalidateQueries({ queryKey: ['users', 'children', parentId] });
  const link = useMutation({
    mutationFn: (studentId: string) => unwrap(api.auth.POST('/api/v1/users/{parentId}/children/{studentId}', {
      params: { path: { parentId, studentId } },
    })),
    onSuccess: () => {
      setStudent(null);
      refresh();
    },
  });
  const unlink = useMutation({
    mutationFn: (studentId: string) => unwrap(api.auth.DELETE('/api/v1/users/{parentId}/children/{studentId}', {
      params: { path: { parentId, studentId } },
    })),
    onSuccess: refresh,
  });
  return (
    <Card
      title={`${parent.fullName}: farzandlari`}
      actions={<button className="link" onClick={onClose}>Yopish</button>}
    >
      <Loader loading={children.isLoading} error={children.error}>
        {children.data?.length === 0 && <Empty>Hali farzand biriktirilmagan</Empty>}
        <ul className="list compact">
          {children.data?.map((c) => (
            <li key={c.id} className="list-row">
              <span>
                <strong>{c.fullName}</strong> <span className="muted">{c.phone}</span>
              </span>
              <button
                disabled={unlink.isPending}
                onClick={() => {
                  if (globalThis.confirm?.(`${c.fullName} bu ota-onadan ajratilsinmi?`) === false) return;
                  unlink.mutate(c.id!);
                }}
              >
                Ajratish
              </button>
            </li>
          ))}
        </ul>
      </Loader>
      <div className="form">
        <div className="field">
          <span>O'quvchini biriktirish</span>
          <StudentSearch value={student} onChange={setStudent} />
        </div>
        <ErrorBox error={link.error ?? unlink.error} />
        <div className="actions">
          <button className="primary" disabled={!student || link.isPending} onClick={() => student && link.mutate(student.id)}>
            Biriktirish
          </button>
        </div>
      </div>
    </Card>
  );
}
