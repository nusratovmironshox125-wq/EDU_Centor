import { useState } from 'react';
import { Link } from 'react-router';
import { useQuery } from '@tanstack/react-query';
import { api, unwrap } from '../api';
import { useUser } from '../auth/AuthContext';
import { Card, Empty, Loader, Table } from '../components/ui';

const WEEKDAY: Record<string, string> = {
  MONDAY: 'Du', TUESDAY: 'Se', WEDNESDAY: 'Cho', THURSDAY: 'Pa', FRIDAY: 'Ju', SATURDAY: 'Sha', SUNDAY: 'Ya',
};

/** Admin: every group; teacher: own groups (the server filters). */
export function GroupsPage() {
  const user = useUser();
  const [q, setQ] = useState('');
  const query = useQuery({
    queryKey: ['groups', q],
    queryFn: () => unwrap(api.academic.GET('/api/v1/groups', { params: { query: { q: q || undefined, size: 100 } } })),
  });
  return (
    <>
      <h1>{user.role === 'ADMIN' ? 'Guruhlar' : 'Guruhlarim'}</h1>
      <input className="search" placeholder="Qidirish…" value={q} onChange={(e) => setQ(e.target.value)} />
      <Card>
        <Loader loading={query.isLoading} error={query.error}>
          {query.data?.content?.length === 0 && <Empty>Guruh topilmadi</Empty>}
          <Table>
            <thead>
              <tr>
                <th>Guruh</th>
                <th>Kurs</th>
                <th>Jadval</th>
                <th>Xona</th>
                <th>O'rinlar</th>
              </tr>
            </thead>
            <tbody>
              {query.data?.content?.map((g) => (
                <tr key={g.id}>
                  <td>
                    <Link to={`/groups/${g.id}`}>{g.name}</Link>
                  </td>
                  <td>{g.courseName}</td>
                  <td>
                    {g.schedule
                      ?.map((s) => `${WEEKDAY[s.weekday ?? ''] ?? s.weekday} ${s.startTime?.slice(0, 5)}`)
                      .join(', ')}
                  </td>
                  <td>{g.room}</td>
                  <td>
                    {g.enrolledCount}/{g.capacity}
                  </td>
                </tr>
              ))}
            </tbody>
          </Table>
        </Loader>
      </Card>
    </>
  );
}

/** Student: groups from the dashboard (students can not list groups). */
export function MyGroupsPage() {
  const query = useQuery({
    queryKey: ['dashboard', 'student'],
    queryFn: () => unwrap(api.insight.GET('/api/v1/dashboard/student')),
  });
  return (
    <>
      <h1>Guruhlarim</h1>
      <Loader loading={query.isLoading} error={query.error}>
        {query.data?.groups?.length === 0 && <Empty>Siz hali hech qaysi guruhda emassiz</Empty>}
        <div className="grid">
          {query.data?.groups?.map((g) => (
            <Link key={g.groupId} to={`/groups/${g.groupId}`} className="card link-card">
              <h2>{g.groupName}</h2>
              <p className="muted">{g.courseName}</p>
            </Link>
          ))}
        </div>
      </Loader>
    </>
  );
}
