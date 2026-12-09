import { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { api, unwrap, type Insight } from '../api';
import { useUser } from '../auth/AuthContext';
import { GroupSelect } from '../components/Pickers';
import { Card, Empty, ErrorBox, Loader, RiskBadge, Table } from '../components/ui';
import { dateTime, RISK_REASON } from '../lib/format';

type Level = NonNullable<Insight['schemas']['RiskRow']['level']>;

/** Early warning radar: students whose attendance, grades, payments or activity went wrong this week. */
export function RiskPage() {
  const user = useUser();
  const queryClient = useQueryClient();
  const [level, setLevel] = useState<'' | Level>('RED');
  const [groupId, setGroupId] = useState('');
  const risk = useQuery({
    queryKey: ['risk', level, groupId],
    queryFn: () => unwrap(api.insight.GET('/api/v1/risk/students', {
      params: { query: { level: level || undefined, groupId: groupId || undefined } },
    })),
  });
  const recalculate = useMutation({
    mutationFn: () => unwrap(api.insight.POST('/api/v1/risk/recalculate')),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['risk'] }),
  });
  const rows = [...(risk.data ?? [])].sort((a, b) => (b.score ?? 0) - (a.score ?? 0));
  return (
    <>
      <h1>Xavf radari</h1>
      <Card
        actions={
          user.role === 'ADMIN' && (
            <button onClick={() => recalculate.mutate()} disabled={recalculate.isPending}>
              Hozir qayta hisoblash
            </button>
          )
        }
      >
        <div className="row filters">
          <label>
            Daraja
            <select value={level} onChange={(e) => setLevel(e.target.value as '' | Level)}>
              <option value="RED">Qizil</option>
              <option value="YELLOW">Sariq</option>
              <option value="GREEN">Yashil</option>
              <option value="">Hammasi</option>
            </select>
          </label>
          <GroupSelect value={groupId} onChange={setGroupId} />
        </div>
        {recalculate.data && (
          <p className="ok">
            {recalculate.data.week}: {recalculate.data.calculated} ta o'quvchi hisoblandi, {recalculate.data.changed} tasi o'zgardi.
          </p>
        )}
        <ErrorBox error={recalculate.error} />
      </Card>
      <Loader loading={risk.isLoading} error={risk.error}>
        <Card>
          {rows.length === 0 && <Empty>Bu darajada o'quvchi yo'q</Empty>}
          <Table>
            <thead>
              <tr>
                <th>O'quvchi</th>
                <th>Guruh</th>
                <th>Daraja</th>
                <th>Sabablar</th>
                <th>Hisoblangan</th>
              </tr>
            </thead>
            <tbody>
              {rows.map((r) => (
                <tr key={r.id}>
                  <td>{r.fullName}</td>
                  <td>{r.groupName}</td>
                  <td>
                    <RiskBadge level={r.level} score={r.score} />
                  </td>
                  <td>
                    <ul className="reasons">
                      {r.reasons?.map((reason) => (
                        <li key={reason.code}>
                          {RISK_REASON[reason.code ?? ''] ?? reason.code}
                          <span className="muted"> (+{reason.points})</span>
                        </li>
                      ))}
                    </ul>
                  </td>
                  <td>{dateTime(r.calculatedAt)}</td>
                </tr>
              ))}
            </tbody>
          </Table>
        </Card>
      </Loader>
    </>
  );
}
