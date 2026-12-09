import { useState } from 'react';
import { Link } from 'react-router';
import { useQuery } from '@tanstack/react-query';
import { api, unwrap, type Insight } from '../api';
import { useUser } from '../auth/AuthContext';
import { Card, Empty, Loader, PaymentBadge, RiskBadge, Stat, Table } from '../components/ui';
import { money, percent, RISK_REASON } from '../lib/format';
import { useChildren } from './useChildren';

type StudentStats = Insight['schemas']['StudentStats'];
type RiskRow = Insight['schemas']['RiskRow'];

export function DashboardPage() {
  const user = useUser();
  switch (user.role) {
    case 'ADMIN':
      return <AdminDashboard />;
    case 'TEACHER':
      return <TeacherDashboard />;
    case 'STUDENT':
      return <StudentDashboard />;
    default:
      return <ParentDashboard />;
  }
}

function AdminDashboard() {
  const query = useQuery({
    queryKey: ['dashboard', 'admin'],
    queryFn: () => unwrap(api.insight.GET('/api/v1/dashboard/admin')),
  });
  const d = query.data;
  return (
    <Loader loading={query.isLoading} error={query.error}>
      {d && (
        <>
          <h1>Bosh sahifa · {d.period}</h1>
          <div className="stats">
            <Stat label="Faol o'quvchilar" value={d.activeStudents} />
            <Stat label="Faol guruhlar" value={d.activeGroups} />
            <Stat label="O'rtacha davomat" value={percent(d.averageAttendance)} />
            <Stat label="O'rtacha baho" value={percent(d.averageGrade)} />
            <Stat label="Umumiy qarz" value={money(d.totalDebt)} tone={(d.totalDebt ?? 0) > 0 ? 'bad' : 'good'} />
            <Stat label="Qarzdorlar" value={d.debtors} tone={(d.debtors ?? 0) > 0 ? 'warn' : 'good'} />
            <Stat label="Qizil xavf" value={d.riskCounts?.RED ?? 0} tone={(d.riskCounts?.RED ?? 0) > 0 ? 'bad' : 'good'} />
          </div>
          <Card title="Guruhlar">
            <Table>
              <thead>
                <tr>
                  <th>Guruh</th>
                  <th>Kurs</th>
                  <th>O'quvchi</th>
                  <th>Davomat</th>
                  <th>Baho</th>
                  <th>Xavf (Q/S)</th>
                </tr>
              </thead>
              <tbody>
                {d.groups?.map((g) => (
                  <tr key={g.groupId}>
                    <td>
                      <Link to={`/groups/${g.groupId}`}>{g.name}</Link>
                    </td>
                    <td>{g.courseName}</td>
                    <td>{g.students}</td>
                    <td>{percent(g.attendancePercent)}</td>
                    <td>{percent(g.averageGrade)}</td>
                    <td>
                      {g.riskCounts?.RED ?? 0} / {g.riskCounts?.YELLOW ?? 0}
                    </td>
                  </tr>
                ))}
              </tbody>
            </Table>
          </Card>
          <RiskCard rows={d.topRisk ?? []} />
        </>
      )}
    </Loader>
  );
}

function TeacherDashboard() {
  const query = useQuery({
    queryKey: ['dashboard', 'teacher'],
    queryFn: () => unwrap(api.insight.GET('/api/v1/dashboard/teacher')),
  });
  return (
    <Loader loading={query.isLoading} error={query.error}>
      <h1>Guruhlarim</h1>
      {query.data?.groups?.length === 0 && <Empty>Sizga hali guruh biriktirilmagan</Empty>}
      {query.data?.groups?.map((g) => (
        <Card
          key={g.groupId}
          title={<Link to={`/groups/${g.groupId}`}>{g.name}</Link>}
          actions={<span className="muted">{g.courseName}</span>}
        >
          <div className="stats small">
            <Stat label="O'quvchi" value={g.students} />
            <Stat label="Davomat" value={percent(g.attendancePercent)} />
            <Stat label="O'rtacha baho" value={percent(g.averageGrade)} />
          </div>
          <Table>
            <thead>
              <tr>
                <th>O'quvchi</th>
                <th>Davomat</th>
                <th>Baho</th>
                <th>To'lov</th>
                <th>Xavf</th>
              </tr>
            </thead>
            <tbody>
              {g.rows?.map((r) => (
                <tr key={r.studentId}>
                  <td>{r.fullName}</td>
                  <td>{percent(r.attendancePercent)}</td>
                  <td>{percent(r.averageGrade)}</td>
                  <td>
                    <PaymentBadge status={r.paymentStatus} />
                  </td>
                  <td>
                    <RiskBadge level={r.riskLevel} score={r.riskScore} />
                  </td>
                </tr>
              ))}
            </tbody>
          </Table>
        </Card>
      ))}
      <RiskCard rows={query.data?.atRisk ?? []} />
    </Loader>
  );
}

