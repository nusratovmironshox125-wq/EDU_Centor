import { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { api, unwrap } from '../api';
import { useUser } from '../auth/AuthContext';
import { useChildren } from '../pages/useChildren';
import { Empty } from './ui';

/**
 * Whose data a student/parent page shows: the student themself, or the chosen child of a parent.
 * Renders the child selector for parents with more than one child.
 */
export function useStudentPicker(): { studentId: string | null; picker: React.ReactNode } {
  const user = useUser();
  const children = useChildren();
  const [selected, setSelected] = useState<string | null>(null);
  if (user.role !== 'PARENT') return { studentId: user.id, picker: null };
  const studentId = selected ?? children.data?.[0]?.id ?? null;
  let picker: React.ReactNode = null;
  if (children.data?.length === 0) {
    picker = <Empty>Sizga hali farzand biriktirilmagan. Administratorga murojaat qiling.</Empty>;
  } else if ((children.data?.length ?? 0) > 1) {
    picker = (
      <label className="inline">
        Farzand:{' '}
        <select value={studentId ?? ''} onChange={(e) => setSelected(e.target.value)}>
          {children.data?.map((c) => (
            <option key={c.id} value={c.id}>
              {c.fullName}
            </option>
          ))}
        </select>
      </label>
    );
  }
  return { studentId, picker };
}

/** Admin finds a student by name or phone. */
export function StudentSearch({ value, onChange }: {
  value: { id: string; fullName: string } | null;
  onChange: (student: { id: string; fullName: string } | null) => void;
}) {
  const [q, setQ] = useState('');
  const found = useQuery({
    queryKey: ['users', 'STUDENT', q],
    enabled: q.trim().length >= 2,
    queryFn: () => unwrap(api.auth.GET('/api/v1/users', {
      params: { query: { role: 'STUDENT', q: q.trim(), size: 10 } },
    })),
  });
  if (value) {
    return (
      <div className="picked">
        <strong>{value.fullName}</strong>{' '}
        <button type="button" className="link" onClick={() => onChange(null)}>
          o‘zgartirish
        </button>
      </div>
    );
  }
  return (
    <div className="search">
      <input
        value={q}
        onChange={(e) => setQ(e.target.value)}
        placeholder="Ism yoki telefon (kamida 2 belgi)"
        aria-label="O‘quvchini qidirish"
      />
      {found.data?.content && found.data.content.length > 0 && (
        <ul className="suggestions">
          {found.data.content.map((u) => (
            <li key={u.id}>
              <button type="button" onClick={() => onChange({ id: u.id!, fullName: u.fullName ?? '' })}>
                {u.fullName} <span className="muted">{u.phone}</span>
              </button>
            </li>
          ))}
        </ul>
      )}
      {found.data?.content?.length === 0 && <p className="muted">Topilmadi</p>}
    </div>
  );
}

/** Group filter for admin/teacher lists. */
export function GroupSelect({ value, onChange, label = 'Guruh' }: {
  value: string;
  onChange: (groupId: string) => void;
  label?: string;
}) {
  const groups = useQuery({
    queryKey: ['groups', ''],
    queryFn: () => unwrap(api.academic.GET('/api/v1/groups', { params: { query: { size: 100 } } })),
  });
  return (
    <label>
      {label}
      <select value={value} onChange={(e) => onChange(e.target.value)}>
        <option value="">Hammasi</option>
        {groups.data?.content?.map((g) => (
          <option key={g.id} value={g.id}>
            {g.name}
          </option>
        ))}
      </select>
    </label>
  );
}