function StudentDashboard() {
  const query = useQuery({
    queryKey: ['dashboard', 'student'],
    queryFn: () => unwrap(api.insight.GET('/api/v1/dashboard/student')),
  });
  return (
    <Loader loading={query.isLoading} error={query.error}>
      {query.data && <StudentOverview stats={query.data} own />}
    </Loader>
  );
}

function ParentDashboard() {
  const children = useChildren();
  const [selected, setSelected] = useState<string | null>(null);
  const studentId = selected ?? children.data?.[0]?.id ?? null;
  const query = useQuery({
    queryKey: ['dashboard', 'parent', studentId],
    enabled: !!studentId,
    queryFn: () => unwrap(api.insight.GET('/api/v1/dashboard/parent/{studentId}', {
      params: { path: { studentId: studentId! } },
    })),
  });
  return (
    <Loader loading={children.isLoading} error={children.error}>
      {children.data?.length === 0 && <Empty>Sizga hali farzand biriktirilmagan. Administratorga murojaat qiling.</Empty>}
      {(children.data?.length ?? 0) > 1 && (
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
      )}
      <Loader loading={query.isLoading && !!studentId} error={query.error}>
        {query.data && <StudentOverview stats={query.data} own={false} />}
      </Loader>
    </Loader>
  );
}

function StudentOverview({ stats, own }: { stats: StudentStats; own: boolean }) {
  return (
    <>
      <h1>{own ? 'Bosh sahifa' : stats.fullName}</h1>
      <div className="stats">
        <Stat label="Umumiy qarz" value={money(stats.totalDebt)} tone={(stats.totalDebt ?? 0) > 0 ? 'bad' : 'good'} />
        <Stat label="Guruhlar" value={stats.groups?.length ?? 0} />
      </div>
      {stats.groups?.map((g) => (
        <Card
          key={g.groupId}
          title={own ? <Link to={`/groups/${g.groupId}`}>{g.groupName}</Link> : g.groupName}
          actions={<PaymentBadge status={g.paymentStatus} />}
        >
          <div className="stats small">
            <Stat
              label={`Davomat (${g.present ?? 0}/${g.lessons ?? 0})`}
              value={percent(g.attendancePercent)}
              tone={(g.attendancePercent ?? 100) < 60 ? 'bad' : (g.attendancePercent ?? 100) < 80 ? 'warn' : 'good'}
            />
            <Stat label="O'rtacha baho" value={percent(g.averageGrade)} />
            <Stat label="Ko'rilgan videolar" value={g.videosCompleted ?? 0} />
            <Stat label="Qarz" value={money(g.debt)} tone={(g.debt ?? 0) > 0 ? 'bad' : undefined} />
          </div>
          {(g.consecutiveAbsent ?? 0) >= 2 && (
            <p className="warn-text">Ketma-ket {g.consecutiveAbsent} ta darsga kelmagan</p>
          )}
          {g.riskLevel && g.riskLevel !== 'GREEN' && (
            <p>
              Xavf darajasi: <RiskBadge level={g.riskLevel} score={g.riskScore} />
            </p>
          )}
        </Card>
      ))}
    </>
  );
}

function RiskCard({ rows }: { rows: RiskRow[] }) {
  const risky = rows.filter((r) => r.level !== 'GREEN');
  if (risky.length === 0) return null;
  return (
    <Card title="Xavf ostidagi o'quvchilar" actions={<Link to="/risk">Hammasi</Link>}>
      <ul className="risk-list">
        {risky.map((r) => (
          <li key={`${r.studentId}-${r.groupId}`}>
            <RiskBadge level={r.level} score={r.score} /> <strong>{r.fullName ?? r.studentId}</strong>{' '}
            <span className="muted">{r.groupName}</span>
            <div className="muted small">{r.reasons?.map((reason) => RISK_REASON[reason.code ?? ''] ?? reason.code).join(', ')}</div>
          </li>
        ))}
      </ul>
    </Card>
  );
}
